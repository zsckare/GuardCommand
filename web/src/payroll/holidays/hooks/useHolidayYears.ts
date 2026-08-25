import { useQuery } from '@tanstack/react-query'

import {
    getHolidayYears,
} from '../api/holidaysApi'

import {
    holidayKeys,
} from './useHolidays'

export function useHolidayYears() {
    return useQuery({
        queryKey:
            holidayKeys.years(),

        queryFn:
            getHolidayYears,
    })
}