import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateHoliday,
} from '../api/holidaysApi'

import type {
    UpdateHolidayRequest,
} from '../types'

import {
    holidayKeys,
} from './useHolidays'

type UpdateHolidayVariables = {
    holidayId: string
    request: UpdateHolidayRequest
}

export function useUpdateHoliday() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            holidayId,
            request,
        }: UpdateHolidayVariables) =>
            updateHoliday(
                holidayId,
                request,
            ),

        onSuccess: (holiday) => {
            queryClient.setQueryData(
                holidayKeys.detail(
                    holiday.id,
                ),
                holiday,
            )

            queryClient.invalidateQueries({
                queryKey:
                    holidayKeys.all,
            })
        },
    })
}