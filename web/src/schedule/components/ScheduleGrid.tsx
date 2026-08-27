import type {
    Employee,
} from '../../employees/types'

import type {
    Shift,
} from '../types'

export type ScheduleCreateShiftContext = {
    employeeId:
        string | null

    date: Date
}

type ScheduleGridProps = {
    rangeStart: Date

    employees: Employee[]

    shifts: Shift[]

    employeeFilterId:
        string | null

    onCreateShift: (
        context:
            ScheduleCreateShiftContext,
    ) => void

    onEditShift: (
        shift: Shift,
    ) => void
}

export function ScheduleGrid({
    rangeStart,
    employees,
    shifts,
    employeeFilterId,
    onCreateShift,
    onEditShift,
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
                    employeeId={
                        null
                    }
                    days={
                        days
                    }
                    shifts={
                        openShifts
                    }
                    onCreateShift={
                        onCreateShift
                    }
                    onEditShift={
                        onEditShift
                    }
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
                                employeeId={
                                    employee.id
                                }
                                days={
                                    days
                                }
                                shifts={
                                    employeeShifts
                                }
                                onCreateShift={
                                    onCreateShift
                                }
                                onEditShift={
                                    onEditShift
                                }
                            />
                        )
                    },
                )}

                {visibleEmployees.length ===
                    0 && (

                    <div className="border-b border-gray-200 px-6 py-10 text-center">

                        <p className="text-sm font-semibold text-gray-900">
                            No employees
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            There are no active
                            employees available for
                            this Branch.
                        </p>

                    </div>

                )}

            </div>

        </div>
    )
}

function ScheduleRow({
    title,
    subtitle,
    employeeId,
    days,
    shifts,
    onCreateShift,
    onEditShift,
}: {
    title: string

    subtitle: string

    employeeId:
        string | null

    days: Date[]

    shifts: Shift[]

    onCreateShift: (
        context:
            ScheduleCreateShiftContext,
    ) => void

    onEditShift: (
        shift: Shift,
    ) => void
}) {

    return (
        <div className="grid min-h-28 grid-cols-[220px_repeat(7,minmax(125px,1fr))] border-b border-gray-200">

            {/* Row label */}

            <div className="border-r border-gray-200 px-4 py-4">

                <p className="truncate text-sm font-semibold text-gray-900">
                    {title}
                </p>

                <p className="mt-1 truncate text-xs text-gray-500">
                    {subtitle}
                </p>

            </div>

            {/* Days */}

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
                            onDoubleClick={() =>
                                onCreateShift({
                                    employeeId,

                                    date:
                                        new Date(
                                            day,
                                        ),
                                })
                            }
                            title="Double-click to create a shift"
                            className={[
                                'group min-w-0 border-r border-gray-200 p-2 last:border-r-0',
                                'cursor-pointer transition-colors',
                                'hover:bg-gray-50/70',
                            ].join(
                                ' ',
                            )}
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
                                            onEditShift={
                                                onEditShift
                                            }
                                        />

                                    ),
                                )}

                            </div>

                            {dayShifts.length ===
                                0 && (

                                <div className="flex min-h-20 items-center justify-center opacity-0 transition-opacity group-hover:opacity-100">

                                    <span className="text-xs font-medium text-gray-400">
                                        Double-click to add
                                    </span>

                                </div>

                            )}

                        </div>
                    )
                },
            )}

        </div>
    )
}

function ShiftCard({
    shift,
    onEditShift,
}: {
    shift: Shift

    onEditShift: (
        shift: Shift,
    ) => void
}) {

    return (
        <button
            type="button"

            /*
             * A normal click opens the
             * existing Shift for editing.
             */
            onClick={(
                event,
            ) => {

                event.stopPropagation()

                onEditShift(
                    shift,
                )
            }}

            /*
             * Prevent a double-click on an
             * existing Shift from bubbling to
             * the cell and opening Create Shift.
             */
            onDoubleClick={(
                event,
            ) => {

                event.stopPropagation()
            }}

            className={[
                'w-full rounded-lg border px-2.5 py-2 text-left shadow-xs transition',

                'hover:border-gray-400 hover:bg-gray-50',

                'focus:outline-none focus:ring-2 focus:ring-gray-200',

                shift.publicationStatus ===
                'PUBLISHED'
                    ? 'border-gray-300 bg-white'
                    : 'border-dashed border-gray-300 bg-gray-50',
            ].join(
                ' ',
            )}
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
        .filter(
            Boolean,
        )
        .join(
            ' ',
        )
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