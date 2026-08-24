import { useQuery } from '@tanstack/react-query'
import { companiesApi } from '../api/companiesApi'

export function useCompany(
    companyId: string,
) {
    return useQuery({
        queryKey: [
            'companies',
            companyId,
        ],
        queryFn: () =>
            companiesApi.findById(companyId),
        enabled: Boolean(companyId),
    })
}