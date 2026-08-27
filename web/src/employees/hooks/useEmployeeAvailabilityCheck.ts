import { useQuery } from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'
import { employeeAvailabilityKeys } from './useEmployeeAvailability'

type UseEmployeeAvailabilityCheckParams = {
    employeeId: string
    startLocalDateTime: string
    endLocalDateTime: string
    enabled?: boolean
}

export function useEmployeeAvailabilityCheck({
    employeeId,
    startLocalDateTime,
    endLocalDateTime,
    enabled = true,
}: UseEmployeeAvailabilityCheckParams) {
    return useQuery({
        queryKey: [
            ...employeeAvailabilityKeys.detail(employeeId),
            'check',
            startLocalDateTime,
            endLocalDateTime,
        ] as const,
        queryFn: () =>
            employeesApi.checkAvailability(
                employeeId,
                startLocalDateTime,
                endLocalDateTime,
            ),
        enabled:
            enabled &&
            Boolean(employeeId) &&
            Boolean(startLocalDateTime) &&
            Boolean(endLocalDateTime),
    })
}
