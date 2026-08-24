import { useQuery } from '@tanstack/react-query'
import { rolesApi } from '../api/rolesApi'

export function usePermissions() {
  return useQuery({
    queryKey: ['permissions'],
    queryFn: rolesApi.listPermissions,
  })
}