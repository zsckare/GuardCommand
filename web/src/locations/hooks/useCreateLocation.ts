import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createLocation,
} from '../api/locationsApi'
import type {
    CreateLocationRequest,
} from '../types'
import {
    locationsQueryKey,
} from './useLocations'

type Variables = {
    clientId: string
    request: CreateLocationRequest
}

export function useCreateLocation() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            clientId,
            request,
        }: Variables) =>
            createLocation(
                clientId,
                request,
            ),

        onSuccess: async (
            _,
            variables,
        ) => {
            await queryClient.invalidateQueries({
                queryKey:
                    locationsQueryKey(
                        variables.clientId,
                    ),
            })
        },
    })
}