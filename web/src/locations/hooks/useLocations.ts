import { useQuery } from '@tanstack/react-query'

import { getLocations, getLocationsByBranch } from '../api/locationsApi'

export function locationsQueryKey(
    clientId: string,
) {
    return [
        'clients',
        clientId,
        'locations',
    ] as const
}

export function useLocations(
    clientId: string,
) {
    return useQuery({
        queryKey:
            locationsQueryKey(clientId),

        queryFn: () =>
            getLocations(clientId),

        enabled:
            clientId.length > 0,
    })
}

export function branchLocationsQueryKey(
    branchId: string,
) {
    return [
        'branches',
        branchId,
        'locations',
    ] as const
}

export function useBranchLocations(
    branchId: string,
) {
    return useQuery({
        queryKey:
            branchLocationsQueryKey(
                branchId,
            ),

        queryFn: () =>
            getLocationsByBranch(
                branchId,
            ),

        enabled:
            branchId.length > 0,
    })
}