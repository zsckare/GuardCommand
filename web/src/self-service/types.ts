export type OpenShiftRequest = {
    id: string
    shiftId: string

    employeeId: string
    employeeName: string

    clientId: string
    clientName: string

    locationId: string
    locationName: string
    locationTimezone?: string | null

    siteId?: string | null
    siteName?: string | null

    startLocalDateTime: string
    endLocalDateTime: string

    status: string
    requestedAt: string

    decisionNote?: string | null
    decidedAt?: string | null
    decidedByEmployeeName?: string | null

    currentEligibility?: ShiftEligibility | null
}

export type EligibilityReason = {
    code: string
    message: string
    blocking: boolean
}

export type ShiftEligibility = {
    eligible: boolean
    reasons: EligibilityReason[]
    projectedWeeklyHours?: string | null
}

export type ShiftSwap = {
    id: string
    shiftId: string

    requestedByEmployeeId: string
    requestedByEmployeeName: string

    proposedEmployeeId?: string | null
    proposedEmployeeName?: string | null

    acceptedByEmployeeId?: string | null
    acceptedByEmployeeName?: string | null

    clientId: string
    clientName: string
    locationId: string
    locationName: string
    locationTimezone?: string | null
    siteId?: string | null
    siteName?: string | null
    startLocalDateTime: string
    endLocalDateTime: string

    status: string
    employeeNote?: string | null
    supervisorNote?: string | null
    createdAt: string
    decidedAt?: string | null
    decidedByEmployeeName?: string | null

    replacementEligibility?: ShiftEligibility | null

    canAccept?: boolean
    canCancel?: boolean
}