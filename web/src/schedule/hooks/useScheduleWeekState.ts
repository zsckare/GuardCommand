import {
    useQuery,
} from '@tanstack/react-query'

import {
    getScheduleWeekState,
} from '../api/scheduleWeeks'

export const scheduleWeekKeys = {
    all: [
        'schedule',
        'weeks',
    ] as const,

    state: ({
        branchId,
        localDateTime,
    }: {
        branchId: string
        localDateTime: string
    }) =>
        [
            ...scheduleWeekKeys.all,
            'state',
            branchId,
            localDateTime,
        ] as const,
}

export function useScheduleWeekState({
    branchId,
    localDateTime,
}: {
    branchId:
        string | null

    localDateTime:
        string
}) {

    return useQuery({
        queryKey:
            scheduleWeekKeys.state({
                branchId:
                    branchId ?? '',

                localDateTime,
            }),

        queryFn: () =>
            getScheduleWeekState({
                branchId:
                    branchId!,

                localDateTime,
            }),

        enabled:
            Boolean(
                branchId,
            ),
    })
}