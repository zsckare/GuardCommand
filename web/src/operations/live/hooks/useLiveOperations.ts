import {
    useQuery,
} from '@tanstack/react-query'

import {
    getLiveOperations,
} from '../api/liveOperationsApi'

import type {
    GetLiveOperationsParams,
} from '../api/liveOperationsApi'

/**
 * React Query keys used by Live Operations.
 *
 * Keeping the date in the query key ensures each operational day
 * maintains its own cached response.
 */
export const liveOperationsKeys = {
    all: [
        'operations',
        'live',
    ] as const,

    date: (
        date: string,
    ) => [
        ...liveOperationsKeys.all,
        date,
    ] as const,
}

/**
 * Loads Live Operations data for the selected date.
 */
export function useLiveOperations(
    params: GetLiveOperationsParams,
) {
    return useQuery({
        queryKey:
            liveOperationsKeys.date(
                params.date,
            ),

        queryFn:
            () =>
                getLiveOperations(
                    params,
                ),

        /**
         * Live Operations changes frequently while guards are working.
         *
         * We start conservatively by considering the response stale
         * immediately. Automatic polling can be added once the first
         * dashboard version is working.
         */
        staleTime: 0,

        /**
         * Avoid calling the backend until a date is available.
         */
        enabled:
            Boolean(params.date),
    })
}