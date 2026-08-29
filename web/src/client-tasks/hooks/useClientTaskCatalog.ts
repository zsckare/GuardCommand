import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createClientTaskCatalogItem,
    getClientTaskCatalog,
    updateClientTaskCatalogItem,
    type CreateClientTaskCatalogInput,
    type UpdateClientTaskCatalogInput,
} from '../api/clientTaskCatalogApi'

export const clientTaskCatalogKeys = {
    all:
        [
            'client-task-catalog',
        ] as const,

    client: (
        clientId: string,
    ) =>
        [
            ...clientTaskCatalogKeys.all,
            'client',
            clientId,
        ] as const,
}

export function useClientTaskCatalog(
    clientId: string,
) {
    return useQuery({
        queryKey:
            clientTaskCatalogKeys.client(
                clientId,
            ),

        queryFn:
            () =>
                getClientTaskCatalog(
                    clientId,
                ),

        enabled:
            Boolean(
                clientId,
            ),
    })
}

export function useCreateClientTaskCatalogItem(
    clientId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            input:
                CreateClientTaskCatalogInput,
        ) =>
            createClientTaskCatalogItem(
                clientId,
                input,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        clientTaskCatalogKeys.client(
                            clientId,
                        ),
                })
        },
    })
}

export function useUpdateClientTaskCatalogItem(
    clientId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            taskId,
            input,
        }: {
            taskId: string
            input:
                UpdateClientTaskCatalogInput
        }) =>
            updateClientTaskCatalogItem(
                clientId,
                taskId,
                input,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        clientTaskCatalogKeys.client(
                            clientId,
                        ),
                })
        },
    })
}
