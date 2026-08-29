import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createShiftTask,
    deleteShiftTask,
    getShiftTasks,
    updateShiftTask,
    type ShiftTaskInput,
} from '../api/shiftTasks'

export const shiftTaskKeys = {
    all:
        [
            'shift-tasks',
        ] as const,

    shift: (
        shiftId: string,
    ) =>
        [
            ...shiftTaskKeys.all,
            'shift',
            shiftId,
        ] as const,
}

export function useShiftTasks(
    shiftId: string,
) {
    return useQuery({
        queryKey:
            shiftTaskKeys.shift(
                shiftId,
            ),

        queryFn:
            () =>
                getShiftTasks(
                    shiftId,
                ),

        enabled:
            Boolean(
                shiftId,
            ),
    })
}

export function useCreateShiftTask(
    shiftId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            input:
                ShiftTaskInput,
        ) =>
            createShiftTask(
                shiftId,
                input,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftTaskKeys.shift(
                            shiftId,
                        ),
                })
        },
    })
}

export function useUpdateShiftTask(
    shiftId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            taskId,
            input,
        }: {
            taskId: string
            input:
                ShiftTaskInput
        }) =>
            updateShiftTask(
                shiftId,
                taskId,
                input,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftTaskKeys.shift(
                            shiftId,
                        ),
                })
        },
    })
}

export function useDeleteShiftTask(
    shiftId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            taskId: string,
        ) =>
            deleteShiftTask(
                shiftId,
                taskId,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftTaskKeys.shift(
                            shiftId,
                        ),
                })
        },
    })
}
