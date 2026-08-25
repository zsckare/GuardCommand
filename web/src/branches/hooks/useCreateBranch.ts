import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createBranch,
} from '../api/branchesApi'

import type {
    CreateBranchRequest,
} from '../types'

import {
    branchKeys,
} from './useBranches'

export function useCreateBranch() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                CreateBranchRequest,
        ) =>
            createBranch(
                request,
            ),

        onSuccess: () => {
            queryClient
                .invalidateQueries({
                    queryKey:
                        branchKeys.all,
                })
        },
    })
}