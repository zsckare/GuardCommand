import {
    useMemo,
    useState,
} from 'react'

import {
    useQuery,
} from '@tanstack/react-query'

import {
    DatePicker,
} from '@/components/ui/DatePicker'

import {
    clientPortalApi,
} from '../api/clientPortalApi'

function today() {
    return new Date()
        .toISOString()
        .slice(0, 10)
}

function daysAgo(
    days: number,
) {
    const date =
        new Date()

    date.setDate(
        date.getDate() - days,
    )

    return date
        .toISOString()
        .slice(0, 10)
}

function download(
    blob: Blob,
    fileName: string,
) {
    const url =
        URL.createObjectURL(blob)

    const anchor =
        document.createElement(
            'a',
        )

    anchor.href = url
    anchor.download = fileName
    anchor.click()

    URL.revokeObjectURL(url)
}

export function ClientPortalDashboardPage() {
    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'dashboard',
            ],
            queryFn:
                clientPortalApi.dashboard,
        })

    const data =
        query.data

    return (
        <PortalPage
            title="Dashboard"
            subtitle="Current coverage, operational activity and account status."
        >
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <Metric
                    label="Guards on duty"
                    value={
                        data?.guardsOnDuty ?? 0
                    }
                />
                <Metric
                    label="Active locations"
                    value={
                        data?.activeLocations ?? 0
                    }
                />
                <Metric
                    label="Upcoming shifts"
                    value={
                        data?.upcomingShifts ?? 0
                    }
                />
                <Metric
                    label="Outstanding"
                    value={`$${data?.outstandingBalance ?? '0.00'}`}
                />
            </div>

            <div className="mt-5 grid gap-4 sm:grid-cols-3">
                <Metric
                    label="DAR · last 7 days"
                    value={
                        data?.recentDarEntries ?? 0
                    }
                />
                <Metric
                    label="Incidents · last 30 days"
                    value={
                        data?.recentIncidents ?? 0
                    }
                />
                <Metric
                    label="Open invoices"
                    value={
                        data?.openInvoices ?? 0
                    }
                />
            </div>
        </PortalPage>
    )
}

export function ClientPortalSchedulePage() {
    const [
        from,
        setFrom,
    ] = useState(
        today(),
    )

    const [
        to,
        setTo,
    ] = useState(
        (() => {
            const date =
                new Date()

            date.setDate(
                date.getDate() + 14,
            )

            return date
                .toISOString()
                .slice(0, 10)
        })(),
    )

    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'schedule',
                from,
                to,
            ],
            queryFn: () =>
                clientPortalApi.schedule(
                    from,
                    to,
                ),
        })

    return (
        <PortalPage
            title="Schedule"
            subtitle="Published assignments for your locations."
            filters={
                <DateRange
                    from={from}
                    to={to}
                    onFrom={setFrom}
                    onTo={setTo}
                />
            }
        >
            <CardGrid
                empty="No published Shifts in this range."
            >
                {(query.data ?? []).map(
                    (shift) => (
                        <InfoCard
                            key={shift.id}
                            title={
                                shift.locationName
                            }
                            meta={[
                                shift.siteName,
                                shift.officerDisplayName,
                            ]}
                            status={
                                shift.status
                            }
                        >
                            {formatLocalRange(
                                shift.startLocalDateTime,
                                shift.endLocalDateTime,
                            )}
                        </InfoCard>
                    ),
                )}
            </CardGrid>
        </PortalPage>
    )
}

export function ClientPortalLivePage() {
    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'live',
            ],
            queryFn:
                clientPortalApi.live,
            refetchInterval:
                60_000,
        })

    return (
        <PortalPage
            title="Live Operations"
            subtitle="Current published coverage for your active locations."
        >
            <CardGrid
                empty="No active Shifts right now."
            >
                {(query.data ?? []).map(
                    (shift) => (
                        <InfoCard
                            key={shift.id}
                            title={
                                shift.locationName
                            }
                            meta={[
                                shift.siteName,
                                shift.officerDisplayName,
                            ]}
                            status={
                                shift.status
                            }
                        >
                            {formatLocalRange(
                                shift.startLocalDateTime,
                                shift.endLocalDateTime,
                            )}
                        </InfoCard>
                    ),
                )}
            </CardGrid>
        </PortalPage>
    )
}

export function ClientPortalDarPage() {
    const [
        from,
        setFrom,
    ] = useState(
        daysAgo(30),
    )

    const [
        to,
        setTo,
    ] = useState(
        today(),
    )

    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'dar',
                from,
                to,
            ],
            queryFn: () =>
                clientPortalApi.dar(
                    from,
                    to,
                ),
        })

    return (
        <PortalPage
            title="Daily Activity Report"
            subtitle="Activity recorded during your scheduled security service."
            filters={
                <DateRange
                    from={from}
                    to={to}
                    onFrom={setFrom}
                    onTo={setTo}
                />
            }
        >
            <div className="space-y-3">
                {(query.data ?? []).map(
                    (entry) => (
                        <article
                            key={entry.id}
                            className="rounded-xl border border-gray-200 bg-white p-5"
                        >
                            <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
                                <div>
                                    <p className="font-semibold text-gray-950">
                                        {entry.activityType.replaceAll(
                                            '_',
                                            ' ',
                                        )}
                                    </p>
                                    <p className="mt-1 text-sm text-gray-500">
                                        {entry.locationName}
                                        {entry.siteName
                                            ? ` · ${entry.siteName}`
                                            : ''}
                                        {entry.officerDisplayName
                                            ? ` · ${entry.officerDisplayName}`
                                            : ''}
                                    </p>
                                </div>

                                <span className="text-xs text-gray-500">
                                    {formatInstant(
                                        entry.occurredAt,
                                    )}
                                </span>
                            </div>

                            <p className="mt-4 whitespace-pre-wrap text-sm text-gray-700">
                                {entry.notes}
                            </p>

                            {entry.attachmentCount >
                                0 && (
                                    <AttachmentButtons
                                        count={
                                            entry.attachmentCount
                                        }
                                        load={() =>
                                            clientPortalApi
                                                .darAttachments(
                                                    entry.id,
                                                )
                                        }
                                        file={(
                                            attachmentId,
                                        ) =>
                                            clientPortalApi
                                                .darAttachment(
                                                    entry.id,
                                                    attachmentId,
                                                )
                                        }
                                    />
                                )}
                        </article>
                    ),
                )}
            </div>
        </PortalPage>
    )
}

export function ClientPortalIncidentsPage() {
    const [
        from,
        setFrom,
    ] = useState(
        daysAgo(90),
    )

    const [
        to,
        setTo,
    ] = useState(
        today(),
    )

    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'incidents',
                from,
                to,
            ],
            queryFn: () =>
                clientPortalApi.incidents(
                    from,
                    to,
                ),
        })

    return (
        <PortalPage
            title="Incident Reports"
            subtitle="Submitted incident reports for your locations."
            filters={
                <DateRange
                    from={from}
                    to={to}
                    onFrom={setFrom}
                    onTo={setTo}
                />
            }
        >
            <div className="space-y-4">
                {(query.data ?? []).map(
                    (incident) => (
                        <article
                            key={incident.id}
                            className="rounded-xl border border-gray-200 bg-white p-5"
                        >
                            <div className="flex flex-wrap items-center gap-2">
                                <h2 className="font-semibold text-gray-950">
                                    {incident.incidentType.replaceAll(
                                        '_',
                                        ' ',
                                    )}
                                </h2>
                                <Status
                                    value={
                                        incident.severity
                                    }
                                />
                            </div>

                            <p className="mt-1 text-sm text-gray-500">
                                {incident.locationName}
                                {incident.siteName
                                    ? ` · ${incident.siteName}`
                                    : ''}
                                {' · '}
                                {formatInstant(
                                    incident.occurredAt,
                                )}
                            </p>

                            <p className="mt-4 whitespace-pre-wrap text-sm text-gray-700">
                                {incident.description}
                            </p>

                            {incident.actionTaken && (
                                <div className="mt-3 rounded-lg bg-gray-50 p-3 text-sm text-gray-700">
                                    <strong>
                                        Action taken:
                                    </strong>{' '}
                                    {incident.actionTaken}
                                </div>
                            )}

                            {incident.attachmentCount >
                                0 && (
                                    <AttachmentButtons
                                        count={
                                            incident.attachmentCount
                                        }
                                        load={() =>
                                            clientPortalApi
                                                .incidentAttachments(
                                                    incident.id,
                                                )
                                        }
                                        file={(
                                            attachmentId,
                                        ) =>
                                            clientPortalApi
                                                .incidentAttachment(
                                                    incident.id,
                                                    attachmentId,
                                                )
                                        }
                                    />
                                )}
                        </article>
                    ),
                )}
            </div>
        </PortalPage>
    )
}

export function ClientPortalPatrolsPage() {
    const [
        from,
        setFrom,
    ] = useState(
        daysAgo(30),
    )

    const [
        to,
        setTo,
    ] = useState(
        today(),
    )

    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'patrols',
                from,
                to,
            ],
            queryFn: () =>
                clientPortalApi.patrols(
                    from,
                    to,
                ),
        })

    return (
        <PortalPage
            title="Patrol Activity"
            subtitle="Patrol completion and checkpoint progress."
            filters={
                <DateRange
                    from={from}
                    to={to}
                    onFrom={setFrom}
                    onTo={setTo}
                />
            }
        >
            <div className="space-y-3">
                {(query.data ?? []).map(
                    (patrol) => (
                        <PatrolCard
                            key={patrol.id}
                            patrol={patrol}
                        />
                    ),
                )}
            </div>
        </PortalPage>
    )
}

export function ClientPortalPostOrdersPage() {
    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'post-orders',
            ],
            queryFn:
                clientPortalApi.postOrders,
        })

    return (
        <PortalPage
            title="Post Orders"
            subtitle="Current published Post Orders for your locations."
        >
            <CardGrid
                empty="No active Post Orders."
            >
                {(query.data ?? []).map(
                    (item) => (
                        <InfoCard
                            key={item.id}
                            title={item.title}
                            meta={[
                                item.locationName,
                                `Version ${item.versionNumber}`,
                            ]}
                        >
                            <button
                                type="button"
                                onClick={async () =>
                                    download(
                                        await clientPortalApi.postOrderFile(
                                            item.id,
                                            item.versionId,
                                        ),
                                        item.originalFileName,
                                    )
                                }
                                className="mt-3 rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                            >
                                Download PDF
                            </button>
                        </InfoCard>
                    ),
                )}
            </CardGrid>
        </PortalPage>
    )
}

export function ClientPortalInvoicesPage() {
    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'invoices',
            ],
            queryFn:
                clientPortalApi.invoices,
        })

    return (
        <PortalPage
            title="Invoices"
            subtitle="Finalized invoices, payments, credits and current balance."
        >
            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                <div className="overflow-x-auto">
                    <table className="w-full min-w-[800px] text-left text-sm">
                        <thead className="bg-gray-50 text-xs font-semibold uppercase tracking-wide text-gray-500">
                            <tr>
                                <th className="px-5 py-3">Invoice</th>
                                <th className="px-3 py-3">Date</th>
                                <th className="px-3 py-3">Total</th>
                                <th className="px-3 py-3">Paid/Credits</th>
                                <th className="px-3 py-3">Balance</th>
                                <th className="px-5 py-3 text-right">Document</th>
                            </tr>
                        </thead>
                        <tbody>
                            {(query.data ?? []).map(
                                (invoice) => (
                                    <tr
                                        key={invoice.id}
                                        className="border-t border-gray-100"
                                    >
                                        <td className="px-5 py-4">
                                            <p className="font-semibold text-gray-950">
                                                {invoice.invoiceNumber}
                                            </p>
                                            <Status
                                                value={
                                                    invoice.paymentStatus
                                                }
                                            />
                                        </td>
                                        <td className="px-3 py-4 text-gray-700">
                                            {invoice.invoiceDate}
                                        </td>
                                        <td className="px-3 py-4">
                                            ${invoice.total}
                                        </td>
                                        <td className="px-3 py-4">
                                            ${invoice.paid} / ${invoice.credits}
                                        </td>
                                        <td className="px-3 py-4 font-semibold">
                                            ${invoice.balance}
                                        </td>
                                        <td className="px-5 py-4 text-right">
                                            <button
                                                type="button"
                                                onClick={async () =>
                                                    download(
                                                        await clientPortalApi.invoicePdf(
                                                            invoice.id,
                                                        ),
                                                        `${invoice.invoiceNumber}.pdf`,
                                                    )
                                                }
                                                className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700"
                                            >
                                                PDF
                                            </button>
                                        </td>
                                    </tr>
                                ),
                            )}
                        </tbody>
                    </table>
                </div>
            </div>
        </PortalPage>
    )
}

export function ClientPortalDocumentsPage() {
    const query =
        useQuery({
            queryKey: [
                'client-portal',
                'documents',
            ],
            queryFn:
                clientPortalApi.documents,
        })

    return (
        <PortalPage
            title="Documents"
            subtitle="Documents shared with your organization by GuardCommand administrators."
        >
            <CardGrid
                empty="No shared documents."
            >
                {(query.data ?? []).map(
                    (document) => (
                        <InfoCard
                            key={document.id}
                            title={document.title}
                            meta={[
                                document.category,
                                document.originalFileName,
                            ]}
                        >
                            {document.description && (
                                <p className="mt-2 text-sm text-gray-600">
                                    {document.description}
                                </p>
                            )}

                            <button
                                type="button"
                                onClick={async () =>
                                    download(
                                        await clientPortalApi.documentFile(
                                            document.id,
                                        ),
                                        document.originalFileName,
                                    )
                                }
                                className="mt-3 rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700"
                            >
                                Download
                            </button>
                        </InfoCard>
                    ),
                )}
            </CardGrid>
        </PortalPage>
    )
}

function PatrolCard({
    patrol,
}: {
    patrol: {
        id: string
        locationName: string
        siteName?: string | null
        name: string
        status: string
        checkpointCount: number
        completedCheckpointCount: number
    }
}) {
    const [
        open,
        setOpen,
    ] = useState(false)

    const detail =
        useQuery({
            queryKey: [
                'client-portal',
                'patrol',
                patrol.id,
            ],
            queryFn: () =>
                clientPortalApi.patrol(
                    patrol.id,
                ),
            enabled: open,
        })

    return (
        <article className="rounded-xl border border-gray-200 bg-white p-5">
            <button
                type="button"
                onClick={() =>
                    setOpen(
                        (value) => !value,
                    )
                }
                className="flex w-full items-start justify-between gap-4 text-left"
            >
                <div>
                    <h2 className="font-semibold text-gray-950">
                        {patrol.name}
                    </h2>
                    <p className="mt-1 text-sm text-gray-500">
                        {patrol.locationName}
                        {patrol.siteName
                            ? ` · ${patrol.siteName}`
                            : ''}
                    </p>
                </div>
                <div className="text-right">
                    <Status
                        value={patrol.status}
                    />
                    <p className="mt-2 text-xs text-gray-500">
                        {patrol.completedCheckpointCount}/{patrol.checkpointCount} checkpoints
                    </p>
                </div>
            </button>

            {open &&
                detail.data && (
                    <div className="mt-4 space-y-2 border-t border-gray-100 pt-4">
                        {detail.data.checkpoints.map(
                            (checkpoint) => (
                                <div
                                    key={checkpoint.id}
                                    className="flex items-center justify-between rounded-lg bg-gray-50 px-3 py-2 text-sm"
                                >
                                    <span className="text-gray-700">
                                        {checkpoint.name}
                                    </span>
                                    <Status
                                        value={
                                            checkpoint.status
                                        }
                                    />
                                </div>
                            ),
                        )}
                    </div>
                )}
        </article>
    )
}

function AttachmentButtons({
    count,
    load,
    file,
}: {
    count: number
    load: () => Promise<Array<{
        id: string
        originalFileName: string
    }>>
    file: (
        attachmentId: string,
    ) => Promise<Blob>
}) {
    const [
        attachments,
        setAttachments,
    ] =
        useState<Array<{
            id: string
            originalFileName: string
        }> | null>(null)

    return (
        <div className="mt-4">
            {attachments == null ? (
                <button
                    type="button"
                    onClick={async () =>
                        setAttachments(
                            await load(),
                        )
                    }
                    className="text-sm font-semibold text-gray-700 hover:text-gray-950"
                >
                    View {count} attachment{count === 1 ? '' : 's'}
                </button>
            ) : (
                <div className="flex flex-wrap gap-2">
                    {attachments.map(
                        (attachment) => (
                            <button
                                key={attachment.id}
                                type="button"
                                onClick={async () =>
                                    download(
                                        await file(
                                            attachment.id,
                                        ),
                                        attachment.originalFileName,
                                    )
                                }
                                className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-xs font-semibold text-gray-700"
                            >
                                {attachment.originalFileName}
                            </button>
                        ),
                    )}
                </div>
            )}
        </div>
    )
}

function PortalPage({
    title,
    subtitle,
    filters,
    children,
}: {
    title: string
    subtitle: string
    filters?: React.ReactNode
    children: React.ReactNode
}) {
    return (
        <section>
            <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-950">
                        {title}
                    </h1>
                    <p className="mt-1 text-sm text-gray-500">
                        {subtitle}
                    </p>
                </div>
                {filters}
            </div>
            <div className="mt-6">
                {children}
            </div>
        </section>
    )
}

function DateRange({
    from,
    to,
    onFrom,
    onTo,
}: {
    from: string
    to: string
    onFrom: (value: string) => void
    onTo: (value: string) => void
}) {
    return (
        <div className="grid gap-2 sm:grid-cols-2">
            <DatePicker
                value={from}
                max={to}
                onChange={onFrom}
                ariaLabel="Portal range start"
            />
            <DatePicker
                value={to}
                min={from}
                onChange={onTo}
                ariaLabel="Portal range end"
            />
        </div>
    )
}

function Metric({
    label,
    value,
}: {
    label: string
    value: string | number
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-5">
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </p>
            <p className="mt-2 text-3xl font-semibold text-gray-950">
                {value}
            </p>
        </div>
    )
}

function CardGrid({
    empty,
    children,
}: {
    empty: string
    children: React.ReactNode
}) {
    const array =
        useMemo(
            () =>
                Array.isArray(children)
                    ? children
                    : [children],
            [children],
        )

    if (
        array.length === 0
    ) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white p-8 text-center text-sm text-gray-500">
                {empty}
            </div>
        )
    }

    return (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {children}
        </div>
    )
}

function InfoCard({
    title,
    meta,
    status,
    children,
}: {
    title: string
    meta: Array<
        string | null | undefined
    >
    status?: string
    children: React.ReactNode
}) {
    return (
        <article className="rounded-xl border border-gray-200 bg-white p-5">
            <div className="flex items-start justify-between gap-3">
                <div>
                    <h2 className="font-semibold text-gray-950">
                        {title}
                    </h2>
                    <p className="mt-1 text-sm text-gray-500">
                        {meta
                            .filter(Boolean)
                            .join(' · ')}
                    </p>
                </div>
                {status && (
                    <Status
                        value={status}
                    />
                )}
            </div>
            <div className="mt-3 text-sm text-gray-700">
                {children}
            </div>
        </article>
    )
}

function Status({
    value,
}: {
    value: string
}) {
    return (
        <span className="inline-flex rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-700">
            {value.replaceAll(
                '_',
                ' ',
            )}
        </span>
    )
}

function formatLocalRange(
    start: string,
    end: string,
) {
    return `${formatLocal(start)} – ${formatLocal(end)}`
}

function formatLocal(
    value: string,
) {
    const date =
        new Date(value)

    if (
        Number.isNaN(
            date.getTime(),
        )
    ) {
        return value
    }

    return date.toLocaleString(
        'en-US',
        {
            month: 'short',
            day: 'numeric',
            hour: 'numeric',
            minute: '2-digit',
        },
    )
}

function formatInstant(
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
                year: 'numeric',
                hour: 'numeric',
                minute: '2-digit',
            },
        )
}
