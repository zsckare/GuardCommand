import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'
import type { CreateEmployeeRequest } from '../types'

export function useCreateEmployee() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: (
            request: CreateEmployeeRequest,
        ) => employeesApi.create(request),

        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey: ['employees'],
            })
        },
    })
}