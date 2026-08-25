import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateBranch,
} from '../api/branchesApi'

import type {
    UpdateBranchRequest,
} from '../types'

import {
    branchKeys,
} from './useBranches'

type Variables = {
    branchId: string
    request:
        UpdateBranchRequest
}

export function useUpdateBranch() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            branchId,
            request,
        }: Variables) =>
            updateBranch(
                branchId,
                request,
            ),

        onSuccess: (
            branch,
        ) => {
            queryClient.setQueryData(
                branchKeys.detail(
                    branch.id,
                ),
                branch,
            )

            queryClient
                .invalidateQueries({
                    queryKey:
                        branchKeys.list(),
                })
        },
    })
}