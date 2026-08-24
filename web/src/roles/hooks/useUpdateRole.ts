import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { rolesApi } from '../api/rolesApi'
import type {
    UpdateRoleRequest,
} from '../types'

type Variables = {
    roleId: string
    request: UpdateRoleRequest
}

export function useUpdateRole() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            roleId,
            request,
        }: Variables) =>
            rolesApi.update(
                roleId,
                request,
            ),

        onSuccess: async (role) => {
            queryClient.setQueryData(
                ['roles', role.id],
                role,
            )

            await queryClient.invalidateQueries({
                queryKey: ['roles'],
            })
        },
    })
}