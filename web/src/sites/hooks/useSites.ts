import {
    useQuery,
} from '@tanstack/react-query'

import {
    getSitesByLocation,
} from '../api/sitesApi'

export const siteKeys = {
    all: ['sites'] as const,

    byLocation: (
        locationId: string,
    ) =>
        [
            ...siteKeys.all,
            'location',
            locationId,
        ] as const,

    detail: (
        siteId: string,
    ) =>
        [
            ...siteKeys.all,
            'detail',
            siteId,
        ] as const,
}

export function useSites(
    locationId: string,
) {
    return useQuery({
        queryKey:
            siteKeys.byLocation(
                locationId,
            ),

        queryFn: () =>
            getSitesByLocation(
                locationId,
            ),

        enabled:
            Boolean(locationId),
    })
}