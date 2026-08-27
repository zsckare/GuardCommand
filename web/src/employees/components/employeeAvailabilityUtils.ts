import type {
    EmployeeAvailabilityDay,
    EmployeeAvailabilityRule,
} from '../types'

export const AVAILABILITY_DAYS: Array<{
    value: EmployeeAvailabilityDay
    label: string
    shortLabel: string
}> = [
    { value: 'MONDAY', label: 'Monday', shortLabel: 'Mon' },
    { value: 'TUESDAY', label: 'Tuesday', shortLabel: 'Tue' },
    { value: 'WEDNESDAY', label: 'Wednesday', shortLabel: 'Wed' },
    { value: 'THURSDAY', label: 'Thursday', shortLabel: 'Thu' },
    { value: 'FRIDAY', label: 'Friday', shortLabel: 'Fri' },
    { value: 'SATURDAY', label: 'Saturday', shortLabel: 'Sat' },
    { value: 'SUNDAY', label: 'Sunday', shortLabel: 'Sun' },
]

export function rulesForDay(
    rules: EmployeeAvailabilityRule[],
    day: EmployeeAvailabilityDay,
) {
    return rules
        .filter((rule) => rule.dayOfWeek === day)
        .sort((a, b) =>
            a.startTime.localeCompare(b.startTime),
        )
}

export function formatTime(value: string): string {
    const [hours = '0', minutes = '0'] =
        value.split(':')

    const date = new Date()
    date.setHours(
        Number(hours),
        Number(minutes),
        0,
        0,
    )

    return new Intl.DateTimeFormat('en-US', {
        hour: 'numeric',
        minute: '2-digit',
    }).format(date)
}

export function formatAvailabilityDate(
    value: string,
): string {
    const date = new Date(`${value}T12:00:00`)

    return new Intl.DateTimeFormat('en-US', {
        weekday: 'short',
        month: 'short',
        day: 'numeric',
        year: 'numeric',
    }).format(date)
}

export function toLocalDateString(
    date: Date,
): string {
    const year = date.getFullYear()
    const month = String(
        date.getMonth() + 1,
    ).padStart(2, '0')
    const day = String(
        date.getDate(),
    ).padStart(2, '0')

    return `${year}-${month}-${day}`
}

export function availabilityRange(
    daysAhead: number,
) {
    const from = new Date()
    from.setHours(12, 0, 0, 0)

    const to = new Date(from)
    to.setDate(to.getDate() + daysAhead)

    return {
        from: toLocalDateString(from),
        to: toLocalDateString(to),
    }
}
