import { useQuery } from '@tanstack/react-query'
import { employeesApi } from '../api/employeesApi'

export function useEmployee(
    employeeId: string,
) {
    return useQuery({
        queryKey: ['employees', employeeId],
        queryFn: () =>
            employeesApi.getById(employeeId),
        enabled: Boolean(employeeId),
    })
}