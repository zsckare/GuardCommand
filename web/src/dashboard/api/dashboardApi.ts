import {
    apiClient,
} from '../../api/apiClient'

import type {
    DashboardOverview,
    GetDashboardOverviewRequest,
} from '../types'

/**
 * Loads the read-only Home / Overview operational projection.
 */
export async function getDashboardOverview(
    request: GetDashboardOverviewRequest,
): Promise<DashboardOverview> {

    const params =
        new URLSearchParams()

    params.set(
        'date',
        request.date,
    )

    if (request.branchId) {
        params.set(
            'branchId',
            request.branchId,
        )
    }

    return apiClient.get<DashboardOverview>(
        `/api/v1/dashboard/overview?${params.toString()}`,
    )
}
