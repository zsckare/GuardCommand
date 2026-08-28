import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createShiftSeries,
    type CreateShiftSeriesRequest,
} from '../api/shiftSeries'

import {
    shiftKeys,
} from './useShifts'

export function useCreateShiftSeries() {

    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                CreateShiftSeriesRequest,
        ) =>
            createShiftSeries(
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
