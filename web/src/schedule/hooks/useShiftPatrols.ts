import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    assignShiftPatrol,
    getShiftPatrols,
    unassignShiftPatrol,
    type AssignShiftPatrolInput,
} from '../api/shiftPatrols'

export const shiftPatrolKeys = {
    all:
        [
            'shift-patrols',
        ] as const,

    shift: (
        shiftId: string,
    ) =>
        [
            ...shiftPatrolKeys.all,
            'shift',
            shiftId,
        ] as const,
}

export function useShiftPatrols(
    shiftId: string,
) {
    return useQuery({
        queryKey:
            shiftPatrolKeys.shift(
                shiftId,
            ),
        queryFn:
            () =>
                getShiftPatrols(
                    shiftId,
                ),
        enabled:
            Boolean(
                shiftId,
            ),
    })
}

type AssignVariables = {
    templateId: string
    input:
        AssignShiftPatrolInput
}

export function useAssignShiftPatrol(
    shiftId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            templateId,
            input,
        }: AssignVariables) =>
            assignShiftPatrol(
                shiftId,
                templateId,
                input,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftPatrolKeys.shift(
                            shiftId,
                        ),
                })
        },
    })
}

export function useUnassignShiftPatrol(
    shiftId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            shiftPatrolId: string,
        ) =>
            unassignShiftPatrol(
                shiftId,
                shiftPatrolId,
            ),

        onSuccess: async () => {
            await queryClient
                .invalidateQueries({
                    queryKey:
                        shiftPatrolKeys.shift(
                            shiftId,
                        ),
                })
        },
    })
}
