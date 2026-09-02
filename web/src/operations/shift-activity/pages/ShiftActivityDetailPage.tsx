import { useEffect, useState } from 'react'
import { ArrowLeft } from '@untitledui/icons'
import { Link, useParams, useSearchParams } from 'react-router-dom'

import { ApiError } from '../../../api/apiError'
import { useLocations } from '../../../locations/hooks/useLocations'
import { useScheduleGeneralSettings } from '../../../schedule/settings/hooks/useScheduleGeneralSettings'
import {
    getShiftActivityAttachmentBlob,
    getShiftActivityDarReportBlob,
    getShiftActivityIncidentsReportBlob,
    getShiftActivityOverviewReportBlob,
    getShiftActivityPatrolCheckpointAttachmentBlob,
    getShiftActivityPatrolsReportBlob,
    getShiftActivityTaskAttachmentBlob,
    getShiftActivityTasksReportBlob,
    type ShiftActivityAttachmentSource,
} from '../api/shiftActivityApi'
import {
    useShiftActivityDar,
    useShiftActivityDetail,
    useShiftActivityIncidents,
    useShiftActivityPatrols,
    useShiftActivityTasks,
} from '../hooks/useShiftActivity'
import type {
    ShiftActivityDarEntry,
    ShiftActivityIncident,
    ShiftActivityExecutionAttachment,
    ShiftActivityIncidentSeverity,
    ShiftActivityPatrol,
    ShiftActivityTask,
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
    const [searchParams, setSearchParams] = useSearchParams()
    const activeTab = searchParams.get('tab') ?? 'overview'
    const detailQuery = useShiftActivityDetail(shiftId)
    const settingsQuery = useScheduleGeneralSettings()
    const locationsQuery = useLocations(
        detailQuery.data?.clientId ?? '',
    )
    const darQuery = useShiftActivityDar(shiftId, activeTab === 'dar')
    const incidentsQuery = useShiftActivityIncidents(shiftId, activeTab === 'incidents')
    const patrolsQuery = useShiftActivityPatrols(shiftId, activeTab === 'patrols')
    const tasksQuery = useShiftActivityTasks(shiftId, activeTab === 'tasks')
    const [isOverviewDownloading, setIsOverviewDownloading] = useState(false)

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

    const useMilitaryTime =
        settingsQuery.data?.useMilitaryTime ??
        false

    const locationTimezone =
        locationsQuery.data?.find(
            (location) =>
                location.id ===
                detail.locationId,
        )?.timezone ??
        null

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

                    <div className="flex flex-col items-start gap-3 lg:items-end">
                        <button
                            type="button"
                            disabled={isOverviewDownloading}
                            onClick={() => downloadPdfReport(
                                () => getShiftActivityOverviewReportBlob(shiftId),
                                `shift-overview-${shiftId}.pdf`,
                                setIsOverviewDownloading,
                            )}
                            className="inline-flex items-center rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {isOverviewDownloading ? 'Preparing overview...' : 'Download Overview PDF'}
                        </button>

                        <div className="text-left lg:text-right">
                        <p className="text-sm font-medium text-gray-900">
                            {formatLocalDate(
                                attendance.scheduledStartLocalDateTime,
                            )}
                        </p>
                        <p className="mt-1 text-sm text-gray-500">
                            {formatLocalTime(
                                attendance.scheduledStartLocalDateTime,
                                useMilitaryTime,
                            )}
                            {' – '}
                            {formatLocalTime(
                                attendance.scheduledEndLocalDateTime,
                                useMilitaryTime,
                            )}
                        </p>
                        </div>
                    </div>
                </div>
            </header>

            <div className="border-b border-gray-200">
                <nav className="flex gap-6 overflow-x-auto" aria-label="Shift Activity sections">
                    <TabButton label="Overview" tab="overview" activeTab={activeTab} onSelect={setSearchParams} />
                    <TabButton label="DAR" tab="dar" activeTab={activeTab} onSelect={setSearchParams} />
                    <TabButton label="Incidents" tab="incidents" activeTab={activeTab} onSelect={setSearchParams} />
                    <TabButton label="Patrols" tab="patrols" activeTab={activeTab} onSelect={setSearchParams} />
                    <TabButton label="Tasks" tab="tasks" activeTab={activeTab} onSelect={setSearchParams} />
                </nav>
            </div>

            {activeTab === 'dar' ? (
                <DarTab
                    shiftId={shiftId}
                    entries={darQuery.data ?? []}
                    isLoading={darQuery.isLoading}
                    isError={darQuery.isError}
                    locationTimezone={locationTimezone}
                    useMilitaryTime={useMilitaryTime}
                />
            ) : activeTab === 'incidents' ? (
                <IncidentsTab
                    shiftId={shiftId}
                    incidents={incidentsQuery.data ?? []}
                    isLoading={incidentsQuery.isLoading}
                    isError={incidentsQuery.isError}
                    locationTimezone={locationTimezone}
                    useMilitaryTime={useMilitaryTime}
                />
            ) : activeTab === 'patrols' ? (
                <PatrolsTab
                    shiftId={shiftId}
                    patrols={patrolsQuery.data ?? []}
                    isLoading={patrolsQuery.isLoading}
                    isError={patrolsQuery.isError}
                    locationTimezone={locationTimezone}
                    useMilitaryTime={useMilitaryTime}
                />
            ) : activeTab === 'tasks' ? (
                <TasksTab
                    shiftId={shiftId}
                    tasks={tasksQuery.data ?? []}
                    isLoading={tasksQuery.isLoading}
                    isError={tasksQuery.isError}
                    locationTimezone={locationTimezone}
                    useMilitaryTime={useMilitaryTime}
                />
            ) : (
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
                            locationTimezone={locationTimezone}
                            useMilitaryTime={useMilitaryTime}
                        />

                        <ActivityTimeline
                            timeline={detail.timeline}
                            locationTimezone={locationTimezone}
                            useMilitaryTime={useMilitaryTime}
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
                            locationTimezone={locationTimezone}
                            useMilitaryTime={useMilitaryTime}
                        />
                    </aside>
                </div>
            )}
        </section>
    )
}


function TabButton({
    label,
    tab,
    activeTab,
    onSelect,
    disabled = false,
}: {
    label: string
    tab: string
    activeTab: string
    onSelect: (params: URLSearchParams) => void
    disabled?: boolean
}) {
    const active = activeTab === tab

    return (
        <button
            type="button"
            disabled={disabled}
            onClick={() => {
                const params = new URLSearchParams()
                if (tab !== 'overview') params.set('tab', tab)
                onSelect(params)
            }}
            className={[
                'whitespace-nowrap border-b-2 px-1 pb-3 text-sm',
                active
                    ? 'border-gray-900 font-semibold text-gray-900'
                    : disabled
                        ? 'border-transparent font-medium text-gray-400'
                        : 'border-transparent font-medium text-gray-600 hover:text-gray-900',
            ].join(' ')}
        >
            {label}
        </button>
    )
}

function DarTab({
    shiftId,
    entries,
    isLoading,
    isError,
    locationTimezone,
    useMilitaryTime,
}: {
    shiftId: string
    entries: ShiftActivityDarEntry[]
    isLoading: boolean
    isError: boolean
    locationTimezone: string | null
    useMilitaryTime: boolean
}) {
    const [isDownloading, setIsDownloading] = useState(false)

    if (isLoading) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white py-16 text-center text-sm text-gray-500 shadow-xs">
                Loading DAR entries...
            </div>
        )
    }

    if (isError) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white py-16 text-center text-sm text-red-600 shadow-xs">
                Unable to load DAR entries.
            </div>
        )
    }

    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                        Daily Activity Report
                    </h2>
                    <p className="mt-1 text-sm text-gray-500">
                        Read-only activity recorded by the guard during this shift.
                    </p>
                </div>

                <div className="flex flex-wrap items-center gap-3">
                    <span className="text-sm font-semibold text-gray-900">
                        {entries.length} {entries.length === 1 ? 'entry' : 'entries'}
                    </span>
                    <button
                        type="button"
                        disabled={entries.length === 0 || isDownloading}
                        onClick={() => downloadPdfReport(
                            () => getShiftActivityDarReportBlob(shiftId),
                            `dar-report-${shiftId}.pdf`,
                            setIsDownloading,
                        )}
                        className="inline-flex items-center rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {isDownloading ? 'Preparing PDF...' : 'Download PDF'}
                    </button>
                </div>
            </div>

            {entries.length === 0 ? (
                <div className="py-14 text-center text-sm text-gray-500">
                    No DAR entries were recorded for this shift.
                </div>
            ) : (
                <div className="mt-6 space-y-4">
                    {entries.map((entry) => (
                        <article key={entry.id} className="rounded-lg border border-gray-200 p-5">
                            <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                                <div className="flex flex-wrap items-center gap-2">
                                    <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-700">
                                        {humanizeEnum(entry.activityType)}
                                    </span>
                                    {entry.priority === 'IMPORTANT' && (
                                        <span className="rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700 ring-1 ring-inset ring-amber-200">
                                            Important
                                        </span>
                                    )}
                                </div>
                                <time className="text-xs font-medium text-gray-500">
                                    {formatUtcDateTime(entry.occurredAtUtc, locationTimezone, useMilitaryTime)}
                                </time>
                            </div>

                            <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-gray-700">
                                {entry.notes}
                            </p>

                            {entry.attachments.length > 0 && (
                                <AttachmentsList
                                    shiftId={shiftId}
                                    source="dar"
                                    attachments={entry.attachments}
                                />
                            )}
                        </article>
                    ))}
                </div>
            )}
        </div>
    )
}


function IncidentsTab({
    shiftId,
    incidents,
    isLoading,
    isError,
    locationTimezone,
    useMilitaryTime,
}: {
    shiftId: string
    incidents: ShiftActivityIncident[]
    isLoading: boolean
    isError: boolean
    locationTimezone: string | null
    useMilitaryTime: boolean
}) {
    const [isDownloading, setIsDownloading] = useState(false)

    if (isLoading) return <TabLoading label="incidents" />
    if (isError) return <TabError label="incidents" />

    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                        Incidents
                    </h2>
                    <p className="mt-1 text-sm text-gray-500">
                        Read-only incident reports associated with this shift.
                    </p>
                </div>

                <div className="flex flex-wrap items-center gap-3">
                    <span className="text-sm font-semibold text-gray-900">
                        {incidents.length} {incidents.length === 1 ? 'report' : 'reports'}
                    </span>
                    <button
                        type="button"
                        disabled={incidents.length === 0 || isDownloading}
                        onClick={() => downloadPdfReport(
                            () => getShiftActivityIncidentsReportBlob(shiftId),
                            `incident-report-${shiftId}.pdf`,
                            setIsDownloading,
                        )}
                        className="inline-flex items-center rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {isDownloading ? 'Preparing PDF...' : 'Download PDF'}
                    </button>
                </div>
            </div>

            {incidents.length === 0 ? (
                <TabEmpty message="No incidents were reported for this shift." />
            ) : (
                <div className="mt-6 space-y-4">
                    {incidents.map((incident) => (
                        <article key={incident.id} className="rounded-lg border border-gray-200 p-5">
                            <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                                <div className="flex flex-wrap items-center gap-2">
                                    <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-700">
                                        {humanizeEnum(incident.incidentType)}
                                    </span>
                                    <span className={severityBadgeClass(incident.severity)}>
                                        {humanizeEnum(incident.severity)}
                                    </span>
                                    <span className="rounded-full border border-gray-200 px-2.5 py-1 text-xs font-medium text-gray-600">
                                        {humanizeEnum(incident.status)}
                                    </span>
                                </div>
                                <time className="text-xs font-medium text-gray-500">
                                    {formatUtcDateTime(incident.occurredAtUtc, locationTimezone, useMilitaryTime)}
                                </time>
                            </div>

                            <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-gray-700">
                                {incident.description}
                            </p>

                            {(incident.locationDetails || incident.personsInvolved || incident.actionTaken) && (
                                <dl className="mt-4 grid gap-4 rounded-lg bg-gray-50 p-4 sm:grid-cols-2">
                                    {incident.locationDetails && <TextFact label="Location details" value={incident.locationDetails} />}
                                    {incident.personsInvolved && <TextFact label="Persons involved" value={incident.personsInvolved} />}
                                    {incident.actionTaken && <TextFact label="Action taken" value={incident.actionTaken} />}
                                    {incident.submittedAtUtc && <TextFact label="Submitted" value={formatUtcDateTime(incident.submittedAtUtc, locationTimezone, useMilitaryTime)} />}
                                </dl>
                            )}

                            {incident.attachments.length > 0 && (
                                <AttachmentsList shiftId={shiftId} source="incidents" attachments={incident.attachments} />
                            )}
                        </article>
                    ))}
                </div>
            )}
        </div>
    )
}

function PatrolsTab({
    shiftId,
    patrols,
    isLoading,
    isError,
    locationTimezone,
    useMilitaryTime,
}: {
    shiftId: string
    patrols: ShiftActivityPatrol[]
    isLoading: boolean
    isError: boolean
    locationTimezone: string | null
    useMilitaryTime: boolean
}) {
    const [isDownloading, setIsDownloading] = useState(false)

    if (isLoading) return <TabLoading label="patrols" />
    if (isError) return <TabError label="patrols" />

    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <ReportTabHeader
                title="Patrols"
                description="Patrol execution, checkpoint requirements, skip reasons, GPS, and photo evidence recorded for this shift."
                count={patrols.length}
                singular="patrol"
                plural="patrols"
                isDownloading={isDownloading}
                onDownload={() => downloadPdfReport(
                    () => getShiftActivityPatrolsReportBlob(shiftId),
                    `patrol-report-${shiftId}.pdf`,
                    setIsDownloading,
                )}
            />
            {patrols.length === 0 ? <TabEmpty message="No patrols were assigned to this shift." /> : (
                <div className="mt-6 space-y-4">
                    {patrols.map((patrol) => {
                        const completed = patrol.checkpoints.filter((checkpoint) => checkpoint.status === 'COMPLETED').length
                        const skipped = patrol.checkpoints.filter((checkpoint) => checkpoint.status === 'SKIPPED').length
                        const resolved = completed + skipped

                        return (
                            <article key={patrol.id} className="rounded-lg border border-gray-200 p-5">
                                <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                                    <div>
                                        <div className="flex flex-wrap items-center gap-2">
                                            <h3 className="font-semibold text-gray-900">{patrol.name}</h3>
                                            <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-700">{humanizeEnum(patrol.status)}</span>
                                            {skipped > 0 && (
                                                <span className="rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700">
                                                    {skipped} skipped
                                                </span>
                                            )}
                                        </div>
                                        {patrol.description && <p className="mt-2 text-sm text-gray-600">{patrol.description}</p>}
                                    </div>
                                    <div className="text-xs text-gray-500 sm:text-right">
                                        {patrol.scheduledAtUtc && <p>Scheduled {formatUtcDateTime(patrol.scheduledAtUtc, locationTimezone, useMilitaryTime)}</p>}
                                        {patrol.startedAtUtc && <p className="mt-1">Started {formatUtcDateTime(patrol.startedAtUtc, locationTimezone, useMilitaryTime)}</p>}
                                        {patrol.completedAtUtc && <p className="mt-1">Completed {formatUtcDateTime(patrol.completedAtUtc, locationTimezone, useMilitaryTime)}</p>}
                                    </div>
                                </div>

                                <div className="mt-5 border-t border-gray-100 pt-4">
                                    <div className="flex items-center justify-between text-sm">
                                        <span className="font-medium text-gray-700">Checkpoints</span>
                                        <span className="font-semibold text-gray-900">{resolved} / {patrol.checkpoints.length} resolved</span>
                                    </div>

                                    {patrol.checkpoints.length === 0 ? <p className="mt-3 text-sm text-gray-500">No checkpoints.</p> : (
                                        <div className="mt-3 divide-y divide-gray-100 rounded-lg border border-gray-200">
                                            {patrol.checkpoints.map((checkpoint) => (
                                                <div key={checkpoint.id} className="p-4">
                                                    <div className="flex items-start justify-between gap-4">
                                                        <div className="min-w-0">
                                                            <div className="flex flex-wrap items-center gap-2">
                                                                <p className="text-sm font-medium text-gray-900">{checkpoint.name}</p>
                                                                {checkpoint.required ? (
                                                                    <ExecutionBadge label="Required" />
                                                                ) : (
                                                                    <ExecutionBadge label="Optional" neutral />
                                                                )}
                                                                {checkpoint.requireNote && <ExecutionBadge label="Note" />}
                                                                {checkpoint.requirePhoto && <ExecutionBadge label="Photo" />}
                                                                {checkpoint.requireGps && <ExecutionBadge label="GPS" />}
                                                                <ResolutionStatusBadge status={checkpoint.status} />
                                                            </div>
                                                            {checkpoint.instructions && <p className="mt-1 text-xs text-gray-500">{checkpoint.instructions}</p>}
                                                        </div>

                                                        {checkpoint.completedAtUtc && (
                                                            <p className="shrink-0 text-right text-xs text-gray-500">
                                                                {formatUtcDateTime(checkpoint.completedAtUtc, locationTimezone, useMilitaryTime)}
                                                            </p>
                                                        )}
                                                    </div>

                                                    {checkpoint.completionNote && (
                                                        <div className="mt-3 rounded-lg bg-gray-50 p-3">
                                                            <p className="text-[11px] font-semibold uppercase tracking-wide text-gray-500">
                                                                {checkpoint.status === 'SKIPPED' ? 'Skip reason' : 'Completion note'}
                                                            </p>
                                                            <p className="mt-1 whitespace-pre-wrap text-sm text-gray-700">{checkpoint.completionNote}</p>
                                                        </div>
                                                    )}

                                                    {checkpoint.completionLatitude != null && checkpoint.completionLongitude != null && (
                                                        <GpsEvidence latitude={checkpoint.completionLatitude} longitude={checkpoint.completionLongitude} />
                                                    )}

                                                    <ExecutionAttachments
                                                        attachments={checkpoint.attachments}
                                                        loadAttachment={(attachmentId) =>
                                                            getShiftActivityPatrolCheckpointAttachmentBlob(
                                                                shiftId,
                                                                patrol.id,
                                                                checkpoint.id,
                                                                attachmentId,
                                                            )
                                                        }
                                                    />
                                                </div>
                                            ))}
                                        </div>
                                    )}
                                </div>
                            </article>
                        )
                    })}
                </div>
            )}
        </div>
    )
}

function TasksTab({
    shiftId,
    tasks,
    isLoading,
    isError,
    locationTimezone,
    useMilitaryTime,
}: {
    shiftId: string
    tasks: ShiftActivityTask[]
    isLoading: boolean
    isError: boolean
    locationTimezone: string | null
    useMilitaryTime: boolean
}) {
    const [isDownloading, setIsDownloading] = useState(false)

    if (isLoading) return <TabLoading label="tasks" />
    if (isError) return <TabError label="tasks" />

    return (
        <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
            <ReportTabHeader
                title="Tasks"
                description="Task requirements and recorded execution evidence for this shift."
                count={tasks.length}
                singular="task"
                plural="tasks"
                isDownloading={isDownloading}
                onDownload={() => downloadPdfReport(
                    () => getShiftActivityTasksReportBlob(shiftId),
                    `task-report-${shiftId}.pdf`,
                    setIsDownloading,
                )}
            />
            {tasks.length === 0 ? <TabEmpty message="No tasks were assigned to this shift." /> : (
                <div className="mt-6 divide-y divide-gray-100 rounded-lg border border-gray-200">
                    {tasks.map((task) => (
                        <article key={task.id} className="p-5">
                            <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                                <div className="min-w-0">
                                    <div className="flex flex-wrap items-center gap-2">
                                        <h3 className="font-semibold text-gray-900">{task.title}</h3>
                                        {task.required ? <ExecutionBadge label="Required" /> : <ExecutionBadge label="Optional" neutral />}
                                        {task.requireNote && <ExecutionBadge label="Note" />}
                                        {task.requirePhoto && <ExecutionBadge label="Photo" />}
                                        {task.requireGps && <ExecutionBadge label="GPS" />}
                                        <ResolutionStatusBadge status={task.status} />
                                    </div>
                                    {task.instructions && <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-gray-600">{task.instructions}</p>}
                                </div>
                                <div className="shrink-0 text-xs text-gray-500 sm:text-right">
                                    {task.dueAtUtc && <p>Due {formatUtcDateTime(task.dueAtUtc, locationTimezone, useMilitaryTime)}</p>}
                                    {task.completedAtUtc && <p className="mt-1">Completed {formatUtcDateTime(task.completedAtUtc, locationTimezone, useMilitaryTime)}</p>}
                                </div>
                            </div>

                            {task.completionNote && (
                                <div className="mt-4 rounded-lg bg-gray-50 p-3">
                                    <p className="text-[11px] font-semibold uppercase tracking-wide text-gray-500">Completion note</p>
                                    <p className="mt-1 whitespace-pre-wrap text-sm text-gray-700">{task.completionNote}</p>
                                </div>
                            )}

                            {task.completionLatitude != null && task.completionLongitude != null && (
                                <GpsEvidence latitude={task.completionLatitude} longitude={task.completionLongitude} />
                            )}

                            <ExecutionAttachments
                                attachments={task.attachments}
                                loadAttachment={(attachmentId) =>
                                    getShiftActivityTaskAttachmentBlob(
                                        shiftId,
                                        task.id,
                                        attachmentId,
                                    )
                                }
                            />
                        </article>
                    ))}
                </div>
            )}
        </div>
    )
}

function ExecutionBadge({
    label,
    neutral = false,
}: {
    label: string
    neutral?: boolean
}) {
    return (
        <span className={[
            'rounded-full px-2 py-0.5 text-xs font-medium',
            neutral
                ? 'bg-gray-100 text-gray-600'
                : 'bg-blue-50 text-blue-700',
        ].join(' ')}>
            {label}
        </span>
    )
}

function ResolutionStatusBadge({
    status,
}: {
    status: string
}) {
    const classes =
        status === 'COMPLETED'
            ? 'bg-emerald-50 text-emerald-700'
            : status === 'SKIPPED'
                ? 'bg-amber-50 text-amber-700'
                : 'bg-gray-100 text-gray-600'

    return (
        <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${classes}`}>
            {humanizeEnum(status)}
        </span>
    )
}

function GpsEvidence({
    latitude,
    longitude,
}: {
    latitude: number
    longitude: number
}) {
    return (
        <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-gray-600">
            <span className="font-semibold text-gray-700">GPS</span>
            <span>{latitude.toFixed(6)}, {longitude.toFixed(6)}</span>
            <a
                href={`https://www.google.com/maps?q=${latitude},${longitude}`}
                target="_blank"
                rel="noreferrer"
                className="font-semibold text-gray-900 underline underline-offset-2"
            >
                Open map
            </a>
        </div>
    )
}

function ExecutionAttachments({
    attachments,
    loadAttachment,
}: {
    attachments: ShiftActivityExecutionAttachment[]
    loadAttachment: (attachmentId: string) => Promise<Blob>
}) {
    const [preview, setPreview] = useState<{ url: string; name: string } | null>(null)

    if (attachments.length === 0) {
        return null
    }

    return (
        <>
            <div className="mt-4 border-t border-gray-100 pt-4">
                <p className="text-[11px] font-semibold uppercase tracking-wide text-gray-500">
                    Photo evidence
                </p>

                <div className="mt-3 flex flex-wrap gap-3">
                    {attachments.map((attachment) => (
                        <ExecutionAttachmentThumbnail
                            key={attachment.id}
                            attachment={attachment}
                            loadAttachment={loadAttachment}
                            onOpen={(url) => setPreview({
                                url,
                                name: attachment.originalFileName,
                            })}
                        />
                    ))}
                </div>
            </div>

            {preview && (
                <ImagePreviewModal
                    url={preview.url}
                    name={preview.name}
                    onClose={() => setPreview(null)}
                />
            )}
        </>
    )
}

function ExecutionAttachmentThumbnail({
    attachment,
    loadAttachment,
    onOpen,
}: {
    attachment: ShiftActivityExecutionAttachment
    loadAttachment: (attachmentId: string) => Promise<Blob>
    onOpen: (url: string) => void
}) {
    const [imageUrl, setImageUrl] = useState<string | null>(null)
    const [failed, setFailed] = useState(false)

    useEffect(() => {
        let active = true
        let objectUrl: string | null = null

        setImageUrl(null)
        setFailed(false)

        loadAttachment(attachment.id)
            .then((blob) => {
                if (!active) return
                objectUrl = URL.createObjectURL(blob)
                setImageUrl(objectUrl)
            })
            .catch(() => {
                if (active) setFailed(true)
            })

        return () => {
            active = false
            if (objectUrl) URL.revokeObjectURL(objectUrl)
        }
    }, [attachment.id])

    if (failed) {
        return (
            <div className="flex h-28 w-36 items-center justify-center rounded-lg border border-gray-200 bg-gray-50 p-3 text-center text-xs text-gray-500">
                Unable to load image
            </div>
        )
    }

    if (!imageUrl) {
        return <div className="h-28 w-36 animate-pulse rounded-lg border border-gray-200 bg-gray-100" />
    }

    return (
        <button
            type="button"
            onClick={() => onOpen(imageUrl)}
            className="group overflow-hidden rounded-lg border border-gray-200 bg-white text-left hover:border-gray-300 focus:outline-none focus:ring-2 focus:ring-gray-400 focus:ring-offset-2"
            title={`${attachment.originalFileName} · ${formatFileSize(attachment.fileSizeBytes)}`}
        >
            <img
                src={imageUrl}
                alt={attachment.originalFileName}
                className="h-28 w-36 object-cover transition-transform duration-150 group-hover:scale-[1.02]"
            />
            <div className="w-36 border-t border-gray-100 px-2.5 py-2">
                <p className="truncate text-xs font-medium text-gray-700">{attachment.originalFileName}</p>
            </div>
        </button>
    )
}

function ReportTabHeader({
    title,
    description,
    count,
    singular,
    plural,
    isDownloading,
    onDownload,
}: {
    title: string
    description: string
    count: number
    singular: string
    plural: string
    isDownloading: boolean
    onDownload: () => void
}) {
    return (
        <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
            <div>
                <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">{title}</h2>
                <p className="mt-1 text-sm text-gray-500">{description}</p>
            </div>

            <div className="flex flex-wrap items-center gap-3">
                <span className="text-sm font-semibold text-gray-900">
                    {count} {count === 1 ? singular : plural}
                </span>
                <button
                    type="button"
                    disabled={count === 0 || isDownloading}
                    onClick={onDownload}
                    className="inline-flex items-center rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {isDownloading ? 'Preparing PDF...' : 'Download PDF'}
                </button>
            </div>
        </div>
    )
}

function TabHeader({ title, description, count, singular, plural }: { title: string; description: string; count: number; singular: string; plural: string }) {
    return (
        <div className="flex items-center justify-between gap-4">
            <div>
                <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">{title}</h2>
                <p className="mt-1 text-sm text-gray-500">{description}</p>
            </div>
            <span className="text-sm font-semibold text-gray-900">{count} {count === 1 ? singular : plural}</span>
        </div>
    )
}

function TabLoading({ label }: { label: string }) {
    return <div className="rounded-xl border border-gray-200 bg-white py-16 text-center text-sm text-gray-500 shadow-xs">Loading {label}...</div>
}

function TabError({ label }: { label: string }) {
    return <div className="rounded-xl border border-gray-200 bg-white py-16 text-center text-sm text-red-600 shadow-xs">Unable to load {label}.</div>
}

function TabEmpty({ message }: { message: string }) {
    return <div className="py-14 text-center text-sm text-gray-500">{message}</div>
}

function TextFact({ label, value }: { label: string; value: string }) {
    return <div><dt className="text-xs font-medium uppercase tracking-wide text-gray-500">{label}</dt><dd className="mt-1 whitespace-pre-wrap text-sm text-gray-700">{value}</dd></div>
}

async function downloadPdfReport(
    loader: () => Promise<Blob>,
    fileName: string,
    setIsDownloading: (value: boolean) => void,
) {
    setIsDownloading(true)

    try {
        const blob = await loader()
        const url = URL.createObjectURL(blob)
        const anchor = document.createElement('a')

        anchor.href = url
        anchor.download = fileName
        document.body.appendChild(anchor)
        anchor.click()
        anchor.remove()
        URL.revokeObjectURL(url)
    } finally {
        setIsDownloading(false)
    }
}

function AttachmentsList({
    shiftId,
    source,
    attachments,
}: {
    shiftId: string
    source: ShiftActivityAttachmentSource
    attachments: Array<{
        id: string
        originalFileName: string
        mimeType: string
        fileSizeBytes: number
    }>
}) {
    const [preview, setPreview] = useState<{ url: string; name: string } | null>(null)

    useEffect(() => {
        if (!preview) return

        const onKeyDown = (event: KeyboardEvent) => {
            if (event.key === 'Escape') setPreview(null)
        }

        window.addEventListener('keydown', onKeyDown)
        return () => window.removeEventListener('keydown', onKeyDown)
    }, [preview])

    return (
        <>
            <div className="mt-4 border-t border-gray-100 pt-4">
                <p className="text-xs font-medium uppercase tracking-wide text-gray-500">
                    Attachments
                </p>

                <div className="mt-3 flex flex-wrap gap-3">
                    {attachments.map((attachment) => (
                        attachment.mimeType.toLowerCase().startsWith('image/') ? (
                            <AttachmentImageThumbnail
                                key={attachment.id}
                                shiftId={shiftId}
                                source={source}
                                attachment={attachment}
                                onOpen={(url) => setPreview({
                                    url,
                                    name: attachment.originalFileName,
                                })}
                            />
                        ) : (
                            <div
                                key={attachment.id}
                                className="flex min-h-24 w-40 flex-col justify-between rounded-lg border border-gray-200 bg-gray-50 p-3"
                                title={`${attachment.mimeType} · ${formatFileSize(attachment.fileSizeBytes)}`}
                            >
                                <p className="line-clamp-2 text-xs font-medium text-gray-700">
                                    {attachment.originalFileName}
                                </p>
                                <p className="mt-2 text-[11px] text-gray-500">
                                    {formatFileSize(attachment.fileSizeBytes)}
                                </p>
                            </div>
                        )
                    ))}
                </div>
            </div>

            {preview && (
                <ImagePreviewModal
                    url={preview.url}
                    name={preview.name}
                    onClose={() => setPreview(null)}
                />
            )}
        </>
    )
}

function AttachmentImageThumbnail({
    shiftId,
    source,
    attachment,
    onOpen,
}: {
    shiftId: string
    source: ShiftActivityAttachmentSource
    attachment: {
        id: string
        originalFileName: string
        mimeType: string
        fileSizeBytes: number
    }
    onOpen: (url: string) => void
}) {
    const [imageUrl, setImageUrl] = useState<string | null>(null)
    const [failed, setFailed] = useState(false)

    useEffect(() => {
        let active = true
        let objectUrl: string | null = null

        setImageUrl(null)
        setFailed(false)

        getShiftActivityAttachmentBlob(
            shiftId,
            source,
            attachment.id,
        )
            .then((blob) => {
                if (!active) return
                objectUrl = URL.createObjectURL(blob)
                setImageUrl(objectUrl)
            })
            .catch(() => {
                if (active) setFailed(true)
            })

        return () => {
            active = false
            if (objectUrl) URL.revokeObjectURL(objectUrl)
        }
    }, [attachment.id, shiftId, source])

    if (failed) {
        return (
            <div className="flex h-28 w-36 items-center justify-center rounded-lg border border-gray-200 bg-gray-50 p-3 text-center text-xs text-gray-500">
                Unable to load image
            </div>
        )
    }

    if (!imageUrl) {
        return (
            <div className="h-28 w-36 animate-pulse rounded-lg border border-gray-200 bg-gray-100" />
        )
    }

    return (
        <button
            type="button"
            onClick={() => onOpen(imageUrl)}
            className="group overflow-hidden rounded-lg border border-gray-200 bg-white text-left hover:border-gray-300 focus:outline-none focus:ring-2 focus:ring-gray-400 focus:ring-offset-2"
            title={`${attachment.originalFileName} · ${formatFileSize(attachment.fileSizeBytes)}`}
        >
            <img
                src={imageUrl}
                alt={attachment.originalFileName}
                className="h-28 w-36 object-cover transition-transform duration-150 group-hover:scale-[1.02]"
            />
            <div className="w-36 border-t border-gray-100 px-2.5 py-2">
                <p className="truncate text-xs font-medium text-gray-700">
                    {attachment.originalFileName}
                </p>
            </div>
        </button>
    )
}

function ImagePreviewModal({
    url,
    name,
    onClose,
}: {
    url: string
    name: string
    onClose: () => void
}) {
    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 sm:p-8"
            role="dialog"
            aria-modal="true"
            aria-label={`Preview ${name}`}
            onMouseDown={(event) => {
                if (event.target === event.currentTarget) onClose()
            }}
        >
            <div className="flex max-h-[90vh] max-w-6xl flex-col overflow-hidden rounded-xl bg-white shadow-2xl">
                <div className="flex items-center justify-between gap-4 border-b border-gray-200 px-4 py-3">
                    <p className="min-w-0 truncate text-sm font-semibold text-gray-900">
                        {name}
                    </p>
                    <button
                        type="button"
                        onClick={onClose}
                        className="shrink-0 rounded-md border border-gray-200 px-3 py-1.5 text-sm font-medium text-gray-700 hover:bg-gray-50"
                    >
                        Close
                    </button>
                </div>

                <div className="min-h-0 overflow-auto bg-gray-950 p-2 sm:p-4">
                    <img
                        src={url}
                        alt={name}
                        className="mx-auto max-h-[78vh] max-w-full object-contain"
                    />
                </div>
            </div>
        </div>
    )
}

function severityBadgeClass(severity: ShiftActivityIncidentSeverity) {
    if (severity === 'CRITICAL') return 'rounded-full bg-red-50 px-2.5 py-1 text-xs font-semibold text-red-700 ring-1 ring-inset ring-red-200'
    if (severity === 'HIGH') return 'rounded-full bg-orange-50 px-2.5 py-1 text-xs font-semibold text-orange-700 ring-1 ring-inset ring-orange-200'
    if (severity === 'MEDIUM') return 'rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700 ring-1 ring-inset ring-amber-200'
    return 'rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-700'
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
    locationTimezone: string | null
    useMilitaryTime: boolean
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
    locationTimezone,
    useMilitaryTime,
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
                            value={formatLocalTime(scheduledStart, useMilitaryTime)}
                        />
                        <TimeFact
                            label="End"
                            value={formatLocalTime(scheduledEnd, useMilitaryTime)}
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
                            value={formatUtcTime(actualClockIn, locationTimezone, useMilitaryTime)}
                        />
                        <TimeFact
                            label="Clock Out"
                            value={formatUtcTime(actualClockOut, locationTimezone, useMilitaryTime)}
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
    locationTimezone: string | null
    useMilitaryTime: boolean
}

function PostOrdersCard({
    acknowledgements,
    locationTimezone,
    useMilitaryTime,
}: PostOrdersCardProps) {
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
                                Acknowledged {formatUtcDateTime(acknowledgement.acknowledgedAtUtc, locationTimezone, useMilitaryTime)}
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
    locationTimezone: string | null
    useMilitaryTime: boolean
}

function ActivityTimeline({
    timeline,
    locationTimezone,
    useMilitaryTime,
}: ActivityTimelineProps) {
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
                                {formatUtcTime(event.occurredAtUtc, locationTimezone, useMilitaryTime)}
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


function humanizeEnum(value: string) {
    return value
        .split('_')
        .map((part) => part.charAt(0) + part.slice(1).toLowerCase())
        .join(' ')
}

function formatFileSize(bytes: number) {
    if (bytes < 1024) return `${bytes} B`
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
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

/**
 * Formats a Location-local scheduled time without converting it through the
 * browser timezone.
 *
 * Formatea una hora Scheduled local de la Location sin convertirla mediante el
 * timezone del navegador.
 */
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
 * Formats an absolute UTC timestamp using the Shift Location timezone.
 *
 * Formatea un timestamp UTC absoluto usando el timezone de la Location del
 * Shift.
 */
function formatUtcTime(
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

    return `${hour}:${minute} ${dayPeriod}`.trim()
}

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
                year: 'numeric',
                ...(timeZone
                    ? { timeZone }
                    : {}),
            },
        ).format(date)

    return `${dateLabel}, ${formatUtcTime(
        value,
        timeZone,
        useMilitaryTime,
    )}`
}

function formatMinutes(totalMinutes: number) {
    const safeMinutes = Math.max(0, Math.round(totalMinutes))
    const hours = Math.floor(safeMinutes / 60)
    const minutes = safeMinutes % 60

    if (hours === 0) return `${minutes}m`
    if (minutes === 0) return `${hours}h`
    return `${hours}h ${minutes}m`
}


function formatNullableMinutes(value: number | null) {
    return value === null
        ? '—'
        : formatMinutes(value)
}