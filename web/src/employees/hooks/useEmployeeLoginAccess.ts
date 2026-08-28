import { useQuery } from '@tanstack/react-query'
import { employeeLoginAccessApi } from '../api/employeeLoginAccessApi'

export const employeeLoginAccessKeys = {
    all: ['employee-login-access'] as const,
    detail: (employeeId: string) =>
        [...employeeLoginAccessKeys.all, employeeId] as const,
}

export function useEmployeeLoginAccess(
    employeeId: string,
) {
    return useQuery({
        queryKey: employeeLoginAccessKeys.detail(employeeId),
        queryFn: () => employeeLoginAccessApi.get(employeeId),
        enabled: Boolean(employeeId),
    })
}
