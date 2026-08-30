package com.modules.operations.live

import kotlinx.serialization.Serializable

/**
 * Calculated operational status of a shift.
 *
 * This status is NOT stored in the database.
 * It is calculated from the schedule, clock events, breaks,
 * and the current time.
 */
@Serializable
enum class LiveShiftStatus {
    UPCOMING,
    CLOCKED_IN,
    ON_BREAK,
    COMPLETED,
    MISSING_CLOCK_IN,
    MISSING_CLOCK_OUT,
}

/**
 * Employee attendance status relative to the scheduled shift start.
 *
 * Attendance is kept separate from the operational status because
 * an employee can currently be CLOCKED_IN while also having arrived LATE.
 */
@Serializable
enum class LiveAttendanceStatus {
    NOT_STARTED,
    ON_TIME,
    LATE,
}

/**
 * Type of operational exception detected for a shift.
 *
 * In the initial version, exceptions are calculated dynamically
 * and are not persisted as separate database records.
 */
@Serializable
enum class LiveOperationExceptionType {
    NO_CLOCK_IN,
    LATE_CLOCK_IN,
    MISSING_CLOCK_OUT,
    OVERDUE_TASK,
    MISSED_PATROL,
}

/**
 * Operational severity of an exception.
 */
@Serializable
enum class LiveOperationExceptionSeverity {
    INFO,
    WARNING,
    CRITICAL,
}

/**
 * Calculated operational exception associated with a shift.
 */
@Serializable
data class LiveOperationException(
    val type: LiveOperationExceptionType,
    val severity: LiveOperationExceptionSeverity,
    val message: String,
)

/**
 * Summary of tasks assigned to a shift.
 */
@Serializable
data class LiveTaskSummary(
    val total: Int,
    val completed: Int,
    val pending: Int,
    val overdue: Int,
)

/**
 * Summary of patrols associated with a shift.
 */
@Serializable
data class LivePatrolSummary(
    val total: Int,
    val completed: Int,
    val inProgress: Int,
    val missed: Int,
)

/**
 * Summary of incidents associated with a shift.
 */
@Serializable
data class LiveIncidentSummary(
    val total: Int,
    val highestSeverity: String? = null,
)

/**
 * Represents a shift displayed in the Live Operations dashboard.
 *
 * All values are projections of existing operational data.
 * Live Operations does not maintain its own source of truth.
 */
@Serializable
data class LiveOperationShift(
    val shiftId: String,

    val employeeId: String? = null,
    val employeeName: String? = null,
    val employeeNumber: String? = null,

    val clientId: String,
    val clientName: String,

    val locationId: String,
    val locationName: String,

    val siteId: String? = null,
    val siteName: String? = null,

    /**
     * Scheduled local Location times.
     *
     * ISO-8601 strings are exposed to avoid requiring custom
     * LocalDateTime serializers in API models.
     */
    val scheduledStartLocalDateTime: String,
    val scheduledEndLocalDateTime: String,

    /**
     * Actual employee clocks in UTC.
     */
    val actualClockInUtc: String? = null,
    val actualClockOutUtc: String? = null,

    /**
     * Start timestamp for the currently active break.
     *
     * null means there is no active break.
     */
    val activeBreakStartedAtUtc: String? = null,

    /**
     * Original lifecycle status from the Schedule module.
     */
    val lifecycleStatus: String,

    /**
     * Current calculated operational state.
     */
    val liveStatus: LiveShiftStatus,

    /**
     * Attendance status relative to scheduled start.
     */
    val attendanceStatus: LiveAttendanceStatus,

    /**
     * Number of minutes after scheduled start that Clock In occurred.
     */
    val lateMinutes: Long = 0,

    val tasks: LiveTaskSummary,

    val patrols: LivePatrolSummary,

    val incidents: LiveIncidentSummary,

    val exceptions: List<LiveOperationException>,
)

/**
 * Aggregate counters displayed at the top of Live Operations.
 */
@Serializable
data class LiveOperationsSummary(
    val totalShifts: Int,
    val upcoming: Int,
    val clockedIn: Int,
    val onBreak: Int,
    val completed: Int,
    val late: Int,
    val missingClockIn: Int,
    val missingClockOut: Int,
    val overdueTasks: Int,
    val missedPatrols: Int,
    val incidents: Int,
)

/**
 * Main response returned by:
 *
 * GET /api/v1/operations/live
 */
@Serializable
data class LiveOperationsResponse(
    /**
     * Operational date.
     *
     * Format:
     * yyyy-MM-dd
     */
    val date: String,

    /**
     * UTC instant used when calculating Live Operations state.
     */
    val generatedAtUtc: String,

    val summary: LiveOperationsSummary,

    val shifts: List<LiveOperationShift>,
)