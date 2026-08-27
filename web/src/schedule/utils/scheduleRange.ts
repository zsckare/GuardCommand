// src/schedule/utils/scheduleRange.ts

import type {
    ScheduleViewMode,
} from '../types'

export type ScheduleDateRange = {
    start: Date
    end: Date
}

export function resolveScheduleRange({
    selectedDate,
    viewMode,
    weekStartDay,
}: {
    selectedDate: Date
    viewMode: ScheduleViewMode
    weekStartDay: string
}): ScheduleDateRange {

    if (viewMode === 'day') {
        return resolveDayRange(
            selectedDate,
        )
    }

    return resolveWeekRange(
        selectedDate,
        weekStartDay,
    )
}

function resolveWeekRange(
    selectedDate: Date,
    weekStartDay: string,
): ScheduleDateRange {

    const targetDay =
        WEEK_DAYS[
            weekStartDay.toUpperCase()
        ]

    if (targetDay === undefined) {
        throw new Error(
            `Invalid week start day: ${weekStartDay}`,
        )
    }

    const start =
        new Date(
            selectedDate.getFullYear(),
            selectedDate.getMonth(),
            selectedDate.getDate(),
        )

    const difference =
        (
            start.getDay() -
            targetDay +
            7
        ) % 7

    start.setDate(
        start.getDate() -
            difference,
    )

    const end =
        new Date(
            start,
        )

    end.setDate(
        end.getDate() +
            7,
    )

    return {
        start,
        end,
    }
}

function resolveDayRange(
    selectedDate: Date,
): ScheduleDateRange {

    const start =
        new Date(
            selectedDate.getFullYear(),
            selectedDate.getMonth(),
            selectedDate.getDate(),
        )

    const end =
        new Date(
            start,
        )

    end.setDate(
        end.getDate() +
            1,
    )

    return {
        start,
        end,
    }
}

const WEEK_DAYS:
    Record<string, number> = {
    SUNDAY: 0,
    MONDAY: 1,
    TUESDAY: 2,
    WEDNESDAY: 3,
    THURSDAY: 4,
    FRIDAY: 5,
    SATURDAY: 6,
}