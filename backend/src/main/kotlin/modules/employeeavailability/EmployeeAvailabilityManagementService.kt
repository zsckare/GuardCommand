// EmployeeAvailabilityManagementService.kt
package com.modules.employeeavailability

import com.common.ValidationException
import com.database.dbQuery
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException
import java.util.UUID

class EmployeeAvailabilityManagementService(
    private val ruleRepository:
    EmployeeAvailabilityRuleRepository,

    private val exceptionRepository:
    EmployeeAvailabilityExceptionRepository,
) {

    suspend fun getRecurringAvailability(
        companyId: UUID,
        employeeId: UUID,
    ): EmployeeAvailabilityResponse {

        val rules =
            ruleRepository
                .findAllByEmployee(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,
                )

        return EmployeeAvailabilityResponse(
            employeeId =
                employeeId.toString(),

            rules =
                rules
                    .sortedWith(
                        compareBy<
                                EmployeeAvailabilityRule
                                > {
                            it.dayOfWeek.value
                        }.thenBy {
                            it.startTime
                        },
                    )
                    .map {
                        it.toResponse()
                    },
        )
    }

    suspend fun replaceRecurringAvailability(
        companyId: UUID,
        employeeId: UUID,

        request:
        UpdateEmployeeAvailabilityRequest,
    ): EmployeeAvailabilityResponse {

        val parsedRules =
            request.rules.map {
                NewEmployeeAvailabilityRule(
                    dayOfWeek =
                        parseDayOfWeek(
                            it.dayOfWeek,
                        ),

                    startTime =
                        parseTime(
                            it.startTime,
                            "startTime",
                        ),

                    endTime =
                        parseTime(
                            it.endTime,
                            "endTime",
                        ),
                )
            }

        validateRecurringRules(
            parsedRules,
        )

        val saved =
            dbQuery {

                ruleRepository
                    .replaceAllForEmployeeInTransaction(
                        companyId =
                            companyId,

                        employeeId =
                            employeeId,

                        rules =
                            parsedRules,
                    )
            }

        return EmployeeAvailabilityResponse(
            employeeId =
                employeeId.toString(),

            rules =
                saved
                    .sortedWith(
                        compareBy<
                                EmployeeAvailabilityRule
                                > {
                            it.dayOfWeek.value
                        }.thenBy {
                            it.startTime
                        },
                    )
                    .map {
                        it.toResponse()
                    },
        )
    }

    suspend fun getException(
        companyId: UUID,
        employeeId: UUID,
        date: LocalDate,
    ): EmployeeAvailabilityExceptionResponse? {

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
            exceptions.isEmpty()
        ) {
            return null
        }

        return exceptionsToResponse(
            employeeId =
                employeeId,

            date =
                date,

            exceptions =
                exceptions,
        )
    }

    suspend fun getExceptions(
        companyId: UUID,
        employeeId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): List<EmployeeAvailabilityExceptionResponse> {

        if (
            to.isBefore(
                from,
            )
        ) {
            throw ValidationException(
                message =
                    "Invalid availability exception date range.",

                details =
                    mapOf(
                        "to" to
                                "must_not_be_before_from",
                    ),
            )
        }

        val exceptions =
            exceptionRepository
                .findByRange(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,

                    from =
                        from,

                    to =
                        to,
                )

        return exceptions
            .groupBy {
                it.date
            }
            .toSortedMap()
            .map {
                    (
                        date,
                        dateExceptions,
                    ) ->

                exceptionsToResponse(
                    employeeId =
                        employeeId,

                    date =
                        date,

                    exceptions =
                        dateExceptions,
                )
            }
    }

    suspend fun replaceException(
        companyId: UUID,
        employeeId: UUID,
        date: LocalDate,

        request:
        UpdateEmployeeAvailabilityExceptionRequest,
    ): EmployeeAvailabilityExceptionResponse {

        val parsed =
            if (
                request.available
            ) {

                if (
                    request.windows.isEmpty()
                ) {
                    throw ValidationException(
                        message =
                            "Available exception requires at least one availability window.",

                        details =
                            mapOf(
                                "windows" to
                                        "required",
                            ),
                    )
                }

                request.windows.map {
                    NewEmployeeAvailabilityException(
                        available =
                            true,

                        startTime =
                            parseTime(
                                it.startTime,
                                "startTime",
                            ),

                        endTime =
                            parseTime(
                                it.endTime,
                                "endTime",
                            ),
                    )
                }

            } else {

                if (
                    request.windows.isNotEmpty()
                ) {
                    throw ValidationException(
                        message =
                            "Unavailable exception cannot contain availability windows.",

                        details =
                            mapOf(
                                "windows" to
                                        "must_be_empty",
                            ),
                    )
                }

                listOf(
                    NewEmployeeAvailabilityException(
                        available =
                            false,

                        startTime =
                            null,

                        endTime =
                            null,
                    ),
                )
            }

        validateExceptionWindows(
            date =
                date,

            exceptions =
                parsed,
        )

        val saved =
            dbQuery {

                exceptionRepository
                    .replaceDateInTransaction(
                        companyId =
                            companyId,

                        employeeId =
                            employeeId,

                        date =
                            date,

                        exceptions =
                            parsed,
                    )
            }

        return exceptionsToResponse(
            employeeId =
                employeeId,

            date =
                date,

            exceptions =
                saved,
        )
    }

    /*
     * Removing an Exception restores the normal
     * recurring/default Availability behavior.
     */
    suspend fun deleteException(
        companyId: UUID,
        employeeId: UUID,
        date: LocalDate,
    ) {

        dbQuery {

            exceptionRepository
                .replaceDateInTransaction(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,

                    date =
                        date,

                    exceptions =
                        emptyList(),
                )
        }
    }

    /*
     * ------------------------------------------------
     * Recurring Validation
     * ------------------------------------------------
     *
     * We expand every rule into an arbitrary
     * reference week.
     *
     * This allows us to detect:
     *
     * MONDAY 22:00 -> 06:00
     * TUESDAY 05:00 -> 10:00
     *
     * as an overlap.
     */
    private fun validateRecurringRules(
        rules:
        List<NewEmployeeAvailabilityRule>,
    ) {

        rules.forEach {

            if (
                it.startTime ==
                it.endTime
            ) {
                throw ValidationException(
                    message =
                        "Availability start and end times cannot be the same.",

                    details =
                        mapOf(
                            "endTime" to
                                    "must_differ_from_start_time",
                        ),
                )
            }
        }

        val referenceMonday =
            LocalDate.of(
                2026,
                1,
                5,
            )

        val intervals =
            rules.map {

                val date =
                    referenceMonday
                        .plusDays(
                            (
                                    it.dayOfWeek.value -
                                            DayOfWeek.MONDAY.value
                                    ).toLong(),
                        )

                toInterval(
                    date =
                        date,

                    startTime =
                        it.startTime,

                    endTime =
                        it.endTime,
                )
            }

        /*
         * Sunday overnight may overlap Monday.
         * Duplicate the following week's Monday
         * windows so the week boundary is checked.
         */
        val nextWeekIntervals =
            intervals.map {
                AvailabilityInterval(
                    start =
                        it.start.plusWeeks(
                            1,
                        ),

                    end =
                        it.end.plusWeeks(
                            1,
                        ),
                )
            }

        validateNoOverlap(
            intervals +
                    nextWeekIntervals,
        )
    }

    private fun validateExceptionWindows(
        date: LocalDate,

        exceptions:
        List<NewEmployeeAvailabilityException>,
    ) {

        if (
            exceptions.any {
                !it.available
            }
        ) {
            /*
             * The only valid unavailable shape is
             * the single full-day marker.
             */
            if (
                exceptions.size != 1
            ) {
                throw ValidationException(
                    message =
                        "Unavailable exception cannot be combined with availability windows.",

                    details =
                        mapOf(
                            "windows" to
                                    "invalid_combination",
                        ),
                )
            }

            return
        }

        val intervals =
            exceptions.map {

                val startTime =
                    it.startTime
                        ?: throw ValidationException(
                            message =
                                "Availability exception start time is required.",
                        )

                val endTime =
                    it.endTime
                        ?: throw ValidationException(
                            message =
                                "Availability exception end time is required.",
                        )

                if (
                    startTime ==
                    endTime
                ) {
                    throw ValidationException(
                        message =
                            "Availability start and end times cannot be the same.",

                        details =
                            mapOf(
                                "endTime" to
                                        "must_differ_from_start_time",
                            ),
                    )
                }

                toInterval(
                    date =
                        date,

                    startTime =
                        startTime,

                    endTime =
                        endTime,
                )
            }

        validateNoOverlap(
            intervals,
        )
    }

    private fun validateNoOverlap(
        intervals:
        List<AvailabilityInterval>,
    ) {

        val sorted =
            intervals.sortedBy {
                it.start
            }

        for (
        index in
        1 until sorted.size
        ) {

            val previous =
                sorted[
                    index - 1
                ]

            val current =
                sorted[
                    index
                ]

            /*
             * Adjacent windows are allowed.
             *
             * 08:00 -> 12:00
             * 12:00 -> 18:00
             */
            if (
                current.start <
                previous.end
            ) {
                throw ValidationException(
                    message =
                        "Availability windows cannot overlap.",

                    details =
                        mapOf(
                            "windows" to
                                    "overlap",
                        ),
                )
            }
        }
    }

    private fun toInterval(
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
    ): AvailabilityInterval {

        val start =
            LocalDateTime.of(
                date,
                startTime,
            )

        val endDate =
            if (
                endTime <=
                startTime
            ) {
                date.plusDays(
                    1,
                )
            } else {
                date
            }

        return AvailabilityInterval(
            start =
                start,

            end =
                LocalDateTime.of(
                    endDate,
                    endTime,
                ),
        )
    }

    private fun parseDayOfWeek(
        value: String,
    ): DayOfWeek =
        try {
            DayOfWeek.valueOf(
                value.trim()
                    .uppercase(),
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid day of week.",

                details =
                    mapOf(
                        "dayOfWeek" to
                                "invalid",
                    ),
            )
        }

    private fun parseTime(
        value: String,
        field: String,
    ): LocalTime =
        try {
            LocalTime.parse(
                value,
            )
        } catch (
            _: DateTimeParseException
        ) {
            throw ValidationException(
                message =
                    "Invalid availability time.",

                details =
                    mapOf(
                        field to
                                "invalid_format",
                    ),
            )
        }

    private fun EmployeeAvailabilityRule.toResponse():
            EmployeeAvailabilityRuleResponse =
        EmployeeAvailabilityRuleResponse(
            id =
                id.toString(),

            dayOfWeek =
                dayOfWeek.name,

            startTime =
                startTime.toString(),

            endTime =
                endTime.toString(),
        )

    private fun exceptionsToResponse(
        employeeId: UUID,
        date: LocalDate,

        exceptions:
        List<EmployeeAvailabilityException>,
    ): EmployeeAvailabilityExceptionResponse {

        val unavailable =
            exceptions.any {
                !it.available
            }

        return EmployeeAvailabilityExceptionResponse(
            employeeId =
                employeeId.toString(),

            date =
                date.toString(),

            available =
                !unavailable,

            windows =
                if (
                    unavailable
                ) {
                    emptyList()
                } else {
                    exceptions
                        .filter {
                            it.available
                        }
                        .sortedBy {
                            it.startTime
                        }
                        .mapNotNull {

                            val start =
                                it.startTime

                            val end =
                                it.endTime

                            if (
                                start == null ||
                                end == null
                            ) {
                                null
                            } else {
                                EmployeeAvailabilityExceptionWindowResponse(
                                    id =
                                        it.id.toString(),

                                    startTime =
                                        start.toString(),

                                    endTime =
                                        end.toString(),
                                )
                            }
                        }
                },
        )
    }

    private data class AvailabilityInterval(
        val start:
        LocalDateTime,

        val end:
        LocalDateTime,
    )
}