import { useQuery } from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'

export const employeeBranchAccessKeys = {
    all: [
        'employee-branch-access',
    ] as const,

    detail: (
        employeeId: string,
    ) =>
        [
            ...employeeBranchAccessKeys.all,
            employeeId,
        ] as const,
}

export function useEmployeeBranchAccess(
    employeeId: string,
) {
    return useQuery({
        queryKey:
            employeeBranchAccessKeys.detail(
                employeeId,
            ),

        queryFn: () =>
            employeesApi.getBranchAccess(
                employeeId,
            ),

        enabled:
            Boolean(employeeId),
    })
}