import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateContractVersion,
} from '../api/contractsApi'

import type {
    UpdateContractVersionRequest,
} from '../types'

import {
    contractKeys,
} from './useClientContract'

type Variables = {
    versionId: string
    request: UpdateContractVersionRequest
}

export function useUpdateContractVersion() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            versionId,
            request,
        }: Variables) =>
            updateContractVersion(
                versionId,
                request,
            ),

        onSuccess: (version) => {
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
        },
    })
}