import { apiClient } from '../../../api/apiClient'

import type {
    LiveOperationsResponse,
} from '../types'

export type GetLiveOperationsParams = {
    date: string
}

/**
 * Loads the Live Operations projection for one operational date.
 *
 * The backend automatically applies the authenticated user's
 * company and Branch Scope.
 */
export async function getLiveOperations(
    params: GetLiveOperationsParams,
): Promise<LiveOperationsResponse> {
    const searchParams =
        new URLSearchParams({
            date: params.date,
        })

    return apiClient.get<LiveOperationsResponse>(
        `/api/v1/operations/live?${searchParams.toString()}`,
    )
}