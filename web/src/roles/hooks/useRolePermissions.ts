import { useQuery } from '@tanstack/react-query'
import { rolesApi } from '../api/rolesApi'

export function useRolePermissions(
    roleId: string,
) {
    return useQuery({
        queryKey: [
            'roles',
            roleId,
            'permissions',
        ],
        queryFn: () =>
            rolesApi.getPermissions(roleId),
        enabled: Boolean(roleId),
    })
}