import { useQuery } from '@tanstack/react-query'

import {
    getBreakTypes,
} from '../api/breakTypesApi'

export const breakTypeKeys = {
    all: [
        'schedule',
        'break-types',
    ] as const,

    list: () =>
        [
            ...breakTypeKeys.all,
            'list',
        ] as const,
}

export function useBreakTypes() {
    return useQuery({
        queryKey:
            breakTypeKeys.list(),

        queryFn:
            getBreakTypes,
    })
}