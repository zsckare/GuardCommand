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

        onSuccess: async () => {

            /*
             * Publishing changes the
             * publicationStatus and version
             * of the affected Shifts.
             */

            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftKeys.all,
                })
        },
    })
}