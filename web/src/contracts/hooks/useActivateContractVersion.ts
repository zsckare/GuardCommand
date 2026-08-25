import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    activateContractVersion,
} from '../api/contractsApi'

import {
    contractKeys,
} from './useClientContract'

export function useActivateContractVersion() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            versionId: string,
        ) =>
            activateContractVersion(
                versionId,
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

            /*
             * The activeVersion inside the
             * Contract response has changed.
             */
            queryClient.invalidateQueries({
                queryKey:
                    contractKeys.all,
            })
        },
    })
}