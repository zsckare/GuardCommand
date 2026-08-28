import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateFutureShiftSeries,
    type UpdateFutureShiftSeriesRequest,
} from '../api/shiftSeries'

import {
    shiftKeys,
} from './useShifts'

import {
    shiftSeriesKeys,
} from './useShiftSeries'

type Variables = {
    seriesId: string

    request:
        UpdateFutureShiftSeriesRequest
}

export function useUpdateFutureShiftSeries() {

    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            seriesId,
            request,
        }: Variables) =>
            updateFutureShiftSeries(
                seriesId,
                request,
            ),

        onSuccess: async () => {
            await Promise.all([
                queryClient
                    .invalidateQueries({
                        queryKey:
                            shiftKeys.all,
                    }),

                queryClient
                    .invalidateQueries({
                        queryKey:
                            shiftSeriesKeys.all,
                    }),
            ])
        },
    })
}
