package com.modules.operations.live

import com.modules.schedule.settings.CompanyScheduleSettingsRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/**
 * Builds the Live Operations view from existing operational data.
 *
 * This service calculates:
 * - Current operational status
 * - Attendance status
 * - Late minutes
 * - Operational exceptions
 * - Dashboard summary counters
 *
 * Attendance calculations use the company-level Schedule Settings
 * grace periods so Live Operations follows the same rules configured
 * by administrators.
 */
class LiveOperationsService(
    private val repository: LiveOperationsRepository,
    private val scheduleSettingsRepository:
    CompanyScheduleSettingsRepository,
) {

    /**
     * Returns Live Operations information for one operational date.
     *
     * Location timezone is preferred for each Shift. fallbackZoneId is used
     * only when the Location does not have a valid timezone configured.
     *
     * Optional Branch, Client and Location filters are forwarded to the
     * repository. Branch Scope remains enforced by the repository regardless
     * of the requested filters.
     */
    suspend fun getLiveOperations(
        companyId: UUID,
        date: LocalDate,
        accessibleBranchIds: List<UUID>,
        fallbackZoneId: ZoneId,
        branchId: UUID? = null,
        clientId: UUID? = null,
        locationId: UUID? = null,
    ): LiveOperationsResponse {

        /**
         * Capture the current time once so every Shift in this response is
         * evaluated against the exact same point in time.
         */
        val now =
            Instant.now()

        /**
         * Load the company Schedule Settings once for the complete
         * Live Operations request.
         *
         * The settings row should normally exist because company
         * provisioning creates it. The fallback values protect Live
         * Operations in case an older or incomplete company does not
         * yet have a settings row.
         */
        val scheduleSettings =
            scheduleSettingsRepository
                .findByCompany(
                    companyId
                )

        val clockInGraceMinutes =
            scheduleSettings
                ?.clockInGraceMinutes
                ?: DEFAULT_CLOCK_IN_GRACE_MINUTES

        val clockOutGraceMinutes =
            scheduleSettings
                ?.clockOutGraceMinutes
                ?: DEFAULT_CLOCK_OUT_GRACE_MINUTES

        val records =
            repository.findForDate(
                companyId = companyId,
                accessibleBranchIds = accessibleBranchIds,
                date = date,
                now = now,
                branchId = branchId,
                clientId = clientId,
                locationId = locationId,
            )

        val shifts =
            records.map { record ->
                mapShift(
                    record = record,
                    now = now,
                    fallbackZoneId =
                        fallbackZoneId,
                    clockInGraceMinutes =
                        clockInGraceMinutes,
                    clockOutGraceMinutes =
                        clockOutGraceMinutes,
                )
            }

        return LiveOperationsResponse(
            date = date.toString(),
            generatedAtUtc = now.toString(),
            summary = buildSummary(shifts),
            shifts = shifts,
        )
    }

    /**
     * Maps a repository projection into the public API model.
     */
    private fun mapShift(
        record: LiveOperationShiftRecord,
        now: Instant,
        fallbackZoneId: ZoneId,
        clockInGraceMinutes: Int,
        clockOutGraceMinutes: Int,
    ): LiveOperationShift {

        /**
         * Each Location can define its own timezone.
         *
         * This is important because scheduled Shift times are stored as local
         * date-times and must be interpreted using the Location timezone before
         * comparing them with UTC Clock In / Clock Out timestamps.
         */
        val zoneId =
            record.locationTimeZone
                ?.let { value ->
                    runCatching {
                        ZoneId.of(value)
                    }.getOrNull()
                }
                ?: fallbackZoneId

        val scheduledStart =
            LocalDateTime
                .parse(
                    record.scheduledStartLocalDateTime,
                )
                .atZone(zoneId)
                .toInstant()

        val scheduledEnd =
            LocalDateTime
                .parse(
                    record.scheduledEndLocalDateTime,
                )
                .atZone(zoneId)
                .toInstant()

        /**
         * The grace boundaries are calculated once for the Shift.
         *
         * Clock In at or before clockInGraceDeadline is considered
         * on time.
         *
         * Missing Clock Out is reported only after the Clock Out
         * grace deadline has passed.
         */
        val clockInGraceDeadline =
            scheduledStart.plusSeconds(
                clockInGraceMinutes.toLong() * 60L
            )

        val clockOutGraceDeadline =
            scheduledEnd.plusSeconds(
                clockOutGraceMinutes.toLong() * 60L
            )

        val clockIn =
            record.actualClockInUtc
                ?.let(
                    Instant::parse,
                )

        val clockOut =
            record.actualClockOutUtc
                ?.let(
                    Instant::parse,
                )

        val activeBreak =
            record.activeBreakStartedAtUtc
                ?.let(
                    Instant::parse,
                )

        val liveStatus =
            calculateLiveStatus(
                clockInGraceDeadline =
                    clockInGraceDeadline,
                clockOutGraceDeadline =
                    clockOutGraceDeadline,
                clockIn = clockIn,
                clockOut = clockOut,
                activeBreak = activeBreak,
                now = now,
            )

        val attendanceStatus =
            calculateAttendanceStatus(
                clockIn = clockIn,
                clockInGraceDeadline =
                    clockInGraceDeadline,
            )

        /**
         * lateMinutes continues to represent the real difference
         * between scheduled start and actual Clock In.
         *
         * Example:
         *
         * Scheduled: 08:00
         * Grace:     5 minutes
         * Clock In:  08:07
         *
         * Attendance = LATE
         * lateMinutes = 7
         *
         * We intentionally do not report only the two minutes beyond
         * the grace period because the field represents actual lateness
         * relative to the scheduled start.
         */
        val lateMinutes =
            calculateLateMinutes(
                scheduledStart =
                    scheduledStart,
                clockIn = clockIn,
            )

        val exceptions =
            buildExceptions(
                record = record,
                liveStatus = liveStatus,
                attendanceStatus =
                    attendanceStatus,
                lateMinutes = lateMinutes,
            )

        return LiveOperationShift(
            shiftId = record.shiftId,

            employeeId = record.employeeId,
            employeeName = record.employeeName,
            employeeNumber =
                record.employeeNumber,

            clientId = record.clientId,
            clientName = record.clientName,

            locationId = record.locationId,
            locationName =
                record.locationName,

            siteId = record.siteId,
            siteName = record.siteName,

            scheduledStartLocalDateTime =
                record.scheduledStartLocalDateTime,

            scheduledEndLocalDateTime =
                record.scheduledEndLocalDateTime,

            actualClockInUtc =
                record.actualClockInUtc,

            actualClockOutUtc =
                record.actualClockOutUtc,

            activeBreakStartedAtUtc =
                record.activeBreakStartedAtUtc,

            lifecycleStatus =
                record.lifecycleStatus,

            liveStatus =
                liveStatus,

            attendanceStatus =
                attendanceStatus,

            lateMinutes =
                lateMinutes,

            tasks =
                LiveTaskSummary(
                    total =
                        record.totalTasks,

                    completed =
                        record.completedTasks,

                    pending =
                        (
                                record.totalTasks -
                                        record.completedTasks
                                ).coerceAtLeast(0),

                    overdue =
                        record.overdueTasks,
                ),

            patrols =
                LivePatrolSummary(
                    total =
                        record.totalPatrols,

                    completed =
                        record.completedPatrols,

                    inProgress =
                        record.inProgressPatrols,

                    missed =
                        record.missedPatrols,
                ),

            incidents =
                LiveIncidentSummary(
                    total =
                        record.totalIncidents,

                    highestSeverity =
                        record.highestIncidentSeverity,
                ),

            exceptions =
                exceptions,
        )
    }

    /**
     * Calculates the current operational state of a Shift.
     *
     * Status precedence matters:
     *
     * 1. Clocked out -> COMPLETED
     * 2. No Clock In after Clock In grace deadline -> MISSING_CLOCK_IN
     * 3. Clocked in after Clock Out grace deadline -> MISSING_CLOCK_OUT
     * 4. Active Break -> ON_BREAK
     * 5. Otherwise -> CLOCKED_IN
     *
     * A Shift without a Clock In remains UPCOMING while its configured
     * Clock In grace period is still active.
     */
    private fun calculateLiveStatus(
        clockInGraceDeadline: Instant,
        clockOutGraceDeadline: Instant,
        clockIn: Instant?,
        clockOut: Instant?,
        activeBreak: Instant?,
        now: Instant,
    ): LiveShiftStatus {

        if (clockOut != null) {
            return LiveShiftStatus.COMPLETED
        }

        if (clockIn == null) {
            return if (
                now >
                clockInGraceDeadline
            ) {
                LiveShiftStatus.MISSING_CLOCK_IN
            } else {
                LiveShiftStatus.UPCOMING
            }
        }

        if (
            now >
            clockOutGraceDeadline
        ) {
            return LiveShiftStatus.MISSING_CLOCK_OUT
        }

        if (activeBreak != null) {
            return LiveShiftStatus.ON_BREAK
        }

        return LiveShiftStatus.CLOCKED_IN
    }

    /**
     * Determines whether the employee arrived on time.
     *
     * The configured Clock In grace period is included in the
     * ON_TIME window.
     *
     * Example:
     *
     * Scheduled start: 08:00
     * Grace:           5 minutes
     *
     * 08:05 -> ON_TIME
     * 08:06 -> LATE
     *
     * Lateness remains independent from the current Live Shift status.
     */
    private fun calculateAttendanceStatus(
        clockIn: Instant?,
        clockInGraceDeadline: Instant,
    ): LiveAttendanceStatus {

        if (clockIn == null) {
            return LiveAttendanceStatus.NOT_STARTED
        }

        return if (
            clockIn <=
            clockInGraceDeadline
        ) {
            LiveAttendanceStatus.ON_TIME
        } else {
            LiveAttendanceStatus.LATE
        }
    }

    /**
     * Calculates the actual positive number of minutes between
     * scheduled start and actual Clock In.
     *
     * The grace period determines whether the employee is considered
     * LATE, but does not change the actual amount of lateness.
     */
    private fun calculateLateMinutes(
        scheduledStart: Instant,
        clockIn: Instant?,
    ): Long {

        if (
            clockIn == null ||
            clockIn <= scheduledStart
        ) {
            return 0
        }

        return Duration
            .between(
                scheduledStart,
                clockIn,
            )
            .toMinutes()
            .coerceAtLeast(0)
    }

    /**
     * Calculates exceptions displayed to Operations supervisors.
     *
     * These exceptions are projections only. They do not create or modify
     * operational records.
     */
    private fun buildExceptions(
        record: LiveOperationShiftRecord,
        liveStatus: LiveShiftStatus,
        attendanceStatus:
        LiveAttendanceStatus,
        lateMinutes: Long,
    ): List<LiveOperationException> {

        val exceptions =
            mutableListOf<
                    LiveOperationException
                    >()

        if (
            liveStatus ==
            LiveShiftStatus.MISSING_CLOCK_IN
        ) {
            exceptions +=
                LiveOperationException(
                    type =
                        LiveOperationExceptionType.NO_CLOCK_IN,

                    severity =
                        LiveOperationExceptionSeverity.CRITICAL,

                    message =
                        "Employee has not clocked in for the scheduled shift.",
                )
        }

        if (
            attendanceStatus ==
            LiveAttendanceStatus.LATE
        ) {
            exceptions +=
                LiveOperationException(
                    type =
                        LiveOperationExceptionType.LATE_CLOCK_IN,

                    severity =
                        LiveOperationExceptionSeverity.WARNING,

                    message =
                        "Employee clocked in $lateMinutes minute(s) late.",
                )
        }

        if (
            liveStatus ==
            LiveShiftStatus.MISSING_CLOCK_OUT
        ) {
            exceptions +=
                LiveOperationException(
                    type =
                        LiveOperationExceptionType.MISSING_CLOCK_OUT,

                    severity =
                        LiveOperationExceptionSeverity.WARNING,

                    message =
                        "Shift has ended but no clock out was recorded.",
                )
        }

        if (
            record.overdueTasks > 0
        ) {
            exceptions +=
                LiveOperationException(
                    type =
                        LiveOperationExceptionType.OVERDUE_TASK,

                    severity =
                        LiveOperationExceptionSeverity.WARNING,

                    message =
                        "${record.overdueTasks} task(s) are overdue.",
                )
        }

        if (
            record.missedPatrols > 0
        ) {
            exceptions +=
                LiveOperationException(
                    type =
                        LiveOperationExceptionType.MISSED_PATROL,

                    severity =
                        LiveOperationExceptionSeverity.CRITICAL,

                    message =
                        "${record.missedPatrols} patrol(s) were missed.",
                )
        }

        return exceptions
    }

    /**
     * Builds aggregate counters for the dashboard header.
     */
    private fun buildSummary(
        shifts: List<LiveOperationShift>,
    ): LiveOperationsSummary =
        LiveOperationsSummary(
            totalShifts =
                shifts.size,

            upcoming =
                shifts.count {
                    it.liveStatus ==
                            LiveShiftStatus.UPCOMING
                },

            clockedIn =
                shifts.count {
                    it.liveStatus ==
                            LiveShiftStatus.CLOCKED_IN
                },

            onBreak =
                shifts.count {
                    it.liveStatus ==
                            LiveShiftStatus.ON_BREAK
                },

            completed =
                shifts.count {
                    it.liveStatus ==
                            LiveShiftStatus.COMPLETED
                },

            late =
                shifts.count {
                    it.attendanceStatus ==
                            LiveAttendanceStatus.LATE
                },

            missingClockIn =
                shifts.count {
                    it.liveStatus ==
                            LiveShiftStatus.MISSING_CLOCK_IN
                },

            missingClockOut =
                shifts.count {
                    it.liveStatus ==
                            LiveShiftStatus.MISSING_CLOCK_OUT
                },

            overdueTasks =
                shifts.sumOf {
                    it.tasks.overdue
                },

            missedPatrols =
                shifts.sumOf {
                    it.patrols.missed
                },

            incidents =
                shifts.sumOf {
                    it.incidents.total
                },
        )

    private companion object {

        /*
         * Defensive defaults used only when a company does not have
         * a CompanyScheduleSettings row.
         *
         * Normally these values come from Schedule Settings.
         */
        const val DEFAULT_CLOCK_IN_GRACE_MINUTES =
            5

        const val DEFAULT_CLOCK_OUT_GRACE_MINUTES =
            15
    }
}