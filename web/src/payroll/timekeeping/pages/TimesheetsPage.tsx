import {
    useMemo,
    useState,
    type ReactNode,
} from 'react'

import { ApiError } from '../../../api/apiError'
import {
    useAuth,
} from '../../../auth/hooks/useAuth'
import {
    useBranches,
} from '../../../branches/hooks/useBranches'

import {
    DatePicker,
} from '../../../components/ui/DatePicker'

import {
    useTimekeeping,
} from '../hooks/useTimekeeping'

import type {
    TimekeepingBillingStatus,
    TimekeepingReviewStatus,
    TimekeepingShiftRow,
} from '../types'
import { AdjustTimeModal } from './components/AdjustTimeModal'

type AdjustmentTarget = {
    shift: TimekeepingShiftRow
    mode:
        | 'PAYROLL'
        | 'BILLING'
}

export function TimesheetsPage() {
    const {
        hasPermission,
    } = useAuth()

    const canAdjustPayroll =
        hasPermission(
            'payroll.timekeeping.update',
        )

    const canAdjustBilling =
        hasPermission(
            'billing.timekeeping.update',
        )

    const currentWeek =
        useMemo(
            () => getCurrentWeek(),
            [],
        )

    const [
        from,
        setFrom,
    ] = useState(
        currentWeek.from,
    )

    const [
        to,
        setTo,
    ] = useState(
        currentWeek.to,
    )

    const [
        branchId,
        setBranchId,
    ] = useState('')

    const [
        exceptionsOnly,
        setExceptionsOnly,
    ] = useState(false)

    const [
        adjustment,
        setAdjustment,
    ] =
        useState<AdjustmentTarget | null>(
            null,
        )

    const branchesQuery =
        useBranches()

    const timekeepingQuery =
        useTimekeeping({
            from,
            to,
            branchId:
                branchId || undefined,
        })

    const data =
        timekeepingQuery.data

    const visibleRows =
        useMemo(
            () =>
                exceptionsOnly
                    ? (data?.shifts ?? []).filter(
                        (row) =>
                            row.exceptions.length > 0,
                    )
                    : (data?.shifts ?? []),
            [
                data?.shifts,
                exceptionsOnly,
            ],
        )

    return (
        <section className="mx-auto max-w-[1600px] space-y-6">
            <header>
                <h1 className="text-2xl font-semibold text-gray-900">
                    Timesheets
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Review Scheduled, Actual Attendance, Payroll, and Billing time for each Shift.
                </p>
            </header>

            <FiltersCard
                from={from}
                to={to}
                branchId={branchId}
                branches={
                    branchesQuery.data ?? []
                }
                onFromChange={
                    setFrom
                }
                onToChange={
                    setTo
                }
                onBranchChange={
                    setBranchId
                }
                exceptionsOnly={
                    exceptionsOnly
                }
                onExceptionsOnlyChange={
                    setExceptionsOnly
                }
                onCurrentWeek={() => {
                    const week =
                        getCurrentWeek()

                    setFrom(
                        week.from,
                    )

                    setTo(
                        week.to,
                    )
                }}
            />

            {data && (
                <SummaryCards
                    summary={
                        data.summary
                    }
                />
            )}

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-2 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Time records
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            {formatDateRange(
                                from,
                                to,
                            )}
                        </p>
                    </div>

                    {data && (
                        <p className="text-xs text-gray-500">
                            Updated{' '}
                            {formatUpdatedAt(
                                data.generatedAtUtc,
                            )}
                        </p>
                    )}
                </div>

                {timekeepingQuery.isLoading && (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">
                        Loading timesheets...
                    </div>
                )}

                {timekeepingQuery.isError && (
                    <ErrorState
                        error={
                            timekeepingQuery.error
                        }
                        onRetry={() => {
                            void timekeepingQuery.refetch()
                        }}
                    />
                )}

                {!timekeepingQuery.isLoading &&
                    !timekeepingQuery.isError &&
                    data &&
                    visibleRows.length === 0 && (
                        <div className="px-6 py-16 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                No time records
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                {exceptionsOnly
                                    ? 'No timekeeping exceptions were found for this period.'
                                    : 'No published assigned Shifts were found for this period.'}
                            </p>
                        </div>
                    )}

                {!timekeepingQuery.isLoading &&
                    !timekeepingQuery.isError &&
                    data &&
                    visibleRows.length > 0 && (
                        <TimesheetTable
                            rows={
                                visibleRows
                            }
                            canAdjustPayroll={
                                canAdjustPayroll
                            }
                            canAdjustBilling={
                                canAdjustBilling
                            }
                            onAdjust={
                                setAdjustment
                            }
                        />
                    )}
            </div>

            {adjustment && (
                <AdjustTimeModal
                    key={`${adjustment.shift.shiftId}-${adjustment.shift.version}-${adjustment.mode}`}
                    shift={
                        adjustment.shift
                    }
                    mode={
                        adjustment.mode
                    }
                    onClose={() =>
                        setAdjustment(
                            null,
                        )
                    }
                    onSaved={() => {
                        setAdjustment(
                            null,
                        )

                        void timekeepingQuery.refetch()
                    }}
                />
            )}
        </section>
    )
}

function FiltersCard({
    from,
    to,
    branchId,
    branches,
    onFromChange,
    onToChange,
    onBranchChange,
    exceptionsOnly,
    onExceptionsOnlyChange,
    onCurrentWeek,
}: {
    from: string
    to: string
    branchId: string
    branches: Array<{
        id: string
        name: string
    }>
    onFromChange:
        (value: string) => void
    onToChange:
        (value: string) => void
    onBranchChange:
        (value: string) => void
    exceptionsOnly: boolean
    onExceptionsOnlyChange:
        (value: boolean) => void
    onCurrentWeek:
        () => void
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
            <div className="grid gap-4 md:grid-cols-5">
                <FilterField
                    label="From"
                >
                    <DatePicker
                        value={from}
                        max={to}
                        onChange={
                            onFromChange
                        }
                        ariaLabel="Timesheet start date"
                    />
                </FilterField>

                <FilterField
                    label="To"
                >
                    <DatePicker
                        value={to}
                        min={from}
                        onChange={
                            onToChange
                        }
                        ariaLabel="Timesheet end date"
                    />
                </FilterField>

                <FilterField
                    label="Branch"
                >
                    <select
                        value={
                            branchId
                        }
                        onChange={(
                            event,
                        ) =>
                            onBranchChange(
                                event.target.value,
                            )
                        }
                        className={
                            inputClasses
                        }
                    >
                        <option value="">
                            All accessible Branches
                        </option>

                        {branches.map(
                            (branch) => (
                                <option
                                    key={
                                        branch.id
                                    }
                                    value={
                                        branch.id
                                    }
                                >
                                    {
                                        branch.name
                                    }
                                </option>
                            ),
                        )}
                    </select>
                </FilterField>

                <div className="flex items-end">
                    <label className="flex h-10 w-full cursor-pointer items-center gap-2 rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs">
                        <input
                            type="checkbox"
                            checked={
                                exceptionsOnly
                            }
                            onChange={(
                                event,
                            ) =>
                                onExceptionsOnlyChange(
                                    event.target.checked,
                                )
                            }
                            className="size-4 rounded border-gray-300"
                        />
                        Exceptions only
                    </label>
                </div>

                <div className="flex items-end">
                    <button
                        type="button"
                        onClick={
                            onCurrentWeek
                        }
                        className="h-10 w-full rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Current week
                    </button>
                </div>
            </div>
        </div>
    )
}

function FilterField({
    label,
    children,
}: {
    label: string
    children: ReactNode
}) {
    return (
        <label className="block">
            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                {label}
            </span>

            {children}
        </label>
    )
}

function SummaryCards({
    summary,
}: {
    summary: {
        shifts: number
        scheduledMinutes: number
        actualMinutes: number
        payrollMinutes: number
        billingMinutes: number
        missingAttendance: number
        payrollPending: number
        adjusted: number
        billingPending: number
        billingAdjusted: number
        exceptionShifts: number
        blockingPayrollExceptions: number
        blockingBillingExceptions: number
    }
}) {
    /*
     * Only unresolved records should contribute to the attention count.
     *
     * Adjusted records have already been reviewed, so they are intentionally
     * excluded here.
     */
    const needsAttention =
        summary.exceptionShifts

    const cards = [
        {
            label: 'Shifts',
            value:
                String(
                    summary.shifts,
                ),
        },
        {
            label: 'Scheduled',
            value:
                formatMinutes(
                    summary.scheduledMinutes,
                ),
        },
        {
            label: 'Actual',
            value:
                formatMinutes(
                    summary.actualMinutes,
                ),
        },
        {
            label: 'Payroll',
            value:
                formatMinutes(
                    summary.payrollMinutes,
                ),
        },
        {
            label: 'Billing',
            value:
                formatMinutes(
                    summary.billingMinutes,
                ),
        },
        {
            label: 'Needs attention',
            value:
                String(
                    needsAttention,
                ),
            attention:
                needsAttention > 0,
        },
    ]

    return (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-6">
            {cards.map(
                (card) => (
                    <div
                        key={
                            card.label
                        }
                        className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs"
                    >
                        <p className="text-sm font-medium text-gray-500">
                            {
                                card.label
                            }
                        </p>

                        <p
                            className={[
                                'mt-2 text-2xl font-semibold',
                                card.attention
                                    ? 'text-amber-700'
                                    : 'text-gray-900',
                            ].join(
                                ' ',
                            )}
                        >
                            {
                                card.value
                            }
                        </p>
                    </div>
                ),
            )}
        </div>
    )
}

function TimesheetTable({
    rows,
    canAdjustPayroll,
    canAdjustBilling,
    onAdjust,
}: {
    rows: TimekeepingShiftRow[]
    canAdjustPayroll: boolean
    canAdjustBilling: boolean
    onAdjust:
        (target: AdjustmentTarget) => void
}) {
    const showActions =
        canAdjustPayroll ||
        canAdjustBilling

    return (
        <div className="overflow-x-auto">
            {/*
             * The table has a controlled minimum width instead of allowing
             * individual cells to continually expand it.
             *
             * On smaller screens horizontal scrolling remains available, while
             * the Actions column stays pinned to the right.
             */}
            <table className="w-full min-w-[1180px] table-fixed divide-y divide-gray-200">
                <colgroup>
                    <col className="w-[145px]" />
                    <col className="w-[175px]" />
                    <col className="w-[120px]" />
                    <col className="w-[120px]" />
                    <col className="w-[150px]" />
                    <col className="w-[150px]" />
                    <col className="w-[150px]" />

                    {showActions && (
                        <col className="w-[145px]" />
                    )}
                </colgroup>

                <thead className="bg-gray-50">
                    <tr>
                        <TableHeader>
                            Employee
                        </TableHeader>

                        <TableHeader>
                            Assignment
                        </TableHeader>

                        <TableHeader>
                            Scheduled
                        </TableHeader>

                        <TableHeader>
                            Actual
                        </TableHeader>

                        <TableHeader>
                            Payroll
                        </TableHeader>

                        <TableHeader>
                            Billing
                        </TableHeader>

                        <TableHeader>
                            Status
                        </TableHeader>

                        {showActions && (
                            <StickyActionHeader>
                                Actions
                            </StickyActionHeader>
                        )}
                    </tr>
                </thead>

                <tbody className="divide-y divide-gray-200 bg-white">
                    {rows.map(
                        (row) => (
                            <TimesheetRow
                                key={
                                    row.shiftId
                                }
                                row={
                                    row
                                }
                                canAdjustPayroll={
                                    canAdjustPayroll
                                }
                                canAdjustBilling={
                                    canAdjustBilling
                                }
                                onAdjust={
                                    onAdjust
                                }
                            />
                        ),
                    )}
                </tbody>
            </table>
        </div>
    )
}

function TimesheetRow({
    row,
    canAdjustPayroll,
    canAdjustBilling,
    onAdjust,
}: {
    row: TimekeepingShiftRow
    canAdjustPayroll: boolean
    canAdjustBilling: boolean
    onAdjust:
        (target: AdjustmentTarget) => void
}) {
    const attendanceComplete =
        row.actualClockInUtc !=
        null &&
        row.actualClockOutUtc !=
        null

    const showActions =
        canAdjustPayroll ||
        canAdjustBilling

    return (
        <tr className="align-top">
            <TableCell>
                <div className="min-w-0">
                    <p className="truncate font-semibold text-gray-900">
                        {
                            row.employeeName
                        }
                    </p>

                    <p className="mt-1 truncate text-xs text-gray-500">
                        #
                        {
                            row.employeeNumber
                        }
                    </p>
                </div>
            </TableCell>

            <TableCell>
                <div className="min-w-0">
                    <p className="truncate font-medium text-gray-900">
                        {
                            row.clientName
                        }
                    </p>

                    <p
                        className="mt-1 truncate text-xs text-gray-500"
                        title={
                            row.locationName
                        }
                    >
                        {
                            row.locationName
                        }
                    </p>
                </div>
            </TableCell>

            <TimeCell
                start={
                    row.scheduledStartLocalDateTime
                }
                end={
                    row.scheduledEndLocalDateTime
                }
                minutes={
                    row.scheduledMinutes
                }
                utc={false}
            />

            <TimeCell
                start={
                    row.actualClockInUtc
                }
                end={
                    row.actualClockOutUtc
                }
                minutes={
                    row.actualMinutes
                }
                utc
                timeZone={
                    row.locationTimeZone
                }
            />

            <FinancialTimeCell
                start={
                    row.payrollClockInUtc
                }
                end={
                    row.payrollClockOutUtc
                }
                minutes={
                    row.payrollMinutes
                }
                difference={
                    row.payrollVsActualMinutes
                }
                badge={
                    <PayrollStatusBadge
                        status={
                            row.reviewStatus
                        }
                    />
                }
                timeZone={
                    row.locationTimeZone
                }
            />

            <FinancialTimeCell
                start={
                    row.billingClockInUtc
                }
                end={
                    row.billingClockOutUtc
                }
                minutes={
                    row.billingMinutes
                }
                difference={
                    row.billingVsActualMinutes
                }
                badge={
                    <BillingStatusBadge
                        status={
                            row.billingStatus
                        }
                    />
                }
                timeZone={
                    row.locationTimeZone
                }
            />

            <TableCell>
                <div className="flex flex-col items-start gap-2">
                    <PayrollStatusBadge
                        status={
                            row.reviewStatus
                        }
                    />

                    <BillingStatusBadge
                        status={
                            row.billingStatus
                        }
                    />

                    {row.exceptions.map(
                        (exception) => (
                            <ExceptionBadge
                                key={
                                    exception.code
                                }
                                label={
                                    exception.label
                                }
                                severity={
                                    exception.severity
                                }
                            />
                        ),
                    )}
                </div>
            </TableCell>

            {showActions && (
                <StickyActionCell>
                    <div className="flex flex-col gap-2">
                        {canAdjustPayroll && (
                            <button
                                type="button"
                                disabled={
                                    !attendanceComplete
                                }
                                onClick={() =>
                                    onAdjust({
                                        shift:
                                            row,
                                        mode:
                                            'PAYROLL',
                                    })
                                }
                                title={
                                    attendanceComplete
                                        ? 'Adjust Payroll time'
                                        : 'Complete Attendance before adjusting Payroll'
                                }
                                className="w-full whitespace-nowrap rounded-md border border-gray-300 bg-white px-3 py-2 text-xs font-semibold text-gray-700 shadow-xs transition hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-40"
                            >
                                Adjust Payroll
                            </button>
                        )}

                        {canAdjustBilling && (
                            <button
                                type="button"
                                disabled={
                                    !attendanceComplete
                                }
                                onClick={() =>
                                    onAdjust({
                                        shift:
                                            row,
                                        mode:
                                            'BILLING',
                                    })
                                }
                                title={
                                    attendanceComplete
                                        ? 'Adjust Billing time'
                                        : 'Complete Attendance before adjusting Billing'
                                }
                                className="w-full whitespace-nowrap rounded-md border border-gray-300 bg-white px-3 py-2 text-xs font-semibold text-gray-700 shadow-xs transition hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-40"
                            >
                                Adjust Billing
                            </button>
                        )}
                    </div>
                </StickyActionCell>
            )}
        </tr>
    )
}

function FinancialTimeCell({
    start,
    end,
    minutes,
    difference,
    badge,
    timeZone,
}: {
    start: string | null
    end: string | null
    minutes: number | null
    difference: number | null
    badge: ReactNode
    timeZone: string | null
}) {
    return (
        <TableCell>
            <div className="min-w-0">
                <TimeDisplay
                    start={
                        start
                    }
                    end={
                        end
                    }
                    minutes={
                        minutes
                    }
                    utc
                    timeZone={
                        timeZone
                    }
                />

                <div className="mt-2">
                    {badge}
                </div>

                {difference != null && (
                    <p className="mt-1 text-xs text-gray-500">
                        vs Actual:{' '}
                        <span
                            className={
                                difference === 0
                                    ? 'text-gray-600'
                                    : 'font-semibold text-amber-700'
                            }
                        >
                            {formatSignedMinutes(
                                difference,
                            )}
                        </span>
                    </p>
                )}
            </div>
        </TableCell>
    )
}

function TimeCell({
    start,
    end,
    minutes,
    utc,
    timeZone = null,
}: {
    start: string | null
    end: string | null
    minutes: number | null
    utc: boolean
    timeZone?: string | null
}) {
    return (
        <TableCell>
            <TimeDisplay
                start={
                    start
                }
                end={
                    end
                }
                minutes={
                    minutes
                }
                utc={
                    utc
                }
                timeZone={
                    timeZone
                }
            />
        </TableCell>
    )
}

function TimeDisplay({
    start,
    end,
    minutes,
    utc,
    timeZone,
}: {
    start: string | null
    end: string | null
    minutes: number | null
    utc: boolean
    timeZone: string | null
}) {
    if (
        !start ||
        !end ||
        minutes == null
    ) {
        return (
            <span className="text-gray-400">
                —
            </span>
        )
    }

    return (
        <>
            <p className="whitespace-nowrap font-medium text-gray-900">
                {formatTime(
                    start,
                    utc,
                    timeZone,
                )}
                {' – '}
                {formatTime(
                    end,
                    utc,
                    timeZone,
                )}
            </p>

            <p className="mt-1 text-xs text-gray-500">
                {
                    formatMinutes(
                        minutes,
                    )
                }
            </p>
        </>
    )
}

function PayrollStatusBadge({
    status,
}: {
    status:
        TimekeepingReviewStatus
}) {
    const config =
        {
            MISSING_ATTENDANCE: {
                label:
                    'Payroll: Missing Attendance',
                classes:
                    'bg-red-50 text-red-700 ring-red-200',
            },
            PAYROLL_PENDING: {
                label:
                    'Payroll: Pending',
                classes:
                    'bg-amber-50 text-amber-700 ring-amber-200',
            },
            READY: {
                label:
                    'Payroll: Ready',
                classes:
                    'bg-green-50 text-green-700 ring-green-200',
            },
            ADJUSTED: {
                label:
                    'Payroll: Adjusted',
                classes:
                    'bg-blue-50 text-blue-700 ring-blue-200',
            },
        }[status]

    return (
        <StatusBadge
            label={
                config.label
            }
            classes={
                config.classes
            }
        />
    )
}

function BillingStatusBadge({
    status,
}: {
    status:
        TimekeepingBillingStatus
}) {
    const config =
        {
            PENDING: {
                label:
                    'Billing: Pending',
                classes:
                    'bg-amber-50 text-amber-700 ring-amber-200',
            },
            READY: {
                label:
                    'Billing: Ready',
                classes:
                    'bg-green-50 text-green-700 ring-green-200',
            },
            ADJUSTED: {
                label:
                    'Billing: Adjusted',
                classes:
                    'bg-blue-50 text-blue-700 ring-blue-200',
            },
        }[status]

    return (
        <StatusBadge
            label={
                config.label
            }
            classes={
                config.classes
            }
        />
    )
}

function ExceptionBadge({
    label,
    severity,
}: {
    label: string
    severity:
        | 'INFO'
        | 'WARNING'
        | 'CRITICAL'
}) {
    const classes =
        severity === 'CRITICAL'
            ? 'border-red-200 bg-red-50 text-red-700'
            : severity === 'WARNING'
                ? 'border-amber-200 bg-amber-50 text-amber-700'
                : 'border-blue-200 bg-blue-50 text-blue-700'

    return (
        <span
            className={`inline-flex rounded-full border px-2 py-1 text-[11px] font-semibold ${classes}`}
        >
            {label}
        </span>
    )
}

function StatusBadge({
    label,
    classes,
}: {
    label: string
    classes: string
}) {
    return (
        <span
            className={[
                'inline-flex max-w-full whitespace-nowrap rounded-full px-2 py-1 text-[11px] font-semibold ring-1 ring-inset',
                classes,
            ].join(
                ' ',
            )}
        >
            {label}
        </span>
    )
}

function TableHeader({
    children,
}: {
    children: ReactNode
}) {
    return (
        <th className="px-3 py-3 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
            {children}
        </th>
    )
}

/**
 * Header for the sticky Actions column.
 *
 * A slight left border makes it visually clear that this column remains fixed
 * while the rest of the table scrolls horizontally.
 */
function StickyActionHeader({
    children,
}: {
    children: ReactNode
}) {
    return (
        <th className="sticky right-0 z-20 border-l border-gray-200 bg-gray-50 px-3 py-3 text-left text-xs font-semibold uppercase tracking-wide text-gray-500 shadow-[-4px_0_8px_-6px_rgba(0,0,0,0.20)]">
            {children}
        </th>
    )
}

function TableCell({
    children,
}: {
    children: ReactNode
}) {
    return (
        <td className="px-3 py-4 text-sm text-gray-600">
            {children}
        </td>
    )
}

/**
 * Sticky cell used by the Timekeeping actions.
 *
 * Keeping the cell background opaque prevents content from other columns from
 * showing through while horizontally scrolling the table.
 */
function StickyActionCell({
    children,
}: {
    children: ReactNode
}) {
    return (
        <td className="sticky right-0 z-10 border-l border-gray-200 bg-white px-3 py-4 text-sm text-gray-600 shadow-[-4px_0_8px_-6px_rgba(0,0,0,0.20)]">
            {children}
        </td>
    )
}

function ErrorState({
    error,
    onRetry,
}: {
    error: unknown
    onRetry: () => void
}) {
    return (
        <div className="px-6 py-16 text-center">
            <p className="text-sm font-semibold text-gray-900">
                Unable to load timesheets
            </p>

            <p className="mt-1 text-sm text-gray-500">
                {error instanceof
                    ApiError
                    ? error.message
                    : 'An unexpected error occurred.'}
            </p>

            <button
                type="button"
                onClick={
                    onRetry
                }
                className="mt-5 h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
            >
                Try again
            </button>
        </div>
    )
}

function getCurrentWeek(): {
    from: string
    to: string
} {
    const today =
        new Date()

    const day =
        today.getDay()

    const mondayOffset =
        day === 0
            ? -6
            : 1 - day

    const monday =
        new Date(
            today.getFullYear(),
            today.getMonth(),
            today.getDate() +
                mondayOffset,
        )

    const sunday =
        new Date(
            monday.getFullYear(),
            monday.getMonth(),
            monday.getDate() + 6,
        )

    return {
        from:
            toLocalDateInput(
                monday,
            ),
        to:
            toLocalDateInput(
                sunday,
            ),
    }
}

function toLocalDateInput(
    date: Date,
): string {
    const year =
        date.getFullYear()

    const month =
        String(
            date.getMonth() + 1,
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

function formatMinutes(
    minutes: number,
): string {
    return `${(
        minutes / 60
    ).toFixed(2)} h`
}

function formatSignedMinutes(
    minutes: number,
): string {
    if (minutes === 0) {
        return '0 min'
    }

    return `${minutes > 0 ? '+' : ''}${minutes} min`
}

function formatTime(
    value: string,
    utc: boolean,
    timeZone:
        | string
        | null = null,
): string {
    if (!utc) {
        const time =
            value.split(
                'T',
            )[1]

        return time
            ?.slice(
                0,
                5,
            ) ?? value
    }

    return new Intl.DateTimeFormat(
        'en-US',
        {
            hour:
                'numeric',
            minute:
                '2-digit',
            ...(timeZone
                ? {
                    timeZone,
                }
                : {}),
        },
    ).format(
        new Date(value),
    )
}

function formatDateRange(
    from: string,
    to: string,
): string {
    return `${formatLocalDate(from)} – ${formatLocalDate(to)}`
}

function formatLocalDate(
    value: string,
): string {
    const [
        year,
        month,
        day,
    ] =
        value
            .split('-')
            .map(Number)

    return new Intl.DateTimeFormat(
        'en-US',
        {
            month: 'short',
            day: 'numeric',
            year: 'numeric',
        },
    ).format(
        new Date(
            year,
            month - 1,
            day,
        ),
    )
}

function formatUpdatedAt(
    value: string,
): string {
    return new Intl.DateTimeFormat(
        'en-US',
        {
            hour: 'numeric',
            minute: '2-digit',
        },
    ).format(
        new Date(value),
    )
}

const inputClasses = [
    'h-10 w-full rounded-lg',
    'border border-gray-300',
    'bg-white px-3',
    'text-sm text-gray-700',
    'shadow-xs outline-none',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
].join(' ')