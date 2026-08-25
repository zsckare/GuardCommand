import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createContractRevision,
} from '../api/contractsApi'

import type {
    CreateContractRevisionRequest,
} from '../types'

import {
    contractKeys,
} from './useClientContract'

type Variables = {
    contractId: string
    request?: CreateContractRevisionRequest
}

export function useCreateContractRevision() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            contractId,
            request = {},
        }: Variables) =>
            createContractRevision(
                contractId,
                request,
            ),

        onSuccess: (
            version,
        ) => {
            queryClient.setQueryData(
                contractKeys.version(
                    version.id,
                ),
                version,
            )

            queryClient.invalidateQueries({
                queryKey:
                    contractKeys.versions(
                        version.contractId,
                    ),
            })

            /*
             * The Contract response now contains
             * a new draftVersion, so refresh
             * client contract queries as well.
             */
            queryClient.invalidateQueries({
                queryKey:
                    contractKeys.all,
            })
        },
    })
}