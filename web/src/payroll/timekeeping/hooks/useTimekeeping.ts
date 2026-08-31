import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    correctBillingTime,
    correctPayrollTime,
    getTimekeeping,
} from '../api/timekeepingApi'

import type {
    CorrectBillingTimeRequest,
    CorrectPayrollTimeRequest,
    GetTimekeepingRequest,
} from '../types'

export const timekeepingKeys = {
    all: [
        'payroll',
        'timekeeping',
    ] as const,

    period: (
        request: GetTimekeepingRequest,
    ) => [
        ...timekeepingKeys.all,
        request.from,
        request.to,
        request.branchId ?? null,
    ] as const,
}

export function useTimekeeping(
    request: GetTimekeepingRequest,
) {
    return useQuery({
        queryKey:
            timekeepingKeys.period(
                request,
            ),
        queryFn: () =>
            getTimekeeping(
                request,
            ),
        enabled:
            Boolean(
                request.from &&
                request.to,
            ),
        refetchOnWindowFocus: true,
    })
}

type CorrectPayrollVariables = {
    shiftId: string
    request: CorrectPayrollTimeRequest
}

export function useCorrectPayrollTime() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            shiftId,
            request,
        }: CorrectPayrollVariables) =>
            correctPayrollTime(
                shiftId,
                request,
            ),

        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey:
                    timekeepingKeys.all,
            })
        },
    })
}

type CorrectBillingVariables = {
    shiftId: string
    request: CorrectBillingTimeRequest
}

export function useCorrectBillingTime() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            shiftId,
            request,
        }: CorrectBillingVariables) =>
            correctBillingTime(
                shiftId,
                request,
            ),

        onSuccess: async () => {
            await queryClient.invalidateQueries({
                queryKey:
                    timekeepingKeys.all,
            })
        },
    })
}
