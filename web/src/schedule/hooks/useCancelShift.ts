import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    cancelShift,
    type CancelShiftRequest,
} from '../api/shifts'

import {
    shiftKeys,
} from './useShifts'

export function useCancelShift() {

    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            shiftId,
            request,
        }: {
            shiftId: string
            request:
            CancelShiftRequest
        }) =>
            cancelShift(
                shiftId,
                request,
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