import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'
import type {
    UpdateEmployeeAvailabilityExceptionRequest,
} from '../types'
import {
    employeeAvailabilityKeys,
} from './useEmployeeAvailability'

type Variables = {
    employeeId: string
    date: string
    request: UpdateEmployeeAvailabilityExceptionRequest
}

export function useUpdateEmployeeAvailabilityException() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            employeeId,
            date,
            request,
        }: Variables) =>
            employeesApi.updateAvailabilityException(
                employeeId,
                date,
                request,
            ),
        onSuccess: async (_exception, variables) => {
            await queryClient.invalidateQueries({
                queryKey:
                    employeeAvailabilityKeys.detail(
                        variables.employeeId,
                    ),
            })
        },
    })
}
