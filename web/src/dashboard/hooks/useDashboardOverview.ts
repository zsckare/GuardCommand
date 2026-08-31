import {
    useQuery,
} from '@tanstack/react-query'

import {
    getDashboardOverview,
} from '../api/dashboardApi'

import type {
    GetDashboardOverviewRequest,
} from '../types'

export const dashboardKeys = {
    all:
        [
            'dashboard',
        ] as const,

    overview: (
        request:
            GetDashboardOverviewRequest,
    ) =>
        [
            ...dashboardKeys.all,
            'overview',
            request.date,
            request.branchId ?? null,
        ] as const,
}

/**
 * Loads the Overview dashboard and periodically refreshes operational data.
 */
export function useDashboardOverview(
    request: GetDashboardOverviewRequest,
    enabled = true,
) {
    return useQuery({
        queryKey:
            dashboardKeys.overview(
                request,
            ),

        queryFn:
            () =>
                getDashboardOverview(
                    request,
                ),

        enabled,

        /*
         * Overview is operational rather than historical configuration data.
         * Refresh periodically so the Home screen remains useful even when the
         * user leaves it open during a shift.
         */
        refetchInterval:
            enabled
                ? 30_000
                : false,

        refetchOnWindowFocus:
            true,
    })
}
