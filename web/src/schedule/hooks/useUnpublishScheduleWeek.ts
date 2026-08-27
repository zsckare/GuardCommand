import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    unpublishScheduleWeek,
    type UnpublishScheduleWeekRequest,
} from '../api/scheduleWeeks'

import {
    shiftKeys,
} from './useShifts'

import {
    scheduleWeekKeys,
} from './useScheduleWeekState'

export function useUnpublishScheduleWeek() {

    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                UnpublishScheduleWeekRequest,
        ) =>
            unpublishScheduleWeek(
                request,
            ),

        onSuccess: async (
            result,
            request,
        ) => {

            /*
             * Immediately update the Week State
             * cache so the toolbar changes from
             * "Unpublish Week" to "Publish Week"
             * without waiting for a refetch.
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

            /*
             * Shifts changed:
             *
             * PUBLISHED -> DRAFT
             */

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