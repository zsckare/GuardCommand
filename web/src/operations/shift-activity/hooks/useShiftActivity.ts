import { useQuery } from '@tanstack/react-query'
import {
    getShiftActivity,
    getShiftActivityDetail,
} from '../api/shiftActivityApi'
import type { ShiftActivityFilters } from '../types'

export const shiftActivityKeys = {
    all: ['operations', 'shift-activity'] as const,
    list: (filters: ShiftActivityFilters) =>
        [...shiftActivityKeys.all, 'list', filters] as const,
    detail: (shiftId: string) =>
        [...shiftActivityKeys.all, 'detail', shiftId] as const,
}

/** Keeps server-state and pagination caching inside TanStack Query. */
export function useShiftActivity(filters: ShiftActivityFilters) {
    return useQuery({
        queryKey: shiftActivityKeys.list(filters),
        queryFn: () => getShiftActivity(filters),
    })
}


/** Loads one Shift Activity detail only when a Shift id is available. */
export function useShiftActivityDetail(shiftId: string) {
    return useQuery({
        queryKey: shiftActivityKeys.detail(shiftId),
        queryFn: () => getShiftActivityDetail(shiftId),
        enabled: Boolean(shiftId),
    })
}
