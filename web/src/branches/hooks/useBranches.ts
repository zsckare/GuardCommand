import { useQuery } from '@tanstack/react-query'

import {
    getBranches,
} from '../api/branchesApi'

export const branchKeys = {
    all: ['branches'] as const,

    list: () =>
        [
            ...branchKeys.all,
            'list',
        ] as const,

    detail: (
        branchId: string,
    ) =>
        [
            ...branchKeys.all,
            'detail',
            branchId,
        ] as const,
}

export function useBranches() {
    return useQuery({
        queryKey:
            branchKeys.list(),

        queryFn:
            getBranches,
    })
}