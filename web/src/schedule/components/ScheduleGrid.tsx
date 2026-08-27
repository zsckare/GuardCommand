// src/schedule/components/ScheduleGrid.tsx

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
    Shift,
} from '../types'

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
    employeeFilterId,
    onCreateShift,
    onEditShift,
}: ScheduleGridProps) {

    const days =
        buildWeekDays(
            rangeStart,
        )

    const activeShifts =
        shifts.filter(
            (shift) =>
                shift.lifecycleStatus ===
                'ACTIVE',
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
        <div className="overflow-x-auto">

            <div className="min-w-[1100px]">

                <ScheduleHeader
                    days={
                        days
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

                            onCreateShift={
                                onCreateShift
                            }

                            onEditShift={
                                onEditShift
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

function ScheduleHeader({
    days,
}: {
    days:
        Date[]
}) {

    return (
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
    )
}

function ScheduleGroupSection({
    group,
    days,
    showGroupHeader,
    showAssignmentContext,
    clients,
    locations,
    sites,
    onCreateShift,
    onEditShift,
}: {
    group:
        ScheduleGroup

    days:
        Date[]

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

    onCreateShift: (
        context:
            ScheduleCreateShiftContext,
    ) => void

    onEditShift: (
        shift: Shift,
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

                        onCreateShift={
                            onCreateShift
                        }

                        onEditShift={
                            onEditShift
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

function ScheduleEmployeeRowView({
    row,
    days,
    showAssignmentContext,
    clients,
    locations,
    sites,
    onCreateShift,
    onEditShift,
}: {
    row:
        ScheduleEmployeeRow

    days:
        Date[]

    showAssignmentContext:
        boolean

    clients:
        Client[]

    locations:
        Location[]

    sites:
        Site[]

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

            <div className="border-r border-gray-200 px-4 py-4">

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
    showAssignmentContext,
    clients,
    locations,
    sites,
    onEditShift,
}: {
    shift:
        Shift

    showAssignmentContext:
        boolean

    clients:
        Client[]

    locations:
        Location[]

    sites:
        Site[]

    onEditShift: (
        shift: Shift,
    ) => void
}) {

    const client =
        clients.find(
            (item) =>
                item.id ===
                shift.clientId,
        )

    const location =
        locations.find(
            (item) =>
                item.id ===
                shift.locationId,
        )

    const site =
        shift.siteId
            ? sites.find(
                (item) =>
                    item.id ===
                    shift.siteId,
            )
            : undefined

    return (
        <button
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

            {showAssignmentContext && (

                <div className="mt-1.5 space-y-0.5">

                    {client && (

                        <div className="truncate text-[11px] font-semibold text-gray-700">
                            {client.name}
                        </div>

                    )}

                    {location && (

                        <div className="truncate text-[11px] text-gray-500">
                            {location.name}
                        </div>

                    )}

                    {site && (

                        <div className="truncate text-[10px] text-gray-400">
                            {site.name}
                        </div>

                    )}

                </div>

            )}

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

    if (
        openShifts.length >
        0
    ) {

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
    }

    return rows
}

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