import {
    useQuery,
} from '@tanstack/react-query'

import {
    getSite,
} from '../api/sitesApi'

import {
    siteKeys,
} from './useSites'

export function useSite(
    siteId: string,
) {
    return useQuery({
        queryKey:
            siteKeys.detail(
                siteId,
            ),

        queryFn: () =>
            getSite(siteId),

        enabled:
            Boolean(siteId),
    })
}