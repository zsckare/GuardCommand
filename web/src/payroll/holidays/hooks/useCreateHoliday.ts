import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createHoliday,
} from '../api/holidaysApi'

import type {
    CreateHolidayRequest,
} from '../types'

import {
    holidayKeys,
} from './useHolidays'

export function useCreateHoliday() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                CreateHolidayRequest,
        ) =>
            createHoliday(
                request,
            ),

        onSuccess: (holiday) => {
            queryClient.invalidateQueries({
                queryKey:
                    holidayKeys.byYear(
                        holiday.year,
                    ),
            })

            queryClient.invalidateQueries({
                queryKey:
                    holidayKeys.years(),
            })
        },
    })
}