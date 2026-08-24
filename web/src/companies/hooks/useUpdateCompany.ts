import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { companiesApi } from '../api/companiesApi'
import { companiesQueryKey } from './useCompanies'
import type { UpdateCompanyRequest } from '../types'

type UpdateCompanyVariables = {
    companyId: string
    request: UpdateCompanyRequest
}

export function useUpdateCompany() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            companyId,
            request,
        }: UpdateCompanyVariables) =>
            companiesApi.update(
                companyId,
                request,
            ),

        onSuccess: async (company) => {
            queryClient.setQueryData(
                ['companies', company.id],
                company,
            )

            await queryClient.invalidateQueries({
                queryKey: companiesQueryKey,
            })
        },
    })
}