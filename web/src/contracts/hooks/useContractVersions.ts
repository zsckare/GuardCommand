import { useQuery } from '@tanstack/react-query'

import {
    getContractVersions,
} from '../api/contractsApi'

import {
    contractKeys,
} from './useClientContract'

export function useContractVersions(
    contractId: string,
) {
    return useQuery({
        queryKey:
            contractKeys.versions(
                contractId,
            ),

        queryFn: () =>
            getContractVersions(
                contractId,
            ),

        enabled:
            Boolean(contractId),
    })
}