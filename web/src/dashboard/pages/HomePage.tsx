import { useAuth } from '@/auth/hooks/useAuth'
import { useBranches } from '@/branches/hooks/useBranches'
import {
    useState,
    type ReactNode,
} from 'react'

import {
    Link,
} from 'react-router-dom'
import { useDashboardOverview } from '../hooks/useDashboardOverview'



/**
 * Application Home / Overview.
 *
 * This page is intentionally a summary surface. Detailed investigation and
 * corrective actions remain in Live Operations, Dispatch / Coverage and
 * Shift Activity.
 */
export function HomePage() {

    const {
        hasPermission,
    } = useAuth()

    const canViewOperations =
        hasPermission(
            'schedule.shift.view',
        ) ||
        hasPermission(
            'schedule.view',
        )

    const [
        selectedDate,
        setSelectedDate,
    ] = useState(
        todayLocalDate(),
    )

    const [
        selectedBranchId,
        setSelectedBranchId,
    ] = useState<string>(
        '',
    )

    const branchesQuery =
        useBranches()

    const branches =
        branchesQuery.data ??
        []

    const overviewQuery =
        useDashboardOverview(
            {
                date:
                    selectedDate,

                branchId:
                    selectedBranchId ||
                    null,
            },
            canViewOperations,
        )

    if (!canViewOperations) {
        return (
            <section className="space-y-6">
                <PageHeader />

                <div className="rounded-xl border border-gray-200 bg-white p-8 shadow-xs">
                    <h2 className="text-base font-semibold text-gray-900">
                        Overview
                    </h2>

                    <p className="mt-2 max-w-2xl text-sm leading-6 text-gray-600">
                        Operational dashboard data is available to users with
                        Schedule access.
                    </p>
                </div>
            </section>
        )
    }

    const overview =
        overviewQuery.data

    return (
        <section className="space-y-6">

            <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
                <PageHeader />

                <div className="flex flex-col gap-3 sm:flex-row">

                    <label className="block">
                        <span className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Branch
                        </span>

                        <select
                            value={
                                selectedBranchId
                            }
                            onChange={(
                                event,
                            ) => {
                                setSelectedBranchId(
                                    event.target.value,
                                )
                            }}
                            disabled={
                                branchesQuery.isLoading
                            }
                            className="h-10 min-w-52 rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100 disabled:cursor-not-allowed disabled:bg-gray-50"
                        >
                            <option value="">
                                All Branches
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
                                        {branch.name}
                                    </option>
                                ),
                            )}
                        </select>
                    </label>

                    <label className="block">
                        <span className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Operational Date
                        </span>

                        <input
                            type="date"
                            value={
                                selectedDate
                            }
                            onChange={(
                                event,
                            ) => {
                                setSelectedDate(
                                    event.target.value,
                                )
                            }}
                            className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                        />
                    </label>
                </div>
            </div>

            {overviewQuery.isLoading && (
                <DashboardLoading />
            )}

            {overviewQuery.isError && (
                <DashboardError
                    onRetry={() => {
                        void overviewQuery.refetch()
                    }}
                />
            )}

            {overview && (
                <>
                    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                        <MetricCard
                            label="Scheduled"
                            value={
                                overview.headline
                                    .scheduled
                            }
                            description="Shifts on the selected date"
                            tone="neutral"
                        />

                        <MetricCard
                            label="On Duty"
                            value={
                                overview.headline
                                    .onDuty
                            }
                            description="Clocked in or on break"
                            tone="success"
                        />

                        <MetricCard
                            label="Coverage"
                            value={
                                overview.headline
                                    .coverageNeeded
                            }
                            description="Shifts needing coverage"
                            tone={
                                overview.headline
                                    .coverageNeeded >
                                0
                                    ? 'warning'
                                    : 'neutral'
                            }
                        />

                        <MetricCard
                            label="Exceptions"
                            value={
                                overview.headline
                                    .exceptions
                            }
                            description="Operational issues detected"
                            tone={
                                overview.headline
                                    .exceptions >
                                0
                                    ? 'danger'
                                    : 'neutral'
                            }
                        />
                    </div>

                    <div className="grid gap-6 xl:grid-cols-2">
                        <DashboardPanel
                            title="Live Operations"
                            description="Current Shift status for the selected operational date."
                            action={
                                <PanelLink
                                    to="/operations/live"
                                    label="View Live Operations"
                                />
                            }
                        >
                            <StatRows
                                items={[
                                    {
                                        label:
                                            'Clocked In',
                                        value:
                                            overview
                                                .liveOperations
                                                .clockedIn,
                                    },
                                    {
                                        label:
                                            'On Break',
                                        value:
                                            overview
                                                .liveOperations
                                                .onBreak,
                                    },
                                    {
                                        label:
                                            'Upcoming',
                                        value:
                                            overview
                                                .liveOperations
                                                .upcoming,
                                    },
                                    {
                                        label:
                                            'Completed',
                                        value:
                                            overview
                                                .liveOperations
                                                .completed,
                                    },
                                ]}
                            />
                        </DashboardPanel>

                        <DashboardPanel
                            title="Needs Attention"
                            description="Exceptions supervisors may need to review."
                            action={
                                <PanelLink
                                    to="/operations/live"
                                    label="Review Operations"
                                />
                            }
                        >
                            <AttentionRows
                                missingClockIn={
                                    overview
                                        .attention
                                        .missingClockIn
                                }
                                missingClockOut={
                                    overview
                                        .attention
                                        .missingClockOut
                                }
                                lateClockIn={
                                    overview
                                        .attention
                                        .lateClockIn
                                }
                                overdueTasks={
                                    overview
                                        .attention
                                        .overdueTasks
                                }
                                missedPatrols={
                                    overview
                                        .attention
                                        .missedPatrols
                                }
                            />
                        </DashboardPanel>

                        <DashboardPanel
                            title="Coverage"
                            description="Open coverage needs for Shifts on the selected date."
                            action={
                                <PanelLink
                                    to="/operations/coverage"
                                    label="View Dispatch / Coverage"
                                />
                            }
                        >
                            <StatRows
                                items={[
                                    {
                                        label:
                                            'Unassigned',
                                        value:
                                            overview
                                                .coverage
                                                .unassigned,
                                    },
                                    {
                                        label:
                                            'Call Out',
                                        value:
                                            overview
                                                .coverage
                                                .callOut,
                                    },
                                    {
                                        label:
                                            'Replacement Required',
                                        value:
                                            overview
                                                .coverage
                                                .replacementRequired,
                                    },
                                ]}
                            />
                        </DashboardPanel>

                        <DashboardPanel
                            title="Today's Activity"
                            description="Recorded operational activity for the selected date."
                            action={
                                <PanelLink
                                    to="/operations/shift-activity"
                                    label="View Shift Activity"
                                />
                            }
                        >
                            <div className="space-y-5">
                                <ProgressRow
                                    label="Tasks"
                                    completed={
                                        overview
                                            .activity
                                            .tasksCompleted
                                    }
                                    total={
                                        overview
                                            .activity
                                            .tasksTotal
                                    }
                                    helper={
                                        overview
                                            .activity
                                            .tasksPending >
                                        0
                                            ? `${overview.activity.tasksPending} pending`
                                            : 'No pending tasks'
                                    }
                                />

                                <ProgressRow
                                    label="Patrols"
                                    completed={
                                        overview
                                            .activity
                                            .patrolsCompleted
                                    }
                                    total={
                                        overview
                                            .activity
                                            .patrolsTotal
                                    }
                                    helper={
                                        buildPatrolHelper(
                                            overview
                                                .activity
                                                .patrolsInProgress,
                                            overview
                                                .activity
                                                .patrolsMissed,
                                        )
                                    }
                                />

                                <div className="flex items-center justify-between border-t border-gray-100 pt-4">
                                    <span className="text-sm text-gray-600">
                                        Incidents
                                    </span>

                                    <span className="text-lg font-semibold text-gray-900">
                                        {
                                            overview
                                                .activity
                                                .incidents
                                        }
                                    </span>
                                </div>
                            </div>
                        </DashboardPanel>
                    </div>

                    <p className="text-right text-xs text-gray-400">
                        Updated{' '}
                        {formatGeneratedAt(
                            overview.generatedAtUtc,
                        )}
                    </p>
                </>
            )}
        </section>
    )
}

function PageHeader() {
    return (
        <div>
            <h1 className="text-2xl font-semibold text-gray-900">
                Overview
            </h1>

            <p className="mt-1 text-sm text-gray-600">
                Monitor today&apos;s security operations and quickly identify
                what needs attention.
            </p>
        </div>
    )
}

function MetricCard({
    label,
    value,
    description,
    tone,
}: {
    label: string
    value: number
    description: string
    tone:
        | 'neutral'
        | 'success'
        | 'warning'
        | 'danger'
}) {

    const accentClass =
        tone === 'success'
            ? 'bg-green-500'
            : tone === 'warning'
                ? 'bg-amber-500'
                : tone === 'danger'
                    ? 'bg-red-500'
                    : 'bg-gray-300'

    return (
        <div className="relative overflow-hidden rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
            <div
                className={[
                    'absolute inset-y-0 left-0 w-1',
                    accentClass,
                ].join(
                    ' ',
                )}
            />

            <p className="text-sm font-medium text-gray-600">
                {label}
            </p>

            <p className="mt-3 text-3xl font-semibold tracking-tight text-gray-900">
                {value}
            </p>

            <p className="mt-1 text-xs text-gray-500">
                {description}
            </p>
        </div>
    )
}

function DashboardPanel({
    title,
    description,
    action,
    children,
}: {
    title: string
    description: string
    action: ReactNode
    children: ReactNode
}) {
    return (
        <article className="flex min-h-72 flex-col rounded-xl border border-gray-200 bg-white shadow-xs">
            <header className="flex flex-col gap-3 border-b border-gray-100 px-5 py-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h2 className="text-base font-semibold text-gray-900">
                        {title}
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        {description}
                    </p>
                </div>

                {action}
            </header>

            <div className="flex-1 p-5">
                {children}
            </div>
        </article>
    )
}

function PanelLink({
    to,
    label,
}: {
    to: string
    label: string
}) {
    return (
        <Link
            to={to}
            className="shrink-0 text-sm font-semibold text-gray-700 hover:text-gray-950"
        >
            {label}
            {' →'}
        </Link>
    )
}

function StatRows({
    items,
}: {
    items: {
        label: string
        value: number
    }[]
}) {
    return (
        <div className="divide-y divide-gray-100">
            {items.map(
                (item) => (
                    <div
                        key={
                            item.label
                        }
                        className="flex items-center justify-between py-3 first:pt-0 last:pb-0"
                    >
                        <span className="text-sm text-gray-600">
                            {item.label}
                        </span>

                        <span className="text-lg font-semibold text-gray-900">
                            {item.value}
                        </span>
                    </div>
                ),
            )}
        </div>
    )
}

function AttentionRows({
    missingClockIn,
    missingClockOut,
    lateClockIn,
    overdueTasks,
    missedPatrols,
}: {
    missingClockIn: number
    missingClockOut: number
    lateClockIn: number
    overdueTasks: number
    missedPatrols: number
}) {

    const items = [
        {
            label:
                'Missing Clock In',
            value:
                missingClockIn,
            critical:
                true,
        },
        {
            label:
                'Missing Clock Out',
            value:
                missingClockOut,
            critical:
                false,
        },
        {
            label:
                'Late Clock In',
            value:
                lateClockIn,
            critical:
                false,
        },
        {
            label:
                'Overdue Tasks',
            value:
                overdueTasks,
            critical:
                false,
        },
        {
            label:
                'Missed Patrols',
            value:
                missedPatrols,
            critical:
                true,
        },
    ]

    const hasAttention =
        items.some(
            (item) =>
                item.value > 0,
        )

    if (!hasAttention) {
        return (
            <div className="flex min-h-40 items-center justify-center rounded-lg border border-dashed border-gray-200 bg-gray-50 px-5 text-center">
                <div>
                    <p className="text-sm font-semibold text-gray-800">
                        No active exceptions
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        Operations for this date do not currently require
                        attention.
                    </p>
                </div>
            </div>
        )
    }

    return (
        <div className="divide-y divide-gray-100">
            {items.map(
                (item) => (
                    <div
                        key={
                            item.label
                        }
                        className="flex items-center justify-between py-2.5 first:pt-0 last:pb-0"
                    >
                        <div className="flex items-center gap-2.5">
                            <span
                                className={[
                                    'size-2 rounded-full',
                                    item.value === 0
                                        ? 'bg-gray-200'
                                        : item.critical
                                            ? 'bg-red-500'
                                            : 'bg-amber-500',
                                ].join(
                                    ' ',
                                )}
                            />

                            <span className="text-sm text-gray-600">
                                {item.label}
                            </span>
                        </div>

                        <span
                            className={[
                                'text-sm font-semibold',
                                item.value === 0
                                    ? 'text-gray-400'
                                    : item.critical
                                        ? 'text-red-700'
                                        : 'text-amber-700',
                            ].join(
                                ' ',
                            )}
                        >
                            {item.value}
                        </span>
                    </div>
                ),
            )}
        </div>
    )
}

function ProgressRow({
    label,
    completed,
    total,
    helper,
}: {
    label: string
    completed: number
    total: number
    helper: string
}) {

    const percentage =
        total <= 0
            ? 0
            : Math.min(
                100,
                Math.round(
                    (
                        completed /
                        total
                    ) *
                    100,
                ),
            )

    return (
        <div>
            <div className="flex items-end justify-between gap-4">
                <div>
                    <p className="text-sm font-medium text-gray-700">
                        {label}
                    </p>

                    <p className="mt-0.5 text-xs text-gray-500">
                        {helper}
                    </p>
                </div>

                <p className="text-sm font-semibold text-gray-900">
                    {completed}
                    {' / '}
                    {total}
                </p>
            </div>

            <div className="mt-2 h-2 overflow-hidden rounded-full bg-gray-100">
                <div
                    className="h-full rounded-full bg-gray-900 transition-[width]"
                    style={{
                        width:
                            `${percentage}%`,
                    }}
                />
            </div>
        </div>
    )
}

function DashboardLoading() {
    return (
        <div className="space-y-6">
            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                {[
                    1,
                    2,
                    3,
                    4,
                ].map(
                    (item) => (
                        <div
                            key={
                                item
                            }
                            className="h-32 animate-pulse rounded-xl border border-gray-200 bg-gray-50"
                        />
                    ),
                )}
            </div>

            <div className="grid gap-6 xl:grid-cols-2">
                {[
                    1,
                    2,
                    3,
                    4,
                ].map(
                    (item) => (
                        <div
                            key={
                                item
                            }
                            className="h-72 animate-pulse rounded-xl border border-gray-200 bg-gray-50"
                        />
                    ),
                )}
            </div>
        </div>
    )
}

function DashboardError({
    onRetry,
}: {
    onRetry: () => void
}) {
    return (
        <div className="rounded-xl border border-red-200 bg-red-50 p-5">
            <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h2 className="text-sm font-semibold text-red-800">
                        Unable to load Overview
                    </h2>

                    <p className="mt-1 text-sm text-red-700">
                        Dashboard operational data could not be loaded.
                    </p>
                </div>

                <button
                    type="button"
                    onClick={
                        onRetry
                    }
                    className="rounded-lg border border-red-300 bg-white px-3 py-2 text-sm font-semibold text-red-700 shadow-xs hover:bg-red-50"
                >
                    Try Again
                </button>
            </div>
        </div>
    )
}

function todayLocalDate(): string {
    const now =
        new Date()

    const year =
        now.getFullYear()

    const month =
        String(
            now.getMonth() +
            1,
        ).padStart(
            2,
            '0',
        )

    const day =
        String(
            now.getDate(),
        ).padStart(
            2,
            '0',
        )

    return `${year}-${month}-${day}`
}

function formatGeneratedAt(
    value: string,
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

    return new Intl.DateTimeFormat(
        'en-US',
        {
            hour:
                'numeric',
            minute:
                '2-digit',
            second:
                '2-digit',
        },
    ).format(
        date,
    )
}

function buildPatrolHelper(
    inProgress: number,
    missed: number,
): string {

    const parts:
        string[] = []

    if (
        inProgress >
        0
    ) {
        parts.push(
            `${inProgress} in progress`,
        )
    }

    if (
        missed >
        0
    ) {
        parts.push(
            `${missed} missed`,
        )
    }

    if (
        parts.length ===
        0
    ) {
        return 'No active patrol exceptions'
    }

    return parts.join(
        ' · ',
    )
}
