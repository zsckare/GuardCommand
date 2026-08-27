import {
    useQuery,
} from '@tanstack/react-query'

import {
    getShifts,
} from '../api/shifts'

export const shiftKeys = {
    all: [
        'schedule',
        'shifts',
    ] as const,

    range: ({
        branchId,
        from,
        to,
    }: {
        branchId: string
        from: string
        to: string
    }) =>
        [
            ...shiftKeys.all,
            'range',
            branchId,
            from,
            to,
        ] as const,
}

export function useShifts({
    branchId,
    from,
    to,
}: {
    branchId:
        string | null

    from: string
    to: string
}) {

    return useQuery({
        queryKey:
            shiftKeys.range({
                branchId:
                    branchId ?? '',
                from,
                to,
            }),

        queryFn: () =>
            getShifts({
                branchId:
                    branchId!,
                from,
                to,
            }),

        enabled:
            Boolean(
                branchId,
            ),
    })
}