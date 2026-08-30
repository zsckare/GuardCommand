package com.modules.operations.live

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
 */
class LiveOperationsService(
    private val repository: LiveOperationsRepository,
) {

    /**
     * Returns Live Operations information for one operational date.
     *
     * Location timezone is preferred for each Shift. fallbackZoneId is used
     * only when the Location does not have a valid timezone configured.
     */
    suspend fun getLiveOperations(
        companyId: UUID,
        date: LocalDate,
        accessibleBranchIds: List<UUID>,
        fallbackZoneId: ZoneId,
    ): LiveOperationsResponse {
        val now = Instant.now()

        val records =
            repository.findForDate(
                companyId = companyId,
                accessibleBranchIds = accessibleBranchIds,
                date = date,
                now = now,
            )

        val shifts =
            records.map { record ->
                mapShift(
                    record = record,
                    now = now,
                    fallbackZoneId = fallbackZoneId,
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
    ): LiveOperationShift {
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
                .parse(record.scheduledStartLocalDateTime)
                .atZone(zoneId)
                .toInstant()

        val scheduledEnd =
            LocalDateTime
                .parse(record.scheduledEndLocalDateTime)
                .atZone(zoneId)
                .toInstant()

        val clockIn =
            record.actualClockInUtc
                ?.let(Instant::parse)

        val clockOut =
            record.actualClockOutUtc
                ?.let(Instant::parse)

        val activeBreak =
            record.activeBreakStartedAtUtc
                ?.let(Instant::parse)

        val liveStatus =
            calculateLiveStatus(
                scheduledStart = scheduledStart,
                scheduledEnd = scheduledEnd,
                clockIn = clockIn,
                clockOut = clockOut,
                activeBreak = activeBreak,
                now = now,
            )

        val attendanceStatus =
            calculateAttendanceStatus(
                clockIn = clockIn,
                scheduledStart = scheduledStart,
            )

        val lateMinutes =
            calculateLateMinutes(
                scheduledStart = scheduledStart,
                clockIn = clockIn,
            )

        val exceptions =
            buildExceptions(
                record = record,
                liveStatus = liveStatus,
                attendanceStatus = attendanceStatus,
                lateMinutes = lateMinutes,
            )

        return LiveOperationShift(
            shiftId = record.shiftId,

            employeeId = record.employeeId,
            employeeName = record.employeeName,
            employeeNumber = record.employeeNumber,

            clientId = record.clientId,
            clientName = record.clientName,

            locationId = record.locationId,
            locationName = record.locationName,

            siteId = record.siteId,
            siteName = record.siteName,

            scheduledStartLocalDateTime =
                record.scheduledStartLocalDateTime,
            scheduledEndLocalDateTime =
                record.scheduledEndLocalDateTime,

            actualClockInUtc = record.actualClockInUtc,
            actualClockOutUtc = record.actualClockOutUtc,
            activeBreakStartedAtUtc =
                record.activeBreakStartedAtUtc,

            lifecycleStatus = record.lifecycleStatus,
            liveStatus = liveStatus,
            attendanceStatus = attendanceStatus,
            lateMinutes = lateMinutes,

            tasks =
                LiveTaskSummary(
                    total = record.totalTasks,
                    completed = record.completedTasks,
                    pending =
                        (record.totalTasks - record.completedTasks)
                            .coerceAtLeast(0),
                    overdue = record.overdueTasks,
                ),

            patrols =
                LivePatrolSummary(
                    total = record.totalPatrols,
                    completed = record.completedPatrols,
                    inProgress = record.inProgressPatrols,
                    missed = record.missedPatrols,
                ),

            incidents =
                LiveIncidentSummary(
                    total = record.totalIncidents,
                    highestSeverity =
                        record.highestIncidentSeverity,
                ),

            exceptions = exceptions,
        )
    }

    /**
     * Calculates the current operational state of a Shift.
     */
    private fun calculateLiveStatus(
        scheduledStart: Instant,
        scheduledEnd: Instant,
        clockIn: Instant?,
        clockOut: Instant?,
        activeBreak: Instant?,
        now: Instant,
    ): LiveShiftStatus {
        if (clockOut != null) {
            return LiveShiftStatus.COMPLETED
        }

        if (clockIn == null) {
            return if (now >= scheduledStart) {
                LiveShiftStatus.MISSING_CLOCK_IN
            } else {
                LiveShiftStatus.UPCOMING
            }
        }

        if (now >= scheduledEnd) {
            return LiveShiftStatus.MISSING_CLOCK_OUT
        }

        if (activeBreak != null) {
            return LiveShiftStatus.ON_BREAK
        }

        return LiveShiftStatus.CLOCKED_IN
    }

    /**
     * Determines whether the employee arrived on time.
     */
    private fun calculateAttendanceStatus(
        clockIn: Instant?,
        scheduledStart: Instant,
    ): LiveAttendanceStatus {
        if (clockIn == null) {
            return LiveAttendanceStatus.NOT_STARTED
        }

        return if (clockIn <= scheduledStart) {
            LiveAttendanceStatus.ON_TIME
        } else {
            LiveAttendanceStatus.LATE
        }
    }

    /**
     * Calculates minutes between scheduled start and actual Clock In.
     */
    private fun calculateLateMinutes(
        scheduledStart: Instant,
        clockIn: Instant?,
    ): Long {
        if (clockIn == null || clockIn <= scheduledStart) {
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
     */
    private fun buildExceptions(
        record: LiveOperationShiftRecord,
        liveStatus: LiveShiftStatus,
        attendanceStatus: LiveAttendanceStatus,
        lateMinutes: Long,
    ): List<LiveOperationException> {
        val exceptions =
            mutableListOf<LiveOperationException>()

        if (liveStatus == LiveShiftStatus.MISSING_CLOCK_IN) {
            exceptions +=
                LiveOperationException(
                    type = LiveOperationExceptionType.NO_CLOCK_IN,
                    severity = LiveOperationExceptionSeverity.CRITICAL,
                    message =
                        "Employee has not clocked in for the scheduled shift.",
                )
        }

        if (attendanceStatus == LiveAttendanceStatus.LATE) {
            exceptions +=
                LiveOperationException(
                    type = LiveOperationExceptionType.LATE_CLOCK_IN,
                    severity = LiveOperationExceptionSeverity.WARNING,
                    message =
                        "Employee clocked in $lateMinutes minute(s) late.",
                )
        }

        if (liveStatus == LiveShiftStatus.MISSING_CLOCK_OUT) {
            exceptions +=
                LiveOperationException(
                    type = LiveOperationExceptionType.MISSING_CLOCK_OUT,
                    severity = LiveOperationExceptionSeverity.WARNING,
                    message =
                        "Shift has ended but no clock out was recorded.",
                )
        }

        if (record.overdueTasks > 0) {
            exceptions +=
                LiveOperationException(
                    type = LiveOperationExceptionType.OVERDUE_TASK,
                    severity = LiveOperationExceptionSeverity.WARNING,
                    message =
                        "${record.overdueTasks} task(s) are overdue.",
                )
        }

        if (record.missedPatrols > 0) {
            exceptions +=
                LiveOperationException(
                    type = LiveOperationExceptionType.MISSED_PATROL,
                    severity = LiveOperationExceptionSeverity.CRITICAL,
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
            totalShifts = shifts.size,
            upcoming =
                shifts.count {
                    it.liveStatus == LiveShiftStatus.UPCOMING
                },
            clockedIn =
                shifts.count {
                    it.liveStatus == LiveShiftStatus.CLOCKED_IN
                },
            onBreak =
                shifts.count {
                    it.liveStatus == LiveShiftStatus.ON_BREAK
                },
            completed =
                shifts.count {
                    it.liveStatus == LiveShiftStatus.COMPLETED
                },
            late =
                shifts.count {
                    it.attendanceStatus == LiveAttendanceStatus.LATE
                },
            missingClockIn =
                shifts.count {
                    it.liveStatus == LiveShiftStatus.MISSING_CLOCK_IN
                },
            missingClockOut =
                shifts.count {
                    it.liveStatus == LiveShiftStatus.MISSING_CLOCK_OUT
                },
            overdueTasks =
                shifts.sumOf { it.tasks.overdue },
            missedPatrols =
                shifts.sumOf { it.patrols.missed },
            incidents =
                shifts.sumOf { it.incidents.total },
        )
}
