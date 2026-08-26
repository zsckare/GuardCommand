import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateBreakType,
} from '../api/breakTypesApi'

import type {
    UpdateBreakTypeRequest,
} from '../types'

import {
    breakTypeKeys,
} from './useBreakTypes'

type UpdateVariables = {
    breakTypeId: string
    request:
    UpdateBreakTypeRequest
}

export function useUpdateBreakType() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            breakTypeId,
            request,
        }: UpdateVariables) =>
            updateBreakType(
                breakTypeId,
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