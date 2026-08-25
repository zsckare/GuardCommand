import { useQuery } from '@tanstack/react-query'

import { getLocations } from '../api/locationsApi'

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