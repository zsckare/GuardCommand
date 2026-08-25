import { useQuery } from '@tanstack/react-query'

import {
    getHoliday,
} from '../api/holidaysApi'

import {
    holidayKeys,
} from './useHolidays'

export function useHoliday(
    holidayId: string,
) {
    return useQuery({
        queryKey:
            holidayKeys.detail(
                holidayId,
            ),

        queryFn: () =>
            getHoliday(
                holidayId,
            ),

        enabled:
            Boolean(holidayId),
    })
}