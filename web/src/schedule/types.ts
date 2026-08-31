export type ScheduleViewMode =
    | 'week'
    | 'day'

export type ScheduleGroupBy =
    | 'employee'
    | 'client'
    | 'location'
    | 'site'

export type ScheduleFilters = {
    employeeId: string | null
    clientId: string | null
    locationId: string | null
    siteId: string | null
}
export type ShiftPublicationStatus =
    | 'DRAFT'
    | 'PUBLISHED'

export type ShiftLifecycleStatus =
    | 'ACTIVE'
    | 'IN_PROGRESS'
    | 'COMPLETED'
    | 'CANCELLED'

export type ShiftBreak = {
    id: string
    breakTypeId: string

    startLocalDateTime:
        string | null

    endLocalDateTime:
        string | null

    durationMinutes: number

    /*
     * Actual employee break clocks.
     *
     * These are different from the scheduled local break times above.
     * They are populated by the mobile Start Break / End Break actions.
     */
    employeeClockInUtc:
        string | null

    employeeClockOutUtc:
        string | null
}

export type Shift = {
    id: string

    companyId: string
    branchId: string
    clientId: string
    locationId: string

    siteId:
        string | null

    employeeId:
        string | null

    shiftSeriesId:
        string | null

    startLocalDateTime: string
    endLocalDateTime: string

    employeeClockInUtc:
        string | null

    employeeClockOutUtc:
        string | null

    payrollClockInUtc:
        string | null

    payrollClockOutUtc:
        string | null

    billingClockInUtc:
        string | null

    billingClockOutUtc:
        string | null

    billableOt: boolean
    billableOnly: boolean

    publicationStatus:
        ShiftPublicationStatus

    lifecycleStatus:
        ShiftLifecycleStatus

    notes:
        string | null

    version: number

    breaks: ShiftBreak[]

    createdByEmployeeId: string
    updatedByEmployeeId: string

    publishedByEmployeeId:
        string | null

    publishedAt:
        string | null

    employeeConfirmedAt:
        string | null

    employeeConfirmedVersion:
        number | null

    cancelledAt:
        string | null

    createdAt: string
    updatedAt: string
}
/**
 * Immutable Attendance audit action recorded for a Shift.
 */
export type ShiftAttendanceAction =
    | 'CLOCK_IN'
    | 'CLOCK_OUT'

/**
 * Surface or workflow from which the attendance action originated.
 */
export type ShiftAttendanceSource =
    | 'MOBILE_APP'
    | 'WEB_SCHEDULE'
    | 'WEB_SCHEDULE_CONFIRMATION'
    | 'WEB_LIVE_OPERATIONS'
    | 'ADMIN_API'

/**
 * One immutable Attendance audit event returned by the Schedule API.
 */
export type ShiftAttendanceEvent = {
    id: string
    action: ShiftAttendanceAction
    source: ShiftAttendanceSource
    employeeId: string
    performedByEmployeeId: string
    performedByEmployeeNumber: string | null
    performedByName: string | null
    effectiveAt: string
    recordedAt: string
}

/**
 * Complete Attendance audit trail for one Shift.
 */
export type ShiftAttendanceHistory = {
    shiftId: string
    events: ShiftAttendanceEvent[]
}
