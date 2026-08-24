import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'
import { companiesApi } from '../api/companiesApi'

type Variables = {
    companyId: string
    employeeId: string
}

export function useRemoveCompanyAdministrator() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            companyId,
            employeeId,
        }: Variables) =>
            companiesApi.removeAdministrator(
                companyId,
                employeeId,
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