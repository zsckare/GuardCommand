import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { companiesApi } from '../api/companiesApi'
import { companiesQueryKey } from './useCompanies'

export function useCreateCompany() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: companiesApi.create,

        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey: companiesQueryKey,
            })
        },
    })
}