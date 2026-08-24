import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'
import type {
    UpdateEmployeeRequest,
} from '../types'

type Variables = {
    employeeId: string
    request: UpdateEmployeeRequest
}

export function useUpdateEmployee() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            employeeId,
            request,
        }: Variables) =>
            employeesApi.update(
                employeeId,
                request,
            ),

        onSuccess: async (employee) => {
            queryClient.setQueryData(
                ['employees', employee.id],
                employee,
            )

            await queryClient.invalidateQueries({
                queryKey: ['employees'],
            })
        },
    })
}