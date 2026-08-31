import { apiClient } from '../../../api/apiClient'

import type {
    AssignCoverageReplacementRequest,
    CoverageCase,
    OpenCoverageCaseRequest,
} from '../types'

const BASE_URL =
    '/api/v1/operations/coverage'

/**
 * Returns all currently OPEN Coverage Cases.
 */
export async function getOpenCoverageCases(): Promise<
    CoverageCase[]
> {
    return apiClient.get<CoverageCase[]>(
        BASE_URL,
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
 */
export async function cancelCoverageCase(
    coverageCaseId: string,
): Promise<CoverageCase> {
    return apiClient.post<CoverageCase>(
        `${BASE_URL}/${coverageCaseId}/cancel`,
    )
}