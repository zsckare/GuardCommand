import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createBreakType,
} from '../api/breakTypesApi'

import type {
    CreateBreakTypeRequest,
} from '../types'

import {
    breakTypeKeys,
} from './useBreakTypes'

export function useCreateBreakType() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                CreateBreakTypeRequest,
        ) =>
            createBreakType(
                request,
            ),

        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey:
                    breakTypeKeys.all,
            })
        },
    })
}