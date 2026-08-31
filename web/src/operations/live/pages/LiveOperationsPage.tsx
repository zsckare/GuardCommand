import {
    useMemo,
    useState,
} from 'react'

import {
    useNavigate,
} from 'react-router-dom'

import {
    useBranches,
} from '../../../branches/hooks/useBranches'

import {
    useClients,
} from '../../../clients/hooks/useClients'

import {
    useLocations,
} from '../../../locations/hooks/useLocations'

import {
    useEmployees,
} from '../../../employees/hooks/useEmployees'

import {
    useAssignCoverageReplacement,
    useOpenCoverageCase,
    useOpenCoverageCases,
} from '../../coverage/hooks/useCoverage'

import type {
    CoverageCase,
} from '../../coverage/types'

import {
    useLiveOperations,
} from '../hooks/useLiveOperations'

import type {
    LiveAttendanceStatus,
    LiveOperationExceptionSeverity,
    LiveOperationShift,
    LiveShiftStatus,
} from '../types'

/**
 * Converts a Date into the yyyy-MM-dd format expected by
 * the Live Operations backend endpoint.
 */
function dateInputValue(
    date: Date,
): string {
    const year =
        date.getFullYear()

    const month =
        String(
            date.getMonth() + 1,
        ).padStart(2, '0')

    const day =
        String(
            date.getDate(),
        ).padStart(2, '0')

    return `${year}-${month}-${day}`
}

/**
 * Formats a local scheduled datetime.
 *
 * Scheduled shift times intentionally do not contain a timezone because
 * they represent the Location's local operational time.
 */
function formatLocalTime(
    value: string,
): string {
    const date =
        new Date(value)

    if (Number.isNaN(date.getTime())) {
        return value
    }

    return new Intl.DateTimeFormat(
        'en-US',
        {
            hour: 'numeric',
            minute: '2-digit',
        },
    ).format(date)
}

/**
 * Formats a UTC operational timestamp such as Clock In or Clock Out.
 */
function formatUtcTime(
    value: string | null,
): string {
    if (!value) {
        return '—'
    }

    const date =
        new Date(value)

    if (Number.isNaN(date.getTime())) {
        return value
    }

    return new Intl.DateTimeFormat(
        'en-US',
        {
            hour: 'numeric',
            minute: '2-digit',
        },
    ).format(date)
}

/**
 * Converts enum-style values into user-friendly labels.
 *
 * Example:
 * MISSING_CLOCK_IN -> Missing Clock In
 */
function enumLabel(
    value: string,
): string {
    return value
        .toLowerCase()
        .split('_')
        .map(
            (part) =>
                part.charAt(0).toUpperCase() +
                part.slice(1),
        )
        .join(' ')
}

type SummaryFilter =
    | 'TOTAL'
    | 'CLOCKED_IN'
    | 'ON_BREAK'
    | 'UPCOMING'
    | 'LATE'
    | 'MISSING_CLOCK_IN'
    | 'MISSING_CLOCK_OUT'
    | 'OVERDUE_TASKS'
    | 'MISSED_PATROLS'
    | 'INCIDENTS'
    | 'COMPLETED'

export function LiveOperationsPage() {
    const navigate =
        useNavigate()

    /**
     * The selected Shift/Coverage Case while the replacement picker is open.
     */
    const [
        replacementTarget,
        setReplacementTarget,
    ] = useState<{
        shift: LiveOperationShift
        coverageCase: CoverageCase
    } | null>(null)

    const [date, setDate] =
        useState(
            () =>
                dateInputValue(
                    new Date(),
                ),
        )

    const [search, setSearch] =
        useState('')

    const [status, setStatus] =
        useState<
            LiveShiftStatus | ''
        >('')

    const [exceptionsOnly, setExceptionsOnly] =
        useState(false)

    const [
        summaryFilter,
        setSummaryFilter,
    ] = useState<SummaryFilter | null>(
        null,
    )

    /**
     * Organizational filters are sent to the backend so the dashboard
     * summary and Shift collection are calculated from the filtered scope.
     */
    const [branchId, setBranchId] =
        useState('')

    const [clientId, setClientId] =
        useState('')

    const [locationId, setLocationId] =
        useState('')

    const branchesQuery =
        useBranches()

    const clientsQuery =
        useClients()

    const locationsQuery =
        useLocations(clientId)

    /**
     * Clients are already returned with their Branch ID, so the Branch ->
     * Client dependency can be applied locally without another API call.
     */
    const availableClients =
        useMemo(
            () => {
                const clients =
                    clientsQuery.data ?? []

                if (!branchId) {
                    return clients
                }

                return clients.filter(
                    (client) =>
                        client.branchId ===
                        branchId,
                )
            },
            [
                clientsQuery.data,
                branchId,
            ],
        )

    const liveQuery =
        useLiveOperations({
            date,
            branchId:
                branchId || undefined,
            clientId:
                clientId || undefined,
            locationId:
                locationId || undefined,
        })

    /**
     * Coverage is loaded independently from Live Operations.
     *
     * Live Operations remains the real-time Shift projection, while Coverage
     * owns the workflow around Shifts that require assignment or replacement.
     */
    const coverageQuery =
        useOpenCoverageCases()

    const openCoverageMutation =
        useOpenCoverageCase()

    /**
     * Index OPEN Coverage Cases by Shift ID.
     */
    const coverageByShiftId =
        useMemo(
            () =>
                new Map<string, CoverageCase>(
                    (
                        coverageQuery.data ??
                        []
                    ).map(
                        (coverageCase) => [
                            coverageCase.shiftId,
                            coverageCase,
                        ],
                    ),
                ),
            [
                coverageQuery.data,
            ],
        )

    /**
     * Search and secondary filters are client-side for V1.
     *
     * The backend already limits the dataset to one operational date
     * and the authenticated user's Branch Scope.
     */
    const visibleShifts =
        useMemo(
            () => {
                const shifts =
                    liveQuery.data?.shifts ??
                    []

                const term =
                    search
                        .trim()
                        .toLowerCase()

                return shifts.filter(
                    (shift) => {
                        if (
                            summaryFilter &&
                            !matchesSummaryFilter(
                                shift,
                                summaryFilter,
                            )
                        ) {
                            return false
                        }

                        if (
                            status &&
                            shift.liveStatus !== status
                        ) {
                            return false
                        }

                        if (
                            exceptionsOnly &&
                            shift.exceptions.length === 0
                        ) {
                            return false
                        }

                        if (!term) {
                            return true
                        }

                        return [
                            shift.employeeName,
                            shift.employeeNumber,
                            shift.clientName,
                            shift.locationName,
                            shift.siteName,
                        ].some(
                            (value) =>
                                value
                                    ?.toLowerCase()
                                    .includes(term),
                        )
                    },
                )
            },
            [
                liveQuery.data?.shifts,
                search,
                status,
                exceptionsOnly,
                summaryFilter,
            ],
        )

    /**
     * Opens a CALL_OUT Coverage Case for the selected Shift.
     *
     * The original Employee remains assigned until Dispatch explicitly assigns
     * a replacement.
     */
    async function handleMarkAsCallOut(
        shift: LiveOperationShift,
    ) {
        if (!shift.employeeId) {
            return
        }

        try {
            await openCoverageMutation.mutateAsync({
                shiftId:
                    shift.shiftId,
                request: {
                    reason:
                        'CALL_OUT',
                    notes:
                        null,
                },
            })
        } catch (error) {
            console.error(
                'Unable to mark Shift as Call Out.',
                error,
            )
        }
    }

    function clearFilters() {
        setBranchId('')
        setClientId('')
        setLocationId('')
        setSearch('')
        setStatus('')
        setExceptionsOnly(false)
        setSummaryFilter(null)
    }

    return (
        <section className="space-y-6">
            <header className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Live Operations
                    </h1>

                    <p className="mt-1 text-sm text-gray-600">
                        Monitor active shifts, attendance exceptions,
                        tasks, patrols, and incidents.
                    </p>
                </div>

                <button
                    type="button"
                    onClick={() => {
                        void liveQuery.refetch()
                    }}
                    disabled={
                        liveQuery.isFetching
                    }
                    className="inline-flex items-center justify-center rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {liveQuery.isFetching
                        ? 'Refreshing...'
                        : 'Refresh'}
                </button>
            </header>

            <div className="rounded-xl border border-gray-200 bg-white p-4">
                <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-4">
                    <label className="text-sm font-medium text-gray-700">
                        Operational date

                        <input
                            type="date"
                            value={date}
                            onChange={(
                                event,
                            ) => {
                                setDate(
                                    event.target.value,
                                )
                            }}
                            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal"
                        />
                    </label>

                    <label className="text-sm font-medium text-gray-700">
                        Branch

                        <select
                            value={branchId}
                            onChange={(
                                event,
                            ) => {
                                setBranchId(
                                    event.target.value,
                                )

                                // A Client and Location belong to the previous
                                // Branch selection, so both child filters reset.
                                setClientId('')
                                setLocationId('')
                            }}
                            disabled={
                                branchesQuery.isLoading ||
                                branchesQuery.isError
                            }
                            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
                        >
                            <option value="">
                                All branches
                            </option>

                            {(branchesQuery.data ?? []).map(
                                (branch) => (
                                    <option
                                        key={branch.id}
                                        value={branch.id}
                                    >
                                        {branch.name}
                                    </option>
                                ),
                            )}
                        </select>
                    </label>

                    <label className="text-sm font-medium text-gray-700">
                        Client

                        <select
                            value={clientId}
                            onChange={(
                                event,
                            ) => {
                                setClientId(
                                    event.target.value,
                                )

                                // Locations are scoped to the selected Client.
                                setLocationId('')
                            }}
                            disabled={
                                clientsQuery.isLoading ||
                                clientsQuery.isError
                            }
                            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
                        >
                            <option value="">
                                All clients
                            </option>

                            {availableClients.map(
                                (client) => (
                                    <option
                                        key={client.id}
                                        value={client.id}
                                    >
                                        {client.name}
                                    </option>
                                ),
                            )}
                        </select>
                    </label>

                    <label className="text-sm font-medium text-gray-700">
                        Location

                        <select
                            value={locationId}
                            onChange={(
                                event,
                            ) => {
                                setLocationId(
                                    event.target.value,
                                )
                            }}
                            disabled={
                                !clientId ||
                                locationsQuery.isLoading ||
                                locationsQuery.isError
                            }
                            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
                        >
                            <option value="">
                                {clientId
                                    ? 'All locations'
                                    : 'Select a client first'}
                            </option>

                            {(locationsQuery.data ?? []).map(
                                (location) => (
                                    <option
                                        key={location.id}
                                        value={location.id}
                                    >
                                        {location.name}
                                    </option>
                                ),
                            )}
                        </select>
                    </label>

                    <label className="text-sm font-medium text-gray-700">
                        Operational status

                        <select
                            value={status}
                            onChange={(
                                event,
                            ) => {
                                setStatus(
                                    event.target.value as
                                        | LiveShiftStatus
                                        | '',
                                )
                            }}
                            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal"
                        >
                            <option value="">
                                All statuses
                            </option>

                            <option value="UPCOMING">
                                Upcoming
                            </option>

                            <option value="CLOCKED_IN">
                                Clocked In
                            </option>

                            <option value="ON_BREAK">
                                On Break
                            </option>

                            <option value="COMPLETED">
                                Completed
                            </option>

                            <option value="MISSING_CLOCK_IN">
                                Missing Clock In
                            </option>

                            <option value="MISSING_CLOCK_OUT">
                                Missing Clock Out
                            </option>
                        </select>
                    </label>

                    <label className="text-sm font-medium text-gray-700 md:col-span-1 xl:col-span-3">
                        Search

                        <div className="mt-1 flex gap-2">
                            <input
                                value={search}
                                onChange={(
                                    event,
                                ) => {
                                    setSearch(
                                        event.target.value,
                                    )
                                }}
                                placeholder="Employee, client, location or site..."
                                className="min-w-0 flex-1 rounded-lg border border-gray-300 px-3 py-2 font-normal"
                            />

                            <button
                                type="button"
                                onClick={
                                    clearFilters
                                }
                                className="rounded-lg border border-gray-300 px-4 py-2 font-medium text-gray-700 hover:bg-gray-50"
                            >
                                Clear
                            </button>
                        </div>
                    </label>
                </div>

                <label className="mt-4 flex cursor-pointer items-center gap-2 text-sm text-gray-700">
                    <input
                        type="checkbox"
                        checked={
                            exceptionsOnly
                        }
                        onChange={(
                            event,
                        ) => {
                            setExceptionsOnly(
                                event.target.checked,
                            )
                        }}
                        className="size-4 rounded border-gray-300"
                    />

                    Show shifts with exceptions only
                </label>
            </div>

            {liveQuery.data && (
                <SummaryGrid
                    summary={
                        liveQuery.data.summary
                    }
                    activeFilter={
                        summaryFilter
                    }
                    onFilterChange={(
                        filter,
                    ) => {
                        setSummaryFilter(
                            (current) =>
                                current === filter
                                    ? null
                                    : filter,
                        )
                    }}
                />
            )}

            {liveQuery.data &&
                liveQuery.data.shifts.some(
                    (shift) =>
                        shift.exceptions
                            .length > 0,
                ) && (
                    <ExceptionsPanel
                        shifts={
                            liveQuery.data.shifts
                        }
                        onShiftClick={(
                            shiftId,
                        ) =>
                            navigate(
                                `/operations/shift-activity/${shiftId}`,
                            )
                        }
                    />
                )}

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                {liveQuery.isLoading ? (
                    <div className="p-10 text-center text-sm text-gray-500">
                        Loading Live Operations...
                    </div>
                ) : liveQuery.isError ? (
                    <div className="p-10 text-center">
                        <p className="text-sm font-medium text-red-700">
                            Unable to load Live Operations.
                        </p>

                        <button
                            type="button"
                            onClick={() => {
                                void liveQuery.refetch()
                            }}
                            className="mt-3 text-sm font-medium text-gray-900 underline"
                        >
                            Try again
                        </button>
                    </div>
                ) : visibleShifts.length === 0 ? (
                    <div className="p-10 text-center">
                        <p className="font-medium text-gray-900">
                            No shifts found
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            There are no shifts matching the selected
                            date and filters.
                        </p>
                    </div>
                ) : (
                    <LiveOperationsTable
                        shifts={
                            visibleShifts
                        }
                        coverageByShiftId={
                            coverageByShiftId
                        }
                        markingCallOutShiftId={
                            openCoverageMutation.isPending
                                ? openCoverageMutation
                                      .variables
                                      ?.shiftId ??
                                  null
                                : null
                        }
                        onMarkAsCallOut={
                            handleMarkAsCallOut
                        }
                        onFindReplacement={(
                            shift,
                            coverageCase,
                        ) => {
                            setReplacementTarget({
                                shift,
                                coverageCase,
                            })
                        }}
                        onShiftClick={(
                            shiftId,
                        ) =>
                            navigate(
                                `/operations/shift-activity/${shiftId}`,
                            )
                        }
                    />
                )}
            </div>

            {liveQuery.data && (
                <p className="text-right text-xs text-gray-500">
                    Last generated{' '}
                    {formatGeneratedAt(
                        liveQuery.data
                            .generatedAtUtc,
                    )}
                </p>
            )}

            {replacementTarget && (
                <FindReplacementModal
                    shift={
                        replacementTarget.shift
                    }
                    coverageCase={
                        replacementTarget.coverageCase
                    }
                    onClose={() => {
                        setReplacementTarget(
                            null,
                        )
                    }}
                />
            )}
        </section>
    )
}

type SummaryGridProps = {
    summary: {
        totalShifts: number
        upcoming: number
        clockedIn: number
        onBreak: number
        completed: number
        late: number
        missingClockIn: number
        missingClockOut: number
        overdueTasks: number
        missedPatrols: number
        incidents: number
    }

    activeFilter:
        SummaryFilter | null

    onFilterChange: (
        filter: SummaryFilter,
    ) => void
}

function SummaryGrid({
    summary,
    activeFilter,
    onFilterChange,
}: SummaryGridProps) {
    return (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-6">
            <SummaryCard
                label="Total Shifts"
                value={
                    summary.totalShifts
                }
                active={
                    activeFilter ===
                    'TOTAL'
                }
                onClick={() =>
                    onFilterChange(
                        'TOTAL',
                    )
                }
            />

            <SummaryCard
                label="Clocked In"
                value={
                    summary.clockedIn
                }
                active={
                    activeFilter ===
                    'CLOCKED_IN'
                }
                onClick={() =>
                    onFilterChange(
                        'CLOCKED_IN',
                    )
                }
            />

            <SummaryCard
                label="On Break"
                value={
                    summary.onBreak
                }
                active={
                    activeFilter ===
                    'ON_BREAK'
                }
                onClick={() =>
                    onFilterChange(
                        'ON_BREAK',
                    )
                }
            />

            <SummaryCard
                label="Upcoming"
                value={
                    summary.upcoming
                }
                active={
                    activeFilter ===
                    'UPCOMING'
                }
                onClick={() =>
                    onFilterChange(
                        'UPCOMING',
                    )
                }
            />

            <SummaryCard
                label="Late"
                value={
                    summary.late
                }
                attention={
                    summary.late > 0
                }
                active={
                    activeFilter ===
                    'LATE'
                }
                onClick={() =>
                    onFilterChange(
                        'LATE',
                    )
                }
            />

            <SummaryCard
                label="Missing Clock In"
                value={
                    summary.missingClockIn
                }
                critical={
                    summary.missingClockIn >
                    0
                }
                active={
                    activeFilter ===
                    'MISSING_CLOCK_IN'
                }
                onClick={() =>
                    onFilterChange(
                        'MISSING_CLOCK_IN',
                    )
                }
            />

            <SummaryCard
                label="Missing Clock Out"
                value={
                    summary.missingClockOut
                }
                attention={
                    summary.missingClockOut >
                    0
                }
                active={
                    activeFilter ===
                    'MISSING_CLOCK_OUT'
                }
                onClick={() =>
                    onFilterChange(
                        'MISSING_CLOCK_OUT',
                    )
                }
            />

            <SummaryCard
                label="Overdue Tasks"
                value={
                    summary.overdueTasks
                }
                attention={
                    summary.overdueTasks >
                    0
                }
                active={
                    activeFilter ===
                    'OVERDUE_TASKS'
                }
                onClick={() =>
                    onFilterChange(
                        'OVERDUE_TASKS',
                    )
                }
            />

            <SummaryCard
                label="Missed Patrols"
                value={
                    summary.missedPatrols
                }
                critical={
                    summary.missedPatrols >
                    0
                }
                active={
                    activeFilter ===
                    'MISSED_PATROLS'
                }
                onClick={() =>
                    onFilterChange(
                        'MISSED_PATROLS',
                    )
                }
            />

            <SummaryCard
                label="Incidents"
                value={
                    summary.incidents
                }
                attention={
                    summary.incidents > 0
                }
                active={
                    activeFilter ===
                    'INCIDENTS'
                }
                onClick={() =>
                    onFilterChange(
                        'INCIDENTS',
                    )
                }
            />

            <SummaryCard
                label="Completed"
                value={
                    summary.completed
                }
                active={
                    activeFilter ===
                    'COMPLETED'
                }
                onClick={() =>
                    onFilterChange(
                        'COMPLETED',
                    )
                }
            />
        </div>
    )
}

type SummaryCardProps = {
    label: string
    value: number
    attention?: boolean
    critical?: boolean
    active?: boolean
    onClick?: () => void
}

function SummaryCard({
    label,
    value,
    attention = false,
    critical = false,
    active = false,
    onClick,
}: SummaryCardProps) {
    let containerClass =
        'border-gray-200 bg-white'

    let valueClass =
        'text-gray-900'

    if (critical) {
        containerClass =
            'border-red-200 bg-red-50'

        valueClass =
            'text-red-700'
    } else if (attention) {
        containerClass =
            'border-amber-200 bg-amber-50'

        valueClass =
            'text-amber-700'
    }

    /*
     * Preserve severity colors while clearly marking the
     * currently selected summary filter.
     */
    const activeClass =
        active
            ? 'ring-2 ring-gray-900 ring-offset-2'
            : ''

    return (
        <button
            type="button"
            onClick={onClick}
            aria-pressed={active}
            className={[
                'rounded-xl border p-4 text-left shadow-xs transition',
                'hover:-translate-y-0.5 hover:shadow-sm',
                'focus:outline-none focus:ring-2 focus:ring-gray-900 focus:ring-offset-2',
                containerClass,
                activeClass,
            ].join(' ')}
        >
            <p className="text-xs font-medium uppercase tracking-wide text-gray-500">
                {label}
            </p>

            <p
                className={`mt-2 text-2xl font-semibold ${valueClass}`}
            >
                {value}
            </p>
        </button>
    )
}

type ExceptionsPanelProps = {
    shifts: LiveOperationShift[]
    onShiftClick: (
        shiftId: string,
    ) => void
}

function ExceptionsPanel({
    shifts,
    onShiftClick,
}: ExceptionsPanelProps) {
    const exceptionShifts =
        shifts
            .filter(
                (shift) =>
                    shift.exceptions.length >
                    0,
            )
            .sort(
                (left, right) =>
                    highestExceptionWeight(
                        right,
                    ) -
                    highestExceptionWeight(
                        left,
                    ),
            )

    return (
        <div className="rounded-xl border border-gray-200 bg-white">
            <div className="border-b border-gray-200 px-5 py-4">
                <h2 className="font-semibold text-gray-900">
                    Needs Attention
                </h2>

                <p className="mt-1 text-sm text-gray-500">
                    Current operational exceptions requiring supervisor
                    awareness.
                </p>
            </div>

            <div className="divide-y divide-gray-100">
                {exceptionShifts.map(
                    (shift) => (
                        <button
                            key={
                                shift.shiftId
                            }
                            type="button"
                            onClick={() =>
                                onShiftClick(
                                    shift.shiftId,
                                )
                            }
                            className="flex w-full flex-col gap-3 px-5 py-4 text-left hover:bg-gray-50 sm:flex-row sm:items-start sm:justify-between"
                        >
                            <div>
                                <p className="font-medium text-gray-900">
                                    {shift.employeeName ??
                                        'Unassigned shift'}
                                </p>

                                <p className="mt-0.5 text-sm text-gray-500">
                                    {
                                        shift.clientName
                                    }
                                    {' · '}
                                    {shift.siteName ??
                                        shift.locationName}
                                </p>
                            </div>

                            <div className="flex flex-wrap gap-2 sm:max-w-lg sm:justify-end">
                                {shift.exceptions.map(
                                    (
                                        exception,
                                        index,
                                    ) => (
                                        <ExceptionBadge
                                            key={`${exception.type}-${index}`}
                                            severity={
                                                exception.severity
                                            }
                                            message={
                                                exception.message
                                            }
                                        />
                                    ),
                                )}
                            </div>
                        </button>
                    ),
                )}
            </div>
        </div>
    )
}

type LiveOperationsTableProps = {
    shifts: LiveOperationShift[]

    coverageByShiftId: Map<
        string,
        CoverageCase
    >

    markingCallOutShiftId:
        string | null

    onMarkAsCallOut: (
        shift: LiveOperationShift,
    ) => void

    onFindReplacement: (
        shift: LiveOperationShift,
        coverageCase: CoverageCase,
    ) => void

    onShiftClick: (
        shiftId: string,
    ) => void
}

function LiveOperationsTable({
    shifts,
    coverageByShiftId,
    markingCallOutShiftId,
    onMarkAsCallOut,
    onFindReplacement,
    onShiftClick,
}: LiveOperationsTableProps) {
    return (
        <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-gray-200 text-sm">
                <thead className="bg-gray-50 text-left text-xs font-medium uppercase tracking-wide text-gray-500">
                    <tr>
                        <th className="px-5 py-3">
                            Employee
                        </th>

                        <th className="px-5 py-3">
                            Client / Site
                        </th>

                        <th className="px-5 py-3">
                            Shift
                        </th>

                        <th className="px-5 py-3">
                            Attendance
                        </th>

                        <th className="px-5 py-3">
                            Operations
                        </th>

                        <th className="px-5 py-3">
                            Status
                        </th>
                        <th className="px-5 py-3">
                            Coverage
                        </th>
                    </tr>
                </thead>

                <tbody className="divide-y divide-gray-100">
                    {shifts.map(
                        (shift) => (
                            <tr
                                key={
                                    shift.shiftId
                                }
                                tabIndex={0}
                                role="link"
                                onClick={() =>
                                    onShiftClick(
                                        shift.shiftId,
                                    )
                                }
                                onKeyDown={(
                                    event,
                                ) => {
                                    if (
                                        event.key ===
                                            'Enter' ||
                                        event.key ===
                                            ' '
                                    ) {
                                        event.preventDefault()

                                        onShiftClick(
                                            shift.shiftId,
                                        )
                                    }
                                }}
                                className="cursor-pointer hover:bg-gray-50 focus:bg-gray-50 focus:outline-none"
                            >
                                <td className="px-5 py-4">
                                    <div className="font-medium text-gray-900">
                                        {shift.employeeName ??
                                            'Unassigned'}
                                    </div>

                                    {shift.employeeNumber && (
                                        <div className="text-xs text-gray-500">
                                            #
                                            {
                                                shift.employeeNumber
                                            }
                                        </div>
                                    )}
                                </td>

                                <td className="px-5 py-4">
                                    <div className="font-medium text-gray-900">
                                        {
                                            shift.clientName
                                        }
                                    </div>

                                    <div className="text-xs text-gray-500">
                                        {shift.siteName ??
                                            shift.locationName}
                                    </div>

                                    {shift.siteName && (
                                        <div className="text-xs text-gray-400">
                                            {
                                                shift.locationName
                                            }
                                        </div>
                                    )}
                                </td>

                                <td className="whitespace-nowrap px-5 py-4">
                                    <div className="font-medium text-gray-900">
                                        {formatLocalTime(
                                            shift
                                                .scheduledStartLocalDateTime,
                                        )}
                                        {' – '}
                                        {formatLocalTime(
                                            shift
                                                .scheduledEndLocalDateTime,
                                        )}
                                    </div>

                                    <div className="mt-1 text-xs text-gray-500">
                                        In:{' '}
                                        {formatUtcTime(
                                            shift.actualClockInUtc,
                                        )}
                                        {' · '}
                                        Out:{' '}
                                        {formatUtcTime(
                                            shift.actualClockOutUtc,
                                        )}
                                    </div>
                                </td>

                                <td className="px-5 py-4">
                                    <AttendanceBadge
                                        status={
                                            shift.attendanceStatus
                                        }
                                    />

                                    {shift.lateMinutes >
                                        0 && (
                                        <div className="mt-1 text-xs font-medium text-amber-700">
                                            {
                                                shift.lateMinutes
                                            }{' '}
                                            min late
                                        </div>
                                    )}
                                </td>

                                <td className="px-5 py-4 text-xs text-gray-600">
                                    <div>
                                        Tasks{' '}
                                        {
                                            shift.tasks
                                                .completed
                                        }
                                        /
                                        {
                                            shift.tasks
                                                .total
                                        }

                                        {shift.tasks
                                            .overdue >
                                            0 &&
                                            ` · ${shift.tasks.overdue} overdue`}
                                    </div>

                                    <div className="mt-1">
                                        Patrols{' '}
                                        {
                                            shift
                                                .patrols
                                                .completed
                                        }
                                        /
                                        {
                                            shift
                                                .patrols
                                                .total
                                        }

                                        {shift.patrols
                                            .missed >
                                            0 &&
                                            ` · ${shift.patrols.missed} missed`}
                                    </div>

                                    <div className="mt-1">
                                        Incidents{' '}
                                        {
                                            shift
                                                .incidents
                                                .total
                                        }

                                        {shift.incidents
                                            .highestSeverity &&
                                            ` · ${enumLabel(
                                                shift
                                                    .incidents
                                                    .highestSeverity,
                                            )}`}
                                    </div>
                                </td>

                                <td className="px-5 py-4">
                                    <LiveStatusBadge
                                        status={
                                            shift.liveStatus
                                        }
                                    />

                                    {shift.exceptions
                                        .length >
                                        0 && (
                                        <div className="mt-2 text-xs font-medium text-amber-700">
                                            {
                                                shift
                                                    .exceptions
                                                    .length
                                            }{' '}
                                            exception
                                            {shift
                                                .exceptions
                                                .length ===
                                            1
                                                ? ''
                                                : 's'}
                                        </div>
                                    )}
                                </td>

                                <td
                                    className="px-5 py-4"
                                    onClick={(
                                        event,
                                    ) => {
                                        event.stopPropagation()
                                    }}
                                    onKeyDown={(
                                        event,
                                    ) => {
                                        event.stopPropagation()
                                    }}
                                >
                                    <CoverageActions
                                        shift={
                                            shift
                                        }
                                        coverageCase={
                                            coverageByShiftId.get(
                                                shift.shiftId,
                                            ) ?? null
                                        }
                                        isMarkingCallOut={
                                            markingCallOutShiftId ===
                                            shift.shiftId
                                        }
                                        onMarkAsCallOut={
                                            onMarkAsCallOut
                                        }
                                        onFindReplacement={
                                            onFindReplacement
                                        }
                                    />
                                </td>
                            </tr>
                        ),
                    )}
                </tbody>
            </table>
        </div>
    )
}

type CoverageActionsProps = {
    shift: LiveOperationShift

    coverageCase:
        CoverageCase | null

    isMarkingCallOut: boolean

    onMarkAsCallOut: (
        shift: LiveOperationShift,
    ) => void

    onFindReplacement: (
        shift: LiveOperationShift,
        coverageCase: CoverageCase,
    ) => void
}

/**
 * Displays the Coverage state and actions available for a Live Shift.
 *
 * An existing OPEN Coverage Case takes precedence over creating a new one.
 */
function CoverageActions({
    shift,
    coverageCase,
    isMarkingCallOut,
    onMarkAsCallOut,
    onFindReplacement,
}: CoverageActionsProps) {
    if (coverageCase) {
        return (
            <div className="space-y-2">
                <span className="inline-flex rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700 ring-1 ring-inset ring-amber-200">
                    {enumLabel(
                        coverageCase.reason,
                    )}
                </span>

                <div className="text-xs font-medium text-amber-700">
                    Coverage required
                </div>

                <button
                    type="button"
                    onClick={() => {
                        onFindReplacement(
                            shift,
                            coverageCase,
                        )
                    }}
                    className="inline-flex items-center rounded-lg bg-gray-900 px-3 py-1.5 text-xs font-semibold text-white shadow-xs hover:bg-gray-800"
                >
                    Find Replacement
                </button>
            </div>
        )
    }

    if (!shift.employeeId) {
        return (
            <span className="text-xs text-gray-500">
                Unassigned
            </span>
        )
    }

    if (
        shift.liveStatus ===
        'COMPLETED'
    ) {
        return (
            <span className="text-xs text-gray-400">
                —
            </span>
        )
    }

    return (
        <button
            type="button"
            disabled={
                isMarkingCallOut
            }
            onClick={() => {
                onMarkAsCallOut(
                    shift,
                )
            }}
            className="inline-flex items-center rounded-lg border border-gray-300 bg-white px-3 py-1.5 text-xs font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
            {isMarkingCallOut
                ? 'Marking...'
                : 'Mark as Call Out'}
        </button>
    )
}

type FindReplacementModalProps = {
    shift: LiveOperationShift
    coverageCase: CoverageCase
    onClose: () => void
}

/**
 * Allows Dispatch to select an ACTIVE Employee as the replacement for an
 * OPEN Coverage Case.
 *
 * Employees are loaded using the Coverage Case Branch so the selector stays
 * within the operational scope of the affected Shift.
 */
function FindReplacementModal({
    shift,
    coverageCase,
    onClose,
}: FindReplacementModalProps) {
    const employeesQuery =
        useEmployees(
            coverageCase.branchId,
        )

    const assignReplacementMutation =
        useAssignCoverageReplacement()

    const [
        selectedEmployeeId,
        setSelectedEmployeeId,
    ] = useState('')

    const [
        search,
        setSearch,
    ] = useState('')

    /**
     * Only ACTIVE Employees are eligible for selection in the UI.
     *
     * The original Employee is excluded because assigning the same Employee
     * would not resolve the Coverage Case. The backend remains authoritative
     * for overlap and assignment validation.
     */
    const availableEmployees =
        useMemo(
            () => {
                const term =
                    search
                        .trim()
                        .toLowerCase()

                return (
                    employeesQuery.data ??
                    []
                )
                    .filter(
                        (employee) =>
                            employee.status ===
                                'ACTIVE' &&
                            employee.id !==
                                coverageCase.originalEmployeeId,
                    )
                    .filter(
                        (employee) => {
                            if (!term) {
                                return true
                            }

                            return [
                                employee.firstName,
                                employee.lastName,
                                employee.employeeNumber,
                            ].some(
                                (value) =>
                                    value
                                        .toLowerCase()
                                        .includes(
                                            term,
                                        ),
                            )
                        },
                    )
            },
            [
                employeesQuery.data,
                coverageCase.originalEmployeeId,
                search,
            ],
        )

    async function handleAssign() {
        if (
            !selectedEmployeeId ||
            assignReplacementMutation.isPending
        ) {
            return
        }

        try {
            await assignReplacementMutation.mutateAsync({
                coverageCaseId:
                    coverageCase.id,
                request: {
                    replacementEmployeeId:
                        selectedEmployeeId,
                },
            })

            onClose()
        } catch (error) {
            console.error(
                'Unable to assign Coverage replacement.',
                error,
            )
        }
    }

    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-gray-950/40 p-4"
            onMouseDown={(
                event,
            ) => {
                if (
                    event.target ===
                    event.currentTarget
                ) {
                    onClose()
                }
            }}
        >
            <div
                role="dialog"
                aria-modal="true"
                aria-labelledby="find-replacement-title"
                className="w-full max-w-xl overflow-hidden rounded-2xl bg-white shadow-xl"
            >
                <div className="border-b border-gray-200 px-6 py-5">
                    <div className="flex items-start justify-between gap-4">
                        <div>
                            <h2
                                id="find-replacement-title"
                                className="text-lg font-semibold text-gray-900"
                            >
                                Find Replacement
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                {shift.clientName}
                                {' · '}
                                {shift.siteName ??
                                    shift.locationName}
                                {' · '}
                                {formatLocalTime(
                                    shift.scheduledStartLocalDateTime,
                                )}
                                {' – '}
                                {formatLocalTime(
                                    shift.scheduledEndLocalDateTime,
                                )}
                            </p>
                        </div>

                        <button
                            type="button"
                            onClick={onClose}
                            disabled={
                                assignReplacementMutation.isPending
                            }
                            className="rounded-lg px-2 py-1 text-sm font-medium text-gray-500 hover:bg-gray-100 hover:text-gray-700 disabled:opacity-50"
                        >
                            Close
                        </button>
                    </div>
                </div>

                <div className="space-y-4 px-6 py-5">
                    <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3">
                        <div className="text-xs font-semibold uppercase tracking-wide text-amber-700">
                            Coverage reason
                        </div>
                        <div className="mt-1 text-sm font-medium text-amber-900">
                            {enumLabel(
                                coverageCase.reason,
                            )}
                        </div>
                    </div>

                    <label className="block text-sm font-medium text-gray-700">
                        Search employees
                        <input
                            value={search}
                            onChange={(
                                event,
                            ) => {
                                setSearch(
                                    event.target.value,
                                )
                            }}
                            placeholder="Name or employee number..."
                            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal"
                        />
                    </label>

                    <div className="max-h-72 overflow-y-auto rounded-lg border border-gray-200">
                        {employeesQuery.isLoading ? (
                            <div className="p-6 text-center text-sm text-gray-500">
                                Loading employees...
                            </div>
                        ) : employeesQuery.isError ? (
                            <div className="p-6 text-center text-sm text-red-700">
                                Unable to load employees.
                            </div>
                        ) : availableEmployees.length ===
                          0 ? (
                            <div className="p-6 text-center text-sm text-gray-500">
                                No active replacement employees found.
                            </div>
                        ) : (
                            <div className="divide-y divide-gray-100">
                                {availableEmployees.map(
                                    (
                                        employee,
                                    ) => {
                                        const selected =
                                            selectedEmployeeId ===
                                            employee.id

                                        return (
                                            <button
                                                key={
                                                    employee.id
                                                }
                                                type="button"
                                                onClick={() => {
                                                    setSelectedEmployeeId(
                                                        employee.id,
                                                    )
                                                }}
                                                className={[
                                                    'flex w-full items-center justify-between gap-4 px-4 py-3 text-left transition',
                                                    selected
                                                        ? 'bg-gray-100'
                                                        : 'hover:bg-gray-50',
                                                ].join(
                                                    ' ',
                                                )}
                                            >
                                                <div>
                                                    <div className="font-medium text-gray-900">
                                                        {
                                                            employee.firstName
                                                        }{' '}
                                                        {
                                                            employee.lastName
                                                        }
                                                    </div>
                                                    <div className="mt-0.5 text-xs text-gray-500">
                                                        #
                                                        {
                                                            employee.employeeNumber
                                                        }
                                                    </div>
                                                </div>

                                                <span
                                                    className={[
                                                        'inline-flex size-5 items-center justify-center rounded-full border',
                                                        selected
                                                            ? 'border-gray-900 bg-gray-900 text-white'
                                                            : 'border-gray-300 bg-white',
                                                    ].join(
                                                        ' ',
                                                    )}
                                                    aria-hidden="true"
                                                >
                                                    {selected
                                                        ? '✓'
                                                        : ''}
                                                </span>
                                            </button>
                                        )
                                    },
                                )}
                            </div>
                        )}
                    </div>

                    {assignReplacementMutation.isError && (
                        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                            Unable to assign this Employee as the replacement.
                            The Employee may have a scheduling conflict or the
                            Coverage Case may no longer be open.
                        </div>
                    )}
                </div>

                <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                    <button
                        type="button"
                        onClick={onClose}
                        disabled={
                            assignReplacementMutation.isPending
                        }
                        className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        Cancel
                    </button>

                    <button
                        type="button"
                        onClick={() => {
                            void handleAssign()
                        }}
                        disabled={
                            !selectedEmployeeId ||
                            assignReplacementMutation.isPending
                        }
                        className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {assignReplacementMutation.isPending
                            ? 'Assigning...'
                            : 'Assign Replacement'}
                    </button>
                </div>
            </div>
        </div>
    )
}

function LiveStatusBadge({
    status,
}: {
    status: LiveShiftStatus
}) {
    const classes: Record<
        LiveShiftStatus,
        string
    > = {
        UPCOMING:
            'bg-gray-100 text-gray-700 ring-gray-200',

        CLOCKED_IN:
            'bg-green-50 text-green-700 ring-green-200',

        ON_BREAK:
            'bg-blue-50 text-blue-700 ring-blue-200',

        COMPLETED:
            'bg-gray-100 text-gray-700 ring-gray-200',

        MISSING_CLOCK_IN:
            'bg-red-50 text-red-700 ring-red-200',

        MISSING_CLOCK_OUT:
            'bg-amber-50 text-amber-700 ring-amber-200',
    }

    return (
        <span
            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${classes[status]}`}
        >
            {enumLabel(status)}
        </span>
    )
}

function AttendanceBadge({
    status,
}: {
    status: LiveAttendanceStatus
}) {
    const classes: Record<
        LiveAttendanceStatus,
        string
    > = {
        NOT_STARTED:
            'bg-gray-100 text-gray-600 ring-gray-200',

        ON_TIME:
            'bg-green-50 text-green-700 ring-green-200',

        LATE:
            'bg-amber-50 text-amber-700 ring-amber-200',
    }

    return (
        <span
            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${classes[status]}`}
        >
            {enumLabel(status)}
        </span>
    )
}

function ExceptionBadge({
    severity,
    message,
}: {
    severity: LiveOperationExceptionSeverity
    message: string
}) {
    const classes: Record<
        LiveOperationExceptionSeverity,
        string
    > = {
        INFO:
            'bg-blue-50 text-blue-700 ring-blue-200',

        WARNING:
            'bg-amber-50 text-amber-700 ring-amber-200',

        CRITICAL:
            'bg-red-50 text-red-700 ring-red-200',
    }

    return (
        <span
            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ring-1 ring-inset ${classes[severity]}`}
        >
            {message}
        </span>
    )
}

/**
 * Determines whether a Shift belongs to the selected dashboard
 * summary category.
 *
 * Summary filters are client-side because the backend response already
 * contains the complete operational scope for the selected date and
 * organizational filters.
 */
function matchesSummaryFilter(
    shift: LiveOperationShift,
    filter: SummaryFilter,
): boolean {
    switch (filter) {
        case 'TOTAL':
            return true

        case 'CLOCKED_IN':
            return (
                shift.liveStatus ===
                'CLOCKED_IN'
            )

        case 'ON_BREAK':
            return (
                shift.liveStatus ===
                'ON_BREAK'
            )

        case 'UPCOMING':
            return (
                shift.liveStatus ===
                'UPCOMING'
            )

        case 'LATE':
            return (
                shift.attendanceStatus ===
                'LATE'
            )

        case 'MISSING_CLOCK_IN':
            return (
                shift.liveStatus ===
                'MISSING_CLOCK_IN'
            )

        case 'MISSING_CLOCK_OUT':
            return (
                shift.liveStatus ===
                'MISSING_CLOCK_OUT'
            )

        case 'OVERDUE_TASKS':
            return (
                shift.tasks.overdue > 0
            )

        case 'MISSED_PATROLS':
            return (
                shift.patrols.missed > 0
            )

        case 'INCIDENTS':
            return (
                shift.incidents.total > 0
            )

        case 'COMPLETED':
            return (
                shift.liveStatus ===
                'COMPLETED'
            )
    }
}

/**
 * Returns the highest exception severity found on a shift.
 *
 * Used to keep critical exceptions at the top of the supervisor panel.
 */
function highestExceptionWeight(
    shift: LiveOperationShift,
): number {
    return Math.max(
        0,
        ...shift.exceptions.map(
            (exception) => {
                switch (
                    exception.severity
                ) {
                    case 'CRITICAL':
                        return 3

                    case 'WARNING':
                        return 2

                    case 'INFO':
                        return 1
                }
            },
        ),
    )
}

function formatGeneratedAt(
    value: string,
): string {
    const date =
        new Date(value)

    if (Number.isNaN(date.getTime())) {
        return value
    }

    return new Intl.DateTimeFormat(
        'en-US',
        {
            hour: 'numeric',
            minute: '2-digit',
            second: '2-digit',
        },
    ).format(date)
}