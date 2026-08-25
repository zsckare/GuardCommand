import { useQuery } from '@tanstack/react-query'

import { getLocation } from '../api/locationsApi'

export function locationQueryKey(
    locationId: string,
) {
    return [
        'locations',
        locationId,
    ] as const
}

export function useLocation(
    locationId: string,
) {
    return useQuery({
        queryKey:
            locationQueryKey(locationId),

        queryFn: () =>
            getLocation(locationId),

        enabled:
            locationId.length > 0,
    })
}