import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { updateClient } from '../api/clientsApi'
import type {
    UpdateClientRequest,
} from '../types'
import {
    clientQueryKey,
} from './useClient'
import {
    clientsQueryKey,
} from './useClients'

type UpdateClientVariables = {
    clientId: string
    request: UpdateClientRequest
}

export function useUpdateClient() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            clientId,
            request,
        }: UpdateClientVariables) =>
            updateClient(
                clientId,
                request,
            ),

        onSuccess: async (
            _client,
            variables,
        ) => {
            await Promise.all([
                queryClient.invalidateQueries({
                    queryKey:
                        clientsQueryKey,
                }),

                queryClient.invalidateQueries({
                    queryKey:
                        clientQueryKey(
                            variables.clientId,
                        ),
                }),
            ])
        },
    })
}