import { useMemo, useState } from 'react'

import { useAuditLog } from '../hooks/useAuditLog'
import type {
    AuditLogFilters,
    AuditLogItem,
    AuditOutcome,
} from '../types'

const PAGE_SIZE = 50

function localDateTimeToIso(value: string): string | undefined {
    if (!value) return undefined

    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return undefined

    return date.toISOString()
}

function formatDate(value: string): string {
    return new Intl.DateTimeFormat(undefined, {
        dateStyle: 'medium',
        timeStyle: 'medium',
    }).format(new Date(value))
}

function prettify(value: string): string {
    return value
        .replaceAll('_', ' ')
        .toLowerCase()
        .replace(/\b\w/g, (character) => character.toUpperCase())
}

export function AuditLogPage() {
    const [page, setPage] = useState(1)
    const [actionCode, setActionCode] = useState('')
    const [entityType, setEntityType] = useState('')
    const [entityId, setEntityId] = useState('')
    const [actorEmployeeId, setActorEmployeeId] = useState('')
    const [requestId, setRequestId] = useState('')
    const [outcome, setOutcome] = useState<AuditOutcome | ''>('')
    const [from, setFrom] = useState('')
    const [to, setTo] = useState('')
    const [selected, setSelected] = useState<AuditLogItem | null>(null)

    const filters = useMemo<AuditLogFilters>(() => ({
        page,
        pageSize: PAGE_SIZE,
        actionCode: actionCode.trim() || undefined,
        entityType: entityType.trim() || undefined,
        entityId: entityId.trim() || undefined,
        actorEmployeeId: actorEmployeeId.trim() || undefined,
        requestId: requestId.trim() || undefined,
        outcome,
        from: localDateTimeToIso(from),
        to: localDateTimeToIso(to),
    }), [
        actionCode,
        actorEmployeeId,
        entityId,
        entityType,
        from,
        outcome,
        page,
        requestId,
        to,
    ])

    const { data, isLoading, isFetching, error } = useAuditLog(filters)

    const totalPages = Math.max(
        1,
        Math.ceil((data?.total ?? 0) / PAGE_SIZE),
    )

    function resetFilters() {
        setActionCode('')
        setEntityType('')
        setEntityId('')
        setActorEmployeeId('')
        setRequestId('')
        setOutcome('')
        setFrom('')
        setTo('')
        setPage(1)
    }

    return (
        <div className="space-y-6">
            <div>
                <h1 className="text-2xl font-semibold text-gray-900">
                    Global Audit Log
                </h1>
                <p className="mt-1 text-sm text-gray-600">
                    Immutable history of authenticated changes across GuardCommand.
                </p>
            </div>

            <div className="rounded-xl border border-gray-200 bg-white p-5">
                <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
                    <FilterInput
                        label="Action"
                        placeholder="UPDATE, APPROVE..."
                        value={actionCode}
                        onChange={(value) => {
                            setActionCode(value.toUpperCase())
                            setPage(1)
                        }}
                    />

                    <FilterInput
                        label="Entity type"
                        placeholder="SHIFT, TIME_OFF..."
                        value={entityType}
                        onChange={(value) => {
                            setEntityType(value.toUpperCase())
                            setPage(1)
                        }}
                    />

                    <FilterInput
                        label="Entity ID"
                        placeholder="UUID"
                        value={entityId}
                        onChange={(value) => {
                            setEntityId(value)
                            setPage(1)
                        }}
                    />

                    <FilterInput
                        label="Actor employee ID"
                        placeholder="UUID"
                        value={actorEmployeeId}
                        onChange={(value) => {
                            setActorEmployeeId(value)
                            setPage(1)
                        }}
                    />

                    <FilterInput
                        label="Request ID"
                        placeholder="X-Request-ID"
                        value={requestId}
                        onChange={(value) => {
                            setRequestId(value)
                            setPage(1)
                        }}
                    />

                    <label className="space-y-1.5">
                        <span className="text-sm font-medium text-gray-700">
                            Outcome
                        </span>
                        <select
                            value={outcome}
                            onChange={(event) => {
                                setOutcome(event.target.value as AuditOutcome | '')
                                setPage(1)
                            }}
                            className="w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900"
                        >
                            <option value="">All</option>
                            <option value="SUCCESS">Success</option>
                            <option value="FAILURE">Failure</option>
                        </select>
                    </label>

                    <label className="space-y-1.5">
                        <span className="text-sm font-medium text-gray-700">From</span>
                        <input
                            type="datetime-local"
                            value={from}
                            onChange={(event) => {
                                setFrom(event.target.value)
                                setPage(1)
                            }}
                            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm text-gray-900"
                        />
                    </label>

                    <label className="space-y-1.5">
                        <span className="text-sm font-medium text-gray-700">To</span>
                        <input
                            type="datetime-local"
                            value={to}
                            onChange={(event) => {
                                setTo(event.target.value)
                                setPage(1)
                            }}
                            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm text-gray-900"
                        />
                    </label>
                </div>

                <div className="mt-4 flex items-center justify-between gap-3">
                    <button
                        type="button"
                        onClick={resetFilters}
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
                    >
                        Clear filters
                    </button>

                    <div className="text-sm text-gray-500">
                        {isFetching ? 'Refreshing...' : `${data?.total ?? 0} events`}
                    </div>
                </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                {isLoading ? (
                    <div className="p-8 text-center text-sm text-gray-500">
                        Loading audit history...
                    </div>
                ) : error ? (
                    <div className="p-8 text-center text-sm text-red-600">
                        Unable to load the audit history.
                    </div>
                ) : (data?.items ?? []).length === 0 ? (
                    <div className="p-10 text-center text-sm text-gray-500">
                        No audit events match these filters.
                    </div>
                ) : (
                    <div className="overflow-x-auto">
                        <table className="min-w-full divide-y divide-gray-200">
                            <thead className="bg-gray-50">
                                <tr>
                                    <Header>Date</Header>
                                    <Header>Actor</Header>
                                    <Header>Action</Header>
                                    <Header>Entity</Header>
                                    <Header>Result</Header>
                                    <Header>Request</Header>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-100 bg-white">
                                {(data?.items ?? []).map((item) => (
                                    <tr
                                        key={item.id}
                                        onClick={() => setSelected(item)}
                                        className="cursor-pointer hover:bg-gray-50"
                                    >
                                        <Cell>{formatDate(item.createdAt)}</Cell>
                                        <Cell>
                                            <div className="font-medium text-gray-900">
                                                {item.actorName}
                                            </div>
                                            <div className="mt-0.5 font-mono text-xs text-gray-400">
                                                {item.actorEmployeeId ?? '—'}
                                            </div>
                                        </Cell>
                                        <Cell>
                                            <span className="rounded-md bg-gray-100 px-2 py-1 text-xs font-semibold text-gray-700">
                                                {item.actionCode}
                                            </span>
                                        </Cell>
                                        <Cell>
                                            <div className="font-medium text-gray-900">
                                                {prettify(item.entityType)}
                                            </div>
                                            <div className="mt-0.5 font-mono text-xs text-gray-400">
                                                {item.entityId ?? '—'}
                                            </div>
                                        </Cell>
                                        <Cell>
                                            <span
                                                className={`rounded-full px-2 py-1 text-xs font-semibold ${item.outcome === 'SUCCESS'
                                                        ? 'bg-green-50 text-green-700'
                                                        : 'bg-red-50 text-red-700'
                                                    }`}
                                            >
                                                {item.outcome}
                                            </span>
                                            <div className="mt-1 text-xs text-gray-400">
                                                HTTP {item.responseStatus}
                                            </div>
                                        </Cell>
                                        <Cell>
                                            <div className="text-xs font-medium text-gray-700">
                                                {item.requestMethod}
                                            </div>
                                            <div className="mt-0.5 max-w-sm truncate font-mono text-xs text-gray-500">
                                                {item.requestPath}
                                            </div>
                                        </Cell>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}

                <div className="flex items-center justify-between border-t border-gray-200 px-5 py-4">
                    <div className="text-sm text-gray-500">
                        Page {page} of {totalPages}
                    </div>
                    <div className="flex gap-2">
                        <button
                            type="button"
                            disabled={page <= 1}
                            onClick={() => setPage((current) => Math.max(1, current - 1))}
                            className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-medium text-gray-700 disabled:opacity-40"
                        >
                            Previous
                        </button>
                        <button
                            type="button"
                            disabled={page >= totalPages}
                            onClick={() => setPage((current) => Math.min(totalPages, current + 1))}
                            className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-medium text-gray-700 disabled:opacity-40"
                        >
                            Next
                        </button>
                    </div>
                </div>
            </div>

            {selected && (
                <AuditDetail
                    item={selected}
                    onClose={() => setSelected(null)}
                />
            )}
        </div>
    )
}

function FilterInput({
    label,
    placeholder,
    value,
    onChange,
}: {
    label: string
    placeholder: string
    value: string
    onChange: (value: string) => void
}) {
    return (
        <label className="space-y-1.5">
            <span className="text-sm font-medium text-gray-700">{label}</span>
            <input
                type="text"
                placeholder={placeholder}
                value={value}
                onChange={(event) => onChange(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm text-gray-900 placeholder:text-gray-400"
            />
        </label>
    )
}

function Header({ children }: { children: React.ReactNode }) {
    return (
        <th className="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
            {children}
        </th>
    )
}

function Cell({ children }: { children: React.ReactNode }) {
    return (
        <td className="whitespace-nowrap px-4 py-4 align-top text-sm text-gray-600">
            {children}
        </td>
    )
}

function AuditDetail({
    item,
    onClose,
}: {
    item: AuditLogItem
    onClose: () => void
}) {
    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
            <div className="max-h-[90vh] w-full max-w-3xl overflow-y-auto rounded-xl bg-white shadow-xl">
                <div className="flex items-start justify-between border-b border-gray-200 px-6 py-5">
                    <div>
                        <h2 className="text-lg font-semibold text-gray-900">Audit event</h2>
                        <p className="mt-1 font-mono text-xs text-gray-500">{item.id}</p>
                    </div>
                    <button
                        type="button"
                        onClick={onClose}
                        className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm text-gray-700"
                    >
                        Close
                    </button>
                </div>

                <dl className="grid gap-x-6 gap-y-5 p-6 md:grid-cols-2">
                    <Detail label="Date" value={formatDate(item.createdAt)} />
                    <Detail label="Outcome" value={`${item.outcome} · HTTP ${item.responseStatus}`} />
                    <Detail label="Actor" value={item.actorName} />
                    <Detail label="Actor ID" value={item.actorEmployeeId ?? '—'} mono />
                    <Detail label="Action" value={item.actionCode} />
                    <Detail label="Entity" value={item.entityType} />
                    <Detail label="Entity ID" value={item.entityId ?? '—'} mono />
                    <Detail label="Request ID" value={item.requestId ?? '—'} mono />
                    <Detail label="Method" value={item.requestMethod} />
                    <Detail label="IP" value={item.ipAddress ?? '—'} mono />
                    <div className="md:col-span-2">
                        <Detail label="Request path" value={item.requestPath} mono />
                    </div>
                    <div className="md:col-span-2">
                        <Detail label="User agent" value={item.userAgent ?? '—'} />
                    </div>
                    <div className="md:col-span-2">
                        <Detail
                            label="Metadata"
                            value={JSON.stringify(item.metadata, null, 2)}
                            mono
                            pre
                        />
                    </div>
                </dl>
            </div>
        </div>
    )
}

function Detail({
    label,
    value,
    mono = false,
    pre = false,
}: {
    label: string
    value: string
    mono?: boolean
    pre?: boolean
}) {
    return (
        <div>
            <dt className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </dt>
            <dd
                className={`mt-1 break-words text-sm text-gray-900 ${mono ? 'font-mono' : ''} ${pre ? 'whitespace-pre-wrap rounded-lg bg-gray-50 p-3' : ''}`}
            >
                {value}
            </dd>
        </div>
    )
}
