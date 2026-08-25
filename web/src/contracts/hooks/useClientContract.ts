import { useQuery } from '@tanstack/react-query'

import {
    getClientContract,
} from '../api/contractsApi'

export const contractKeys = {
    all: ['contracts'] as const,

    client: (clientId: string) =>
        [
            ...contractKeys.all,
            'client',
            clientId,
        ] as const,

    versions: (contractId: string) =>
        [
            ...contractKeys.all,
            contractId,
            'versions',
        ] as const,

    version: (versionId: string) =>
        [
            ...contractKeys.all,
            'version',
            versionId,
        ] as const,
}

export function useClientContract(
    clientId: string,
) {
    return useQuery({
        queryKey:
            contractKeys.client(clientId),

        queryFn: () =>
            getClientContract(clientId),

        enabled:
            Boolean(clientId),

        retry: false,
    })
}