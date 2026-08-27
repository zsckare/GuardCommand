// src/schedule/pages/SchedulePage.tsx

import {
    useEffect,
} from 'react'

import {
    ScheduleToolbar,
} from '../components/ScheduleToolbar'

import {
    useScheduleView,
} from '../hooks/useScheduleView'

import {
    useScheduleRange,
} from '../hooks/useScheduleRange'

import {
    useShifts,
} from '../hooks/useShifts'

import {
    useScheduleGeneralSettings,
} from '../settings/hooks/useScheduleGeneralSettings'

import {
    toLocalDateTimeString,
} from '../utils/dateTime'

import {
    useBranches,
} from '../../branches/hooks/useBranches'

import {
    useEmployees,
} from '../../employees/hooks/useEmployees'

export function SchedulePage() {

    const schedule =
        useScheduleView()

    /*
     * ------------------------------------------------
     * Branches
     * ------------------------------------------------
     */

    const branchesQuery =
        useBranches()

    const branches =
        branchesQuery.data ??
        []

    /*
     * Select the first available Branch by default.
     *
     * This only runs when the Schedule does not
     * already have a Branch selected.
     */

    useEffect(
        () => {

            if (
                schedule.selectedBranchId !=
                null
            ) {
                return
            }

            const firstBranch =
                branches[0]

            if (!firstBranch) {
                return
            }

            schedule.changeBranch(
                firstBranch.id,
            )
        },
        [
            branches,
            schedule.selectedBranchId,
        ],
    )

    /*
     * ------------------------------------------------
     * Employees
     * ------------------------------------------------
     *
     * Only employees with access to the selected
     * Branch are loaded.
     */

    const employeesQuery =
        useEmployees(
            schedule.selectedBranchId ??
                undefined,
        )

    const employees =
        employeesQuery.data ??
        []

    /*
     * ------------------------------------------------
     * Schedule Settings
     * ------------------------------------------------
     */

    const settingsQuery =
        useScheduleGeneralSettings()

    const settings =
        settingsQuery.data

    /*
     * ------------------------------------------------
     * Visible Schedule Range
     * ------------------------------------------------
     *
     * The UI only uses weekStartDay.
     *
     * weekStartTime remains an internal business
     * setting and does not affect how the calendar
     * is visually divided.
     */

    const range =
        useScheduleRange({
            selectedDate:
                schedule.selectedDate,

            viewMode:
                schedule.viewMode,

            weekStartDay:
                settings?.weekStartDay ??
                'MONDAY',
        })

    /*
     * The Schedule API works with LocalDateTime,
     * therefore we intentionally do NOT use
     * Date.toISOString().
     */

    const from =
        toLocalDateTimeString(
            range.start,
        )

    const to =
        toLocalDateTimeString(
            range.end,
        )

    /*
     * ------------------------------------------------
     * Shifts
     * ------------------------------------------------
     */

    const shiftsQuery =
        useShifts({
            branchId:
                schedule.selectedBranchId,

            from,
            to,
        })

    const shifts =
        shiftsQuery.data ??
        []

    /*
     * ------------------------------------------------
     * Publish Week
     * ------------------------------------------------
     *
     * API integration will replace this temporary
     * console.log.
     */

    function handlePublishWeek() {

        if (
            !schedule.selectedBranchId
        ) {
            return
        }

        console.log(
            'Publish week',
            {
                branchId:
                    schedule.selectedBranchId,

                weekStart:
                    formatLocalDate(
                        range.start,
                    ),
            },
        )
    }

    /*
     * ------------------------------------------------
     * Render
     * ------------------------------------------------
     */

    return (
        <section className="space-y-6">

            {/* Page Header */}

            <div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Schedule
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Build and manage employee
                    schedules across clients,
                    locations and sites.
                </p>

            </div>

            {/* Toolbar */}

            <ScheduleToolbar
                selectedBranchId={
                    schedule.selectedBranchId
                }

                selectedDate={
                    schedule.selectedDate
                }

                viewMode={
                    schedule.viewMode
                }

                groupBy={
                    schedule.groupBy
                }

                filters={
                    schedule.filters
                }

                onBranchChange={
                    schedule.changeBranch
                }

                onViewModeChange={
                    schedule.setViewMode
                }

                onGroupByChange={
                    schedule.setGroupBy
                }

                onEmployeeFilterChange={
                    schedule
                        .setEmployeeFilter
                }

                onClientFilterChange={
                    schedule
                        .setClientFilter
                }

                onLocationFilterChange={
                    schedule
                        .setLocationFilter
                }

                onSiteFilterChange={
                    schedule
                        .setSiteFilter
                }

                onPrevious={
                    schedule.goPrevious
                }

                onToday={
                    schedule.goToday
                }

                onNext={
                    schedule.goNext
                }

                onClearFilters={
                    schedule.clearFilters
                }

                onPublishWeek={
                    handlePublishWeek
                }
            />

            {/* Schedule */}

            {schedule.selectedBranchId ? (

                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">

                    {/* Range Header */}

                    <div className="flex items-center justify-between border-b border-gray-200 px-5 py-4">

                        <div>

                            <div className="text-sm font-semibold text-gray-900">

                                {formatRangeLabel(
                                    range.start,
                                    range.end,
                                    schedule.viewMode,
                                )}

                            </div>

                            <div className="mt-1 text-xs text-gray-500">

                                {schedule.viewMode ===
                                'week'
                                    ? 'Week View'
                                    : 'Day View'}

                                {' · '}

                                Grouped by{' '}

                                {formatGroupBy(
                                    schedule.groupBy,
                                )}

                            </div>

                        </div>

                        {!shiftsQuery.isLoading &&
                            !shiftsQuery.isError && (

                            <div className="text-sm text-gray-500">

                                {shifts.length}{' '}

                                {shifts.length === 1
                                    ? 'shift'
                                    : 'shifts'}

                            </div>

                        )}

                    </div>

                    {/* Loading */}

                    {shiftsQuery.isLoading && (

                        <div className="px-6 py-20 text-center">

                            <p className="text-sm text-gray-500">
                                Loading shifts...
                            </p>

                        </div>

                    )}

                    {/* Error */}

                    {shiftsQuery.isError && (

                        <div className="px-6 py-20 text-center">

                            <p className="text-sm font-semibold text-gray-900">
                                Unable to load shifts
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Please try again.
                            </p>

                        </div>

                    )}

                    {/* Loaded */}

                    {!shiftsQuery.isLoading &&
                        !shiftsQuery.isError && (

                        <div className="p-6">

                            {shifts.length ===
                            0 ? (

                                <div className="rounded-lg border border-dashed border-gray-300 px-6 py-16 text-center">

                                    <p className="text-sm font-semibold text-gray-900">
                                        No shifts
                                    </p>

                                    <p className="mt-1 text-sm text-gray-500">
                                        There are no
                                        shifts in this
                                        schedule range
                                        yet.
                                    </p>

                                </div>

                            ) : (

                                /*
                                 * Temporary Shift list.
                                 *
                                 * This will be replaced
                                 * by ScheduleGrid.
                                 */

                                <div className="space-y-2">

                                    {shifts.map(
                                        (
                                            shift,
                                        ) => (

                                            <div
                                                key={
                                                    shift.id
                                                }
                                                className="rounded-lg border border-gray-200 px-4 py-3"
                                            >

                                                <div className="flex items-center justify-between gap-4">

                                                    <div className="min-w-0">

                                                        <p className="text-sm font-semibold text-gray-900">

                                                            {formatShiftTime(
                                                                shift.startLocalDateTime,
                                                            )}

                                                            {' – '}

                                                            {formatShiftTime(
                                                                shift.endLocalDateTime,
                                                            )}

                                                        </p>

                                                        <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-gray-500">

                                                            <span>

                                                                {shift.employeeId
                                                                    ? 'Assigned Shift'
                                                                    : 'Open Shift'}

                                                            </span>

                                                            {shift.breaks.length >
                                                                0 && (

                                                                <>
                                                                    <span>
                                                                        ·
                                                                    </span>

                                                                    <span>

                                                                        {
                                                                            shift
                                                                                .breaks
                                                                                .length
                                                                        }{' '}

                                                                        {shift
                                                                            .breaks
                                                                            .length ===
                                                                        1
                                                                            ? 'break'
                                                                            : 'breaks'}

                                                                    </span>
                                                                </>

                                                            )}

                                                        </div>

                                                    </div>

                                                    <div className="flex shrink-0 items-center gap-3">

                                                        <PublicationStatusBadge
                                                            status={
                                                                shift.publicationStatus
                                                            }
                                                        />

                                                        {shift.lifecycleStatus ===
                                                            'CANCELLED' && (

                                                            <span className="rounded-full bg-gray-100 px-2 py-1 text-xs font-semibold text-gray-600">
                                                                Cancelled
                                                            </span>

                                                        )}

                                                    </div>

                                                </div>

                                            </div>

                                        ),
                                    )}

                                </div>

                            )}

                        </div>

                    )}

                </div>

            ) : (

                /*
                 * No Branch selected.
                 */

                <div className="rounded-xl border border-dashed border-gray-300 bg-white px-6 py-20 text-center">

                    {branchesQuery.isLoading ? (

                        <p className="text-sm text-gray-500">
                            Loading branches...
                        </p>

                    ) : (

                        <>
                            <p className="text-sm font-semibold text-gray-900">
                                No Branch Available
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Create a Branch before
                                working with the
                                Schedule.
                            </p>
                        </>

                    )}

                </div>

            )}

        </section>
    )
}

/*
 * ------------------------------------------------
 * Publication Status
 * ------------------------------------------------
 */

function PublicationStatusBadge({
    status,
}: {
    status:
        'DRAFT' |
        'PUBLISHED'
}) {

    if (
        status ===
        'PUBLISHED'
    ) {
        return (
            <span className="rounded-full bg-gray-900 px-2 py-1 text-xs font-semibold text-white">
                Published
            </span>
        )
    }

    return (
        <span className="rounded-full bg-gray-100 px-2 py-1 text-xs font-semibold text-gray-600">
            Draft
        </span>
    )
}

/*
 * ------------------------------------------------
 * Range Label
 * ------------------------------------------------
 */

function formatRangeLabel(
    start: Date,
    end: Date,
    viewMode:
        'week' | 'day',
): string {

    if (
        viewMode ===
        'day'
    ) {
        return new Intl.DateTimeFormat(
            'en-US',
            {
                weekday:
                    'long',

                month:
                    'long',

                day:
                    'numeric',

                year:
                    'numeric',
            },
        ).format(
            start,
        )
    }

    const visibleEnd =
        new Date(
            end,
        )

    visibleEnd.setDate(
        visibleEnd.getDate() -
            1,
    )

    const startLabel =
        new Intl.DateTimeFormat(
            'en-US',
            {
                month:
                    'short',

                day:
                    'numeric',
            },
        ).format(
            start,
        )

    const endLabel =
        new Intl.DateTimeFormat(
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
            visibleEnd,
        )

    return (
        `${startLabel} – ${endLabel}`
    )
}

/*
 * ------------------------------------------------
 * Local Date
 * ------------------------------------------------
 */

function formatLocalDate(
    date: Date,
): string {

    const year =
        date.getFullYear()

    const month =
        String(
            date.getMonth() +
                1,
        )
            .padStart(
                2,
                '0',
            )

    const day =
        String(
            date.getDate(),
        )
            .padStart(
                2,
                '0',
            )

    return (
        `${year}-${month}-${day}`
    )
}

/*
 * ------------------------------------------------
 * Shift Time
 * ------------------------------------------------
 */

function formatShiftTime(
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

/*
 * ------------------------------------------------
 * Group By
 * ------------------------------------------------
 */

function formatGroupBy(
    value:
        | 'employee'
        | 'client'
        | 'location'
        | 'site',
): string {

    switch (value) {

        case 'employee':
            return 'Employee'

        case 'client':
            return 'Client'

        case 'location':
            return 'Location'

        case 'site':
            return 'Site'
    }
}