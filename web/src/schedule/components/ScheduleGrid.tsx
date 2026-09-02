// src/schedule/components/ScheduleGrid.tsx

import {
    useState,
} from 'react'

import {
    ShiftContextMenu,
} from './ShiftContextMenu'

import type {
    Employee,
} from '../../employees/types'

import type {
    Client,
} from '../../clients/types'

import type {
    Location,
} from '../../locations/types'

import type {
    Site,
} from '../../sites/types'

import type {
    ScheduleGroupBy,
    ScheduleViewMode,
    Shift,
} from '../types'

export type ScheduleMoveShiftContext = {
    shift: Shift
    employeeId: string | null
    date: Date
}

export type ScheduleCreateShiftContext = {
    employeeId:
        string | null

    clientId:
        string | null

    locationId:
        string | null

    siteId:
        string | null

    date: Date
}

type ScheduleGridProps = {
    rangeStart: Date

    groupBy:
        ScheduleGroupBy

    employees:
        Employee[]

    clients:
        Client[]

    locations:
        Location[]

    sites:
        Site[]

    shifts:
        Shift[]

    coverageShiftIds:
        string[]

    employeeFilterId:
        string | null

    onCreateShift: (
        context:
            ScheduleCreateShiftContext,
    ) => void

    onEditShift: (
        shift: Shift,
    ) => void

    onReassignEmployee: (
        shift: Shift,
    ) => void

    onFindReplacement: (
        shift: Shift,
    ) => void

    onClockInShift: (
        shift: Shift,
    ) => void

    onClockOutShift: (
        shift: Shift,
    ) => void

    onConfirmShift: (
        shift: Shift,
    ) => void

    onCancelShift: (
        shift: Shift,
    ) => void

    onMoveShift: (
        context:
            ScheduleMoveShiftContext,
    ) => void

    viewMode:
        ScheduleViewMode

    useMilitaryTime?: boolean
}

type ScheduleGroup = {
    id: string

    title: string

    subtitle:
        string | null

    rows:
        ScheduleEmployeeRow[]
}

type ScheduleEmployeeRow = {
    id: string

    title: string

    subtitle:
        string | null

    employeeId:
        string | null

    clientId:
        string | null

    locationId:
        string | null

    siteId:
        string | null

    shifts:
        Shift[]
}

export function ScheduleGrid({
    rangeStart,
    groupBy,
    employees,
    clients,
    locations,
    sites,
    shifts,
    coverageShiftIds,
    employeeFilterId,
    onCreateShift,
    onEditShift,
    onReassignEmployee,
    onFindReplacement,
    onClockInShift,
    onClockOutShift,
    onConfirmShift,
    onCancelShift,
    onMoveShift,
    viewMode,
    useMilitaryTime = false,
}: ScheduleGridProps) {

    const [
        draggedShift,
        setDraggedShift,
    ] = useState<Shift | null>(
        null,
    )

    const [
        dragTargetKey,
        setDragTargetKey,
    ] = useState<string | null>(
        null,
    )

    const days =
        buildVisibleDays(
            rangeStart,
            viewMode,
        )

    const gridColumnsClass =
        viewMode ===
        'day'
            ? 'grid-cols-[220px_minmax(400px,1fr)]'
            : 'grid-cols-[220px_repeat(7,minmax(125px,1fr))]'

    const activeShifts =
        shifts.filter(
            (shift) =>
                shift.lifecycleStatus !==
                'CANCELLED',
        )

    const visibleEmployees =
        buildVisibleEmployees(
            employees,
            employeeFilterId,
        )

    const groups =
        buildGroups({
            groupBy,
            employees:
                visibleEmployees,
            clients,
            locations,
            sites,
            shifts:
                activeShifts,
        })

    return (
        /*
         * Keep the Schedule inside a bounded viewport so large employee/group
         * lists do not make the whole page grow indefinitely.
         *
         * Mantiene Schedule dentro de un viewport limitado para que listas
         * grandes de empleados/grupos no hagan crecer toda la página.
         */
        <div className="max-h-[70vh] overflow-auto rounded-lg border border-gray-200">

            <div
                className={
                    viewMode ===
                    'day'
                        ? 'min-w-[650px]'
                        : 'min-w-[1100px]'
                }
            >

                <ScheduleHeader
                    days={
                        days
                    }

                    gridColumnsClass={
                        gridColumnsClass
                    }
                />

                {groups.map(
                    (group) => (

                        <ScheduleGroupSection
                            key={
                                group.id
                            }

                            group={
                                group
                            }

                            days={
                                days
                            }

                            viewMode={
                                viewMode
                            }

                            useMilitaryTime={
                                useMilitaryTime
                            }

                            gridColumnsClass={
                                gridColumnsClass
                            }

                            showGroupHeader={
                                groupBy !==
                                'employee'
                            }

                            showAssignmentContext={
                                groupBy ===
                                'employee'
                            }

                            clients={
                                clients
                            }

                            locations={
                                locations
                            }

                            sites={
                                sites
                            }

                            coverageShiftIds={
                                coverageShiftIds
                            }

                            onCreateShift={
                                onCreateShift
                            }

                            onEditShift={
                                onEditShift
                            }

                            onReassignEmployee={
                                onReassignEmployee
                            }

                            onFindReplacement={
                                onFindReplacement
                            }

                            onClockInShift={
                                onClockInShift
                            }

                            onClockOutShift={
                                onClockOutShift
                            }

                            onConfirmShift={
                                onConfirmShift
                            }

                            onCancelShift={
                                onCancelShift
                            }

                            dragAndDropEnabled={
                                true
                            }

                            groupBy={
                                groupBy
                            }

                            onMoveShift={
                                onMoveShift
                            }

                            draggedShift={
                                draggedShift
                            }

                            onDragShiftChange={(shift) => {
                                setDraggedShift(
                                    shift,
                                )

                                if (!shift) {
                                    setDragTargetKey(
                                        null,
                                    )
                                }
                            }}

                            dragTargetKey={
                                dragTargetKey
                            }

                            onDragTargetChange={
                                setDragTargetKey
                            }
                        />

                    ),
                )}

                {groups.length ===
                    0 && (

                    <div className="border-b border-gray-200 px-6 py-10 text-center">

                        <p className="text-sm font-semibold text-gray-900">
                            No schedule groups
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            There are no active
                            records available for
                            this grouping.
                        </p>

                    </div>

                )}

            </div>

        </div>
    )
}

/*
 * ------------------------------------------------
 * Schedule Header
 * ------------------------------------------------
 */

function ScheduleHeader({
    days,
    gridColumnsClass,
}: {
    days:
        Date[]

    gridColumnsClass:
        string
}) {

    return (
        <div
            className={[
                'sticky top-0 z-30 grid border-b border-gray-200 bg-gray-50',
                gridColumnsClass,
            ].join(
                ' ',
            )}
        >

            <div className="sticky left-0 z-40 border-r border-gray-200 bg-gray-50 px-4 py-3">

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
    )
}

/*
 * ------------------------------------------------
 * Schedule Group
 * ------------------------------------------------
 */

function ScheduleGroupSection({
    group,
    days,
    viewMode,
    useMilitaryTime,
    gridColumnsClass,
    showGroupHeader,
    showAssignmentContext,
    clients,
    locations,
    sites,
    coverageShiftIds,
    onCreateShift,
    onEditShift,
    onReassignEmployee,
    onFindReplacement,
    onClockInShift,
    onClockOutShift,
    onConfirmShift,
    onCancelShift,
    dragAndDropEnabled,
    groupBy,
    onMoveShift,
    draggedShift,
    onDragShiftChange,
    dragTargetKey,
    onDragTargetChange,
}: {
    group:
        ScheduleGroup

    days:
        Date[]

    viewMode:
        ScheduleViewMode

    useMilitaryTime:
        boolean

    gridColumnsClass:
        string

    showGroupHeader:
        boolean

    showAssignmentContext:
        boolean

    clients:
        Client[]

    locations:
        Location[]

    sites:
        Site[]

    coverageShiftIds:
        string[]

    onCreateShift: (
        context:
            ScheduleCreateShiftContext,
    ) => void

    onEditShift: (
        shift: Shift,
    ) => void

    onReassignEmployee: (
        shift: Shift,
    ) => void

    onFindReplacement: (shift: Shift) => void

    onClockInShift: (shift: Shift) => void
    onClockOutShift: (shift: Shift) => void
    onConfirmShift: (shift: Shift) => void
    onCancelShift: (shift: Shift) => void

    dragAndDropEnabled:
        boolean

    groupBy:
        ScheduleGroupBy

    onMoveShift: (
        context:
            ScheduleMoveShiftContext,
    ) => void

    draggedShift:
        Shift | null

    onDragShiftChange: (
        shift: Shift | null,
    ) => void

    dragTargetKey:
        string | null

    onDragTargetChange: (
        key: string | null,
    ) => void
}) {

    return (
        <div>

            {showGroupHeader && (

                <div className="border-b border-gray-200 bg-gray-100 px-4 py-3">

                    <div className="flex items-center gap-3">

                        <p className="text-sm font-semibold text-gray-900">
                            {group.title}
                        </p>

                        {group.subtitle && (

                            <span className="text-xs text-gray-500">
                                {group.subtitle}
                            </span>

                        )}

                    </div>

                </div>

            )}

            {group.rows.map(
                (row) => (

                    <ScheduleEmployeeRowView
                        key={
                            row.id
                        }

                        row={
                            row
                        }

                        days={
                            days
                        }

                        viewMode={
                            viewMode
                        }

                        useMilitaryTime={
                            useMilitaryTime
                        }

                        gridColumnsClass={
                            gridColumnsClass
                        }

                        showAssignmentContext={
                            showAssignmentContext
                        }

                        clients={
                            clients
                        }

                        locations={
                            locations
                        }

                        sites={
                            sites
                        }

                        coverageShiftIds={
                            coverageShiftIds
                        }

                        onCreateShift={
                            onCreateShift
                        }

                        onEditShift={
                            onEditShift
                        }

                        onReassignEmployee={
                            onReassignEmployee
                        }

                        onFindReplacement={
                            onFindReplacement
                        }

                        onClockInShift={
                            onClockInShift
                        }

                        onClockOutShift={
                            onClockOutShift
                        }

                        onConfirmShift={
                            onConfirmShift
                        }

                        onCancelShift={
                            onCancelShift
                        }

                        dragAndDropEnabled={
                            dragAndDropEnabled
                        }

                        groupBy={
                            groupBy
                        }

                        onMoveShift={
                            onMoveShift
                        }

                        draggedShift={
                            draggedShift
                        }

                        onDragShiftChange={
                            onDragShiftChange
                        }

                        dragTargetKey={
                            dragTargetKey
                        }

                        onDragTargetChange={
                            onDragTargetChange
                        }
                    />

                ),
            )}

            {group.rows.length ===
                0 && (

                <div className="border-b border-gray-200 px-6 py-5 text-sm text-gray-400">
                    No employees or shifts
                    in this group.
                </div>

            )}

        </div>
    )
}

/*
 * ------------------------------------------------
 * Employee Row
 * ------------------------------------------------
 */

function ScheduleEmployeeRowView({
    row,
    days,
    viewMode,
    useMilitaryTime,
    gridColumnsClass,
    showAssignmentContext,
    clients,
    locations,
    sites,
    coverageShiftIds,
    onCreateShift,
    onEditShift,
    onReassignEmployee,
    onFindReplacement,
    onClockInShift,
    onClockOutShift,
    onConfirmShift,
    onCancelShift,
    dragAndDropEnabled,
    groupBy,
    onMoveShift,
    draggedShift,
    onDragShiftChange,
    dragTargetKey,
    onDragTargetChange,
}: {
    row:
        ScheduleEmployeeRow

    days:
        Date[]

    viewMode:
        ScheduleViewMode

    useMilitaryTime:
        boolean

    gridColumnsClass:
        string

    showAssignmentContext:
        boolean

    clients:
        Client[]

    locations:
        Location[]

    sites:
        Site[]

    coverageShiftIds:
        string[]

    onCreateShift: (
        context:
            ScheduleCreateShiftContext,
    ) => void

    onEditShift: (
        shift: Shift,
    ) => void

    onReassignEmployee: (
        shift: Shift,
    ) => void

    onFindReplacement: (shift: Shift) => void

    onClockInShift: (shift: Shift) => void
    onClockOutShift: (shift: Shift) => void
    onConfirmShift: (shift: Shift) => void
    onCancelShift: (shift: Shift) => void

    dragAndDropEnabled:
        boolean

    groupBy:
        ScheduleGroupBy

    onMoveShift: (
        context:
            ScheduleMoveShiftContext,
    ) => void

    draggedShift:
        Shift | null

    onDragShiftChange: (
        shift: Shift | null,
    ) => void

    dragTargetKey:
        string | null

    onDragTargetChange: (
        key: string | null,
    ) => void
}) {

    return (
        <div
            className={[
                'grid min-h-28 border-b border-gray-200',
                gridColumnsClass,
            ].join(
                ' ',
            )}
        >

            <div className="sticky left-0 z-20 border-r border-gray-200 bg-white px-4 py-4">

                <p className="truncate text-sm font-semibold text-gray-900">
                    {row.title}
                </p>

                {row.subtitle && (

                    <p className="mt-1 truncate text-xs text-gray-500">
                        {row.subtitle}
                    </p>

                )}

            </div>

            {days.map(
                (day) => {

                    const dayKey =
                        toDateKey(
                            day,
                        )

                    const dropTargetKey =
                        `${row.id}:${dayKey}`

                    const canDropShift =
                        dragAndDropEnabled &&
                        draggedShift != null &&
                        isShiftDropAllowed({
                            groupBy,
                            shift:
                                draggedShift,
                            row,
                        })

                    const isActiveDropTarget =
                        canDropShift &&
                        dragTargetKey ===
                        dropTargetKey

                    const dayShifts =
                        row.shifts.filter(
                            (shift) =>
                                shiftDateKey(
                                    shift
                                        .startLocalDateTime,
                                ) ===
                                dayKey,
                        )

                    return (
                        <div
                            key={
                                dayKey
                            }

                            onDragOver={(event) => {
                                if (
                                    !canDropShift
                                ) {
                                    event.dataTransfer.dropEffect =
                                        'none'

                                    return
                                }

                                event.preventDefault()
                                event.dataTransfer.dropEffect =
                                    'move'

                                onDragTargetChange(
                                    dropTargetKey,
                                )
                            }}

                            onDragLeave={(event) => {
                                const nextTarget =
                                    event.relatedTarget

                                if (
                                    nextTarget instanceof Node &&
                                    event.currentTarget.contains(
                                        nextTarget,
                                    )
                                ) {
                                    return
                                }

                                if (
                                    dragTargetKey ===
                                    dropTargetKey
                                ) {
                                    onDragTargetChange(
                                        null,
                                    )
                                }
                            }}

                            onDrop={(event) => {
                                if (
                                    !canDropShift ||
                                    !draggedShift
                                ) {
                                    return
                                }

                                event.preventDefault()

                                onDragTargetChange(
                                    null,
                                )

                                onMoveShift({
                                    shift:
                                        draggedShift,
                                    employeeId:
                                        row.employeeId,
                                    date:
                                        new Date(day),
                                })

                                onDragShiftChange(
                                    null,
                                )
                            }}

                            onDoubleClick={() =>
                                onCreateShift({
                                    employeeId:
                                        row.employeeId,

                                    clientId:
                                        row.clientId,

                                    locationId:
                                        row.locationId,

                                    siteId:
                                        row.siteId,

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
                                isActiveDropTarget
                                    ? row.employeeId
                                        ? 'bg-blue-50 ring-2 ring-inset ring-blue-300'
                                        : 'bg-violet-50 ring-2 ring-inset ring-violet-300'
                                    : '',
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

                                            useMilitaryTime={
                                                useMilitaryTime
                                            }

                                            viewMode={
                                                viewMode
                                            }

                                            showAssignmentContext={
                                                showAssignmentContext
                                            }

                                            clients={
                                                clients
                                            }

                                            locations={
                                                locations
                                            }

                                            sites={
                                                sites
                                            }

                                            coverageNeeded={
                                                coverageShiftIds.includes(
                                                    shift.id,
                                                )
                                            }

                                            onEditShift={
                                                onEditShift
                                            }

                                            onReassignEmployee={
                                                onReassignEmployee
                                            }

                                            onFindReplacement={
                                                onFindReplacement
                                            }

                                            onClockInShift={
                                                onClockInShift
                                            }

                                            onClockOutShift={
                                                onClockOutShift
                                            }

                                            onConfirmShift={
                                                onConfirmShift
                                            }

                                            onCancelShift={
                                                onCancelShift
                                            }

                                            draggable={
                                                dragAndDropEnabled
                                            }

                                            onDragStart={
                                                onDragShiftChange
                                            }

                                            onDragEnd={() =>
                                                onDragShiftChange(
                                                    null,
                                                )
                                            }

                                            isDragging={
                                                draggedShift?.id ===
                                                shift.id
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

/*
 * ------------------------------------------------
 * Shift Card Router
 * ------------------------------------------------
 */

function ShiftCard({
    shift,
    useMilitaryTime,
    viewMode,
    showAssignmentContext,
    clients,
    locations,
    sites,
    coverageNeeded,
    onEditShift,
    onReassignEmployee,
    onFindReplacement,
    onClockInShift,
    onClockOutShift,
    onConfirmShift,
    onCancelShift,
    draggable,
    onDragStart,
    onDragEnd,
    isDragging,
}: {
    shift: Shift
    viewMode: ScheduleViewMode
    showAssignmentContext: boolean
    clients: Client[]
    locations: Location[]
    sites: Site[]
    coverageNeeded: boolean
    onEditShift: (shift: Shift) => void
    onReassignEmployee: (shift: Shift) => void
    onFindReplacement: (shift: Shift) => void
    onClockInShift: (shift: Shift) => void
    onClockOutShift: (shift: Shift) => void
    onConfirmShift: (shift: Shift) => void
    onCancelShift: (shift: Shift) => void
    draggable: boolean
    onDragStart: (shift: Shift) => void
    onDragEnd: () => void
    isDragging: boolean
    useMilitaryTime: boolean
}) {
    const [
        menuPosition,
        setMenuPosition,
    ] = useState<{
        x: number
        y: number
    } | null>(null)

    const client =
        clients.find(
            (item) =>
                item.id === shift.clientId,
        )

    const location =
        locations.find(
            (item) =>
                item.id === shift.locationId,
        )

    const site =
        shift.siteId
            ? sites.find(
                (item) =>
                    item.id === shift.siteId,
            )
            : undefined

    function openMenuAt(
        x: number,
        y: number,
    ) {
        setMenuPosition({
            x,
            y,
        })
    }

    const card =
        viewMode === 'day'
            ? (
                <DayShiftCard
                    shift={shift}
                    clientName={client?.name ?? null}
                    locationName={location?.name ?? null}
                    locationTimezone={location?.timezone ?? null}
                    useMilitaryTime={useMilitaryTime}
                    siteName={site?.name ?? null}
                    coverageNeeded={coverageNeeded}
                    onEditShift={onEditShift}
                    draggable={draggable}
                    onDragStart={onDragStart}
                    onDragEnd={onDragEnd}
                    isDragging={isDragging}
                />
            )
            : (
                <WeekShiftCard
                    shift={shift}
                    showAssignmentContext={showAssignmentContext}
                    clientName={client?.name ?? null}
                    locationName={location?.name ?? null}
                    locationTimezone={location?.timezone ?? null}
                    useMilitaryTime={useMilitaryTime}
                    siteName={site?.name ?? null}
                    coverageNeeded={coverageNeeded}
                    onEditShift={onEditShift}
                    draggable={draggable}
                    onDragStart={onDragStart}
                    onDragEnd={onDragEnd}
                    isDragging={isDragging}
                />
            )

    return (
        <div
            className="relative"
            onContextMenu={(event) => {
                event.preventDefault()
                event.stopPropagation()

                openMenuAt(
                    event.clientX,
                    event.clientY,
                )
            }}
        >
            {card}

            <button
                type="button"
                aria-label="Shift actions"
                title="Shift actions"
                onClick={(event) => {
                    event.stopPropagation()

                    const rect =
                        event.currentTarget
                            .getBoundingClientRect()

                    openMenuAt(
                        rect.right,
                        rect.bottom + 4,
                    )
                }}
                onDoubleClick={(event) => {
                    event.stopPropagation()
                }}
                className="absolute right-1.5 top-1.5 z-10 flex size-7 items-center justify-center rounded-md bg-white/90 text-base font-semibold leading-none text-gray-500 shadow-sm ring-1 ring-gray-200 hover:bg-white hover:text-gray-900"
            >
                ⋯
            </button>

            {menuPosition && (
                <ShiftContextMenu
                    shift={shift}
                    x={menuPosition.x}
                    y={menuPosition.y}
                    onClose={() => {
                        setMenuPosition(null)
                    }}
                    onEdit={onEditShift}
                    onReassignEmployee={onReassignEmployee}
                    coverageNeeded={coverageNeeded}
                    onFindReplacement={onFindReplacement}
                    onClockIn={onClockInShift}
                    onClockOut={onClockOutShift}
                    onConfirmShift={onConfirmShift}
                    onCancelShift={onCancelShift}
                />
            )}
        </div>
    )
}

/*
 * ------------------------------------------------
 * Week Shift Card
 * ------------------------------------------------
 */

function WeekShiftCard({
    shift,
    showAssignmentContext,
    clientName,
    locationName,
    locationTimezone,
    useMilitaryTime,
    siteName,
    coverageNeeded,
    onEditShift,
    draggable,
    onDragStart,
    onDragEnd,
    isDragging,
}: {
    shift:
        Shift

    showAssignmentContext:
        boolean

    clientName:
        string | null

    locationName:
        string | null

    locationTimezone:
        string | null

    useMilitaryTime:
        boolean

    siteName:
        string | null

    coverageNeeded:
        boolean

    onEditShift: (
        shift: Shift,
    ) => void

    draggable:
        boolean

    onDragStart: (
        shift: Shift,
    ) => void

    onDragEnd:
        () => void

    isDragging:
        boolean
}) {

    return (
        <button
            draggable={
                draggable
            }

            onDragStart={(event) => {
                if (!draggable) {
                    return
                }

                event.dataTransfer.effectAllowed =
                    'move'

                /*
                 * Firefox requires at least one
                 * dataTransfer value for dragging.
                 */
                event.dataTransfer.setData(
                    'text/plain',
                    shift.id,
                )

                onDragStart(
                    shift,
                )
            }}

            onDragEnd={
                onDragEnd
            }
            type="button"

            onClick={(
                event,
            ) => {

                event.stopPropagation()

                onEditShift(
                    shift,
                )
            }}

            onDoubleClick={(
                event,
            ) => {

                event.stopPropagation()
            }}

            className={[
                'w-full rounded-lg border px-2.5 py-2 text-left shadow-xs transition',
                'hover:border-gray-400',
                'focus:outline-none focus:ring-2 focus:ring-gray-200',

                /*
                 * Operational status controls the card background.
                 *
                 * IN_PROGRESS uses the same amber background as the
                 * Open badge. COMPLETED uses the same green
                 * background as the Published badge.
                 */
                shift.lifecycleStatus ===
                'IN_PROGRESS'
                    ? 'border-amber-200 bg-amber-50 hover:bg-amber-50'
                    : shift.lifecycleStatus ===
                        'COMPLETED'
                        ? 'border-green-200 bg-green-50 hover:bg-green-50'
                        : shift.publicationStatus ===
                            'PUBLISHED'
                            ? 'border-gray-300 bg-white hover:bg-gray-50'
                            : 'border-dashed border-gray-300 bg-gray-50 hover:bg-gray-50',

                isDragging
                    ? 'opacity-50 ring-2 ring-gray-300'
                    : '',
            ].join(
                ' ',
            )}
        >

            <div className="text-xs font-semibold text-gray-900">

                {formatTime(shift.startLocalDateTime, useMilitaryTime)}

                {' – '}

                {formatTime(shift.endLocalDateTime, useMilitaryTime)}

                {shift.lifecycleStatus ===
                    'COMPLETED' &&
                    shift.payrollClockInUtc &&
                    shift.payrollClockOutUtc && (
                        <span className="mt-0.5 block text-[11px] font-medium text-green-700">
                            Payroll{' '}
                            {formatUtcTime(
                                shift.payrollClockInUtc,
                                locationTimezone,
                                useMilitaryTime,
                            )}
                            {' – '}
                            {formatUtcTime(
                                shift.payrollClockOutUtc,
                                locationTimezone,
                                useMilitaryTime,
                            )}
                        </span>
                    )}

            </div>

            {showAssignmentContext && (

                <div className="mt-1.5 space-y-0.5">

                    {clientName && (

                        <div className="truncate text-[11px] font-semibold text-gray-700">
                            {clientName}
                        </div>

                    )}

                    {locationName && (

                        <div className="truncate text-[11px] text-gray-500">
                            {locationName}
                        </div>

                    )}

                    {siteName && (

                        <div className="truncate text-[10px] text-gray-400">
                            {siteName}
                        </div>

                    )}

                </div>

            )}

            <div className="mt-2 flex flex-wrap items-center gap-1">

                {coverageNeeded && (
                    <ShiftBadge
                        label="Coverage Needed"
                        tone="warning"
                    />
                )}

                {shift.employeeId ==
                    null && (
                    <ShiftBadge
                        label="Open"
                        tone="warning"
                    />
                )}

                {isEmployeeClockedIn(
                    shift,
                ) && (
                    <ShiftBadge
                        label="Clocked In"
                        tone="brand"
                    />
                )}

                {isEmployeeClockedOut(
                    shift,
                ) && (
                    <ShiftBadge
                        label="Completed"
                        tone="success"
                    />
                )}

                {!isEmployeeClockedOut(
                    shift,
                ) &&
                    shift.lifecycleStatus ===
                        'IN_PROGRESS' &&
                    !isEmployeeClockedIn(
                        shift,
                    ) && (
                        <ShiftBadge
                            label="In Progress"
                            tone="brand"
                        />
                    )}

                {shift.lifecycleStatus !==
                    'COMPLETED' && (
                    <ShiftBadge
                        label={
                            isShiftConfirmed(
                                shift,
                            )
                                ? 'Guard Confirmed'
                                : shift.publicationStatus ===
                                    'PUBLISHED'
                                    ? 'Published'
                                    : 'Draft'
                        }
                        tone={
                            isShiftConfirmed(
                                shift,
                            ) ||
                            shift.publicationStatus ===
                                'PUBLISHED'
                                ? 'success'
                                : 'neutral'
                        }
                    />
                )}

                {shift.billableOt && (
                    <ShiftBadge
                        label="OT"
                        tone="brand"
                    />
                )}

                {shift.billableOnly && (
                    <ShiftBadge
                        label="Billing"
                        tone="brand"
                    />
                )}

                {shift.breaks.length >
                    0 && (
                    <span className="text-[10px] font-medium text-gray-500">
                        {shift.breaks.length}{' '}
                        {shift.breaks.length ===
                            1
                            ? 'break'
                            : 'breaks'}
                    </span>
                )}

            </div>

        </button>
    )
}

/*
 * ------------------------------------------------
 * Day Shift Card
 * ------------------------------------------------
 */

function DayShiftCard({
    shift,
    clientName,
    locationName,
    locationTimezone,
    useMilitaryTime,
    siteName,
    coverageNeeded,
    onEditShift,
    draggable,
    onDragStart,
    onDragEnd,
    isDragging,
}: {
    shift:
        Shift

    clientName:
        string | null

    locationName:
        string | null

    locationTimezone:
        string | null

    useMilitaryTime:
        boolean

    siteName:
        string | null

    coverageNeeded:
        boolean

    onEditShift: (
        shift: Shift,
    ) => void

    draggable:
        boolean

    onDragStart: (
        shift: Shift,
    ) => void

    onDragEnd:
        () => void

    isDragging:
        boolean
}) {

    const durationMinutes =
        getShiftDurationMinutes(
            shift,
        )

    return (
        <button
            type="button"

            draggable={
                draggable
            }

            onDragStart={(event) => {
                if (!draggable) {
                    return
                }

                event.dataTransfer.effectAllowed =
                    'move'

                /*
                 * Firefox requires at least one
                 * dataTransfer value for dragging.
                 */
                event.dataTransfer.setData(
                    'text/plain',
                    shift.id,
                )

                onDragStart(
                    shift,
                )
            }}

            onDragEnd={
                onDragEnd
            }

            onClick={(
                event,
            ) => {

                event.stopPropagation()

                onEditShift(
                    shift,
                )
            }}

            onDoubleClick={(
                event,
            ) => {

                event.stopPropagation()
            }}

            className={[
                'w-full rounded-lg border px-4 py-3 text-left shadow-xs transition',
                'hover:border-gray-400',
                'focus:outline-none focus:ring-2 focus:ring-gray-200',

                /*
                 * Keep the operational color language identical in
                 * day and week views.
                 */
                shift.lifecycleStatus ===
                'IN_PROGRESS'
                    ? 'border-amber-200 bg-amber-50 hover:bg-amber-50'
                    : shift.lifecycleStatus ===
                        'COMPLETED'
                        ? 'border-green-200 bg-green-50 hover:bg-green-50'
                        : shift.publicationStatus ===
                            'PUBLISHED'
                            ? 'border-gray-300 bg-white hover:bg-gray-50'
                            : 'border-dashed border-gray-300 bg-gray-50 hover:bg-gray-50',

                isDragging
                    ? 'opacity-50 ring-2 ring-gray-300'
                    : '',
            ].join(
                ' ',
            )}
        >

            <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">

                <div className="min-w-0">

                    <div className="flex flex-wrap items-center gap-x-3 gap-y-1">

                        <div>
                            <span className="text-sm font-semibold text-gray-900">

                                {formatTime(shift.startLocalDateTime, useMilitaryTime)}

                                {' – '}

                                {formatTime(shift.endLocalDateTime, useMilitaryTime)}

                            </span>

                            {shift.lifecycleStatus ===
                                'COMPLETED' &&
                                shift.payrollClockInUtc &&
                                shift.payrollClockOutUtc && (
                                    <div className="mt-0.5 text-xs font-medium text-green-700">
                                        Payroll{' '}
                                        {formatUtcTime(
                                            shift.payrollClockInUtc,
                                            locationTimezone,
                                            useMilitaryTime,
                                        )}
                                        {' – '}
                                        {formatUtcTime(
                                            shift.payrollClockOutUtc,
                                            locationTimezone,
                                            useMilitaryTime,
                                        )}
                                    </div>
                                )}
                        </div>

                        <span className="text-xs text-gray-500">
                            {formatDuration(
                                durationMinutes,
                            )}
                        </span>

                    </div>

                    <div className="mt-1.5 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-gray-500">

                        {clientName && (

                            <span className="font-semibold text-gray-700">
                                {clientName}
                            </span>

                        )}

                        {locationName && (
                            <>
                                {clientName && (
                                    <span>
                                        ·
                                    </span>
                                )}

                                <span>
                                    {locationName}
                                </span>
                            </>
                        )}

                        {siteName && (
                            <>
                                {(clientName ||
                                    locationName) && (
                                    <span>
                                        ·
                                    </span>
                                )}

                                <span>
                                    {siteName}
                                </span>
                            </>
                        )}

                    </div>

                </div>

                <div className="flex shrink-0 flex-wrap items-center gap-2">

                    {coverageNeeded && (
                        <ShiftBadge
                            label="Coverage Needed"
                            tone="warning"
                            size="md"
                        />
                    )}

                    {shift.employeeId ==
                        null && (
                        <ShiftBadge
                            label="Open Shift"
                            tone="warning"
                            size="md"
                        />
                    )}

                    {shift.breaks.length >
                        0 && (
                        <ShiftBadge
                            label={`${shift.breaks.length} ${
                                shift.breaks.length ===
                                1
                                    ? 'break'
                                    : 'breaks'
                            }`}
                            tone="neutral"
                            size="md"
                        />
                    )}

                    {shift.billableOt && (
                        <ShiftBadge
                            label="Billable OT"
                            tone="brand"
                            size="md"
                        />
                    )}

                    {shift.billableOnly && (
                        <ShiftBadge
                            label="Billable Only"
                            tone="brand"
                            size="md"
                        />
                    )}

                    {isEmployeeClockedIn(
                        shift,
                    ) && (
                        <ShiftBadge
                            label="Clocked In"
                            tone="brand"
                            size="md"
                        />
                    )}

                    {isEmployeeClockedOut(
                        shift,
                    ) && (
                        <ShiftBadge
                            label="Completed"
                            tone="success"
                            size="md"
                        />
                    )}

                    {!isEmployeeClockedOut(
                        shift,
                    ) &&
                        shift.lifecycleStatus ===
                            'IN_PROGRESS' &&
                        !isEmployeeClockedIn(
                            shift,
                        ) && (
                            <ShiftBadge
                                label="In Progress"
                                tone="brand"
                                size="md"
                            />
                        )}

                    {shift.lifecycleStatus !==
                        'COMPLETED' && (
                        <ShiftBadge
                            label={
                                isShiftConfirmed(
                                    shift,
                                )
                                    ? 'Guard Confirmed'
                                    : shift.publicationStatus ===
                                        'PUBLISHED'
                                        ? 'Published'
                                        : 'Draft'
                            }
                            tone={
                                isShiftConfirmed(
                                    shift,
                                ) ||
                                shift.publicationStatus ===
                                    'PUBLISHED'
                                    ? 'success'
                                    : 'neutral'
                            }
                            size="md"
                        />
                    )}

                </div>

            </div>

        </button>
    )
}

/**
 * Returns true while the guard has an open attendance session.
 *
 * We intentionally use the employee clock fields instead of only the
 * lifecycle status because these timestamps are the actual attendance
 * state shown elsewhere in Schedule.
 */
function isEmployeeClockedIn(
    shift: Shift,
): boolean {
    return (
        shift.employeeClockInUtc != null &&
        shift.employeeClockOutUtc == null
    )
}

/**
 * Returns true when employee attendance has both a Clock In and Clock Out.
 */
function isEmployeeClockedOut(
    shift: Shift,
): boolean {
    return (
        shift.employeeClockInUtc != null &&
        shift.employeeClockOutUtc != null
    )
}

/**
 * A guard confirmation is valid only for the exact current Shift revision.
 * Admin edits increment version, so the card automatically falls back to
 * Published until the employee confirms again.
 */
function isShiftConfirmed(
    shift: Shift,
): boolean {
    return (
        shift.employeeConfirmedAt != null &&
        shift.employeeConfirmedVersion ===
            shift.version
    )
}

type ShiftBadgeProps = {
    label: string
    tone:
        | 'neutral'
        | 'success'
        | 'warning'
        | 'brand'
    size?: 'sm' | 'md'
}

function ShiftBadge({
    label,
    tone,
    size = 'sm',
}: ShiftBadgeProps) {

    const toneClass =
        tone === 'success'
            ? 'border-green-200 bg-green-50 text-green-700'
            : tone === 'warning'
                ? 'border-amber-200 bg-amber-50 text-amber-700'
                : tone === 'brand'
                    ? 'border-blue-200 bg-blue-50 text-blue-700'
                    : 'border-gray-200 bg-gray-50 text-gray-600'

    const sizeClass =
        size === 'md'
            ? 'px-2 py-1 text-xs'
            : 'px-1.5 py-0.5 text-[10px]'

    return (
        <span
            className={[
                'inline-flex items-center rounded-md border font-semibold',
                toneClass,
                sizeClass,
            ].join(
                ' ',
            )}
        >
            {label}
        </span>
    )
}

/*
 * ------------------------------------------------
 * Build Groups
 * ------------------------------------------------
 */

function buildGroups({
    groupBy,
    employees,
    clients,
    locations,
    sites,
    shifts,
}: {
    groupBy:
        ScheduleGroupBy

    employees:
        Employee[]

    clients:
        Client[]

    locations:
        Location[]

    sites:
        Site[]

    shifts:
        Shift[]
}): ScheduleGroup[] {

    switch (groupBy) {

        case 'employee':
            return buildEmployeeGroups(
                employees,
                shifts,
            )

        case 'client':
            return buildClientGroups(
                clients,
                employees,
                shifts,
            )

        case 'location':
            return buildLocationGroups(
                locations,
                clients,
                employees,
                shifts,
            )

        case 'site':
            return buildSiteGroups(
                sites,
                locations,
                clients,
                employees,
                shifts,
            )
    }
}

/*
 * ------------------------------------------------
 * Employee Groups
 * ------------------------------------------------
 */

function buildEmployeeGroups(
    employees: Employee[],
    shifts: Shift[],
): ScheduleGroup[] {

    const rows:
        ScheduleEmployeeRow[] =
        []

    const openShifts =
        shifts.filter(
            (shift) =>
                shift.employeeId ==
                null,
        )

    rows.push(
        createOpenShiftRow({
            id:
                'open-shifts',

            shifts:
                openShifts,

            clientId:
                null,

            locationId:
                null,

            siteId:
                null,
        }),
    )

    for (
        const employee of
        employees
    ) {

        rows.push(
            createEmployeeRow({
                id:
                    `employee:${employee.id}`,

                employee,

                shifts:
                    shifts.filter(
                        (shift) =>
                            shift.employeeId ===
                            employee.id,
                    ),

                clientId:
                    null,

                locationId:
                    null,

                siteId:
                    null,
            }),
        )
    }

    return [
        {
            id:
                'employees',

            title:
                'Employees',

            subtitle:
                null,

            rows,
        },
    ]
}

/*
 * ------------------------------------------------
 * Client Groups
 * ------------------------------------------------
 */

function buildClientGroups(
    clients: Client[],
    employees: Employee[],
    shifts: Shift[],
): ScheduleGroup[] {

    return clients
        .filter(
            (client) =>
                client.status ===
                'ACTIVE',
        )
        .sort(
            (a, b) =>
                a.name.localeCompare(
                    b.name,
                ),
        )
        .map(
            (client) => {

                const groupShifts =
                    shifts.filter(
                        (shift) =>
                            shift.clientId ===
                            client.id,
                    )

                return {
                    id:
                        `client:${client.id}`,

                    title:
                        client.name,

                    subtitle:
                        client.code ||
                        null,

                    rows:
                        buildEmployeeRowsForGroup({
                            groupId:
                                `client:${client.id}`,

                            employees,

                            shifts:
                                groupShifts,

                            clientId:
                                client.id,

                            locationId:
                                null,

                            siteId:
                                null,
                        }),
                }
            },
        )
}

/*
 * ------------------------------------------------
 * Location Groups
 * ------------------------------------------------
 */

function buildLocationGroups(
    locations: Location[],
    clients: Client[],
    employees: Employee[],
    shifts: Shift[],
): ScheduleGroup[] {

    return locations
        .filter(
            (location) =>
                location.status ===
                'ACTIVE',
        )
        .sort(
            (a, b) =>
                a.name.localeCompare(
                    b.name,
                ),
        )
        .map(
            (location) => {

                const client =
                    clients.find(
                        (item) =>
                            item.id ===
                            location.clientId,
                    )

                const groupShifts =
                    shifts.filter(
                        (shift) =>
                            shift.locationId ===
                            location.id,
                    )

                return {
                    id:
                        `location:${location.id}`,

                    title:
                        location.name,

                    subtitle:
                        client?.name ??
                        null,

                    rows:
                        buildEmployeeRowsForGroup({
                            groupId:
                                `location:${location.id}`,

                            employees,

                            shifts:
                                groupShifts,

                            clientId:
                                location.clientId,

                            locationId:
                                location.id,

                            siteId:
                                null,
                        }),
                }
            },
        )
}

/*
 * ------------------------------------------------
 * Site Groups
 * ------------------------------------------------
 */

function buildSiteGroups(
    sites: Site[],
    locations: Location[],
    clients: Client[],
    employees: Employee[],
    shifts: Shift[],
): ScheduleGroup[] {

    return sites
        .filter(
            (site) =>
                site.status ===
                'ACTIVE',
        )
        .sort(
            (a, b) =>
                a.name.localeCompare(
                    b.name,
                ),
        )
        .map(
            (site) => {

                const location =
                    locations.find(
                        (item) =>
                            item.id ===
                            site.locationId,
                    )

                const client =
                    location
                        ? clients.find(
                            (item) =>
                                item.id ===
                                location.clientId,
                        )
                        : undefined

                const groupShifts =
                    shifts.filter(
                        (shift) =>
                            shift.siteId ===
                            site.id,
                    )

                return {
                    id:
                        `site:${site.id}`,

                    title:
                        site.name,

                    subtitle:
                        [
                            client?.name,
                            location?.name,
                        ]
                            .filter(
                                Boolean,
                            )
                            .join(
                                ' · ',
                            ) ||
                        null,

                    rows:
                        buildEmployeeRowsForGroup({
                            groupId:
                                `site:${site.id}`,

                            employees,

                            shifts:
                                groupShifts,

                            clientId:
                                location
                                    ?.clientId ??
                                null,

                            locationId:
                                site.locationId,

                            siteId:
                                site.id,
                        }),
                }
            },
        )
}

/*
 * ------------------------------------------------
 * Group Employee Rows
 * ------------------------------------------------
 */

function buildEmployeeRowsForGroup({
    groupId,
    employees,
    shifts,
    clientId,
    locationId,
    siteId,
}: {
    groupId:
        string

    employees:
        Employee[]

    shifts:
        Shift[]

    clientId:
        string | null

    locationId:
        string | null

    siteId:
        string | null
}): ScheduleEmployeeRow[] {

    const rows:
        ScheduleEmployeeRow[] =
        []

    for (
        const employee of
        employees
    ) {

        const employeeShifts =
            shifts.filter(
                (shift) =>
                    shift.employeeId ===
                    employee.id,
            )

        if (
            employeeShifts.length ===
            0
        ) {
            continue
        }

        rows.push(
            createEmployeeRow({
                id:
                    `${groupId}:employee:${employee.id}`,

                employee,

                shifts:
                    employeeShifts,

                clientId,

                locationId,

                siteId,
            }),
        )
    }

    const openShifts =
        shifts.filter(
            (shift) =>
                shift.employeeId ==
                null,
        )

    rows.push(
        createOpenShiftRow({
            id:
                `${groupId}:open`,

            shifts:
                openShifts,

            clientId,

            locationId,

            siteId,
        }),
    )

    return rows
}

/*
 * ------------------------------------------------
 * Employee Row Factory
 * ------------------------------------------------
 */

function createEmployeeRow({
    id,
    employee,
    shifts,
    clientId,
    locationId,
    siteId,
}: {
    id:
        string

    employee:
        Employee

    shifts:
        Shift[]

    clientId:
        string | null

    locationId:
        string | null

    siteId:
        string | null
}): ScheduleEmployeeRow {

    return {
        id,

        title:
            employeeName(
                employee,
            ),

        subtitle:
            employee.employeeNumber ||
            null,

        employeeId:
            employee.id,

        clientId,

        locationId,

        siteId,

        shifts,
    }
}

/*
 * ------------------------------------------------
 * Open Shift Row Factory
 * ------------------------------------------------
 */

function createOpenShiftRow({
    id,
    shifts,
    clientId,
    locationId,
    siteId,
}: {
    id:
        string

    shifts:
        Shift[]

    clientId:
        string | null

    locationId:
        string | null

    siteId:
        string | null
}): ScheduleEmployeeRow {

    return {
        id,

        title:
            'Open Shifts',

        subtitle:
            'Unassigned',

        employeeId:
            null,

        clientId,

        locationId,

        siteId,

        shifts,
    }
}

/*
 * ------------------------------------------------
 * Shift Drop Scope
 * ------------------------------------------------
 *
 * Employee grouping:
 * Any employee/open-shift row is a valid target.
 *
 * Client/Location/Site grouping:
 * A shift may only move between rows that belong
 * to the same grouping entity as the shift.
 */

function isShiftDropAllowed({
    groupBy,
    shift,
    row,
}: {
    groupBy:
        ScheduleGroupBy

    shift:
        Shift

    row:
        ScheduleEmployeeRow
}): boolean {

    switch (groupBy) {

        case 'employee':
            return true

        case 'client':
            return (
                row.clientId ===
                shift.clientId
            )

        case 'location':
            return (
                row.locationId ===
                shift.locationId
            )

        case 'site':
            return (
                row.siteId ===
                shift.siteId
            )
    }
}

/*
 * ------------------------------------------------
 * Visible Employees
 * ------------------------------------------------
 */

function buildVisibleEmployees(
    employees: Employee[],
    employeeFilterId:
        string | null,
): Employee[] {

    return employees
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
                employeeName(
                    a,
                ).localeCompare(
                    employeeName(
                        b,
                    ),
                ),
        )
}

/*
 * ------------------------------------------------
 * Visible Days
 * ------------------------------------------------
 */

function buildVisibleDays(
    start: Date,

    viewMode:
        ScheduleViewMode,
): Date[] {

    if (
        viewMode ===
        'day'
    ) {

        return [
            new Date(
                start,
            ),
        ]
    }

    return buildWeekDays(
        start,
    )
}

/*
 * ------------------------------------------------
 * Week Days
 * ------------------------------------------------
 */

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

/*
 * ------------------------------------------------
 * Employee Name
 * ------------------------------------------------
 */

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

/*
 * ------------------------------------------------
 * Date Key
 * ------------------------------------------------
 */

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

/*
 * ------------------------------------------------
 * Shift Date Key
 * ------------------------------------------------
 */

function shiftDateKey(
    value: string,
): string {

    return value.substring(
        0,
        10,
    )
}

/*
 * ------------------------------------------------
 * Time
 * ------------------------------------------------
 */

/**
 * Formats an absolute UTC clock in the Shift Location timezone.
 *
 * Formatea un clock UTC absoluto usando el timezone de la Location del Shift.
 *
 * Scheduled Shift values are already Location-local wall-clock values, while
 * Payroll/Attendance/Billing clocks are absolute UTC instants. Using the
 * browser timezone here would make the same Shift appear one or more hours
 * earlier/later for administrators located in another timezone.
 *
 * Los valores Scheduled ya son horas locales de la Location, mientras que los
 * clocks de Payroll/Attendance/Billing son instantes UTC absolutos. Usar aquí
 * el timezone del navegador haría que el mismo Shift aparezca una o más horas
 * antes/después para administradores ubicados en otro timezone.
 */
function formatUtcTime(
    value: string,
    timeZone: string | null,
    useMilitaryTime: boolean,
): string {

    const date =
        new Date(
            value,
        )

    if (
        Number.isNaN(
            date.getTime(),
        )
    ) {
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
                    ? {
                        timeZone,
                    }
                    : {}),
            },
        )

    const parts =
        formatter.formatToParts(
            date,
        )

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

    if (
        !hour ||
        !minute
    ) {
        return formatter.format(
            date,
        )
    }

    if (useMilitaryTime) {
        return `${hour}${minute}`
    }

    const dayPeriod =
        parts.find(
            (part) =>
                part.type === 'dayPeriod',
        )?.value ??
        ''

    return `${hour}:${minute} ${dayPeriod}`
        .trim()
}

function formatTime(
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

    const hour =
        Number(match[1])

    const minute =
        match[2]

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

/*
 * ------------------------------------------------
 * Shift Duration
 * ------------------------------------------------
 */

function getShiftDurationMinutes(
    shift: Shift,
): number {

    const start =
        parseLocalDateTime(
            shift.startLocalDateTime,
        )

    const end =
        parseLocalDateTime(
            shift.endLocalDateTime,
        )

    if (
        !start ||
        !end
    ) {
        return 0
    }

    return Math.max(
        0,
        Math.round(
            (
                end.getTime() -
                start.getTime()
            ) /
                60000,
        ),
    )
}

/*
 * ------------------------------------------------
 * Duration Label
 * ------------------------------------------------
 */

function formatDuration(
    minutes: number,
): string {

    const hours =
        Math.floor(
            minutes /
                60,
        )

    const remainingMinutes =
        minutes %
        60

    if (
        hours ===
        0
    ) {
        return `${remainingMinutes}m`
    }

    if (
        remainingMinutes ===
        0
    ) {
        return `${hours}h`
    }

    return `${hours}h ${remainingMinutes}m`
}

/*
 * ------------------------------------------------
 * Local DateTime Parser
 * ------------------------------------------------
 *
 * Shift LocalDateTimes represent local Schedule
 * time. We parse the individual date/time
 * components instead of treating the value as UTC.
 */

function parseLocalDateTime(
    value: string,
): Date | null {

    const [
        datePart,
        timePart,
    ] =
        value.split(
            'T',
        )

    if (
        !datePart ||
        !timePart
    ) {
        return null
    }

    const [
        yearValue,
        monthValue,
        dayValue,
    ] =
        datePart.split(
            '-',
        )

    const [
        hourValue,
        minuteValue,
        secondValue = '0',
    ] =
        timePart.split(
            ':',
        )

    const year =
        Number(
            yearValue,
        )

    const month =
        Number(
            monthValue,
        )

    const day =
        Number(
            dayValue,
        )

    const hour =
        Number(
            hourValue,
        )

    const minute =
        Number(
            minuteValue,
        )

    const second =
        Number(
            secondValue,
        )

    if (
        !Number.isFinite(
            year,
        ) ||
        !Number.isFinite(
            month,
        ) ||
        !Number.isFinite(
            day,
        ) ||
        !Number.isFinite(
            hour,
        ) ||
        !Number.isFinite(
            minute,
        ) ||
        !Number.isFinite(
            second,
        )
    ) {
        return null
    }

    return new Date(
        year,
        month - 1,
        day,
        hour,
        minute,
        second,
        0,
    )
}

