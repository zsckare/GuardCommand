package com.modules.schedule.week

import com.database.dbQuery
import com.modules.schedule.settings.CompanyScheduleSettingsRepository
import com.modules.schedule.shift.ShiftRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class ScheduleWeekStateService(
    private val repository:
    ScheduleWeekStateRepository,

    private val scheduleSettingsRepository:
    CompanyScheduleSettingsRepository,

    private val weekResolver:
    OperationalWeekResolver,

    private val shiftRepository:
    ShiftRepository,
) {

    /*
     * ------------------------------------------------
     * Resolve operational week
     * ------------------------------------------------
     */

    suspend fun resolveWeekStart(
        companyId: UUID,
        localDateTime: LocalDateTime,
    ): LocalDate {

        val settings =
            scheduleSettingsRepository
                .findByCompany(
                    companyId
                )
                ?: error(
                    "Schedule settings are missing for company $companyId"
                )

        return weekResolver
            .resolveWeekStart(
                localDateTime =
                    localDateTime,

                weekStartDay =
                    settings.weekStartDay,

                weekStartTime =
                    settings.weekStartTime,
            )
    }

    /*
     * ------------------------------------------------
     * Published state
     * ------------------------------------------------
     */

    suspend fun isPublished(
        companyId: UUID,
        branchId: UUID,
        localDateTime: LocalDateTime,
    ): Boolean {

        val weekStart =
            resolveWeekStart(
                companyId =
                    companyId,

                localDateTime =
                    localDateTime,
            )

        return repository
            .isPublished(
                companyId =
                    companyId,

                branchId =
                    branchId,

                weekStart =
                    weekStart,
            )
    }

    /*
     * ------------------------------------------------
     * Publish operational week
     * ------------------------------------------------
     */

    suspend fun publishWeek(
        companyId: UUID,
        branchId: UUID,

        /*
         * Any LocalDateTime belonging to the
         * operational week we want to publish.
         *
         * The backend resolves the canonical
         * weekStart from company settings.
         */
        localDateTime: LocalDateTime,

        publishedByEmployeeId: UUID,
    ): PublishScheduleWeekResult {

        /*
         * Schedule settings determine both:
         *
         * - which LocalDate represents weekStart
         * - at what local time the operational
         *   week actually begins
         */
        val settings =
            scheduleSettingsRepository
                .findByCompany(
                    companyId
                )
                ?: error(
                    "Schedule settings are missing for company $companyId"
                )

        val weekStart =
            weekResolver
                .resolveWeekStart(
                    localDateTime =
                        localDateTime,

                    weekStartDay =
                        settings.weekStartDay,

                    weekStartTime =
                        settings.weekStartTime,
                )

        /*
         * Example:
         *
         * weekStart     = 2026-08-24
         * weekStartTime = 06:00
         *
         * rangeStart =
         * 2026-08-24T06:00
         *
         * rangeEnd =
         * 2026-08-31T06:00
         */
        val rangeStart =
            LocalDateTime.of(
                weekStart,
                settings.weekStartTime,
            )

        val rangeEnd =
            rangeStart
                .plusWeeks(1)

        return dbQuery {

            /*
             * Check inside the transaction before
             * doing anything.
             *
             * Publishing an already-published
             * week is idempotent.
             */
            val existing =
                repository
                    .findByBranchAndWeekInTransaction(
                        companyId =
                            companyId,

                        branchId =
                            branchId,

                        weekStart =
                            weekStart,
                    )

            if (
                existing?.published ==
                true
            ) {
                return@dbQuery PublishScheduleWeekResult(
                    weekState =
                        existing,

                    rangeStart =
                        rangeStart,

                    rangeEnd =
                        rangeEnd,

                    publishedShifts =
                        0,

                    alreadyPublished =
                        true,
                )
            }

            /*
             * Mark the operational week as
             * published.
             */
            val weekState =
                repository
                    .publishInTransaction(
                        companyId =
                            companyId,

                        branchId =
                            branchId,

                        weekStart =
                            weekStart,

                        publishedByEmployeeId =
                            publishedByEmployeeId,
                    )

            /*
             * Publish every ACTIVE DRAFT Shift
             * whose start belongs to this
             * operational week.
             *
             * This also increments Shift.version.
             */
            val publishedShifts =
                shiftRepository
                    .publishDraftsInWeekInTransaction(
                        companyId =
                            companyId,

                        branchId =
                            branchId,

                        weekStart =
                            rangeStart,

                        weekEnd =
                            rangeEnd,

                        publishedByEmployeeId =
                            publishedByEmployeeId,
                    )

            PublishScheduleWeekResult(
                weekState =
                    weekState,

                rangeStart =
                    rangeStart,

                rangeEnd =
                    rangeEnd,

                publishedShifts =
                    publishedShifts,

                alreadyPublished =
                    false,
            )
        }
    }
    suspend fun unpublishWeek(
        companyId: UUID,
        branchId: UUID,

        /*
         * Any LocalDateTime belonging to the
         * operational week we want to unpublish.
         *
         * The backend resolves the canonical
         * weekStart from company settings.
         */
        localDateTime: LocalDateTime,

        updatedByEmployeeId: UUID,
    ): UnpublishScheduleWeekResult {

        /*
         * Schedule settings determine both:
         *
         * - which LocalDate represents weekStart
         * - at what local time the operational
         *   week actually begins
         */
        val settings =
            scheduleSettingsRepository
                .findByCompany(
                    companyId
                )
                ?: error(
                    "Schedule settings are missing for company $companyId"
                )

        val weekStart =
            weekResolver
                .resolveWeekStart(
                    localDateTime =
                        localDateTime,

                    weekStartDay =
                        settings.weekStartDay,

                    weekStartTime =
                        settings.weekStartTime,
                )

        val rangeStart =
            LocalDateTime.of(
                weekStart,
                settings.weekStartTime,
            )

        val rangeEnd =
            rangeStart
                .plusWeeks(1)

        return dbQuery {

            /*
             * Check the current week state first.
             *
             * If there is no state row, or the
             * week is already unpublished, the
             * operation is idempotent.
             */

            val existing =
                repository
                    .findByBranchAndWeekInTransaction(
                        companyId =
                            companyId,

                        branchId =
                            branchId,

                        weekStart =
                            weekStart,
                    )

            if (
                existing == null ||
                !existing.published
            ) {

                val weekState =
                    existing
                        ?: repository
                            .createInTransaction(
                                companyId =
                                    companyId,

                                branchId =
                                    branchId,

                                weekStart =
                                    weekStart,
                            )

                return@dbQuery UnpublishScheduleWeekResult(
                    weekState =
                        weekState,

                    rangeStart =
                        rangeStart,

                    rangeEnd =
                        rangeEnd,

                    unpublishedShifts =
                        0,

                    alreadyUnpublished =
                        true,
                )
            }

            /*
             * Mark the operational week as
             * unpublished.
             */

            val weekState =
                repository
                    .unpublishInTransaction(
                        companyId =
                            companyId,

                        branchId =
                            branchId,

                        weekStart =
                            weekStart,
                    )

            /*
             * Return every ACTIVE PUBLISHED Shift
             * whose start belongs to this
             * operational week back to DRAFT.
             *
             * This also increments Shift.version.
             */

            val unpublishedShifts =
                shiftRepository
                    .unpublishPublishedInWeekInTransaction(
                        companyId =
                            companyId,

                        branchId =
                            branchId,

                        weekStart =
                            rangeStart,

                        weekEnd =
                            rangeEnd,

                        updatedByEmployeeId =
                            updatedByEmployeeId,
                    )

            UnpublishScheduleWeekResult(
                weekState =
                    weekState,

                rangeStart =
                    rangeStart,

                rangeEnd =
                    rangeEnd,

                unpublishedShifts =
                    unpublishedShifts,

                alreadyUnpublished =
                    false,
            )
        }
    }

    /*
 * ------------------------------------------------
 * Find operational week state
 * ------------------------------------------------
 */

    suspend fun findWeekState(
        companyId: UUID,
        branchId: UUID,
        localDateTime: LocalDateTime,
    ): ScheduleWeekState? {

        /*
         * Resolve the canonical operational
         * week first.
         */

        val weekStart =
            resolveWeekStart(
                companyId =
                    companyId,

                localDateTime =
                    localDateTime,
            )

        /*
         * Reading the state must not create
         * a ScheduleWeekState row.
         *
         * null means the week has never been
         * published and should therefore be
         * considered unpublished.
         */

        return repository
            .findByBranchAndWeek(
                companyId =
                    companyId,

                branchId =
                    branchId,

                weekStart =
                    weekStart,
            )
    }


}



/*
 * ------------------------------------------------
 * Publish result
 * ------------------------------------------------
 */

data class PublishScheduleWeekResult(
    val weekState:
    ScheduleWeekState,

    val rangeStart:
    LocalDateTime,

    val rangeEnd:
    LocalDateTime,

    /*
     * Number of DRAFT Shifts transitioned
     * to PUBLISHED by this operation.
     */
    val publishedShifts: Int,

    /*
     * true when this operational week had
     * already been published previously.
     */
    val alreadyPublished: Boolean,
)

data class UnpublishScheduleWeekResult(
    val weekState:
    ScheduleWeekState,

    val rangeStart:
    LocalDateTime,

    val rangeEnd:
    LocalDateTime,

    /*
     * Number of PUBLISHED Shifts transitioned
     * back to DRAFT by this operation.
     */
    val unpublishedShifts: Int,

    /*
     * true when this operational week was
     * already unpublished.
     */
    val alreadyUnpublished: Boolean,
)