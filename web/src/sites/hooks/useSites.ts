import {
    useQuery,
} from '@tanstack/react-query'

import {
    getSitesByBranch,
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

    byBranch: (
        branchId: string,
    ) =>
        [
            ...siteKeys.all,
            'branch',
            branchId,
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

export function useBranchSites(
    branchId: string,
) {
    return useQuery({
        queryKey:
            siteKeys.byBranch(
                branchId,
            ),

        queryFn: () =>
            getSitesByBranch(
                branchId,
            ),

        enabled:
            Boolean(branchId),
    })
}