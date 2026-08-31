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