import { useMemo, useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'

import { useAuth } from '../../auth/hooks/useAuth'
import { employeesApi } from '../../employees/api/employeesApi'
import {
    useCreateTimeOff,
    useReviewTimeOff,
    useTimeOff,
    useUpdateTimeOff,
} from '../hooks/useTimeOff'
import type {
    TimeOffRequest,
    TimeOffStatus,
    TimeOffType,
} from '../types'

const TYPES: Array<{ value: TimeOffType; label: string }> = [
    { value: 'VACATION', label: 'Vacation' },
    { value: 'SICK', label: 'Sick' },
    { value: 'PERSONAL', label: 'Personal' },
    { value: 'UNPAID', label: 'Unpaid' },
    { value: 'OTHER', label: 'Other' },
]

export function TimeOffPage() {
    const { hasPermission } = useAuth()
    const [status, setStatus] = useState<TimeOffStatus | ''>('')
    const [employeeId, setEmployeeId] = useState('')
    const [editing, setEditing] = useState<TimeOffRequest | null>(null)
    const [formOpen, setFormOpen] = useState(false)

    const filters = useMemo(
        () => ({
            ...(status ? { status } : {}),
            ...(employeeId ? { employeeId } : {}),
        }),
        [status, employeeId],
    )

    const requests = useTimeOff(filters)
    const employees = useQuery({
        queryKey: ['employees', 'time-off-picker'],
        queryFn: () => employeesApi.list(),
        enabled: hasPermission('employee.view'),
    })

    return (
        <div className="space-y-6 p-8">
            <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">Time Off</h1>
                    <p className="mt-1 text-sm text-gray-500">
                        Review employee requests and surface existing schedule conflicts without changing shifts automatically.
                    </p>
                </div>
                {hasPermission('timeoff.create') && (
                    <button
                        type="button"
                        onClick={() => {
                            setEditing(null)
                            setFormOpen(true)
                        }}
                        className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white hover:bg-gray-800"
                    >
                        New request
                    </button>
                )}
            </div>

            <div className="grid gap-3 rounded-xl border border-gray-200 bg-white p-4 md:grid-cols-3">
                <label className="text-sm font-medium text-gray-700">
                    Status
                    <select
                        value={status}
                        onChange={(event) => setStatus(event.target.value as TimeOffStatus | '')}
                        className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm"
                    >
                        <option value="">All statuses</option>
                        <option value="PENDING">Pending</option>
                        <option value="APPROVED">Approved</option>
                        <option value="DENIED">Denied</option>
                        <option value="CANCELLED">Cancelled</option>
                    </select>
                </label>
                <label className="text-sm font-medium text-gray-700 md:col-span-2">
                    Employee
                    <select
                        value={employeeId}
                        onChange={(event) => setEmployeeId(event.target.value)}
                        className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm"
                    >
                        <option value="">All employees</option>
                        {(employees.data ?? []).map((employee) => (
                            <option key={employee.id} value={employee.id}>
                                {employee.firstName} {employee.lastName} · {employee.employeeNumber}
                            </option>
                        ))}
                    </select>
                </label>
            </div>

            {requests.isLoading && (
                <div className="rounded-xl border border-gray-200 bg-white p-8 text-sm text-gray-500">Loading Time Off…</div>
            )}

            {requests.isError && (
                <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                    Unable to load Time Off requests.
                </div>
            )}

            {!requests.isLoading && !requests.isError && (requests.data ?? []).length === 0 && (
                <div className="rounded-xl border border-gray-200 bg-white p-10 text-center text-sm text-gray-500">
                    No Time Off requests match the current filters.
                </div>
            )}

            <div className="space-y-4">
                {(requests.data ?? []).map((request) => (
                    <TimeOffCard
                        key={request.id}
                        request={request}
                        canUpdate={hasPermission('timeoff.update')}
                        canApprove={hasPermission('timeoff.approve')}
                        canDeny={hasPermission('timeoff.deny')}
                        canCancel={hasPermission('timeoff.cancel')}
                        onEdit={() => {
                            setEditing(request)
                            setFormOpen(true)
                        }}
                    />
                ))}
            </div>

            {formOpen && (
                <TimeOffFormDialog
                    request={editing}
                    employees={employees.data ?? []}
                    onClose={() => setFormOpen(false)}
                />
            )}
        </div>
    )
}

function TimeOffCard({
    request,
    canUpdate,
    canApprove,
    canDeny,
    canCancel,
    onEdit,
}: {
    request: TimeOffRequest
    canUpdate: boolean
    canApprove: boolean
    canDeny: boolean
    canCancel: boolean
    onEdit: () => void
}) {
    const approve = useReviewTimeOff('approve')
    const deny = useReviewTimeOff('deny')
    const cancel = useReviewTimeOff('cancel')

    async function review(action: 'approve' | 'deny' | 'cancel') {
        const promptText = action === 'deny' ? 'Reason for denial (optional)' : `${action} note (optional)`
        const note = window.prompt(promptText)
        if (note === null) return
        const mutation = action === 'approve' ? approve : action === 'deny' ? deny : cancel
        await mutation.mutateAsync({
            id: request.id,
            request: { note: note.trim() || null, expectedVersion: request.version },
        })
    }

    const busy = approve.isPending || deny.isPending || cancel.isPending

    return (
        <article className="rounded-xl border border-gray-200 bg-white p-5 shadow-sm">
            <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                    <div className="flex flex-wrap items-center gap-2">
                        <h2 className="font-semibold text-gray-900">{request.employeeName}</h2>
                        <StatusBadge status={request.status} />
                        <span className="rounded-full bg-gray-100 px-2 py-1 text-xs font-medium text-gray-600">
                            {TYPES.find((item) => item.value === request.typeCode)?.label ?? request.typeCode}
                        </span>
                    </div>
                    <p className="mt-1 text-xs text-gray-500">Employee #{request.employeeNumber}</p>
                </div>
                <div className="text-right text-sm text-gray-700">
                    <div>{formatDateTime(request.startAt)}</div>
                    <div className="text-gray-400">to {formatDateTime(request.endAt)}</div>
                </div>
            </div>

            {request.reason && <p className="mt-4 text-sm text-gray-700">{request.reason}</p>}
            {request.reviewNote && (
                <p className="mt-3 rounded-lg bg-gray-50 p-3 text-sm text-gray-600">
                    Review note: {request.reviewNote}
                </p>
            )}

            {request.conflicts.length > 0 && (
                <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 p-4">
                    <div className="text-sm font-semibold text-amber-900">
                        {request.conflicts.length} schedule conflict{request.conflicts.length === 1 ? '' : 's'}
                    </div>
                    <div className="mt-2 space-y-2">
                        {request.conflicts.map((conflict) => (
                            <div key={conflict.shiftId} className="text-xs text-amber-800">
                                {conflict.branchName} · {conflict.clientName} · {conflict.locationName}
                                {conflict.siteName ? ` · ${conflict.siteName}` : ''} · {formatDateTime(conflict.startAt)}–{formatDateTime(conflict.endAt)}
                            </div>
                        ))}
                    </div>
                    <p className="mt-2 text-xs text-amber-700">Existing shifts are not modified automatically.</p>
                </div>
            )}

            <div className="mt-5 flex flex-wrap gap-2">
                {request.status === 'PENDING' && canUpdate && (
                    <ActionButton label="Edit" onClick={onEdit} disabled={busy} />
                )}
                {request.status === 'PENDING' && canApprove && (
                    <ActionButton label="Approve" onClick={() => void review('approve')} disabled={busy} primary />
                )}
                {request.status === 'PENDING' && canDeny && (
                    <ActionButton label="Deny" onClick={() => void review('deny')} disabled={busy} />
                )}
                {(request.status === 'PENDING' || request.status === 'APPROVED') && canCancel && (
                    <ActionButton label="Cancel" onClick={() => void review('cancel')} disabled={busy} danger />
                )}
            </div>
        </article>
    )
}

function TimeOffFormDialog({
    request,
    employees,
    onClose,
}: {
    request: TimeOffRequest | null
    employees: Array<{ id: string; firstName: string; lastName: string; employeeNumber: string }>
    onClose: () => void
}) {
    const create = useCreateTimeOff()
    const update = useUpdateTimeOff()
    const [employeeId, setEmployeeId] = useState(request?.employeeId ?? employees[0]?.id ?? '')
    const [typeCode, setTypeCode] = useState<TimeOffType>(request?.typeCode ?? 'VACATION')
    const [startAt, setStartAt] = useState(request ? toLocalInput(request.startAt) : '')
    const [endAt, setEndAt] = useState(request ? toLocalInput(request.endAt) : '')
    const [reason, setReason] = useState(request?.reason ?? '')
    const [error, setError] = useState<string | null>(null)

    async function submit(event: FormEvent) {
        event.preventDefault()
        setError(null)
        if (!employeeId || !startAt || !endAt) {
            setError('Employee, start, and end are required.')
            return
        }
        const start = new Date(startAt)
        const end = new Date(endAt)
        if (!(start < end)) {
            setError('End must be after start.')
            return
        }
        try {
            if (request) {
                await update.mutateAsync({
                    id: request.id,
                    request: {
                        typeCode,
                        startAt: start.toISOString(),
                        endAt: end.toISOString(),
                        reason: reason.trim() || null,
                        expectedVersion: request.version,
                    },
                })
            } else {
                await create.mutateAsync({
                    employeeId,
                    typeCode,
                    startAt: start.toISOString(),
                    endAt: end.toISOString(),
                    reason: reason.trim() || null,
                })
            }
            onClose()
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Unable to save Time Off.')
        }
    }

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
            <form onSubmit={submit} className="w-full max-w-xl rounded-xl bg-white p-6 shadow-xl">
                <div className="flex items-center justify-between">
                    <h2 className="text-lg font-semibold text-gray-900">{request ? 'Edit Time Off' : 'New Time Off request'}</h2>
                    <button type="button" onClick={onClose} className="text-sm text-gray-500">Close</button>
                </div>

                <div className="mt-5 grid gap-4 md:grid-cols-2">
                    <label className="text-sm font-medium text-gray-700 md:col-span-2">
                        Employee
                        <select
                            disabled={Boolean(request)}
                            value={employeeId}
                            onChange={(event) => setEmployeeId(event.target.value)}
                            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2"
                        >
                            <option value="">Select employee</option>
                            {employees.map((employee) => (
                                <option key={employee.id} value={employee.id}>
                                    {employee.firstName} {employee.lastName} · {employee.employeeNumber}
                                </option>
                            ))}
                        </select>
                    </label>

                    <label className="text-sm font-medium text-gray-700 md:col-span-2">
                        Type
                        <select value={typeCode} onChange={(e) => setTypeCode(e.target.value as TimeOffType)} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2">
                            {TYPES.map((type) => <option key={type.value} value={type.value}>{type.label}</option>)}
                        </select>
                    </label>

                    <label className="text-sm font-medium text-gray-700">
                        Start
                        <input type="datetime-local" value={startAt} onChange={(e) => setStartAt(e.target.value)} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2" />
                    </label>
                    <label className="text-sm font-medium text-gray-700">
                        End
                        <input type="datetime-local" value={endAt} onChange={(e) => setEndAt(e.target.value)} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2" />
                    </label>

                    <label className="text-sm font-medium text-gray-700 md:col-span-2">
                        Reason
                        <textarea value={reason} onChange={(e) => setReason(e.target.value)} rows={4} className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2" />
                    </label>
                </div>

                {error && <div className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}

                <div className="mt-6 flex justify-end gap-2">
                    <button type="button" onClick={onClose} className="rounded-lg border border-gray-300 px-4 py-2 text-sm font-semibold text-gray-700">Cancel</button>
                    <button disabled={create.isPending || update.isPending} type="submit" className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">
                        {request ? 'Save changes' : 'Create request'}
                    </button>
                </div>
            </form>
        </div>
    )
}

function StatusBadge({ status }: { status: TimeOffStatus }) {
    const className = {
        PENDING: 'bg-amber-50 text-amber-700',
        APPROVED: 'bg-emerald-50 text-emerald-700',
        DENIED: 'bg-red-50 text-red-700',
        CANCELLED: 'bg-gray-100 text-gray-600',
    }[status]
    return <span className={`rounded-full px-2 py-1 text-xs font-semibold ${className}`}>{status}</span>
}

function ActionButton({
    label,
    onClick,
    disabled,
    primary = false,
    danger = false,
}: {
    label: string
    onClick: () => void
    disabled: boolean
    primary?: boolean
    danger?: boolean
}) {
    const style = primary
        ? 'bg-gray-900 text-white border-gray-900'
        : danger
            ? 'border-red-200 text-red-700 hover:bg-red-50'
            : 'border-gray-300 text-gray-700 hover:bg-gray-50'
    return (
        <button type="button" disabled={disabled} onClick={onClick} className={`rounded-lg border px-3 py-2 text-sm font-semibold disabled:opacity-50 ${style}`}>
            {label}
        </button>
    )
}

function formatDateTime(value: string): string {
    return new Intl.DateTimeFormat(undefined, {
        month: 'short', day: 'numeric', year: 'numeric', hour: '2-digit', minute: '2-digit',
    }).format(new Date(value))
}

function toLocalInput(value: string): string {
    const date = new Date(value)
    const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000)
    return local.toISOString().slice(0, 16)
}
