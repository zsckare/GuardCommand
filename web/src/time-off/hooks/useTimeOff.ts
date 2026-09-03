import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { timeOffApi } from '../api/timeOffApi'
import type {
    CreateTimeOffRequest,
    ReviewTimeOffRequest,
    TimeOffFilters,
    UpdateTimeOffRequest,
} from '../types'

export const timeOffKeys = {
    all: ['time-off'] as const,
    list: (filters: TimeOffFilters) => [...timeOffKeys.all, 'list', filters] as const,
}

export function useTimeOff(filters: TimeOffFilters = {}) {
    return useQuery({
        queryKey: timeOffKeys.list(filters),
        queryFn: () => timeOffApi.list(filters),
    })
}

export function useCreateTimeOff() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (request: CreateTimeOffRequest) => timeOffApi.create(request),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: timeOffKeys.all }),
    })
}

export function useUpdateTimeOff() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: ({ id, request }: { id: string; request: UpdateTimeOffRequest }) =>
            timeOffApi.update(id, request),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: timeOffKeys.all }),
    })
}

export function useReviewTimeOff(
    action: 'approve' | 'deny' | 'cancel',
) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: ({ id, request }: { id: string; request: ReviewTimeOffRequest }) =>
            timeOffApi[action](id, request),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: timeOffKeys.all }),
    })
}
