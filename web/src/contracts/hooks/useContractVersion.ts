import { useQuery } from '@tanstack/react-query'

import {
    getContractVersion,
} from '../api/contractsApi'

import {
    contractKeys,
} from './useClientContract'

export function useContractVersion(
    versionId: string,
) {
    return useQuery({
        queryKey:
            contractKeys.version(
                versionId,
            ),

        queryFn: () =>
            getContractVersion(
                versionId,
            ),

        enabled:
            Boolean(versionId),
    })
}