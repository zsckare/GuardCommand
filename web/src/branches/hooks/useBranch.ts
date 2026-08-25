import { useQuery } from '@tanstack/react-query'

import {
    getBranch,
} from '../api/branchesApi'

import {
    branchKeys,
} from './useBranches'

export function useBranch(
    branchId: string,
) {
    return useQuery({
        queryKey:
            branchKeys.detail(
                branchId,
            ),

        queryFn: () =>
            getBranch(
                branchId,
            ),

        enabled:
            Boolean(branchId),
    })
}