import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'
import { companiesApi } from '../api/companiesApi'
import type {
    CreateCompanyAdministratorRequest,
} from '../types'

type Variables = {
    companyId: string
    request: CreateCompanyAdministratorRequest
}

export function useCreateCompanyAdministrator() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            companyId,
            request,
        }: Variables) =>
            companiesApi.createAdministrator(
                companyId,
                request,
            ),

        onSuccess: async (_, variables) => {
            await queryClient.invalidateQueries({
                queryKey: [
                    'companies',
                    variables.companyId,
                    'administrators',
                ],
            })
        },
    })
}