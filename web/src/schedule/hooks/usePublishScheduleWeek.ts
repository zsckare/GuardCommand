import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    publishScheduleWeek,
    type PublishScheduleWeekRequest,
} from '../api/scheduleWeeks'

import {
    shiftKeys,
} from './useShifts'

import {
    scheduleWeekKeys,
} from './useScheduleWeekState'

export function usePublishScheduleWeek() {

    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                PublishScheduleWeekRequest,
        ) =>
            publishScheduleWeek(
                request,
            ),

        onSuccess: async (
            result,
            request,
        ) => {

            /*
             * Immediately update the Week State
             * cache so the toolbar changes from
             * "Publish Week" to "Unpublish Week".
             */

            queryClient.setQueryData(
                scheduleWeekKeys.state({
                    branchId:
                        request.branchId,

                    localDateTime:
                        request.localDateTime,
                }),
                {
                    branchId:
                        result.branchId,

                    weekStart:
                        result.weekStart,

                    published:
                        result.published,

                    publishedAt:
                        result.publishedAt,

                    publishedByEmployeeId:
                        result
                            .publishedByEmployeeId,
                },
            )

            await Promise.all([
                queryClient.invalidateQueries({
                    queryKey:
                        shiftKeys.all,
                }),

                queryClient.invalidateQueries({
                    queryKey:
                        scheduleWeekKeys.all,
                }),
            ])
        },
    })
}