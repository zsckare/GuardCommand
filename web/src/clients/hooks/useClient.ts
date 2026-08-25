import { useQuery } from '@tanstack/react-query'

import { getClient } from '../api/clientsApi'

export function clientQueryKey(
    clientId: string,
) {
    return [
        'clients',
        clientId,
    ] as const
}

export function useClient(
    clientId: string,
) {
    return useQuery({
        queryKey:
            clientQueryKey(clientId),

        queryFn: () =>
            getClient(clientId),

        enabled:
            clientId.length > 0,
    })
}