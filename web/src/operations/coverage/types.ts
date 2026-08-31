/**
 * Reason why a Shift requires Coverage.
 */
export type CoverageReason =
    | 'UNASSIGNED'
    | 'CALL_OUT'
    | 'REPLACEMENT_REQUIRED'

/**
 * Lifecycle status of a Coverage Case.
 */
export type CoverageStatus =
    | 'OPEN'
    | 'COVERED'
    | 'CANCELLED'

/**
 * Coverage workflow associated with a Shift.
 *
 * The Shift remains the source of truth for the actual Employee assignment.
 * This object represents the operational Coverage workflow around that Shift.
 */
export type CoverageCase = {
    id: string
    companyId: string
    branchId: string
    shiftId: string

    reason: CoverageReason
    status: CoverageStatus

    originalEmployeeId: string | null
    replacementEmployeeId: string | null

    openedAt: string
    openedByEmployeeId: string

    coveredAt: string | null
    coveredByEmployeeId: string | null

    cancelledAt: string | null
    cancelledByEmployeeId: string | null

    notes: string | null

    createdAt: string
    updatedAt: string
}

/**
 * Request used when a Shift needs Coverage.
 */
export type OpenCoverageCaseRequest = {
    reason: CoverageReason
    notes?: string | null
}

/**
 * Request used to assign a replacement Employee to an OPEN Coverage Case.
 */
export type AssignCoverageReplacementRequest = {
    replacementEmployeeId: string
}

/**
 * Enriched read model returned by the Dispatch / Coverage board endpoint.
 *
 * This type is intentionally separate from CoverageCase because the board
 * needs operational information from the Shift and related entities.
 */
export type CoverageBoardItem = {
    id: string | null
    shiftId: string
    reason: CoverageReason
    status: CoverageStatus

    shiftStartLocalDateTime: string
    shiftEndLocalDateTime: string

    branchId: string
    branchCode: string
    branchName: string

    clientId: string
    clientName: string

    locationId: string
    locationName: string
    locationTimezone: string | null

    siteId: string | null
    siteName: string | null

    originalEmployeeId: string | null
    originalEmployeeNumber: string | null
    originalEmployeeFirstName: string | null
    originalEmployeeLastName: string | null

    openedAt: string | null
    notes: string | null
}

/**
 * Employee candidate returned by the Coverage replacement-candidates
 * endpoint.
 *
 * `available` indicates whether the Employee can currently be selected
 * for the Shift.
 *
 * When `available` is false, the backend may provide the conflicting
 * Shift information so Dispatch can explain the reason.
 */
export type CoverageReplacementCandidate = {
    employeeId: string
    employeeNumber: string

    firstName: string
    lastName: string

    available: boolean

    conflictingShiftId: string | null
    conflictingStartLocalDateTime: string | null
    conflictingEndLocalDateTime: string | null
}