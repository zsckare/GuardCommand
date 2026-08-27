import {
    useQuery,
} from '@tanstack/react-query'

import {
    employeesApi,
} from '../api/employeesApi'

export const employeeKeys = {

    all: [
        'employees',
    ] as const,

    list: (
        branchId?: string,
    ) =>
        [
            ...employeeKeys.all,
            'list',
            branchId ?? 'all',
        ] as const,
}

export function useEmployees(
    branchId?: string,
) {

    return useQuery({
        queryKey:
            employeeKeys.list(
                branchId,
            ),

        queryFn: () =>
            employeesApi.list(
                branchId,
            ),
    })
}