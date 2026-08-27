// src/schedule/components/ScheduleToolbar.tsx

import type {
    ScheduleFilters,
    ScheduleGroupBy,
    ScheduleViewMode,
} from '../types'

import type {
    ScheduleRealtimeStatus,
} from '../hooks/useScheduleRealtime'

import {
    useBranches,
} from '../../branches/hooks/useBranches'

import {
    useEmployees,
} from '../../employees/hooks/useEmployees'

import {
    useClients,
} from '../../clients/hooks/useClients'

import {
    useLocations,
} from '../../locations/hooks/useLocations'

import {
    useSites,
} from '../../sites/hooks/useSites'

type ScheduleToolbarProps = {

    selectedBranchId:
        string | null

    selectedDate:
        Date

    viewMode:
        ScheduleViewMode

    groupBy:
        ScheduleGroupBy

    filters:
        ScheduleFilters

    realtimeStatus:
        ScheduleRealtimeStatus

    /*
     * ------------------------------------------------
     * Week Publication
     * ------------------------------------------------
     */

    isWeekPublished:
        boolean

    isWeekPublicationLoading:
        boolean

    isWeekPublicationPending:
        boolean

    onPublishWeek:
        () => void

    onUnpublishWeek:
        () => void

    /*
     * ------------------------------------------------
     * Actions
     * ------------------------------------------------
     */

    onBranchChange:
        (branchId: string | null) => void

    onViewModeChange:
        (mode: ScheduleViewMode) => void

    onGroupByChange:
        (groupBy: ScheduleGroupBy) => void

    onEmployeeFilterChange:
        (employeeId: string | null) => void

    onClientFilterChange:
        (clientId: string | null) => void

    onLocationFilterChange:
        (locationId: string | null) => void

    onSiteFilterChange:
        (siteId: string | null) => void

    onPrevious:
        () => void

    onToday:
        () => void

    onNext:
        () => void

    onClearFilters:
        () => void
}

export function ScheduleToolbar({

    selectedBranchId,
    selectedDate,
    viewMode,
    groupBy,
    filters,
    realtimeStatus,

    isWeekPublished,
    isWeekPublicationLoading,
    isWeekPublicationPending,

    onBranchChange,
    onViewModeChange,
    onGroupByChange,
    onEmployeeFilterChange,
    onClientFilterChange,
    onLocationFilterChange,
    onSiteFilterChange,
    onPrevious,
    onToday,
    onNext,
    onClearFilters,
    onPublishWeek,
    onUnpublishWeek,

}: ScheduleToolbarProps) {

    const branchesQuery =
        useBranches()

    const employeesQuery =
        useEmployees()

    const clientsQuery =
        useClients()

    const locationsQuery =
        useLocations(
            filters.clientId ?? '',
        )

    const sitesQuery =
        useSites(
            filters.locationId ?? '',
        )

    const branches =
        branchesQuery.data ??
        []

    const employees =
        employeesQuery.data ??
        []

    /*
     * Only Clients that belong to the
     * active Branch should appear.
     */

    const clients =
        (
            clientsQuery.data ??
            []
        ).filter(
            (client) =>
                !selectedBranchId ||
                client.branchId ===
                    selectedBranchId,
        )

    const locations =
        (
            locationsQuery.data ??
            []
        ).filter(
            (location) =>
                !selectedBranchId ||
                location.branchId ===
                    selectedBranchId,
        )

    const sites =
        sitesQuery.data ??
        []

    const hasFilters =
        filters.employeeId != null ||
        filters.clientId != null ||
        filters.locationId != null ||
        filters.siteId != null

    /*
     * Disable publication actions while:
     *
     * - there is no selected Branch
     * - Week State is loading
     * - Publish/Unpublish mutation is running
     */

    const publicationDisabled =
        !selectedBranchId ||
        isWeekPublicationLoading ||
        isWeekPublicationPending

    return (
        <div className="space-y-4 rounded-xl border border-gray-200 bg-white p-5 shadow-xs">

            {/* Top row */}

            <div className="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">

                <div className="flex flex-wrap items-center gap-3">

                    <SelectField
                        label="Branch"

                        value={
                            selectedBranchId ??
                            ''
                        }

                        onChange={(
                            value,
                        ) =>
                            onBranchChange(
                                value ||
                                null,
                            )
                        }

                        className="min-w-56"
                    >
                        <option value="">
                            Select Branch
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
                    </SelectField>

                    <div className="flex items-end gap-2">

                        <ToolbarButton
                            onClick={
                                onPrevious
                            }

                            ariaLabel="Previous"
                        >
                            ←
                        </ToolbarButton>

                        <ToolbarButton
                            onClick={
                                onToday
                            }
                        >
                            Today
                        </ToolbarButton>

                        <ToolbarButton
                            onClick={
                                onNext
                            }

                            ariaLabel="Next"
                        >
                            →
                        </ToolbarButton>

                    </div>

                    <div className="ml-1 self-end pb-2 text-sm font-semibold text-gray-900">

                        {formatSelectedDate(
                            selectedDate,
                            viewMode,
                        )}

                    </div>

                </div>

                <div className="flex flex-wrap items-end gap-3">

                    <RealtimeStatusBadge
                        status={
                            realtimeStatus
                        }
                    />

                    <SelectField
                        label="View"

                        value={
                            viewMode
                        }

                        onChange={(
                            value,
                        ) =>
                            onViewModeChange(
                                value as
                                    ScheduleViewMode,
                            )
                        }
                    >
                        <option value="week">
                            Week
                        </option>

                        <option value="day">
                            Day
                        </option>
                    </SelectField>

                    <SelectField
                        label="Group By"

                        value={
                            groupBy
                        }

                        onChange={(
                            value,
                        ) =>
                            onGroupByChange(
                                value as
                                    ScheduleGroupBy,
                            )
                        }

                        className="min-w-40"
                    >
                        <option value="employee">
                            Employee
                        </option>

                        <option value="client">
                            Client
                        </option>

                        <option value="location">
                            Location
                        </option>

                        <option value="site">
                            Site
                        </option>
                    </SelectField>

                    {/*
                     * ----------------------------------------
                     * Publish / Unpublish Week
                     * ----------------------------------------
                     */}

                    <button
                        type="button"

                        onClick={
                            isWeekPublished
                                ? onUnpublishWeek
                                : onPublishWeek
                        }

                        disabled={
                            publicationDisabled
                        }

                        className={
                            isWeekPublished
                                ? 'inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50'
                                : 'inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50'
                        }
                    >
                        {isWeekPublicationPending
                            ? isWeekPublished
                                ? 'Unpublishing...'
                                : 'Publishing...'
                            : isWeekPublicationLoading
                                ? 'Loading...'
                                : isWeekPublished
                                    ? 'Unpublish Week'
                                    : 'Publish Week'}
                    </button>

                </div>

            </div>

            {/* Filters */}

            <div className="border-t border-gray-200 pt-4">

                <div className="flex flex-col gap-4 xl:flex-row xl:items-end">

                    <div className="grid flex-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">

                        <SelectField
                            label="Employee"

                            value={
                                filters.employeeId ??
                                ''
                            }

                            onChange={(
                                value,
                            ) =>
                                onEmployeeFilterChange(
                                    value ||
                                    null,
                                )
                            }
                        >
                            <option value="">
                                All Employees
                            </option>

                            {employees.map(
                                (employee) => (

                                    <option
                                        key={
                                            employee.id
                                        }

                                        value={
                                            employee.id
                                        }
                                    >
                                        {getEmployeeName(
                                            employee,
                                        )}
                                    </option>
                                ),
                            )}
                        </SelectField>

                        <SelectField
                            label="Client"

                            value={
                                filters.clientId ??
                                ''
                            }

                            onChange={(
                                value,
                            ) =>
                                onClientFilterChange(
                                    value ||
                                    null,
                                )
                            }

                            disabled={
                                !selectedBranchId
                            }
                        >
                            <option value="">
                                All Clients
                            </option>

                            {clients.map(
                                (client) => (

                                    <option
                                        key={
                                            client.id
                                        }

                                        value={
                                            client.id
                                        }
                                    >
                                        {
                                            client.name
                                        }
                                    </option>
                                ),
                            )}
                        </SelectField>

                        <SelectField
                            label="Location"

                            value={
                                filters.locationId ??
                                ''
                            }

                            onChange={(
                                value,
                            ) =>
                                onLocationFilterChange(
                                    value ||
                                    null,
                                )
                            }

                            disabled={
                                !filters.clientId
                            }
                        >
                            <option value="">
                                All Locations
                            </option>

                            {locations.map(
                                (location) => (

                                    <option
                                        key={
                                            location.id
                                        }

                                        value={
                                            location.id
                                        }
                                    >
                                        {
                                            location.name
                                        }
                                    </option>
                                ),
                            )}
                        </SelectField>

                        <SelectField
                            label="Site"

                            value={
                                filters.siteId ??
                                ''
                            }

                            onChange={(
                                value,
                            ) =>
                                onSiteFilterChange(
                                    value ||
                                    null,
                                )
                            }

                            disabled={
                                !filters.locationId
                            }
                        >
                            <option value="">
                                All Sites
                            </option>

                            {sites.map(
                                (site) => (

                                    <option
                                        key={
                                            site.id
                                        }

                                        value={
                                            site.id
                                        }
                                    >
                                        {
                                            site.name
                                        }
                                    </option>
                                ),
                            )}
                        </SelectField>

                    </div>

                    {hasFilters && (

                        <button
                            type="button"

                            onClick={
                                onClearFilters
                            }

                            className="h-10 shrink-0 px-2 text-sm font-semibold text-gray-500 hover:text-gray-900"
                        >
                            Clear Filters
                        </button>
                    )}

                </div>

            </div>

        </div>
    )
}

function RealtimeStatusBadge({
    status,
}: {
    status:
        ScheduleRealtimeStatus
}) {

    const label =
        status ===
            'LIVE'
            ? 'Live'
            : status ===
                'RECONNECTING'
                ? 'Reconnecting...'
                : status ===
                    'CONNECTING'
                    ? 'Connecting...'
                    : status ===
                        'OFFLINE'
                        ? 'Offline'
                        : 'Not connected'

    const dotClass =
        status ===
            'LIVE'
            ? 'bg-green-500'
            : status ===
                'CONNECTING' ||
                status ===
                    'RECONNECTING'
                ? 'bg-amber-500'
                : 'bg-red-500'

    return (
        <div className="flex h-10 items-center gap-2 self-end rounded-lg border border-gray-200 bg-gray-50 px-3">
            <span
                className={[
                    'size-2 rounded-full',
                    dotClass,
                ].join(
                    ' ',
                )}
            />

            <span className="text-xs font-semibold text-gray-600">
                {label}
            </span>
        </div>
    )
}

function SelectField({

    label,
    value,
    onChange,
    disabled = false,
    className = '',
    children,

}: {

    label: string

    value: string

    onChange:
        (value: string) => void

    disabled?: boolean

    className?: string

    children:
        React.ReactNode

}) {

    return (
        <label
            className={[
                'block',
                className,
            ].join(' ')}
        >
            <span className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </span>

            <select
                value={
                    value
                }

                disabled={
                    disabled
                }

                onChange={(
                    event,
                ) =>
                    onChange(
                        event.target.value,
                    )
                }

                className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100 disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-400"
            >
                {children}
            </select>
        </label>
    )
}

function ToolbarButton({

    children,
    onClick,
    ariaLabel,

}: {

    children:
        React.ReactNode

    onClick:
        () => void

    ariaLabel?: string

}) {

    return (
        <button
            type="button"

            onClick={
                onClick
            }

            aria-label={
                ariaLabel
            }

            className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
        >
            {children}
        </button>
    )
}

function formatSelectedDate(
    date: Date,
    viewMode:
        ScheduleViewMode,
): string {

    if (
        viewMode ===
        'day'
    ) {

        return new Intl.DateTimeFormat(
            'en-US',
            {
                weekday:
                    'short',

                month:
                    'short',

                day:
                    'numeric',

                year:
                    'numeric',
            },
        ).format(
            date,
        )
    }

    /*
     * Temporary display.
     *
     * Once the operational week helper is
     * connected, this will display the actual
     * configured week range.
     */

    return new Intl.DateTimeFormat(
        'en-US',
        {
            month:
                'short',

            day:
                'numeric',

            year:
                'numeric',
        },
    ).format(
        date,
    )
}

function getEmployeeName(
    employee: {
        firstName?: string
        lastName?: string
        employeeNumber?: string
    },
): string {

    const name =
        [
            employee.firstName,
            employee.lastName,
        ]
            .filter(Boolean)
            .join(' ')
            .trim()

    if (name) {
        return name
    }

    return (
        employee.employeeNumber ??
        'Employee'
    )
}