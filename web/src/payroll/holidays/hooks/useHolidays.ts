import { useQuery } from '@tanstack/react-query'

import { getHolidays } from '../api/holidaysApi'

export const holidayKeys = {
    all: ['payroll', 'holidays'] as const,

    years: () =>
        [
            ...holidayKeys.all,
            'years',
        ] as const,

    byYear: (year: number) =>
        [
            ...holidayKeys.all,
            'year',
            year,
        ] as const,

    detail: (holidayId: string) =>
        [
            ...holidayKeys.all,
            'detail',
            holidayId,
        ] as const,
}

export function useHolidays(
    year: number,
) {
    return useQuery({
        queryKey:
            holidayKeys.byYear(year),

        queryFn: () =>
            getHolidays(year),

        enabled:
            Number.isInteger(year),
    })
}