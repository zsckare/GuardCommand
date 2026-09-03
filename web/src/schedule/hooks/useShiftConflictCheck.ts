import {
    useQuery,
} from '@tanstack/react-query'

import {
    checkShiftConflict,
} from '../api/shifts'

type UseShiftConflictCheckParams = {
    employeeId: string
    locationId: string
    startLocalDateTime: string
    endLocalDateTime: string
    excludeShiftId?: string
    enabled?: boolean
}

export function useShiftConflictCheck({
    employeeId,
    locationId,
    startLocalDateTime,
    endLocalDateTime,
    excludeShiftId,
    enabled = true,
}: UseShiftConflictCheckParams) {

    return useQuery({
        queryKey: [
            'schedule',
            'shift-conflict',
            employeeId,
            locationId,
            startLocalDateTime,
            endLocalDateTime,
            excludeShiftId ?? null,
        ] as const,

        queryFn: () =>
            checkShiftConflict({
                employeeId,
                locationId,
                startLocalDateTime,
                endLocalDateTime,
                excludeShiftId,
            }),

        enabled:
            enabled &&
            Boolean(employeeId) &&
            Boolean(locationId) &&
            Boolean(startLocalDateTime) &&
            Boolean(endLocalDateTime),
    })
}
