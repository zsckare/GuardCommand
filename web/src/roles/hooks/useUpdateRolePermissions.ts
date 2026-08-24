import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { rolesApi } from '../api/rolesApi'

type Variables = {
    roleId: string
    permissionIds: string[]
}

export function useUpdateRolePermissions() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            roleId,
            permissionIds,
        }: Variables) =>
            rolesApi.updatePermissions(
                roleId,
                {
                    permissionIds,
                },
            ),

        onSuccess: async (
            _,
            variables,
        ) => {
            await queryClient.invalidateQueries({
                queryKey: [
                    'roles',
                    variables.roleId,
                    'permissions',
                ],
            })
        },
    })
}