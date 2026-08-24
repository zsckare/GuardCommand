import { useQuery } from '@tanstack/react-query'
import { companiesApi } from '../api/companiesApi'

export const companiesQueryKey = [
    'companies',
] as const

export function useCompanies() {
    return useQuery({
        queryKey: companiesQueryKey,
        queryFn: companiesApi.findAll,
    })
}