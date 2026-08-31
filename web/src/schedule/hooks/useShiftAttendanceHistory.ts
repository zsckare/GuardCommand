import {
    useQuery,
} from '@tanstack/react-query'

import {
    getShiftAttendanceHistory,
} from '../api/shifts'

/**
 * React Query keys for immutable Shift Attendance audit data.
 */
export const shiftAttendanceKeys = {
    all:
        [
            'shift-attendance',
        ] as const,

    shift: (
        shiftId: string,
    ) =>
        [
            ...shiftAttendanceKeys.all,
            'shift',
            shiftId,
        ] as const,
}

/**
 * Loads the Attendance audit trail for one Shift.
 *
 * The backend remains authoritative for company isolation and permissions.
 */
export function useShiftAttendanceHistory(
    shiftId: string,
) {
    return useQuery({
        queryKey:
            shiftAttendanceKeys.shift(
                shiftId,
            ),

        queryFn:
            () =>
                getShiftAttendanceHistory(
                    shiftId,
                ),

        enabled:
            Boolean(
                shiftId,
            ),
    })
}
