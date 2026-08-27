package com.modules.employeeavailability

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class EmployeeAvailabilityService(
    private val ruleRepository:
    EmployeeAvailabilityRuleRepository,

    private val exceptionRepository:
    EmployeeAvailabilityExceptionRepository,
) {

    /*
     * ------------------------------------------------
     * Is Available
     * ------------------------------------------------
     *
     * Returns true only when the COMPLETE Shift
     * interval is covered by Employee Availability.
     *
     * Resolution rules:
     *
     * 1. Exceptions override recurring availability
     *    for their affected date.
     *
     * 2. If no exceptions apply, recurring rules
     *    are used.
     *
     * 3. If the Employee has no recurring rules
     *    configured at all, they are considered
     *    available always.
     */
    suspend fun isAvailable(
        companyId: UUID,
        employeeId: UUID,

        startLocalDateTime:
        LocalDateTime,

        endLocalDateTime:
        LocalDateTime,
    ): Boolean {

        if (
            !startLocalDateTime
                .isBefore(
                    endLocalDateTime,
                )
        ) {
            return false
        }

        val recurringRules =
            ruleRepository
                .findAllByEmployee(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,
                )

        /*
         * No recurring availability configured.
         *
         * Employee is available by default,
         * except when a date Exception says
         * otherwise.
         */
        val hasRecurringRules =
            recurringRules.isNotEmpty()

        /*
         * Availability windows must include the day
         * before Shift start because an overnight
         * recurring rule may begin on the previous
         * date and continue into this Shift.
         *
         * Example:
         *
         * Monday 22:00 -> 06:00
         *
         * Tuesday Shift 02:00 -> 05:00
         *
         * Monday's rule covers it.
         */
        val searchStartDate =
            startLocalDateTime
                .toLocalDate()
                .minusDays(
                    1,
                )

        val searchEndDate =
            endLocalDateTime
                .toLocalDate()

        val effectiveWindows =
            mutableListOf<
                    AvailabilityDateTimeWindow
                    >()

        var date =
            searchStartDate

        while (
            !date.isAfter(
                searchEndDate,
            )
        ) {

            effectiveWindows +=
                resolveWindowsForDate(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,

                    date =
                        date,

                    recurringRules =
                        recurringRules,

                    hasRecurringRules =
                        hasRecurringRules,
                )

            date =
                date.plusDays(
                    1,
                )
        }

        /*
         * No recurring rules means available always
         * unless Exceptions create unavailable
         * periods.
         *
         * This special case is resolved separately
         * because "always available" is not stored
         * as actual rows.
         */
        if (
            !hasRecurringRules
        ) {
            return isAvailableWithoutRecurringRules(
                companyId =
                    companyId,

                employeeId =
                    employeeId,

                startLocalDateTime =
                    startLocalDateTime,

                endLocalDateTime =
                    endLocalDateTime,
            )
        }

        return isIntervalCovered(
            start =
                startLocalDateTime,

            end =
                endLocalDateTime,

            windows =
                effectiveWindows,
        )
    }

    /*
     * ------------------------------------------------
     * No Recurring Rules
     * ------------------------------------------------
     *
     * Default:
     *
     * Available always.
     *
     * Exceptions override individual dates.
     */
    private suspend fun isAvailableWithoutRecurringRules(
        companyId: UUID,
        employeeId: UUID,

        startLocalDateTime:
        LocalDateTime,

        endLocalDateTime:
        LocalDateTime,
    ): Boolean {

        var date =
            startLocalDateTime
                .toLocalDate()

        val lastDate =
            endLocalDateTime
                .minusNanos(
                    1,
                )
                .toLocalDate()

        while (
            !date.isAfter(
                lastDate,
            )
        ) {

            val exceptions =
                exceptionRepository
                    .findByDate(
                        companyId =
                            companyId,

                        employeeId =
                            employeeId,

                        date =
                            date,
                    )

            /*
             * No Exception:
             *
             * available by default.
             */
            if (
                exceptions.isEmpty()
            ) {
                date =
                    date.plusDays(
                        1,
                    )

                continue
            }

            /*
             * Full-day unavailable Exception.
             */
            if (
                exceptions.any {
                    !it.available
                }
            ) {
                return false
            }

            /*
             * Available Exceptions replace the
             * default "available always" behavior
             * for this date.
             */
            val exceptionWindows =
                exceptions
                    .filter {
                        it.available
                    }
                    .mapNotNull {
                        exceptionToWindow(
                            exception =
                                it,
                        )
                    }

            val segmentStart =
                maxOf(
                    startLocalDateTime,

                    date.atStartOfDay(),
                )

            val segmentEnd =
                minOf(
                    endLocalDateTime,

                    date
                        .plusDays(
                            1,
                        )
                        .atStartOfDay(),
                )

            if (
                !isIntervalCovered(
                    start =
                        segmentStart,

                    end =
                        segmentEnd,

                    windows =
                        exceptionWindows,
                )
            ) {
                return false
            }

            date =
                date.plusDays(
                    1,
                )
        }

        return true
    }

    /*
     * ------------------------------------------------
     * Resolve Date
     * ------------------------------------------------
     *
     * Exceptions replace recurring rules for the
     * date on which they begin.
     */
    private suspend fun resolveWindowsForDate(
        companyId: UUID,
        employeeId: UUID,

        date:
        LocalDate,

        recurringRules:
        List<EmployeeAvailabilityRule>,

        hasRecurringRules:
        Boolean,
    ): List<
            AvailabilityDateTimeWindow
            > {

        val exceptions =
            exceptionRepository
                .findByDate(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,

                    date =
                        date,
                )

        if (
            exceptions.isNotEmpty()
        ) {

            /*
             * A full-day unavailable Exception
             * removes every availability window
             * beginning on this date.
             */
            if (
                exceptions.any {
                    !it.available
                }
            ) {
                return emptyList()
            }

            return exceptions
                .filter {
                    it.available
                }
                .mapNotNull {
                    exceptionToWindow(
                        exception =
                            it,
                    )
                }
        }

        if (
            !hasRecurringRules
        ) {
            return emptyList()
        }

        return recurringRules
            .filter {
                it.dayOfWeek ==
                        date.dayOfWeek
            }
            .map {
                recurringRuleToWindow(
                    date =
                        date,

                    rule =
                        it,
                )
            }
    }

    /*
     * ------------------------------------------------
     * Recurring Rule -> DateTime Window
     * ------------------------------------------------
     *
     * endTime <= startTime means the window ends
     * on the following calendar date.
     *
     * Example:
     *
     * Monday 22:00 -> 06:00
     *
     * becomes:
     *
     * Monday 22:00
     * Tuesday 06:00
     */
    private fun recurringRuleToWindow(
        date:
        LocalDate,

        rule:
        EmployeeAvailabilityRule,
    ): AvailabilityDateTimeWindow {

        val start =
            LocalDateTime.of(
                date,
                rule.startTime,
            )

        val endDate =
            if (
                rule.endTime <=
                rule.startTime
            ) {
                date.plusDays(
                    1,
                )
            } else {
                date
            }

        val end =
            LocalDateTime.of(
                endDate,
                rule.endTime,
            )

        return AvailabilityDateTimeWindow(
            start =
                start,

            end =
                end,
        )
    }

    /*
     * ------------------------------------------------
     * Exception -> DateTime Window
     * ------------------------------------------------
     */
    private fun exceptionToWindow(
        exception:
        EmployeeAvailabilityException,
    ): AvailabilityDateTimeWindow? {

        if (
            !exception.available
        ) {
            return null
        }

        val startTime =
            exception.startTime
                ?: return null

        val endTime =
            exception.endTime
                ?: return null

        val start =
            LocalDateTime.of(
                exception.date,
                startTime,
            )

        val endDate =
            if (
                endTime <=
                startTime
            ) {
                exception.date
                    .plusDays(
                        1,
                    )
            } else {
                exception.date
            }

        val end =
            LocalDateTime.of(
                endDate,
                endTime,
            )

        return AvailabilityDateTimeWindow(
            start =
                start,

            end =
                end,
        )
    }

    /*
     * ------------------------------------------------
     * Complete Interval Coverage
     * ------------------------------------------------
     *
     * Determines whether windows collectively
     * cover the complete requested interval.
     *
     * Adjacent windows are continuous:
     *
     * 08:00 -> 12:00
     * 12:00 -> 18:00
     *
     * covers:
     *
     * 08:00 -> 18:00
     */
    private fun isIntervalCovered(
        start:
        LocalDateTime,

        end:
        LocalDateTime,

        windows:
        List<
                AvailabilityDateTimeWindow
                >,
    ): Boolean {

        if (
            windows.isEmpty()
        ) {
            return false
        }

        val relevantWindows =
            windows
                .filter {
                    it.end >
                            start &&
                            it.start <
                            end
                }
                .sortedBy {
                    it.start
                }

        if (
            relevantWindows.isEmpty()
        ) {
            return false
        }

        var coveredUntil =
            start

        for (
        window in
        relevantWindows
        ) {

            /*
             * Window is completely before the
             * remaining uncovered interval.
             */
            if (
                window.end <=
                coveredUntil
            ) {
                continue
            }

            /*
             * Gap detected.
             */
            if (
                window.start >
                coveredUntil
            ) {
                return false
            }

            if (
                window.end >
                coveredUntil
            ) {
                coveredUntil =
                    window.end
            }

            if (
                coveredUntil >=
                end
            ) {
                return true
            }
        }

        return coveredUntil >=
                end
    }

    private data class AvailabilityDateTimeWindow(
        val start:
        LocalDateTime,

        val end:
        LocalDateTime,
    )
}