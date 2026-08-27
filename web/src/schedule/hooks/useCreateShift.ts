import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createShift,
    type CreateShiftRequest,
} from '../api/shifts'

import {
    shiftKeys,
} from './useShifts'

export function useCreateShift() {

    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                CreateShiftRequest,
        ) =>
            createShift(
                request,
            ),

        onSuccess: async () => {

            /*
             * Refresh all Schedule Shift
             * queries.
             *
             * This includes every cached
             * branch/date range because they
             * all begin with shiftKeys.all.
             */

            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftKeys.all,
                })
        },
    })
}