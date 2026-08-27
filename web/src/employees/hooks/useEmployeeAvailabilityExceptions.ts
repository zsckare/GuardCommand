import { useQuery } from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'
import {
    employeeAvailabilityKeys,
} from './useEmployeeAvailability'

export function useEmployeeAvailabilityExceptions(
    employeeId: string,
    from: string,
    to: string,
) {
    return useQuery({
        queryKey:
            employeeAvailabilityKeys.exceptions(
                employeeId,
                from,
                to,
            ),
        queryFn: () =>
            employeesApi.getAvailabilityExceptions(
                employeeId,
                from,
                to,
            ),
        enabled: Boolean(employeeId && from && to),
    })
}
