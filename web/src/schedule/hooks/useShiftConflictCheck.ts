import {
    useQuery,
} from '@tanstack/react-query'

import {
    checkShiftConflict,
} from '../api/shifts'

type UseShiftConflictCheckParams = {
    employeeId: string
    startLocalDateTime: string
    endLocalDateTime: string
    excludeShiftId?: string
    enabled?: boolean
}

export function useShiftConflictCheck({
    employeeId,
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
            startLocalDateTime,
            endLocalDateTime,
            excludeShiftId ?? null,
        ] as const,

        queryFn: () =>
            checkShiftConflict({
                employeeId,
                startLocalDateTime,
                endLocalDateTime,
                excludeShiftId,
            }),

        enabled:
            enabled &&
            Boolean(employeeId) &&
            Boolean(startLocalDateTime) &&
            Boolean(endLocalDateTime),
    })
}
