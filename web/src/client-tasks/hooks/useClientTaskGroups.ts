import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createClientTaskGroup,
    getClientTaskGroups,
    updateClientTaskGroup,
    type CreateClientTaskGroupInput,
    type UpdateClientTaskGroupInput,
} from '../api/clientTaskGroupsApi'

export const clientTaskGroupKeys = {
    all:
        [
            'client-task-groups',
        ] as const,

    client: (
        clientId: string,
    ) =>
        [
            ...clientTaskGroupKeys.all,
            'client',
            clientId,
        ] as const,
}

export function useClientTaskGroups(
    clientId: string,
) {
    return useQuery({
        queryKey:
            clientTaskGroupKeys.client(
                clientId,
            ),

        queryFn:
            () =>
                getClientTaskGroups(
                    clientId,
                ),

        enabled:
            Boolean(
                clientId,
            ),
    })
}

export function useCreateClientTaskGroup(
    clientId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            input:
                CreateClientTaskGroupInput,
        ) =>
            createClientTaskGroup(
                clientId,
                input,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        clientTaskGroupKeys.client(
                            clientId,
                        ),
                })
        },
    })
}

export function useUpdateClientTaskGroup(
    clientId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            groupId,
            input,
        }: {
            groupId: string
            input:
                UpdateClientTaskGroupInput
        }) =>
            updateClientTaskGroup(
                clientId,
                groupId,
                input,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        clientTaskGroupKeys.client(
                            clientId,
                        ),
                })
        },
    })
}
