import type {
    Employee,
} from '../../employees/types'

import type {
    Shift,
} from '../types'

type ScheduleGridProps = {
    rangeStart: Date

    employees: Employee[]

    shifts: Shift[]

    employeeFilterId:
        string | null
}

export function ScheduleGrid({
    rangeStart,
    employees,
    shifts,
    employeeFilterId,
}: ScheduleGridProps) {

    const days =
        buildWeekDays(
            rangeStart,
        )

    const visibleEmployees =
        employees
            .filter(
                (employee) =>
                    employee.status ===
                    'ACTIVE',
            )
            .filter(
                (employee) =>
                    !employeeFilterId ||
                    employee.id ===
                        employeeFilterId,
            )
            .sort(
                (a, b) =>
                    employeeName(a)
                        .localeCompare(
                            employeeName(b),
                        ),
            )

    const openShifts =
        shifts.filter(
            (shift) =>
                shift.employeeId ==
                    null &&
                shift.lifecycleStatus ===
                    'ACTIVE',
        )

    return (
        <div className="overflow-x-auto">

            <div className="min-w-[1100px]">

                {/* Header */}

                <div className="grid grid-cols-[220px_repeat(7,minmax(125px,1fr))] border-b border-gray-200 bg-gray-50">

                    <div className="border-r border-gray-200 px-4 py-3">
                        <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Employee
                        </span>
                    </div>

                    {days.map(
                        (day) => (

                            <div
                                key={
                                    toDateKey(
                                        day,
                                    )
                                }
                                className="border-r border-gray-200 px-3 py-3 text-center last:border-r-0"
                            >
                                <div className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                                    {new Intl.DateTimeFormat(
                                        'en-US',
                                        {
                                            weekday:
                                                'short',
                                        },
                                    ).format(
                                        day,
                                    )}
                                </div>

                                <div className="mt-1 text-sm font-semibold text-gray-900">
                                    {new Intl.DateTimeFormat(
                                        'en-US',
                                        {
                                            month:
                                                'short',

                                            day:
                                                'numeric',
                                        },
                                    ).format(
                                        day,
                                    )}
                                </div>
                            </div>

                        ),
                    )}

                </div>

                {/* Open Shifts */}

                <ScheduleRow
                    title="Open Shifts"
                    subtitle="Unassigned"
                    days={days}
                    shifts={openShifts}
                />

                {/* Employees */}

                {visibleEmployees.map(
                    (employee) => {

                        const employeeShifts =
                            shifts.filter(
                                (shift) =>
                                    shift.employeeId ===
                                        employee.id &&
                                    shift.lifecycleStatus ===
                                        'ACTIVE',
                            )

                        return (
                            <ScheduleRow
                                key={
                                    employee.id
                                }
                                title={
                                    employeeName(
                                        employee,
                                    )
                                }
                                subtitle={
                                    employee.employeeNumber
                                }
                                days={
                                    days
                                }
                                shifts={
                                    employeeShifts
                                }
                            />
                        )
                    },
                )}

            </div>

        </div>
    )
}

function ScheduleRow({
    title,
    subtitle,
    days,
    shifts,
}: {
    title: string
    subtitle: string

    days: Date[]

    shifts: Shift[]
}) {

    return (
        <div className="grid min-h-28 grid-cols-[220px_repeat(7,minmax(125px,1fr))] border-b border-gray-200">

            <div className="border-r border-gray-200 px-4 py-4">

                <p className="truncate text-sm font-semibold text-gray-900">
                    {title}
                </p>

                <p className="mt-1 truncate text-xs text-gray-500">
                    {subtitle}
                </p>

            </div>

            {days.map(
                (day) => {

                    const dayKey =
                        toDateKey(
                            day,
                        )

                    const dayShifts =
                        shifts.filter(
                            (shift) =>
                                shiftDateKey(
                                    shift.startLocalDateTime,
                                ) ===
                                dayKey,
                        )

                    return (
                        <div
                            key={
                                dayKey
                            }
                            className="min-w-0 border-r border-gray-200 p-2 last:border-r-0"
                        >

                            <div className="space-y-2">

                                {dayShifts.map(
                                    (shift) => (

                                        <ShiftCard
                                            key={
                                                shift.id
                                            }
                                            shift={
                                                shift
                                            }
                                        />

                                    ),
                                )}

                            </div>

                        </div>
                    )
                },
            )}

        </div>
    )
}

function ShiftCard({
    shift,
}: {
    shift: Shift
}) {

    return (
        <button
            type="button"
            className={[
                'w-full rounded-lg border px-2.5 py-2 text-left shadow-xs transition hover:bg-gray-50',

                shift.publicationStatus ===
                'PUBLISHED'
                    ? 'border-gray-300 bg-white'
                    : 'border-dashed border-gray-300 bg-gray-50',
            ].join(' ')}
        >

            <div className="text-xs font-semibold text-gray-900">

                {formatTime(
                    shift.startLocalDateTime,
                )}

                {' – '}

                {formatTime(
                    shift.endLocalDateTime,
                )}

            </div>

            {shift.breaks.length >
                0 && (

                <div className="mt-1 text-[11px] text-gray-500">

                    {shift.breaks.length}{' '}

                    {shift.breaks.length ===
                    1
                        ? 'break'
                        : 'breaks'}

                </div>

            )}

            {shift.publicationStatus ===
                'DRAFT' && (

                <div className="mt-1 text-[10px] font-semibold uppercase tracking-wide text-gray-500">
                    Draft
                </div>

            )}

        </button>
    )
}

function buildWeekDays(
    start: Date,
): Date[] {

    return Array.from(
        {
            length: 7,
        },

        (
            _,
            index,
        ) => {

            const day =
                new Date(
                    start,
                )

            day.setDate(
                day.getDate() +
                    index,
            )

            return day
        },
    )
}

function employeeName(
    employee: Employee,
): string {

    return [
        employee.firstName,
        employee.lastName,
    ]
        .filter(Boolean)
        .join(' ')
        .trim()
}

function toDateKey(
    date: Date,
): string {

    const year =
        date.getFullYear()

    const month =
        String(
            date.getMonth() +
                1,
        ).padStart(
            2,
            '0',
        )

    const day =
        String(
            date.getDate(),
        ).padStart(
            2,
            '0',
        )

    return `${year}-${month}-${day}`
}

function shiftDateKey(
    value: string,
): string {

    return value.substring(
        0,
        10,
    )
}

function formatTime(
    value: string,
): string {

    const time =
        value.split(
            'T',
        )[1]

    if (!time) {
        return value
    }

    return time.substring(
        0,
        5,
    )
}