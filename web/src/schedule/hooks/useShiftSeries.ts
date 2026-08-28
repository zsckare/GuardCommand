import {
    useQuery,
} from '@tanstack/react-query'

import {
    getShiftSeries,
} from '../api/shiftSeries'

export const shiftSeriesKeys = {
    all:
        [
            'shift-series',
        ] as const,

    detail: (
        id: string,
    ) =>
        [
            ...shiftSeriesKeys.all,
            id,
        ] as const,
}

export function useShiftSeries(
    seriesId:
        string | null,
) {
    return useQuery({
        queryKey:
            shiftSeriesKeys.detail(
                seriesId ?? '',
            ),

        queryFn:
            () =>
                getShiftSeries(
                    seriesId!,
                ),

        enabled:
            Boolean(
                seriesId,
            ),
    })
}
