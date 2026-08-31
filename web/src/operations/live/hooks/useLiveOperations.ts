import {
    useQuery,
} from '@tanstack/react-query'

import {
    getLiveOperations,
} from '../api/liveOperationsApi'

import type {
    GetLiveOperationsParams,
} from '../api/liveOperationsApi'

export const liveOperationsKeys = {
    all: [
        'operations',
        'live',
    ] as const,

    filtered: (
        params: GetLiveOperationsParams,
    ) => [
        ...liveOperationsKeys.all,
        params.date,
        params.branchId ?? null,
        params.clientId ?? null,
        params.locationId ?? null,
    ] as const,
}

/**
 * Loads Live Operations data and automatically refreshes it every
 * 30 seconds.
 *
 * The complete filter state is part of the React Query key so each
 * Branch / Client / Location combination has its own cached result.
 */
export function useLiveOperations(
    params: GetLiveOperationsParams,
) {
    return useQuery({
        queryKey:
            liveOperationsKeys.filtered(
                params,
            ),

        queryFn:
            () =>
                getLiveOperations(
                    params,
                ),

        /**
         * Live Operations is a near-real-time supervisor view.
         */
        refetchInterval:
            30_000,

        refetchIntervalInBackground:
            false,

        refetchOnWindowFocus:
            true,

        staleTime:
            0,

        enabled:
            Boolean(params.date),
    })
}