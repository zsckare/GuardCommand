import { useQuery } from '@tanstack/react-query'
import { rolesApi } from '../api/rolesApi'

export function useRole(
    roleId: string,
) {
    return useQuery({
        queryKey: ['roles', roleId],
        queryFn: () =>
            rolesApi.getById(roleId),
        enabled: Boolean(roleId),
    })
}