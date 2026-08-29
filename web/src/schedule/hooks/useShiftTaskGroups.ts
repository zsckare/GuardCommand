import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    assignShiftTaskGroup,
    getShiftTaskGroups,
    unassignShiftTaskGroup,
} from '../api/shiftTaskGroups'

import {
    shiftTaskKeys,
} from './useShiftTasks'

export const shiftTaskGroupKeys = {
    all:
        [
            'shift-task-groups',
        ] as const,

    shift: (
        shiftId: string,
    ) =>
        [
            ...shiftTaskGroupKeys.all,
            'shift',
            shiftId,
        ] as const,
}

export function useShiftTaskGroups(
    shiftId: string,
) {
    return useQuery({
        queryKey:
            shiftTaskGroupKeys.shift(
                shiftId,
            ),
        queryFn:
            () =>
                getShiftTaskGroups(
                    shiftId,
                ),
        enabled:
            Boolean(
                shiftId,
            ),
    })
}

export function useAssignShiftTaskGroup(
    shiftId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            groupId: string,
        ) =>
            assignShiftTaskGroup(
                shiftId,
                groupId,
            ),

        onSuccess: async () => {
            await Promise.all([
                queryClient
                    .invalidateQueries({
                        queryKey:
                            shiftTaskGroupKeys.shift(
                                shiftId,
                            ),
                    }),
                queryClient
                    .invalidateQueries({
                        queryKey:
                            shiftTaskKeys.shift(
                                shiftId,
                            ),
                    }),
            ])
        },
    })
}

export function useUnassignShiftTaskGroup(
    shiftId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            groupId: string,
        ) =>
            unassignShiftTaskGroup(
                shiftId,
                groupId,
            ),

        onSuccess: async () => {
            await Promise.all([
                queryClient
                    .invalidateQueries({
                        queryKey:
                            shiftTaskGroupKeys.shift(
                                shiftId,
                            ),
                    }),
                queryClient
                    .invalidateQueries({
                        queryKey:
                            shiftTaskKeys.shift(
                                shiftId,
                            ),
                    }),
            ])
        },
    })
}
