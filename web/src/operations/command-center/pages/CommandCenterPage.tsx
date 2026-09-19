import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom' 
import type { CommandCenterAttentionItem } from '../types'
import { getCommandCenter } from '../api/commandCenterApi'

type AttentionFilter = 'ALL' | 'CRITICAL' | 'COVERAGE' | 'DECISIONS' | 'COMPLIANCE'

export function CommandCenterPage() {
    const [filter, setFilter] = useState<AttentionFilter>('ALL')

    const query = useQuery({
        queryKey: ['operations', 'command-center'],
        queryFn: getCommandCenter,
        refetchInterval: 60_000,
    })

    const data = query.data

    const attention = useMemo(() => {
        const items = data?.attention ?? []

        switch (filter) {
            case 'CRITICAL':
                return items.filter((item) => item.severity === 'CRITICAL')
            case 'COVERAGE':
                return items.filter((item) => item.type === 'COVERAGE')
            case 'DECISIONS':
                return items.filter((item) =>
                    item.type === 'OPEN_SHIFT_REQUEST' || item.type === 'SHIFT_SWAP',
                )
            case 'COMPLIANCE':
                return items.filter((item) => item.type === 'COMPLIANCE')
            default:
                return items
        }
    }, [data?.attention, filter])

    return (
        <section className="mx-auto max-w-[1600px] space-y-6">
            <header className="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
                <div>
                    <p className="text-xs font-semibold uppercase tracking-[0.16em] text-gray-400">
                        Operations
                    </p>
                    <h1 className="mt-1 text-2xl font-semibold text-gray-950">
                        Command Center
                    </h1>
                    <p className="mt-1 max-w-3xl text-sm text-gray-500">
                        What is happening now, what requires attention, and where Operations should act next.
                    </p>
                </div>

                <div className="flex items-center gap-3 text-xs text-gray-500">
                    {data && (
                        <span>
                            Updated {formatInstant(data.generatedAtUtc)}
                        </span>
                    )}
                    <button
                        type="button"
                        onClick={() => query.refetch()}
                        disabled={query.isFetching}
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50"
                    >
                        {query.isFetching ? 'Refreshing...' : 'Refresh'}
                    </button>
                </div>
            </header>

            {query.isError && (
                <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                    Command Center could not be loaded.
                </div>
            )}

            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 2xl:grid-cols-7">
                <Metric label="On Duty" value={data?.summary.activeShifts ?? 0} />
                <Metric label="Critical" value={data?.summary.criticalExceptions ?? 0} danger />
                <Metric label="Coverage" value={data?.summary.coverageOpen ?? 0} danger />
                <Metric label="Open Shift" value={data?.summary.pendingOpenShiftRequests ?? 0} warning />
                <Metric label="Shift Swaps" value={data?.summary.pendingShiftSwaps ?? 0} warning />
                <Metric label="Compliance" value={data?.summary.complianceRisks ?? 0} danger />
                <Metric label="Incidents" value={data?.summary.recentIncidents ?? 0} />
            </div>

            <div className="grid gap-6 xl:grid-cols-[minmax(0,1.5fr)_minmax(360px,0.7fr)]">
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                    <div className="border-b border-gray-200 px-5 py-4">
                        <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
                            <div>
                                <h2 className="font-semibold text-gray-950">Needs Attention</h2>
                                <p className="mt-1 text-sm text-gray-500">
                                    Prioritized operational exceptions and decisions across your Branch Scope.
                                </p>
                            </div>

                            <div className="flex flex-wrap gap-2">
                                {(['ALL', 'CRITICAL', 'COVERAGE', 'DECISIONS', 'COMPLIANCE'] as AttentionFilter[]).map((value) => (
                                    <button
                                        key={value}
                                        type="button"
                                        onClick={() => setFilter(value)}
                                        className={filter === value
                                            ? 'rounded-full bg-gray-950 px-3 py-1.5 text-xs font-semibold text-white'
                                            : 'rounded-full border border-gray-300 bg-white px-3 py-1.5 text-xs font-semibold text-gray-600 hover:bg-gray-50'}
                                    >
                                        {labelFilter(value)}
                                    </button>
                                ))}
                            </div>
                        </div>
                    </div>

                    {attention.length === 0 ? (
                        <div className="px-5 py-12 text-center">
                            <p className="font-semibold text-emerald-700">No items need attention in this view.</p>
                            <p className="mt-1 text-sm text-gray-500">Command Center refreshes automatically every minute.</p>
                        </div>
                    ) : (
                        <div className="divide-y divide-gray-100">
                            {attention.map((item) => (
                                <AttentionRow key={item.id} item={item} />
                            ))}
                        </div>
                    )}
                </div>

                <aside className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                    <div className="border-b border-gray-200 px-5 py-4">
                        <h2 className="font-semibold text-gray-950">Operations Feed</h2>
                        <p className="mt-1 text-sm text-gray-500">Recent Clock Ins, Patrol completions and submitted Incidents.</p>
                    </div>

                    <div className="max-h-[760px] divide-y divide-gray-100 overflow-y-auto">
                        {(data?.feed ?? []).map((item) => {
                            const content = (
                                <div className="px-5 py-4 hover:bg-gray-50">
                                    <div className="flex items-start gap-3">
                                        <FeedDot type={item.type} />
                                        <div className="min-w-0 flex-1">
                                            <p className="text-sm font-semibold text-gray-900">{item.title}</p>
                                            {item.description && (
                                                <p className="mt-0.5 text-sm text-gray-600">{item.description}</p>
                                            )}
                                            <p className="mt-1 truncate text-xs text-gray-400">
                                                {[item.employeeName, item.clientName, item.locationName].filter(Boolean).join(' · ')}
                                            </p>
                                            <p className="mt-1 text-xs text-gray-400">{formatInstant(item.occurredAt)}</p>
                                        </div>
                                    </div>
                                </div>
                            )

                            return item.actionPath ? (
                                <Link key={item.id} to={item.actionPath}>{content}</Link>
                            ) : (
                                <div key={item.id}>{content}</div>
                            )
                        })}

                        {(data?.feed.length ?? 0) === 0 && (
                            <p className="px-5 py-10 text-center text-sm text-gray-500">No recent operational activity.</p>
                        )}
                    </div>
                </aside>
            </div>
        </section>
    )
}

function AttentionRow({ item }: { item: CommandCenterAttentionItem }) {
    return (
        <div className="grid gap-4 px-5 py-4 lg:grid-cols-[120px_minmax(0,1fr)_auto] lg:items-center">
            <div>
                <Severity value={item.severity} />
                <p className="mt-2 text-[11px] font-semibold uppercase tracking-wide text-gray-400">
                    {item.type.replaceAll('_', ' ')}
                </p>
            </div>

            <div>
                <p className="font-semibold text-gray-950">{item.title}</p>
                <p className="mt-1 text-sm text-gray-700">{item.description}</p>
                <p className="mt-1 text-xs text-gray-500">
                    {[item.employeeName, item.clientName, item.locationName, item.siteName].filter(Boolean).join(' · ')}
                </p>
            </div>

            <div className="flex items-center gap-3 lg:justify-end">
                {item.occurredAt && (
                    <span className="hidden text-xs text-gray-400 2xl:inline">
                        {formatOperationalTime(item.occurredAt)}
                    </span>
                )}
                <Link
                    to={item.actionPath}
                    className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                >
                    Review
                </Link>
            </div>
        </div>
    )
}

function Metric({ label, value, danger = false, warning = false }: {
    label: string
    value: number
    danger?: boolean
    warning?: boolean
}) {
    return (
        <div className={[
            'rounded-xl border p-4',
            danger && value > 0
                ? 'border-red-200 bg-red-50'
                : warning && value > 0
                    ? 'border-amber-200 bg-amber-50'
                    : 'border-gray-200 bg-white',
        ].join(' ')}>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">{label}</p>
            <p className="mt-2 text-3xl font-semibold text-gray-950">{value}</p>
        </div>
    )
}

function Severity({ value }: { value: string }) {
    const classes = value === 'CRITICAL'
        ? 'bg-red-50 text-red-700'
        : value === 'WARNING'
            ? 'bg-amber-50 text-amber-700'
            : 'bg-blue-50 text-blue-700'

    return <span className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${classes}`}>{value}</span>
}

function FeedDot({ type }: { type: string }) {
    const classes = type === 'INCIDENT'
        ? 'bg-red-500'
        : type === 'PATROL'
            ? 'bg-emerald-500'
            : 'bg-blue-500'

    return <span className={`mt-1.5 size-2.5 shrink-0 rounded-full ${classes}`} />
}

function labelFilter(value: AttentionFilter) {
    return value === 'ALL' ? 'All' : value.charAt(0) + value.slice(1).toLowerCase()
}

function formatInstant(value: string) {
    const date = new Date(value)
    return Number.isNaN(date.getTime()) ? value : date.toLocaleString('en-US', {
        month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit',
    })
}

function formatOperationalTime(value: string) {
    const date = new Date(value)
    return Number.isNaN(date.getTime()) ? value : date.toLocaleTimeString('en-US', {
        hour: 'numeric', minute: '2-digit',
    })
}
