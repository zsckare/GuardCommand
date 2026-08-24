import { useQuery } from '@tanstack/react-query'
import { companiesApi } from '../api/companiesApi'

export function useCompanyAdministrators(
    companyId: string,
) {
    return useQuery({
        queryKey: [
            'companies',
            companyId,
            'administrators',
        ],
        queryFn: () =>
            companiesApi.listAdministrators(
                companyId,
            ),
        enabled: Boolean(companyId),
    })
}