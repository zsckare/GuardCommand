import { useQuery } from '@tanstack/react-query'
import {
    getShiftActivity,
    getShiftActivityDetail,
    getShiftActivityDar,
    getShiftActivityIncidents,
    getShiftActivityPatrols,
    getShiftActivityTasks,
} from '../api/shiftActivityApi'
import type { ShiftActivityFilters } from '../types'

export const shiftActivityKeys = {
    all: ['operations', 'shift-activity'] as const,
    list: (filters: ShiftActivityFilters) =>
        [...shiftActivityKeys.all, 'list', filters] as const,
    detail: (shiftId: string) =>
        [...shiftActivityKeys.all, 'detail', shiftId] as const,
    dar: (shiftId: string) =>
        [...shiftActivityKeys.all, 'detail', shiftId, 'dar'] as const,
    incidents: (shiftId: string) =>
        [...shiftActivityKeys.all, 'detail', shiftId, 'incidents'] as const,
    patrols: (shiftId: string) =>
        [...shiftActivityKeys.all, 'detail', shiftId, 'patrols'] as const,
    tasks: (shiftId: string) =>
        [...shiftActivityKeys.all, 'detail', shiftId, 'tasks'] as const,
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


/** Loads DAR only when the DAR tab is active. */
export function useShiftActivityDar(shiftId: string, enabled = true) {
    return useQuery({
        queryKey: shiftActivityKeys.dar(shiftId),
        queryFn: () => getShiftActivityDar(shiftId),
        enabled: Boolean(shiftId) && enabled,
    })
}


export function useShiftActivityIncidents(shiftId: string, enabled = true) {
    return useQuery({
        queryKey: shiftActivityKeys.incidents(shiftId),
        queryFn: () => getShiftActivityIncidents(shiftId),
        enabled: Boolean(shiftId) && enabled,
    })
}

export function useShiftActivityPatrols(shiftId: string, enabled = true) {
    return useQuery({
        queryKey: shiftActivityKeys.patrols(shiftId),
        queryFn: () => getShiftActivityPatrols(shiftId),
        enabled: Boolean(shiftId) && enabled,
    })
}

export function useShiftActivityTasks(shiftId: string, enabled = true) {
    return useQuery({
        queryKey: shiftActivityKeys.tasks(shiftId),
        queryFn: () => getShiftActivityTasks(shiftId),
        enabled: Boolean(shiftId) && enabled,
    })
}
