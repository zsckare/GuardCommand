import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
    createClientPatrolTemplate,
    getClientPatrolTemplates,
    updateClientPatrolTemplate,
    type CreateClientPatrolTemplateInput,
    type UpdateClientPatrolTemplateInput,
} from '../api/clientPatrolsApi'

export const clientPatrolKeys = {
    all: ['client-patrol-templates'] as const,
    client: (clientId: string) =>
        [...clientPatrolKeys.all, 'client', clientId] as const,
}

export function useClientPatrolTemplates(clientId: string) {
    return useQuery({
        queryKey: clientPatrolKeys.client(clientId),
        queryFn: () => getClientPatrolTemplates(clientId),
        enabled: Boolean(clientId),
    })
}

export function useCreateClientPatrolTemplate(clientId: string) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (input: CreateClientPatrolTemplateInput) =>
            createClientPatrolTemplate(clientId, input),
        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey: clientPatrolKeys.client(clientId),
            })
        },
    })
}

export function useUpdateClientPatrolTemplate(clientId: string) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: ({ templateId, input }: {
            templateId: string
            input: UpdateClientPatrolTemplateInput
        }) => updateClientPatrolTemplate(clientId, templateId, input),
        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey: clientPatrolKeys.client(clientId),
            })
        },
    })
}
