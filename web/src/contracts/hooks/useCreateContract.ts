import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createContract,
} from '../api/contractsApi'

import type {
    CreateContractRequest,
} from '../types'

import {
    contractKeys,
} from './useClientContract'

export function useCreateContract() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request: CreateContractRequest,
        ) =>
            createContract(request),

        onSuccess: (contract) => {
            queryClient.setQueryData(
                contractKeys.client(
                    contract.clientId,
                ),
                contract,
            )

            queryClient.invalidateQueries({
                queryKey:
                    contractKeys.all,
            })
        },
    })
}