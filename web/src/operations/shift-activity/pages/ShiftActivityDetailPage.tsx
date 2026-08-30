import { ArrowLeft } from '@untitledui/icons'
import { Link, useParams } from 'react-router-dom'

import { ApiError } from '../../../api/apiError'
import { useShiftActivityDetail } from '../hooks/useShiftActivity'
import type {
    ShiftActivityIncidentSeverity,
    ShiftActivityLifecycleStatus,
    ShiftActivityTimelineType,
} from '../types'

/**
 * Read-only administrative view of one operational Shift.
 *
 * This screen intentionally shows recorded facts only. Payroll approval,
 * payable hours, overtime, and corrections belong to Timesheets later.
 */
export function ShiftActivityDetailPage() {
    const { shiftId = '' } = useParams()
    const detailQuery = useShiftActivityDetail(shiftId)

    if (detailQuery.isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading shift activity...
            </div>
        )
    }

    if (
        detailQuery.isError ||
        !detailQuery.data
    ) {
        const error = detailQuery.error

        return (
            <section className="mx-auto max-w-6xl">
                <BackLink />

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load Shift Activity
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {error instanceof ApiError
                            ? error.message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const detail = detailQuery.data
    const attendance = detail.attendance

    return (
        <section className="mx-auto max-w-6xl space-y-6">
            <BackLink />

            <header className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                <div className="flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                        <div className="flex flex-wrap items-center gap-3">
                            <h1 className="text-2xl font-semibold text-gray-900">
                                {detail.employeeName ?? 'Unassigned shift'}
                            </h1>

                            <StatusBadge
                                status={detail.lifecycleStatus}
                            />

                            {detail.needsAttention && (
                                <span className="inline-flex rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700 ring-1 ring-inset ring-amber-200">
                                    Needs Attention
                                </span>
                            )}
                        </div>

                        {detail.employeeNumber && (
                            <p className="mt-1 text-sm text-gray-500">
                                Employee #{detail.employeeNumber}
                            </p>
                        )}

                        <div className="mt-4 text-sm text-gray-600">
                            <p className="font-medium text-gray-900">
                                {detail.clientName}
                            </p>
                            <p>
                                {detail.siteName ?? detail.locationName}
                            </p>
                            {detail.siteName && (
                                <p className="text-xs text-gray-500">
                                    {detail.locationName}
                                </p>
                            )}
                        </div>
                    </div>

                    <div className="text-left lg:text-right">
                        <p className="text-sm font-medium text-gray-900">
                            {formatLocalDate(
                                attendance.scheduledStartLocalDateTime,
                            )}
                        </p>
                        <p className="mt-1 text-sm text-gray-500">
                            {formatLocalTime(
                                attendance.scheduledStartLocalDateTime,
                            )}
                            {' – '}
                            {formatLocalTime(
                                attendance.scheduledEndLocalDateTime,
                            )}
                        </p>
                    </div>
                </div>
            </header>

            <div className="border-b border-gray-200">
                <nav className="flex gap-6" aria-label="Shift Activity sections">
                    <span className="border-b-2 border-gray-900 px-1 pb-3 text-sm font-semibold text-gray-900">
                        Overview
                    </span>
                    <span className="px-1 pb-3 text-sm font-medium text-gray-400">DAR</span>
                    <span className="px-1 pb-3 text-sm font-medium text-gray-400">Incidents</span>
                    <span className="px-1 pb-3 text-sm font-medium text-gray-400">Patrols</span>
                    <span className="px-1 pb-3 text-sm font-medium text-gray-400">Tasks</span>
                </nav>
            </div>

            <div className="grid gap-6 xl:grid-cols-[minmax(0,1fr)_360px]">
                <div className="space-y-6">
                    <AttendanceCard
                        scheduledStart={attendance.scheduledStartLocalDateTime}
                        scheduledEnd={attendance.scheduledEndLocalDateTime}
                        actualClockIn={attendance.actualClockInUtc}
                        actualClockOut={attendance.actualClockOutUtc}
                        scheduledMinutes={attendance.scheduledMinutes}
                        onSiteMinutes={attendance.onSiteMinutes}
                        breakMinutes={attendance.breakMinutes}
                        workedMinutes={attendance.workedMinutes}
                    />

                    <ActivityTimeline
                        timeline={detail.timeline}
                    />
                </div>

                <aside className="space-y-6">
                    <OperationalSummary
                        taskCompletedCount={detail.taskCompletedCount}
                        taskTotalCount={detail.taskTotalCount}
                        requiredTaskIncompleteCount={detail.requiredTaskIncompleteCount}
                        patrolCompletedCount={detail.patrolCompletedCount}
                        patrolTotalCount={detail.patrolTotalCount}
                        darCount={detail.darCount}
                        incidentCount={detail.incidentCount}
                        highestIncidentSeverity={detail.highestIncidentSeverity}
                    />

                    <PostOrdersCard
                        acknowledgements={detail.postOrderAcknowledgements}
                    />
                </aside>
            </div>
        </section>
    )
}

function BackLink() {
    return (
        <Link
            to="/operations/shift-activity"
            className="inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
        >
            <ArrowLeft className="size-4" />
            Shift Activity
        </Link>
    )
}

type AttendanceCardProps = {
    scheduledStart: string
    scheduledEnd: string
    actualClockIn: string | null
    actualClockOut: string | null
    scheduledMinutes: number
    onSiteMinutes: number | null
    breakMinutes: number
    workedMinutes: number | null
}

function AttendanceCard({
    scheduledStart,
    scheduledEnd,
    actualClockIn,
    actualClockOut,
    scheduledMinutes,
    onSiteMinutes,
    breakMinutes,
    workedMinutes,
}: AttendanceCardProps) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                Attendance
            </h2>

            <div className="mt-5 grid gap-6 sm:grid-cols-2">
                <div>
                    <p className="text-xs font-medium uppercase tracking-wide text-gray-500">
                        Scheduled
                    </p>
                    <div className="mt-3 grid grid-cols-2 gap-4">
                        <TimeFact
                            label="Start"
                            value={formatLocalTime(scheduledStart)}
                        />
                        <TimeFact
                            label="End"
                            value={formatLocalTime(scheduledEnd)}
                        />
                    </div>
                </div>

                <div>
                    <p className="text-xs font-medium uppercase tracking-wide text-gray-500">
                        Actual
                    </p>
                    <div className="mt-3 grid grid-cols-2 gap-4">
                        <TimeFact
                            label="Clock In"
                            value={formatUtcTime(actualClockIn)}
                        />
                        <TimeFact
                            label="Clock Out"
                            value={formatUtcTime(actualClockOut)}
                        />
                    </div>
                </div>
            </div>

            <div className="mt-6 grid grid-cols-2 gap-3 border-t border-gray-100 pt-5 sm:grid-cols-4">
                <DurationFact
                    label="Scheduled"
                    value={formatMinutes(scheduledMinutes)}
                />
                <DurationFact
                    label="On Site"
                    value={formatNullableMinutes(onSiteMinutes)}
                />
                <DurationFact
                    label="Breaks"
                    value={formatMinutes(breakMinutes)}
                />
                <DurationFact
                    label="Worked"
                    value={formatNullableMinutes(workedMinutes)}
                />
            </div>

            <p className="mt-5 text-xs text-gray-500">
                Operational attendance only. Payroll-approved time is handled separately in Timesheets.
            </p>
        </div>
    )
}

function TimeFact({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div>
            <p className="text-xs text-gray-500">{label}</p>
            <p className="mt-1 text-lg font-semibold text-gray-900">{value}</p>
        </div>
    )
}

function DurationFact({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div className="rounded-lg bg-gray-50 p-3">
            <p className="text-xs text-gray-500">{label}</p>
            <p className="mt-1 text-base font-semibold text-gray-900">{value}</p>
        </div>
    )
}

type OperationalSummaryProps = {
    taskCompletedCount: number
    taskTotalCount: number
    requiredTaskIncompleteCount: number
    patrolCompletedCount: number
    patrolTotalCount: number
    darCount: number
    incidentCount: number
    highestIncidentSeverity: ShiftActivityIncidentSeverity | null
}

function OperationalSummary({
    taskCompletedCount,
    taskTotalCount,
    requiredTaskIncompleteCount,
    patrolCompletedCount,
    patrolTotalCount,
    darCount,
    incidentCount,
    highestIncidentSeverity,
}: OperationalSummaryProps) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                Operational Summary
            </h2>

            <div className="mt-4 divide-y divide-gray-100">
                <SummaryRow
                    label="Tasks"
                    value={`${taskCompletedCount} / ${taskTotalCount}`}
                    note={
                        requiredTaskIncompleteCount > 0
                            ? `${requiredTaskIncompleteCount} required incomplete`
                            : 'Completed'
                    }
                    attention={requiredTaskIncompleteCount > 0}
                />
                <SummaryRow
                    label="Patrols"
                    value={`${patrolCompletedCount} / ${patrolTotalCount}`}
                    note="Completed"
                    attention={patrolCompletedCount < patrolTotalCount}
                />
                <SummaryRow
                    label="DAR"
                    value={String(darCount)}
                    note={darCount === 1 ? 'entry' : 'entries'}
                />
                <SummaryRow
                    label="Incidents"
                    value={String(incidentCount)}
                    note={highestIncidentSeverity ?? (incidentCount === 1 ? 'report' : 'reports')}
                    attention={
                        highestIncidentSeverity === 'HIGH' ||
                        highestIncidentSeverity === 'CRITICAL'
                    }
                />
            </div>
        </div>
    )
}

function SummaryRow({
    label,
    value,
    note,
    attention = false,
}: {
    label: string
    value: string
    note: string
    attention?: boolean
}) {
    return (
        <div className="flex items-center justify-between gap-4 py-3 first:pt-0 last:pb-0">
            <div>
                <p className="text-sm font-medium text-gray-900">{label}</p>
                <p className={[
                    'mt-0.5 text-xs',
                    attention ? 'font-medium text-amber-700' : 'text-gray-500',
                ].join(' ')}>
                    {note}
                </p>
            </div>
            <span className="text-sm font-semibold text-gray-900">{value}</span>
        </div>
    )
}

type PostOrdersCardProps = {
    acknowledgements: Array<{
        postOrderId: string
        postOrderTitle: string
        versionId: string
        versionNumber: number
        acknowledgedAtUtc: string
    }>
}

function PostOrdersCard({ acknowledgements }: PostOrdersCardProps) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                Post Orders
            </h2>

            {acknowledgements.length === 0 ? (
                <p className="mt-4 text-sm text-gray-500">
                    No Post Order acknowledgement recorded for this shift.
                </p>
            ) : (
                <div className="mt-4 space-y-4">
                    {acknowledgements.map((acknowledgement) => (
                        <div
                            key={acknowledgement.versionId}
                            className="rounded-lg border border-gray-200 p-3"
                        >
                            <p className="text-sm font-medium text-gray-900">
                                {acknowledgement.postOrderTitle}
                            </p>
                            <p className="mt-1 text-xs text-gray-500">
                                Version {acknowledgement.versionNumber}
                            </p>
                            <p className="mt-2 text-xs text-gray-600">
                                Acknowledged {formatUtcDateTime(acknowledgement.acknowledgedAtUtc)}
                            </p>
                        </div>
                    ))}
                </div>
            )}
        </div>
    )
}

type ActivityTimelineProps = {
    timeline: Array<{
        type: ShiftActivityTimelineType
        occurredAtUtc: string
        title: string
        description: string | null
        entityId: string | null
    }>
}

function ActivityTimeline({ timeline }: ActivityTimelineProps) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                Activity Timeline
            </h2>

            {timeline.length === 0 ? (
                <div className="py-10 text-center text-sm text-gray-500">
                    No operational activity has been recorded for this shift yet.
                </div>
            ) : (
                <ol className="mt-5 space-y-0">
                    {timeline.map((event, index) => (
                        <li
                            key={`${event.type}-${event.occurredAtUtc}-${event.entityId ?? index}`}
                            className="relative grid grid-cols-[82px_20px_minmax(0,1fr)] gap-3 pb-6 last:pb-0"
                        >
                            <time className="pt-0.5 text-right text-xs font-medium text-gray-500">
                                {formatUtcTime(event.occurredAtUtc)}
                            </time>

                            <div className="relative flex justify-center">
                                {index < timeline.length - 1 && (
                                    <span className="absolute left-1/2 top-3 h-[calc(100%+12px)] w-px -translate-x-1/2 bg-gray-200" />
                                )}
                                <span className="relative mt-1.5 size-2.5 rounded-full bg-gray-900 ring-4 ring-white" />
                            </div>

                            <div>
                                <div className="flex flex-wrap items-center gap-2">
                                    <p className="text-sm font-medium text-gray-900">
                                        {event.title}
                                    </p>
                                    <span className="rounded bg-gray-100 px-1.5 py-0.5 text-[10px] font-medium uppercase tracking-wide text-gray-500">
                                        {timelineTypeLabel(event.type)}
                                    </span>
                                </div>

                                {event.description && (
                                    <p className="mt-1 text-sm text-gray-500">
                                        {event.description}
                                    </p>
                                )}
                            </div>
                        </li>
                    ))}
                </ol>
            )}
        </div>
    )
}

function StatusBadge({ status }: { status: ShiftActivityLifecycleStatus }) {
    return (
        <span className="inline-flex rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-700">
            {statusLabel(status)}
        </span>
    )
}

function statusLabel(status: ShiftActivityLifecycleStatus) {
    return status
        .split('_')
        .map((part) =>
            part.charAt(0) + part.slice(1).toLowerCase(),
        )
        .join(' ')
}

function timelineTypeLabel(type: ShiftActivityTimelineType) {
    return type
        .split('_')
        .map((part) => part.toLowerCase())
        .join(' ')
}

function formatLocalDate(value: string) {
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value

    return new Intl.DateTimeFormat('en-US', {
        weekday: 'short',
        month: 'short',
        day: 'numeric',
        year: 'numeric',
    }).format(date)
}

function formatLocalTime(value: string) {
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value

    return new Intl.DateTimeFormat('en-US', {
        hour: 'numeric',
        minute: '2-digit',
    }).format(date)
}

function formatUtcTime(value: string | null) {
    if (!value) return '—'
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value

    return new Intl.DateTimeFormat('en-US', {
        hour: 'numeric',
        minute: '2-digit',
    }).format(date)
}

function formatUtcDateTime(value: string) {
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value

    return new Intl.DateTimeFormat('en-US', {
        month: 'short',
        day: 'numeric',
        hour: 'numeric',
        minute: '2-digit',
    }).format(date)
}

function formatNullableMinutes(value: number | null) {
    return value === null
        ? '—'
        : formatMinutes(value)
}

function formatMinutes(totalMinutes: number) {
    const safeMinutes = Math.max(0, Math.round(totalMinutes))
    const hours = Math.floor(safeMinutes / 60)
    const minutes = safeMinutes % 60

    if (hours === 0) return `${minutes}m`
    if (minutes === 0) return `${hours}h`
    return `${hours}h ${minutes}m`
}
