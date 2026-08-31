import { apiClient } from '../../../api/apiClient'

import type {
    LiveOperationsResponse,
} from '../types'

/**
 * Filters supported by the Live Operations endpoint.
 *
 * All hierarchy filters are optional. The backend remains responsible
 * for enforcing Company isolation and Branch Scope.
 */
export type GetLiveOperationsParams = {
    date: string
    branchId?: string
    clientId?: string
    locationId?: string
}

/**
 * Loads the Live Operations dashboard for the requested date and
 * optional organizational filters.
 */
export async function getLiveOperations(
    params: GetLiveOperationsParams,
): Promise<LiveOperationsResponse> {
    const searchParams =
        new URLSearchParams({
            date: params.date,
        })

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

    return apiClient.get<LiveOperationsResponse>(
        `/api/v1/operations/live?${searchParams.toString()}`,
    )
}