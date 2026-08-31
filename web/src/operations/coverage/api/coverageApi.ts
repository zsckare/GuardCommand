import { apiClient } from '../../../api/apiClient'

import type {
    AssignCoverageReplacementRequest,
    CoverageBoardItem,
    CoverageCase,
    CoverageHistoryPage,
    CoverageHistoryParams,
    CoverageReplacementCandidate,
    OpenCoverageCaseRequest,
} from '../types'

const BASE_URL =
    '/api/v1/operations/coverage'

/**
 * Returns all currently OPEN Coverage Cases.
 */
export async function getOpenCoverageCases():
    Promise<CoverageBoardItem[]> {

    return apiClient.get<
        CoverageBoardItem[]
    >(BASE_URL)
}

/**
 * Returns paginated Coverage History.
 *
 * The backend applies Company isolation, Branch Scope, filtering,
 * ordering, and pagination.
 */
export async function getCoverageHistory(
    params: CoverageHistoryParams = {},
): Promise<CoverageHistoryPage> {

    const searchParams =
        new URLSearchParams()

    if (params.from) {
        searchParams.set(
            'from',
            params.from,
        )
    }

    if (params.to) {
        searchParams.set(
            'to',
            params.to,
        )
    }

    if (params.status) {
        searchParams.set(
            'status',
            params.status,
        )
    }

    if (params.branchId) {
        searchParams.set(
            'branchId',
            params.branchId,
        )
    }

    if (params.clientId) {
        searchParams.set(
            'clientId',
            params.clientId,
        )
    }

    if (params.locationId) {
        searchParams.set(
            'locationId',
            params.locationId,
        )
    }

    if (params.page !== undefined) {
        searchParams.set(
            'page',
            params.page.toString(),
        )
    }

    if (params.pageSize !== undefined) {
        searchParams.set(
            'pageSize',
            params.pageSize.toString(),
        )
    }

    const queryString =
        searchParams.toString()

    const url =
        queryString
            ? `${BASE_URL}/history?${queryString}`
            : `${BASE_URL}/history`

    return apiClient.get<CoverageHistoryPage>(
        url,
    )
}

/**
 * Returns Employees that can potentially replace the
 * Employee assigned to the specified Shift.
 *
 * The backend determines:
 *
 * - Employee ACTIVE status
 * - Employee -> Branch Access
 * - original Employee exclusion
 * - schedule conflicts
 *
 * Candidates with schedule conflicts are returned with
 * available=false.
 */
export async function getReplacementCandidates(
    shiftId: string,
): Promise<
    CoverageReplacementCandidate[]
> {

    return apiClient.get<
        CoverageReplacementCandidate[]
    >(
        `${BASE_URL}/shifts/${shiftId}/replacement-candidates`,
    )
}

/**
 * Opens a Coverage Case for a Shift.
 */
export async function openCoverageCase(
    shiftId: string,
    request: OpenCoverageCaseRequest,
): Promise<CoverageCase> {

    return apiClient.post<CoverageCase>(
        `${BASE_URL}/shifts/${shiftId}`,
        request,
    )
}

/**
 * Assigns a replacement Employee to an OPEN Coverage Case.
 *
 * The backend atomically updates both the Shift assignment and the
 * Coverage Case.
 */
export async function assignCoverageReplacement(
    coverageCaseId: string,
    request: AssignCoverageReplacementRequest,
): Promise<CoverageCase> {

    return apiClient.post<CoverageCase>(
        `${BASE_URL}/${coverageCaseId}/assign`,
        request,
    )
}

/**
 * Cancels an OPEN Coverage Case.
 *
 * Cancelling Coverage does not modify the Shift assignment.
 */
export async function cancelCoverageCase(
    coverageCaseId: string,
): Promise<CoverageCase> {

    return apiClient.post<CoverageCase>(
        `${BASE_URL}/${coverageCaseId}/cancel`,
    )
}

/**
 * Assigns an Employee directly to an unassigned Shift.
 *
 * The backend creates and completes the implicit Coverage Case
 * atomically with the Shift assignment.
 */
export async function assignUnassignedShift(
    shiftId: string,
    replacementEmployeeId: string,
): Promise<CoverageCase> {

    return apiClient.post<CoverageCase>(
        `${BASE_URL}/shifts/${shiftId}/assign`,
        {
            replacementEmployeeId,
        },
    )
}

/**
 * Marks a Shift as requiring a replacement Employee.
 *
 * This is used by Live Operations when a supervisor determines that the
 * currently assigned Employee is a No Show.
 *
 * The Shift assignment itself is not changed here. Coverage remains
 * responsible for assigning the replacement Employee.
 */
export async function requireShiftReplacement(
    shiftId: string,
    notes?: string,
): Promise<CoverageCase> {

    return openCoverageCase(
        shiftId,
        {
            reason:
                'REPLACEMENT_REQUIRED',

            notes:
                notes ?? null,
        },
    )
}