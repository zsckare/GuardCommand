export type LiveShiftStatus =
    | 'UPCOMING'
    | 'CLOCKED_IN'
    | 'ON_BREAK'
    | 'COMPLETED'
    | 'MISSING_CLOCK_IN'
    | 'MISSING_CLOCK_OUT'

export type LiveAttendanceStatus =
    | 'NOT_STARTED'
    | 'ON_TIME'
    | 'LATE'

export type LiveOperationExceptionType =
    | 'NO_CLOCK_IN'
    | 'LATE_CLOCK_IN'
    | 'MISSING_CLOCK_OUT'
    | 'OVERDUE_TASK'
    | 'MISSED_PATROL'

export type LiveOperationExceptionSeverity =
    | 'INFO'
    | 'WARNING'
    | 'CRITICAL'

export type LiveOperationException = {
    type: LiveOperationExceptionType
    severity: LiveOperationExceptionSeverity
    message: string
}

export type LiveTaskSummary = {
    total: number
    completed: number
    pending: number
    overdue: number
}

export type LivePatrolSummary = {
    total: number
    completed: number
    inProgress: number
    missed: number
}

export type LiveIncidentSummary = {
    total: number
    highestSeverity: string | null
}

export type LiveOperationShift = {
    shiftId: string

    employeeId: string | null
    employeeName: string | null
    employeeNumber: string | null

    clientId: string
    clientName: string

    locationId: string
    locationName: string

    siteId: string | null
    siteName: string | null

    scheduledStartLocalDateTime: string
    scheduledEndLocalDateTime: string

    actualClockInUtc: string | null
    actualClockOutUtc: string | null

    activeBreakStartedAtUtc: string | null

    lifecycleStatus: string

    liveStatus: LiveShiftStatus
    attendanceStatus: LiveAttendanceStatus

    lateMinutes: number

    tasks: LiveTaskSummary
    patrols: LivePatrolSummary
    incidents: LiveIncidentSummary

    exceptions: LiveOperationException[]
}

export type LiveOperationsSummary = {
    totalShifts: number
    upcoming: number
    clockedIn: number
    onBreak: number
    completed: number
    late: number
    missingClockIn: number
    missingClockOut: number
    overdueTasks: number
    missedPatrols: number
    incidents: number
}

export type LiveOperationsResponse = {
    date: string
    generatedAtUtc: string
    summary: LiveOperationsSummary
    shifts: LiveOperationShift[]
}