export type TimeOffStatus =
    | 'PENDING'
    | 'APPROVED'
    | 'DENIED'
    | 'CANCELLED'

export type TimeOffType =
    | 'VACATION'
    | 'SICK'
    | 'PERSONAL'
    | 'UNPAID'
    | 'OTHER'

export type TimeOffShiftConflict = {
    shiftId: string
    branchId: string
    branchName: string
    clientName: string
    locationName: string
    siteName: string | null
    timezone: string
    startAt: string
    endAt: string
}

export type TimeOffRequest = {
    id: string
    employeeId: string
    employeeNumber: string
    employeeName: string
    typeCode: TimeOffType
    startAt: string
    endAt: string
    status: TimeOffStatus
    reason: string | null
    reviewNote: string | null
    reviewedBy: string | null
    reviewedAt: string | null
    version: number
    createdAt: string
    updatedAt: string
    conflicts: TimeOffShiftConflict[]
}

export type CreateTimeOffRequest = {
    employeeId: string
    typeCode: TimeOffType
    startAt: string
    endAt: string
    reason: string | null
}

export type UpdateTimeOffRequest = {
    typeCode: TimeOffType
    startAt: string
    endAt: string
    reason: string | null
    expectedVersion: number
}

export type ReviewTimeOffRequest = {
    note: string | null
    expectedVersion: number
}

export type TimeOffFilters = {
    employeeId?: string
    status?: TimeOffStatus
    from?: string
    to?: string
}
