import { useQuery } from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'

export const employeeAvailabilityKeys = {
    all: ['employee-availability'] as const,

    detail: (employeeId: string) =>
        [
            ...employeeAvailabilityKeys.all,
            employeeId,
        ] as const,

    exceptions: (
        employeeId: string,
        from: string,
        to: string,
    ) =>
        [
            ...employeeAvailabilityKeys.detail(employeeId),
            'exceptions',
            from,
            to,
        ] as const,
}

export function useEmployeeAvailability(
    employeeId: string,
) {
    return useQuery({
        queryKey:
            employeeAvailabilityKeys.detail(
                employeeId,
            ),
        queryFn: () =>
            employeesApi.getAvailability(
                employeeId,
            ),
        enabled: Boolean(employeeId),
    })
}
