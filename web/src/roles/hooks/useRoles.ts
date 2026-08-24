import { useQuery } from '@tanstack/react-query'
import { rolesApi } from '../api/rolesApi'

export function useRoles() {
    return useQuery({
        queryKey: ['roles'],
        queryFn: rolesApi.list,
    })
}