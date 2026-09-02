import {
    useMemo,
    useState,
} from 'react'

import {
    useNavigate,
} from 'react-router-dom'

import {
    useFeedback,
} from '../../../components/ui/FeedbackProvider'

import {
    getApiErrorMessage,
} from '../../../schedule/api/getApiErrorMessage'

import {
    useClockInShift,
    useClockOutShift,
} from '../../../schedule/hooks/useShiftAttendanceActions'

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
    useScheduleGeneralSettings,
} from '../../../schedule/settings/hooks/useScheduleGeneralSettings'

import type {
    Location,
} from '../../../locations/types'

import {
    useOpenCoverageCase,
    useOpenCoverageCases,
    useRequireShiftReplacement,
} from '../../coverage/hooks/useCoverage'

import type {
    CoverageBoardItem,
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
 * Formats Location-local scheduled time without involving the browser timezone.
 *
 * Formatea la hora Scheduled local de la Location sin involucrar el timezone
 * del navegador.
 */
function formatLocalTime(
    value: string,
    useMilitaryTime: boolean,
): string {
    const time =
        value.includes('T')
            ? value.split('T')[1]
            : value

    const match =
        /^(\d{2}):(\d{2})/
            .exec(time)

    if (!match) {
        return value
    }

    const hour = Number(match[1])
    const minute = match[2]

    if (useMilitaryTime) {
        return `${String(hour).padStart(2, '0')}${minute}`
    }

    const period =
        hour >= 12
            ? 'PM'
            : 'AM'

    const displayHour =
        hour % 12 || 12

    return `${String(displayHour).padStart(2, '0')}:${minute} ${period}`
}

/**
 * Formats a UTC operational timestamp such as Clock In or Clock Out using the
 * Shift Location timezone.
 *
 * Formatea un timestamp operacional UTC, como Clock In o Clock Out, usando el
 * timezone de la Location del Shift.
 */
function formatUtcTime(
    value: string | null,
    timeZone: string | null,
    useMilitaryTime: boolean,
): string {
    if (!value) {
        return '—'
    }

    const date =
        new Date(value)

    if (Number.isNaN(date.getTime())) {
        return value
    }

    const formatter =
        new Intl.DateTimeFormat(
            'en-US',
            {
                hour: '2-digit',
                minute: '2-digit',
                hour12:
                    !useMilitaryTime,
                ...(timeZone
                    ? { timeZone }
                    : {}),
            },
        )

    const parts =
        formatter.formatToParts(date)

    const hour =
        parts.find(
            (part) =>
                part.type === 'hour',
        )?.value

    const minute =
        parts.find(
            (part) =>
                part.type === 'minute',
        )?.value

    if (!hour || !minute) {
        return formatter.format(date)
    }

    if (useMilitaryTime) {
        return `${hour}${minute}`
    }

    const dayPeriod =
        parts.find(
            (part) =>
                part.type === 'dayPeriod',
        )?.value ?? ''

    return `${hour}:${minute} ${dayPeriod}`
        .trim()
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

    const settingsQuery =
        useScheduleGeneralSettings()

    const useMilitaryTime =
        settingsQuery.data?.useMilitaryTime ??
        false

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
     * Coverage state remains owned by the Coverage module.
     *
     * Live Operations only reads the OPEN Coverage projection so it can
     * determine whether a Shift already requires Dispatch attention.
     */
    const coverageQuery =
        useOpenCoverageCases()

    /**
     * Index OPEN Coverage items by Shift ID so each table row can resolve
     * its Coverage state without repeatedly scanning the whole collection.
     */
    const coverageByShiftId =
        useMemo(
            () =>
                new Map(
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
                        locations={
                            locationsQuery.data ??
                            []
                        }
                        useMilitaryTime={
                            useMilitaryTime
                        }
                        coverageByShiftId={
                            coverageByShiftId
                        }
                        onShiftClick={(
                            shiftId,
                        ) =>
                            navigate(
                                `/operations/shift-activity/${shiftId}`,
                            )
                        }
                        onOperationClick={(
                            shiftId,
                            tab,
                        ) =>
                            navigate(
                                `/operations/shift-activity/${shiftId}?tab=${tab}`,
                            )
                        }
                        onOpenCoverage={() => {
                            navigate(
                                '/operations/coverage',
                            )
                        }}
                        onAttendanceChanged={async () => {
                            await liveQuery.refetch()
                        }}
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

    locations: Location[]

    useMilitaryTime: boolean

    coverageByShiftId: Map<
        string,
        CoverageBoardItem
    >

    onShiftClick: (
        shiftId: string,
    ) => void

    onOperationClick: (
        shiftId: string,
        tab:
            | 'tasks'
            | 'patrols'
            | 'incidents',
    ) => void

    onOpenCoverage: () => void

    onAttendanceChanged: () =>
        void | Promise<void>
}

function LiveOperationsTable({
    shifts,
    locations,
    useMilitaryTime,
    coverageByShiftId,
    onShiftClick,
    onOperationClick,
    onOpenCoverage,
    onAttendanceChanged,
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
                    </tr>
                </thead>

                <tbody className="divide-y divide-gray-100">
                    {shifts.map(
                        (shift) => {
                            const coverageCase =
                                coverageByShiftId.get(
                                    shift.shiftId,
                                )

                            const locationTimezone =
                                locations.find(
                                    (location) =>
                                        location.id ===
                                        shift.locationId,
                                )?.timezone ??
                                null

                            return (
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
                                                useMilitaryTime,
                                            )}
                                            {' – '}
                                            {formatLocalTime(
                                                shift
                                                    .scheduledEndLocalDateTime,
                                                useMilitaryTime,
                                            )}
                                        </div>

                                        <div className="mt-1 text-xs text-gray-500">
                                            In:{' '}
                                            {formatUtcTime(
                                                shift.actualClockInUtc,
                                                locationTimezone,
                                                useMilitaryTime,
                                            )}
                                            {' · '}
                                            Out:{' '}
                                            {formatUtcTime(
                                                shift.actualClockOutUtc,
                                                locationTimezone,
                                                useMilitaryTime,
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
                                        <OperationLink
                                            label="Tasks"
                                            value={`${shift.tasks.completed}/${shift.tasks.total}`}
                                            detail={
                                                shift.tasks
                                                    .overdue >
                                                0
                                                    ? `${shift.tasks.overdue} overdue`
                                                    : null
                                            }
                                            attention={
                                                shift.tasks
                                                    .overdue >
                                                0
                                            }
                                            disabled={
                                                shift.tasks
                                                    .total ===
                                                0
                                            }
                                            onClick={() =>
                                                onOperationClick(
                                                    shift.shiftId,
                                                    'tasks',
                                                )
                                            }
                                        />

                                        <OperationLink
                                            label="Patrols"
                                            value={`${shift.patrols.completed}/${shift.patrols.total}`}
                                            detail={
                                                shift.patrols
                                                    .missed >
                                                0
                                                    ? `${shift.patrols.missed} missed`
                                                    : null
                                            }
                                            attention={
                                                shift.patrols
                                                    .missed >
                                                0
                                            }
                                            disabled={
                                                shift.patrols
                                                    .total ===
                                                0
                                            }
                                            onClick={() =>
                                                onOperationClick(
                                                    shift.shiftId,
                                                    'patrols',
                                                )
                                            }
                                        />

                                        <OperationLink
                                            label="Incidents"
                                            value={
                                                String(
                                                    shift
                                                        .incidents
                                                        .total,
                                                )
                                            }
                                            detail={
                                                shift.incidents
                                                    .highestSeverity
                                                    ? enumLabel(
                                                        shift
                                                            .incidents
                                                            .highestSeverity,
                                                    )
                                                    : null
                                            }
                                            attention={
                                                shift.incidents
                                                    .total >
                                                0
                                            }
                                            disabled={
                                                shift.incidents
                                                    .total ===
                                                0
                                            }
                                            onClick={() =>
                                                onOperationClick(
                                                    shift.shiftId,
                                                    'incidents',
                                                )
                                            }
                                        />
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

                                        <div className="mt-3">
                                            <ShiftQuickActions
                                                shift={
                                                    shift
                                                }
                                                coverageCase={
                                                    coverageCase
                                                }
                                                onOpenCoverage={
                                                    onOpenCoverage
                                                }
                                                onAttendanceChanged={
                                                    onAttendanceChanged
                                                }
                                            />
                                        </div>
                                    </td>
                                </tr>
                            )
                        },
                    )}
                </tbody>
            </table>
        </div>
    )
}

/**
 * Compact navigation control for one operational module on a Shift.
 *
 * The entire Live Operations row opens the Shift Activity overview. These
 * controls intentionally stop propagation so supervisors can jump directly to
 * Tasks, Patrols or Incidents without first opening the general overview.
 */
function OperationLink({
    label,
    value,
    detail,
    attention,
    disabled,
    onClick,
}: {
    label: string
    value: string
    detail: string | null
    attention: boolean
    disabled: boolean
    onClick: () => void
}) {
    if (disabled) {
        return (
            <div className="mt-1 first:mt-0">
                <span>
                    {label}{' '}
                    {value}
                </span>
            </div>
        )
    }

    return (
        <button
            type="button"
            onClick={(
                event,
            ) => {
                /*
                 * The parent table row is also navigable. This action owns the
                 * click and must not fall through to the overview route.
                 */
                event.stopPropagation()
                onClick()
            }}
            onKeyDown={(
                event,
            ) => {
                event.stopPropagation()
            }}
            className={[
                'block rounded px-1.5 py-0.5 text-left transition',
                '-mx-1.5 mt-0.5 first:mt-0',
                'hover:bg-gray-100 hover:text-gray-900',
                'focus:outline-none focus:ring-2 focus:ring-gray-900 focus:ring-offset-1',
                attention
                    ? 'font-medium text-amber-700'
                    : 'text-gray-600',
            ].join(
                ' ',
            )}
            title={`Open ${label}`}
        >
            <span>
                {label}{' '}
                {value}
            </span>

            {detail && (
                <span>
                    {' · '}
                    {detail}
                </span>
            )}
        </button>
    )
}

type ShiftQuickActionsProps = {
    shift: LiveOperationShift

    coverageCase:
        | CoverageBoardItem
        | undefined

    onOpenCoverage: () => void

    onAttendanceChanged: () =>
        void | Promise<void>
}

/**
 * Quick supervisor actions for a Shift in Live Operations.
 *
 * Attendance actions reuse the same administrative Schedule endpoints used by
 * Schedule itself. The backend remains authoritative for server timestamps,
 * active-break validation, audit source and Shift lifecycle changes.
 *
 * Coverage actions remain owned by the Coverage module. Live Operations only
 * exposes the decisions a supervisor can make from the current Shift state.
 */
function ShiftQuickActions({
    shift,
    coverageCase,
    onOpenCoverage,
    onAttendanceChanged,
}: ShiftQuickActionsProps) {
    const {
        notify,
        confirm,
    } = useFeedback()

    const clockInMutation =
        useClockInShift()

    const clockOutMutation =
        useClockOutShift()

    /**
     * Generic Coverage mutation used for CALL_OUT.
     */
    const openCoverageMutation =
        useOpenCoverageCase()

    /**
     * Specialized Coverage mutation used when a supervisor confirms No Show.
     */
    const requireReplacementMutation =
        useRequireShiftReplacement()

    const hasAssignedEmployee =
        Boolean(shift.employeeId)

    /**
     * Clock In is intentionally exposed only for the operational exception
     * where the employee should already be working but no Clock In exists.
     */
    const canClockIn =
        shift.liveStatus ===
            'MISSING_CLOCK_IN' &&
        hasAssignedEmployee

    /**
     * Clock Out is exposed when the scheduled Shift has ended but the employee
     * still has no Clock Out recorded.
     */
    const canClockOut =
        shift.liveStatus ===
            'MISSING_CLOCK_OUT' &&
        hasAssignedEmployee

    /**
     * A Call Out is a pre-Shift operational decision.
     */
    const canMarkCallOut =
        shift.liveStatus ===
            'UPCOMING' &&
        hasAssignedEmployee &&
        !coverageCase

    /**
     * Missing Clock In is detected automatically, but No Show must remain an
     * explicit supervisor decision before opening REPLACEMENT_REQUIRED.
     */
    const canMarkNoShow =
        shift.liveStatus ===
            'MISSING_CLOCK_IN' &&
        hasAssignedEmployee &&
        !coverageCase

    const attendancePending =
        clockInMutation.isPending ||
        clockOutMutation.isPending

    const coveragePending =
        openCoverageMutation.isPending ||
        requireReplacementMutation.isPending

    async function handleClockIn() {
        const confirmed =
            await confirm({
                title:
                    'Clock in this employee?',
                description:
                    'Clock In will be recorded now using the server time.',
                confirmLabel:
                    'Clock In',
            })

        if (!confirmed) {
            return
        }

        try {
            await clockInMutation
                .mutateAsync(
                    shift.shiftId,
                )

            await onAttendanceChanged()

            notify({
                tone:
                    'success',
                title:
                    'Employee clocked in',
                message:
                    'Clock In was recorded from Live Operations.',
            })
        } catch (error) {
            notify({
                tone:
                    'error',
                title:
                    'Unable to clock in',
                message:
                    getApiErrorMessage(
                        error,
                        'Clock In could not be recorded.',
                    ),
            })
        }
    }

    async function handleClockOut() {
        const confirmed =
            await confirm({
                title:
                    'Clock out this employee?',
                description:
                    'Clock Out will be recorded now using the server time.',
                confirmLabel:
                    'Clock Out',
            })

        if (!confirmed) {
            return
        }

        try {
            await clockOutMutation
                .mutateAsync(
                    shift.shiftId,
                )

            await onAttendanceChanged()

            notify({
                tone:
                    'success',
                title:
                    'Employee clocked out',
                message:
                    'Clock Out was recorded from Live Operations.',
            })
        } catch (error) {
            notify({
                tone:
                    'error',
                title:
                    'Unable to clock out',
                message:
                    getApiErrorMessage(
                        error,
                        'Clock Out could not be recorded.',
                    ),
            })
        }
    }

    /**
     * Opens a CALL_OUT Coverage Case. The Shift assignment remains unchanged
     * until Dispatch selects a replacement.
     */
    async function handleMarkCallOut() {
        try {
            await openCoverageMutation
                .mutateAsync({
                    shiftId:
                        shift.shiftId,

                    request: {
                        reason:
                            'CALL_OUT',

                        notes:
                            'Marked as Call Out from Live Operations.',
                    },
                })
        } catch {
            /*
             * The mutation error is rendered directly beside the action.
             */
        }
    }

    /**
     * Opens REPLACEMENT_REQUIRED for a supervisor-confirmed No Show.
     */
    async function handleMarkNoShow() {
        try {
            await requireReplacementMutation
                .mutateAsync({
                    shiftId:
                        shift.shiftId,

                    notes:
                        'Marked as No Show from Live Operations.',
                })
        } catch {
            /*
             * The mutation error is rendered directly beside the action.
             */
        }
    }

    const hasAnyAction =
        canClockIn ||
        canClockOut ||
        canMarkCallOut ||
        canMarkNoShow ||
        Boolean(coverageCase)

    if (!hasAnyAction) {
        return (
            <span className="text-xs text-gray-400">
                —
            </span>
        )
    }

    return (
        <div className="flex max-w-56 flex-wrap gap-2">
            {canClockIn && (
                <button
                    type="button"
                    disabled={
                        attendancePending
                    }
                    onClick={(
                        event,
                    ) => {
                        event.stopPropagation()

                        void handleClockIn()
                    }}
                    className="rounded-lg border border-green-300 bg-green-50 px-3 py-2 text-xs font-semibold text-green-700 hover:bg-green-100 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {clockInMutation.isPending
                        ? 'Clocking In...'
                        : 'Clock In'}
                </button>
            )}

            {canClockOut && (
                <button
                    type="button"
                    disabled={
                        attendancePending
                    }
                    onClick={(
                        event,
                    ) => {
                        event.stopPropagation()

                        void handleClockOut()
                    }}
                    className="rounded-lg border border-blue-300 bg-blue-50 px-3 py-2 text-xs font-semibold text-blue-700 hover:bg-blue-100 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {clockOutMutation.isPending
                        ? 'Clocking Out...'
                        : 'Clock Out'}
                </button>
            )}

            {coverageCase && (
                <button
                    type="button"
                    onClick={(
                        event,
                    ) => {
                        event.stopPropagation()

                        onOpenCoverage()
                    }}
                    className="rounded-lg border border-amber-300 bg-amber-50 px-3 py-2 text-xs font-semibold text-amber-800 hover:bg-amber-100"
                >
                    Coverage Required
                </button>
            )}

            {canMarkCallOut && (
                <button
                    type="button"
                    disabled={
                        coveragePending
                    }
                    onClick={(
                        event,
                    ) => {
                        event.stopPropagation()

                        void handleMarkCallOut()
                    }}
                    className="rounded-lg border border-amber-300 bg-amber-50 px-3 py-2 text-xs font-semibold text-amber-800 hover:bg-amber-100 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {openCoverageMutation.isPending
                        ? 'Marking...'
                        : 'Mark as Call Out'}
                </button>
            )}

            {canMarkNoShow && (
                <button
                    type="button"
                    disabled={
                        coveragePending
                    }
                    onClick={(
                        event,
                    ) => {
                        event.stopPropagation()

                        void handleMarkNoShow()
                    }}
                    className="rounded-lg border border-red-300 bg-red-50 px-3 py-2 text-xs font-semibold text-red-700 hover:bg-red-100 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {requireReplacementMutation.isPending
                        ? 'Marking...'
                        : 'Mark as No Show'}
                </button>
            )}

            {openCoverageMutation.isError && (
                <p className="basis-full text-xs text-red-600">
                    Unable to create Coverage.
                </p>
            )}

            {requireReplacementMutation.isError && (
                <p className="basis-full text-xs text-red-600">
                    Unable to create Coverage.
                </p>
            )}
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