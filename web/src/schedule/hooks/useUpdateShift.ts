import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateShift,
    type UpdateShiftRequest,
} from '../api/shifts'

import {
    shiftKeys,
} from './useShifts'

export function useUpdateShift() {

    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            shiftId,
            request,
        }: {
            shiftId: string

            request:
                UpdateShiftRequest
        }) =>
            updateShift(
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