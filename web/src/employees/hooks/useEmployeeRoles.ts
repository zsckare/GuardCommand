import { useQuery } from '@tanstack/react-query'
import { employeesApi } from '../api/employeesApi'

export function useEmployeeRoles(
    employeeId: string,
) {
    return useQuery({
        queryKey: [
            'employees',
            employeeId,
            'roles',
        ],
        queryFn: () =>
            employeesApi.getRoles(employeeId),
        enabled: Boolean(employeeId),
    })
}