import {
    useState,
} from 'react'

import {
    useQuery,
} from '@tanstack/react-query'

import {
    getScheduleHealth,
} from '../api/scheduleHealth'

export function ScheduleHealthPanel({
    branchId,
    from,
    to,
}: {
    branchId: string | null
    from: string
    to: string
}) {
    const [
        expanded,
        setExpanded,
    ] = useState(false)

    const query =
        useQuery({
            queryKey: [
                'schedule',
                'health',
                branchId,
                from,
                to,
            ],
            queryFn: () =>
                getScheduleHealth({
                    branchId:
                        branchId!,
                    from,
                    to,
                }),
            enabled:
                Boolean(
                    branchId &&
                    from &&
                    to,
                ),
        })

    if (!branchId) {
        return null
    }

    const data =
        query.data

    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
            <button
                type="button"
                onClick={() =>
                    setExpanded(
                        (current) =>
                            !current,
                    )
                }
                className="flex w-full flex-col gap-3 px-5 py-4 text-left sm:flex-row sm:items-center sm:justify-between"
            >
                <div>
                    <div className="flex flex-wrap items-center gap-2">
                        <h2 className="font-semibold text-gray-950">
                            Schedule Health
                        </h2>

                        {query.isFetching && (
                            <span className="text-xs text-gray-400">
                                checking...
                            </span>
                        )}
                    </div>

                    <p className="mt-1 text-sm text-gray-500">
                        Shared Eligibility validation for the visible Schedule range.
                    </p>
                </div>

                {data && (
                    <div className="flex flex-wrap gap-2">
                        <CountBadge
                            label="Healthy"
                            value={
                                data.healthyShifts
                            }
                            tone="good"
                        />
                        <CountBadge
                            label="Blocked"
                            value={
                                data.blockingShifts
                            }
                            tone={
                                data.blockingShifts >
                                0
                                    ? 'bad'
                                    : 'neutral'
                            }
                        />
                        <CountBadge
                            label="Warnings"
                            value={
                                data.warningShifts
                            }
                            tone={
                                data.warningShifts >
                                0
                                    ? 'warn'
                                    : 'neutral'
                            }
                        />
                    </div>
                )}
            </button>

            {expanded && (
                <div className="border-t border-gray-200">
                    {query.isLoading && (
                        <div className="px-5 py-6 text-sm text-gray-500">
                            Evaluating Schedule...
                        </div>
                    )}

                    {query.isError && (
                        <div className="m-5 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
                            Schedule Health could not be calculated.
                        </div>
                    )}

                    {data &&
                        data.issues.length ===
                            0 && (
                            <div className="px-5 py-6 text-sm text-emerald-700">
                                No assignment blockers or warnings were found.
                            </div>
                        )}

                    {data &&
                        data.issues.length >
                            0 && (
                            <div className="divide-y divide-gray-100">
                                {data.issues.map(
                                    (
                                        issue,
                                        index,
                                    ) => (
                                        <div
                                            key={`${issue.shiftId}-${issue.code}-${index}`}
                                            className="grid gap-3 px-5 py-4 lg:grid-cols-[160px_220px_minmax(0,1fr)]"
                                        >
                                            <div>
                                                <IssueBadge
                                                    severity={
                                                        issue.severity
                                                    }
                                                />
                                                <p className="mt-2 text-xs text-gray-400">
                                                    {issue.code}
                                                </p>
                                            </div>

                                            <div>
                                                <p className="text-sm font-semibold text-gray-900">
                                                    {issue.employeeName ??
                                                        'Unassigned Shift'}
                                                </p>
                                                <p className="mt-1 text-xs text-gray-500">
                                                    {formatLocal(
                                                        issue.startLocalDateTime,
                                                    )}
                                                </p>
                                            </div>

                                            <div>
                                                <p className="text-sm text-gray-800">
                                                    {issue.message}
                                                </p>
                                                <p className="mt-1 text-xs text-gray-500">
                                                    {issue.clientName}
                                                    {' · '}
                                                    {issue.locationName}
                                                    {issue.siteName
                                                        ? ` · ${issue.siteName}`
                                                        : ''}
                                                </p>
                                            </div>
                                        </div>
                                    ),
                                )}
                            </div>
                        )}
                </div>
            )}
        </div>
    )
}

function CountBadge({
    label,
    value,
    tone,
}: {
    label: string
    value: number
    tone:
        | 'good'
        | 'bad'
        | 'warn'
        | 'neutral'
}) {
    const classes =
        tone === 'good'
            ? 'bg-emerald-50 text-emerald-700'
            : tone === 'bad'
                ? 'bg-red-50 text-red-700'
                : tone === 'warn'
                    ? 'bg-amber-50 text-amber-700'
                    : 'bg-gray-100 text-gray-600'

    return (
        <span
            className={`rounded-full px-2.5 py-1 text-xs font-semibold ${classes}`}
        >
            {label}: {value}
        </span>
    )
}

function IssueBadge({
    severity,
}: {
    severity:
        | 'BLOCKING'
        | 'WARNING'
}) {
    return (
        <span
            className={
                severity ===
                'BLOCKING'
                    ? 'rounded-full bg-red-50 px-2.5 py-1 text-xs font-semibold text-red-700'
                    : 'rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700'
            }
        >
            {severity}
        </span>
    )
}

function formatLocal(
    value: string,
) {
    const date =
        new Date(value)

    return Number.isNaN(
        date.getTime(),
    )
        ? value
        : date.toLocaleString(
            'en-US',
            {
                month: 'short',
                day: 'numeric',
                hour: 'numeric',
                minute: '2-digit',
            },
        )
}
