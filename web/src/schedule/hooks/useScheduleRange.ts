import {
    useMemo,
} from 'react'

import type {
    ScheduleViewMode,
} from '../types'

import {
    resolveScheduleRange,
} from '../utils/scheduleRange'

export function useScheduleRange({
    selectedDate,
    viewMode,
    weekStartDay,
}: {
    selectedDate: Date
    viewMode: ScheduleViewMode
    weekStartDay: string
}) {

    return useMemo(
        () =>
            resolveScheduleRange({
                selectedDate,
                viewMode,
                weekStartDay,
            }),
        [
            selectedDate,
            viewMode,
            weekStartDay,
        ],
    )
}