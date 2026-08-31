import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    clockInShift,
    clockOutShift,
    confirmShift,
} from '../api/shifts'

import {
    shiftKeys,
} from './useShifts'

/**
 * Clock In mutation used by administrative Schedule surfaces.
 *
 * The backend remains authoritative for eligibility, timestamp generation,
 * audit source and the Shift lifecycle transition.
 */
export function useClockInShift() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            shiftId: string,
        ) =>
            clockInShift(
                shiftId,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftKeys.all,
                })
        },
    })
}

/**
 * Clock Out mutation used by administrative Schedule surfaces.
 *
 * Clock Out can still be rejected by the backend when, for example, the Shift
 * has an active employee break. Keeping this validation server-side prevents
 * Schedule from bypassing mobile attendance rules.
 */
export function useClockOutShift() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            shiftId: string,
        ) =>
            clockOutShift(
                shiftId,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftKeys.all,
                })
        },
    })
}


/**
 * Confirms one past Shift using its scheduled times as effective attendance.
 */
export function useConfirmShift() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            shiftId: string,
        ) =>
            confirmShift(
                shiftId,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftKeys.all,
                })
        },
    })
}
