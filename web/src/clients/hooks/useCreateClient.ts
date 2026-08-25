import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { createClient } from '../api/clientsApi'
import { clientsQueryKey } from './useClients'

export function useCreateClient() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: createClient,

        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey:
                    clientsQueryKey,
            })
        },
    })
}