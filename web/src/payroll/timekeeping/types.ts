export type TimekeepingReviewStatus =
    | 'MISSING_ATTENDANCE'
    | 'PAYROLL_PENDING'
    | 'READY'
    | 'ADJUSTED'

export type TimekeepingBillingStatus =
    | 'PENDING'
    | 'READY'
    | 'ADJUSTED'

export type TimekeepingException = {
    code: string
    label: string
    severity: 'INFO' | 'WARNING' | 'CRITICAL'
    blocksPayroll: boolean
    blocksBilling: boolean
}

export type TimekeepingShiftRow = {
    shiftId: string
    version: number
    branchId: string

    employeeId: string
    employeeNumber: string
    employeeName: string

    clientId: string
    clientName: string

    locationId: string
    locationName: string
    locationTimeZone: string | null

    scheduledStartLocalDateTime: string
    scheduledEndLocalDateTime: string
    scheduledMinutes: number

    actualClockInUtc: string | null
    actualClockOutUtc: string | null
    actualMinutes: number | null

    payrollClockInUtc: string | null
    payrollClockOutUtc: string | null
    payrollMinutes: number | null
    clockInAdjustmentMinutes: number | null
    clockOutAdjustmentMinutes: number | null
    payrollVsActualMinutes: number | null

    billingClockInUtc: string | null
    billingClockOutUtc: string | null
    billingMinutes: number | null
    billingClockInAdjustmentMinutes: number | null
    billingClockOutAdjustmentMinutes: number | null
    billingVsActualMinutes: number | null

    reviewStatus: TimekeepingReviewStatus
    billingStatus: TimekeepingBillingStatus
    exceptions: TimekeepingException[]
}

export type TimekeepingSummary = {
    shifts: number
    scheduledMinutes: number
    actualMinutes: number
    payrollMinutes: number
    billingMinutes: number

    missingAttendance: number
    payrollPending: number
    adjusted: number

    billingPending: number
    billingAdjusted: number

    exceptionShifts: number
    blockingPayrollExceptions: number
    blockingBillingExceptions: number
}

export type TimekeepingResponse = {
    from: string
    to: string
    branchId: string | null
    generatedAtUtc: string
    summary: TimekeepingSummary
    shifts: TimekeepingShiftRow[]
}

export type GetTimekeepingRequest = {
    from: string
    to: string
    branchId?: string
}

export type CorrectPayrollTimeRequest = {
    expectedVersion: number
    payrollClockInUtc: string
    payrollClockOutUtc: string
    reason: string
}

export type CorrectBillingTimeRequest = {
    expectedVersion: number
    billingClockInUtc: string
    billingClockOutUtc: string
    reason: string
}

export type PayrollTimeCorrectionResponse = {
    id: string
    shiftId: string
    employeeId: string
    previousPayrollClockInUtc: string | null
    previousPayrollClockOutUtc: string | null
    newPayrollClockInUtc: string
    newPayrollClockOutUtc: string
    reason: string
    performedByEmployeeId: string
    recordedAtUtc: string
    shiftVersion: number
}

export type BillingTimeCorrectionResponse = {
    id: string
    shiftId: string
    employeeId: string
    previousBillingClockInUtc: string | null
    previousBillingClockOutUtc: string | null
    newBillingClockInUtc: string
    newBillingClockOutUtc: string
    reason: string
    performedByEmployeeId: string
    recordedAtUtc: string
    shiftVersion: number
}

/** Persistent supervisor review state returned by the Time & Attendance workflow. */
export type TimekeepingWorkflowStatus = 'PENDING' | 'APPROVED' | 'REOPENED'

export type TimekeepingReviewRequest = {
    note?: string
}

export type TimekeepingReopenRequest = {
    reason: string
}

export type TimekeepingShiftReviewResponse = {
    shiftId: string
    status: TimekeepingWorkflowStatus
    reviewedByEmployeeId: string | null
    reviewedAtUtc: string | null
    note: string | null
}

export type TimekeepingPeriodLockRequest = {
    from: string
    to: string
    branchId?: string
    reason: string
}

export type TimekeepingPeriodLockResponse = {
    id: string
    branchId: string | null
    from: string
    to: string
    reason: string
    lockedByEmployeeId: string
    lockedAtUtc: string
}

export type TimekeepingDashboardResponse = {
    from: string
    to: string
    totalShifts: number
    missingPunches: number
    pendingReview: number
    approved: number
    adjusted: number
    blockingExceptions: number
    activeLocks: number
}
