import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'
import {
    employeeAvailabilityKeys,
} from './useEmployeeAvailability'

type Variables = {
    employeeId: string
    date: string
}

export function useDeleteEmployeeAvailabilityException() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({ employeeId, date }: Variables) =>
            employeesApi.deleteAvailabilityException(
                employeeId,
                date,
            ),
        onSuccess: async (_result, variables) => {
            await queryClient.invalidateQueries({
                queryKey:
                    employeeAvailabilityKeys.detail(
                        variables.employeeId,
                    ),
            })
        },
    })
}
