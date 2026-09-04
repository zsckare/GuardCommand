import { DatePicker } from '@/components/ui/DatePicker'
import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useClients } from '../../../clients/hooks/useClients'
import { useEmployees } from '../../../employees/hooks/useEmployees'
import { useLocations } from '../../../locations/hooks/useLocations'
import { useScheduleGeneralSettings } from '../../../schedule/settings/hooks/useScheduleGeneralSettings'
import { useShiftActivity } from '../hooks/useShiftActivity'
import type { ShiftActivityLifecycleStatus } from '../types'

const PAGE_SIZE = 25

function dateInputValue(date: Date) {
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
}

function initialFrom() {
    const date = new Date()
    date.setDate(date.getDate() - 6)
    return dateInputValue(date)
}

/**
 * Formats a Location-local scheduled datetime without converting it through
 * the browser timezone.
 *
 * Formatea un datetime Scheduled local de la Location sin convertirlo mediante
 * el timezone del navegador.
 */
function formatLocalDateTime(
    value: string,
    useMilitaryTime: boolean,
): string {
    const datePart =
        value.substring(
            0,
            10,
        )

    const date =
        new Date(
            `${datePart}T12:00:00`,
        )

    const dateLabel =
        Number.isNaN(date.getTime())
            ? datePart
            : new Intl.DateTimeFormat(
                'en-US',
                {
                    month: 'short',
                    day: 'numeric',
                },
            ).format(date)

    return `${dateLabel}, ${formatLocalTime(
        value,
        useMilitaryTime,
    )}`
}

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
 * Formats an absolute UTC timestamp in the Shift Location timezone.
 *
 * Formatea un timestamp UTC absoluto usando el timezone de la Location del
 * Shift.
 */
function formatUtcDateTime(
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

    const dateLabel =
        new Intl.DateTimeFormat(
            'en-US',
            {
                month: 'short',
                day: 'numeric',
                ...(timeZone
                    ? { timeZone }
                    : {}),
            },
        ).format(date)

    return `${dateLabel}, ${formatUtcTime(
        date,
        timeZone,
        useMilitaryTime,
    )}`
}

function formatUtcTime(
    date: Date,
    timeZone: string | null,
    useMilitaryTime: boolean,
): string {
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

function statusLabel(status: ShiftActivityLifecycleStatus) {
    return status.split('_').map((part) =>
        part.charAt(0) + part.slice(1).toLowerCase(),
    ).join(' ')
}

export function ShiftActivityPage() {
    const navigate = useNavigate()
    const [from, setFrom] = useState(initialFrom)
    const [to, setTo] = useState(() => dateInputValue(new Date()))
    const [clientId, setClientId] = useState('')
    const [locationId, setLocationId] = useState('')
    const [employeeId, setEmployeeId] = useState('')
    const [status, setStatus] = useState<ShiftActivityLifecycleStatus | ''>('')
    const [search, setSearch] = useState('')
    const [page, setPage] = useState(1)

    const clientsQuery = useClients()
    const employeesQuery = useEmployees()
    const locationsQuery = useLocations(clientId)
    const settingsQuery = useScheduleGeneralSettings()

    const useMilitaryTime =
        settingsQuery.data?.useMilitaryTime ??
        false

    const filters = useMemo(() => ({
        from: `${from}T00:00:00`,
        to: `${to}T23:59:59`,
        clientId: clientId || undefined,
        locationId: locationId || undefined,
        employeeId: employeeId || undefined,
        status: status || undefined,
        page,
        pageSize: PAGE_SIZE,
    }), [from, to, clientId, locationId, employeeId, status, page])

    const activityQuery = useShiftActivity(filters)

    // Search is intentionally client-side in V1 because the backend endpoint
    // does not expose a text-search parameter yet.
    const visibleItems = useMemo(() => {
        const items = activityQuery.data?.items ?? []
        const term = search.trim().toLowerCase()
        if (!term) return items
        return items.filter((item) => [
            item.employeeName,
            item.employeeNumber,
            item.clientName,
            item.locationName,
            item.siteName,
        ].some((value) => value?.toLowerCase().includes(term)))
    }, [activityQuery.data?.items, search])

    function resetPage() { setPage(1) }

    function clearFilters() {
        setFrom(initialFrom())
        setTo(dateInputValue(new Date()))
        setClientId('')
        setLocationId('')
        setEmployeeId('')
        setStatus('')
        setSearch('')
        setPage(1)
    }

    return (
        <section className="space-y-6">
            <div>
                <h1 className="text-2xl font-semibold text-gray-900">Shift Activity</h1>
                <p className="mt-1 text-sm text-gray-600">
                    Review active and completed shift operations across your organization.
                </p>
            </div>

            <div className="rounded-xl border border-gray-200 bg-white p-4">
                <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-4">
                    <label className="text-sm font-medium text-gray-700">From
                        <div className="mt-1">
                            <DatePicker
                                value={from}
                                onChange={(value) => {
                                    setFrom(value)
                                    resetPage()
                                }}
                            />
                        </div>
                    </label>
                    <label className="text-sm font-medium text-gray-700">To
                        <div className="mt-1">
                            <DatePicker
                                value={to}
                                onChange={(value) => {
                                    setTo(value)
                                    resetPage()
                                }}
                            />
                        </div>
                    </label>
                    <label className="text-sm font-medium text-gray-700">Client
                        <select value={clientId} onChange={(e) => { setClientId(e.target.value); setLocationId(''); resetPage() }} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal">
                            <option value="">All clients</option>
                            {(clientsQuery.data ?? []).map((client) => <option key={client.id} value={client.id}>{client.name}</option>)}
                        </select>
                    </label>
                    <label className="text-sm font-medium text-gray-700">Location
                        <select value={locationId} disabled={!clientId} onChange={(e) => { setLocationId(e.target.value); resetPage() }} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal disabled:bg-gray-50">
                            <option value="">All locations</option>
                            {(locationsQuery.data ?? []).map((location) => <option key={location.id} value={location.id}>{location.name}</option>)}
                        </select>
                    </label>
                    <label className="text-sm font-medium text-gray-700">Employee
                        <select value={employeeId} onChange={(e) => { setEmployeeId(e.target.value); resetPage() }} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal">
                            <option value="">All employees</option>
                            {(employeesQuery.data ?? []).map((employee) => <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>)}
                        </select>
                    </label>
                    <label className="text-sm font-medium text-gray-700">Status
                        <select value={status} onChange={(e) => { setStatus(e.target.value as ShiftActivityLifecycleStatus | ''); resetPage() }} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 font-normal">
                            <option value="">All statuses</option>
                            <option value="ACTIVE">Active</option>
                            <option value="IN_PROGRESS">In Progress</option>
                            <option value="COMPLETED">Completed</option>
                            <option value="CANCELLED">Cancelled</option>
                        </select>
                    </label>
                    <label className="text-sm font-medium text-gray-700 xl:col-span-2">Search this page
                        <div className="mt-1 flex gap-2">
                            <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Employee, client, location or site..." className="min-w-0 flex-1 rounded-lg border border-gray-300 px-3 py-2 font-normal" />
                            <button type="button" onClick={clearFilters} className="rounded-lg border border-gray-300 px-4 py-2 font-medium text-gray-700 hover:bg-gray-50">Clear</button>
                        </div>
                    </label>
                </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                {activityQuery.isLoading ? (
                    <div className="p-10 text-center text-sm text-gray-500">Loading shift activity...</div>
                ) : activityQuery.isError ? (
                    <div className="p-10 text-center"><p className="text-sm font-medium text-red-700">Unable to load Shift Activity.</p><button type="button" onClick={() => void activityQuery.refetch()} className="mt-3 text-sm font-medium text-gray-900 underline">Try again</button></div>
                ) : visibleItems.length === 0 ? (
                    <div className="p-10 text-center"><p className="font-medium text-gray-900">No shift activity found</p><p className="mt-1 text-sm text-gray-500">Try changing the date range or filters.</p></div>
                ) : (
                    <div className="overflow-x-auto">
                        <table className="min-w-full divide-y divide-gray-200 text-sm">
                            <thead className="bg-gray-50 text-left text-xs font-medium uppercase tracking-wide text-gray-500"><tr><th className="px-5 py-3">Employee</th><th className="px-5 py-3">Client / Site</th><th className="px-5 py-3">Shift</th><th className="px-5 py-3">Attendance</th><th className="px-5 py-3">Activity</th><th className="px-5 py-3">Status</th></tr></thead>
                            <tbody className="divide-y divide-gray-100">
                                {visibleItems.map((item) => (
                                    <tr
                                        key={item.shiftId}
                                        tabIndex={0}
                                        role="link"
                                        onClick={() =>
                                            navigate(
                                                `/operations/shift-activity/${item.shiftId}`,
                                            )
                                        }
                                        onKeyDown={(event) => {
                                            if (
                                                event.key === 'Enter' ||
                                                event.key === ' '
                                            ) {
                                                event.preventDefault()
                                                navigate(
                                                    `/operations/shift-activity/${item.shiftId}`,
                                                )
                                            }
                                        }}
                                        className="cursor-pointer hover:bg-gray-50 focus:bg-gray-50 focus:outline-none"
                                    >
                                        <td className="px-5 py-4"><div className="font-medium text-gray-900">{item.employeeName ?? 'Unassigned'}</div>{item.employeeNumber && <div className="text-xs text-gray-500">#{item.employeeNumber}</div>}</td>
                                        <td className="px-5 py-4"><div className="font-medium text-gray-900">{item.clientName}</div><div className="text-xs text-gray-500">{item.siteName ?? item.locationName}</div></td>
                                        <td className="whitespace-nowrap px-5 py-4">
                                            <div>
                                                {formatLocalDateTime(
                                                    item.startLocalDateTime,
                                                    useMilitaryTime,
                                                )}
                                            </div>
                                            <div className="text-xs text-gray-500">
                                                {formatLocalTime(
                                                    item.startLocalDateTime,
                                                    useMilitaryTime,
                                                )}{' – '}
                                                {formatLocalTime(
                                                    item.endLocalDateTime,
                                                    useMilitaryTime,
                                                )}
                                            </div>
                                        </td>
                                        <td className="whitespace-nowrap px-5 py-4 text-xs text-gray-600">
                                            {(() => {
                                                const locationTimezone =
                                                    locationsQuery.data
                                                        ?.find(
                                                            (location) =>
                                                                location.id ===
                                                                item.locationId,
                                                        )
                                                        ?.timezone ??
                                                    null

                                                return (
                                                    <>
                                                        <div>
                                                            In:{' '}
                                                            {formatUtcDateTime(
                                                                item.employeeClockInUtc,
                                                                locationTimezone,
                                                                useMilitaryTime,
                                                            )}
                                                        </div>
                                                        <div>
                                                            Out:{' '}
                                                            {formatUtcDateTime(
                                                                item.employeeClockOutUtc,
                                                                locationTimezone,
                                                                useMilitaryTime,
                                                            )}
                                                        </div>
                                                    </>
                                                )
                                            })()}
                                        </td>
                                        <td className="px-5 py-4 text-xs text-gray-600"><div>Tasks {item.taskCompletedCount}/{item.taskTotalCount} · Patrols {item.patrolCompletedCount}/{item.patrolTotalCount}</div><div className="mt-1">DAR {item.darCount} · Incidents {item.incidentCount}{item.highestIncidentSeverity ? ` · ${item.highestIncidentSeverity}` : ''}</div></td>
                                        <td className="px-5 py-4"><span className="inline-flex rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">{statusLabel(item.lifecycleStatus)}</span>{item.needsAttention && <div className="mt-2 text-xs font-medium text-amber-700">Needs attention</div>}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
                {activityQuery.data && activityQuery.data.totalPages > 1 && (
                    <div className="flex items-center justify-between border-t border-gray-200 px-5 py-4 text-sm"><span className="text-gray-500">{activityQuery.data.total} shifts · Page {activityQuery.data.page} of {activityQuery.data.totalPages}</span><div className="flex gap-2"><button type="button" disabled={page <= 1} onClick={() => setPage((value) => Math.max(1, value - 1))} className="rounded-lg border border-gray-300 px-3 py-1.5 font-medium disabled:opacity-40">Previous</button><button type="button" disabled={page >= activityQuery.data.totalPages} onClick={() => setPage((value) => value + 1)} className="rounded-lg border border-gray-300 px-3 py-1.5 font-medium disabled:opacity-40">Next</button></div></div>
                )}
            </div>
        </section>
    )
}
