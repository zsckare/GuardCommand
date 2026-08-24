import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { rolesApi } from '../api/rolesApi'

export function useCreateRole() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: rolesApi.create,

        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey: ['roles'],
            })
        },
    })
}