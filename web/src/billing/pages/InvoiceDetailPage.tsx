import {
    ArrowLeft,
    Plus,
} from '@untitledui/icons'
import {
    useEffect,
    useState,
} from 'react'
import {
    Link,
    useNavigate,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { DatePicker } from '../../components/ui/DatePicker'
import { useFeedback } from '../../components/ui/FeedbackProvider'
import { getInvoiceLogo, getInvoicePdf } from '../api/invoicesApi' 
import {
    useCreateManualInvoiceLine,
    useDeleteInvoice,
    useDeleteInvoiceLine,
    useFinalizeInvoice,
    useInvoice,
    useRestoreInvoiceAdditionalItem,
    useUpdateInvoice,
    useUpdateInvoiceLine,
    useVoidInvoice,
} from '../hooks/useInvoices'
import type {
    InvoiceDetail,
    InvoiceLine,
    InvoiceLocation,
    InvoiceStatus,
} from '../types'
import { InvoiceFinancePanel } from '../components/InvoiceFinancePanel'

export function InvoiceDetailPage() {
    const { invoiceId = '' } =
        useParams()

    const { hasPermission } =
        useAuth()

    const navigate =
        useNavigate()

    const { confirm } =
        useFeedback()

    const invoiceQuery =
        useInvoice(invoiceId)

    const updateMutation =
        useUpdateInvoice(invoiceId)

    const createManualMutation =
        useCreateManualInvoiceLine(invoiceId)

    const restoreAdditionalMutation =
        useRestoreInvoiceAdditionalItem(invoiceId)

    const updateLineMutation =
        useUpdateInvoiceLine(invoiceId)

    const deleteLineMutation =
        useDeleteInvoiceLine(invoiceId)

    const finalizeMutation =
        useFinalizeInvoice(invoiceId)

    const voidMutation =
        useVoidInvoice(invoiceId)

    const deleteInvoiceMutation =
        useDeleteInvoice(invoiceId)

    const [dueDate, setDueDate] =
        useState('')

    const [notes, setNotes] =
        useState('')

    const [isDownloading, setIsDownloading] =
        useState(false)

    const [logoUrl, setLogoUrl] =
        useState<string | null>(null)

    useEffect(
        () => {
            if (!invoiceQuery.data) {
                return
            }

            setDueDate(
                invoiceQuery.data.dueDate ?? '',
            )

            setNotes(
                invoiceQuery.data.notes ?? '',
            )
        },
        [invoiceQuery.data],
    )

    useEffect(
        () => {
            if (!invoiceQuery.data?.sellerLogoStorageKey) {
                setLogoUrl(null)
                return
            }

            let disposed = false
            let objectUrl: string | null = null

            getInvoiceLogo(invoiceId)
                .then((blob) => {
                    if (disposed) return
                    objectUrl = URL.createObjectURL(blob)
                    setLogoUrl(objectUrl)
                })
                .catch(() => {
                    if (!disposed) setLogoUrl(null)
                })

            return () => {
                disposed = true
                if (objectUrl) URL.revokeObjectURL(objectUrl)
            }
        },
        [invoiceId, invoiceQuery.data?.sellerLogoStorageKey],
    )

    if (invoiceQuery.isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading invoice...
            </div>
        )
    }

    if (
        invoiceQuery.isError ||
        !invoiceQuery.data
    ) {
        return (
            <section className="mx-auto max-w-6xl">
                <BackLink />

                <div className="mt-6 rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load invoice
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {apiErrorMessage(
                            invoiceQuery.error,
                            'An unexpected error occurred.',
                        )}
                    </p>
                </div>
            </section>
        )
    }

    const invoice = invoiceQuery.data
    const isDraft = invoice.status === 'DRAFT'

    const canUpdate =
        isDraft &&
        hasPermission('billing.invoice.update')

    const canFinalize =
        isDraft &&
        hasPermission('billing.invoice.finalize')

    const canVoid =
        invoice.status !== 'VOID' &&
        hasPermission('billing.invoice.void')

    const canDelete =
        (invoice.status === 'DRAFT' ||
            invoice.status === 'VOID') &&
        hasPermission('billing.invoice.update')

    async function downloadPdf() {
        setIsDownloading(true)

        try {
            const blob =
                await getInvoicePdf(invoiceId)

            const url =
                URL.createObjectURL(blob)

            const anchor =
                document.createElement('a')

            anchor.href = url
            anchor.download =
                `${invoice.invoiceNumber ?? `draft-${invoice.id}`}.pdf`

            document.body.appendChild(anchor)
            anchor.click()
            anchor.remove()
            URL.revokeObjectURL(url)
        } finally {
            setIsDownloading(false)
        }
    }

    async function saveMetadata() {
        await updateMutation.mutateAsync({
            dueDate: dueDate || null,
            notes: notes || null,
        })
    }

    async function finalize() {
        const confirmed =
            await confirm({
                title: 'Finalize invoice?',
                description:
                    'GuardCommand will validate the financial snapshot, assign the invoice number, and lock Draft editing.',
                confirmLabel: 'Finalize Invoice',
            })

        if (!confirmed) {
            return
        }

        await finalizeMutation.mutateAsync()
    }

    async function voidInvoice() {
        const confirmed =
            await confirm({
                title: 'Void invoice?',
                description:
                    invoice.status === 'DRAFT'
                        ? 'This Draft will be voided and its consumed Billing periods will be released so the shifts can be invoiced again.'
                        : 'This finalized invoice will be voided. Its Billing periods will remain processed.',
                confirmLabel: 'Void Invoice',
                tone: 'danger',
            })

        if (!confirmed) {
            return
        }

        await voidMutation.mutateAsync()
    }

    async function deleteInvoice() {
        const confirmed =
            await confirm({
                title: 'Delete invoice?',
                description:
                    invoice.status === 'DRAFT'
                        ? 'This Draft invoice will be permanently deleted. Its consumed Billing periods will be released and the shifts can be invoiced again.'
                        : 'This Void invoice will be permanently deleted. This action cannot be undone.',
                confirmLabel: 'Delete Invoice',
                tone: 'danger',
            })

        if (!confirmed) {
            return
        }

        await deleteInvoiceMutation.mutateAsync()
        navigate('/billing/invoices')
    }

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <BackLink />

            <InvoiceHeader
                invoice={invoice}
                logoUrl={logoUrl}
                isDownloading={isDownloading}
                canFinalize={canFinalize}
                canVoid={canVoid}
                canDelete={canDelete}
                finalizing={finalizeMutation.isPending}
                voiding={voidMutation.isPending}
                deleting={deleteInvoiceMutation.isPending}
                onDownload={downloadPdf}
                onFinalize={finalize}
                onVoid={voidInvoice}
                onDelete={deleteInvoice}
            />

            {(finalizeMutation.isError ||
                voidMutation.isError ||
                deleteInvoiceMutation.isError) && (
                <ErrorBanner
                    message={apiErrorMessage(
                        finalizeMutation.error ??
                            voidMutation.error ??
                            deleteInvoiceMutation.error,
                        'Unable to update invoice lifecycle.',
                    )}
                />
            )}

            <div className="grid gap-6 xl:grid-cols-[minmax(0,1fr)_360px]">
                <div className="space-y-6">
                    {invoice.locations.map(
                        (location) => (
                            <LocationCard
                                key={location.id}
                                location={location}
                                canUpdate={canUpdate}
                                creatingManual={
                                    createManualMutation.isPending
                                }
                                restoringAdditional={
                                    restoreAdditionalMutation.isPending
                                }
                                updatingLine={
                                    updateLineMutation.isPending
                                }
                                deletingLine={
                                    deleteLineMutation.isPending
                                }
                                onRestoreAdditional={async (
                                    sourceId,
                                ) => {
                                    await restoreAdditionalMutation.mutateAsync({
                                        invoiceLocationId: location.id,
                                        sourceId,
                                    })
                                }}
                                onCreateManual={async (
                                    description,
                                    quantity,
                                    unitPrice,
                                ) => {
                                    await createManualMutation.mutateAsync({
                                        invoiceLocationId: location.id,
                                        request: {
                                            description,
                                            quantity,
                                            unitPrice,
                                        },
                                    })
                                }}
                                onUpdateLine={async (
                                    line,
                                    description,
                                    quantity,
                                    unitPrice,
                                ) => {
                                    await updateLineMutation.mutateAsync({
                                        lineId: line.id,
                                        request: {
                                            description:
                                                line.type === 'MANUAL'
                                                    ? description
                                                    : null,
                                            quantity,
                                            unitPrice,
                                        },
                                    })
                                }}
                                onDeleteLine={async (
                                    line,
                                ) => {
                                    const confirmed =
                                        await confirm({
                                            title: 'Remove invoice line?',
                                            description:
                                                `Remove "${line.description}" from this Draft invoice? The totals will be recalculated.`,
                                            confirmLabel: 'Remove Line',
                                            tone: 'danger',
                                        })

                                    if (!confirmed) {
                                        return
                                    }

                                    await deleteLineMutation.mutateAsync(
                                        line.id,
                                    )
                                }}
                            />
                        ),
                    )}

                    {invoice.locations.length === 0 && (
                        <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center text-sm text-gray-500 shadow-xs">
                            This invoice does not contain any Location or Site blocks.
                        </div>
                    )}

                    {(createManualMutation.isError ||
                        restoreAdditionalMutation.isError ||
                        updateLineMutation.isError ||
                        deleteLineMutation.isError) && (
                        <ErrorBanner
                            message={apiErrorMessage(
                                createManualMutation.error ??
                                    restoreAdditionalMutation.error ??
                                    updateLineMutation.error ??
                                    deleteLineMutation.error,
                                'Unable to update invoice lines.',
                            )}
                        />
                    )}
                </div>

                <aside className="space-y-6">
                    <TotalsCard invoice={invoice} />

                    <DraftSettingsCard
                        invoice={invoice}
                        canUpdate={canUpdate}
                        dueDate={dueDate}
                        notes={notes}
                        saving={updateMutation.isPending}
                        error={
                            updateMutation.isError
                                ? apiErrorMessage(
                                    updateMutation.error,
                                    'Unable to save invoice.',
                                )
                                : null
                        }
                        onDueDateChange={setDueDate}
                        onNotesChange={setNotes}
                        onSave={saveMetadata}
                    />

                    <SnapshotCard invoice={invoice} />

                    <InvoiceFinancePanel invoice={invoice} />
                </aside>
            </div>
        </section>
    )
}

function InvoiceHeader({
    invoice,
    logoUrl,
    isDownloading,
    canFinalize,
    canVoid,
    canDelete,
    finalizing,
    voiding,
    deleting,
    onDownload,
    onFinalize,
    onVoid,
    onDelete,
}: {
    invoice: InvoiceDetail
    logoUrl: string | null
    isDownloading: boolean
    canFinalize: boolean
    canVoid: boolean
    canDelete: boolean
    finalizing: boolean
    voiding: boolean
    deleting: boolean
    onDownload: () => void
    onFinalize: () => void
    onVoid: () => void
    onDelete: () => void
}) {
    return (
        <header className="overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-6 lg:px-8">
                <div className="flex flex-col gap-6 lg:flex-row lg:items-start lg:justify-between">
                    <div className="flex min-w-0 items-start gap-4">
                        <div className="flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-xl border border-gray-200 bg-gray-50">
                            {logoUrl ? (
                                <img
                                    src={logoUrl}
                                    alt={`${invoice.sellerName ?? invoice.companyName} logo`}
                                    className="h-full w-full object-contain p-1"
                                />
                            ) : (
                                <span className="text-sm font-bold text-gray-500">
                                    {(invoice.sellerName ?? invoice.companyName ?? 'GC')
                                        .split(/\s+/)
                                        .filter(Boolean)
                                        .slice(0, 2)
                                        .map((part) => part[0]?.toUpperCase())
                                        .join('') || 'GC'}
                                </span>
                            )}
                        </div>

                        <div className="min-w-0">
                            <p className="mb-1 text-xs font-semibold uppercase tracking-wide text-gray-500">
                                {invoice.sellerName ?? invoice.companyName}
                            </p>
                            <div className="flex flex-wrap items-center gap-3">
                            <h1 className="text-2xl font-semibold tracking-tight text-gray-900">
                                {invoice.invoiceNumber ?? 'Draft invoice'}
                            </h1>
                            <StatusBadge status={invoice.status} />
                        </div>

                        <p className="mt-2 text-sm font-medium text-gray-700">
                            {invoice.clientName}
                        </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Contract {invoice.contractNumber}
                                {' • '}
                                {invoice.contractName}
                                {' • Version '}
                                {invoice.contractVersion}
                            </p>
                        </div>
                    </div>

                    <div className="flex flex-wrap gap-2">
                        <button
                            type="button"
                            onClick={onDownload}
                            disabled={isDownloading}
                            className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                        >
                            {isDownloading
                                ? 'Preparing PDF...'
                                : 'Download PDF'}
                        </button>

                        {canFinalize && (
                            <button
                                type="button"
                                onClick={onFinalize}
                                disabled={finalizing}
                                className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                            >
                                {finalizing
                                    ? 'Finalizing...'
                                    : 'Finalize'}
                            </button>
                        )}

                        {canVoid && (
                            <button
                                type="button"
                                onClick={onVoid}
                                disabled={voiding}
                                className="inline-flex h-10 items-center rounded-lg border border-red-300 bg-white px-4 text-sm font-semibold text-red-700 shadow-xs hover:bg-red-50 disabled:opacity-50"
                            >
                                {voiding ? 'Voiding...' : 'Void'}
                            </button>
                        )}

                        {canDelete && (
                            <button
                                type="button"
                                onClick={onDelete}
                                disabled={deleting}
                                className="inline-flex h-10 items-center rounded-lg border border-red-600 bg-red-600 px-4 text-sm font-semibold text-white shadow-xs hover:bg-red-700 disabled:opacity-50"
                            >
                                {deleting ? 'Deleting...' : 'Delete'}
                            </button>
                        )}
                    </div>
                </div>
            </div>

            <div className="grid gap-px bg-gray-200 sm:grid-cols-2 lg:grid-cols-4">
                <HeaderMetric
                    label="Billing period"
                    value={`${formatDate(invoice.periodFrom)} – ${formatDate(invoice.periodTo)}`}
                />
                <HeaderMetric
                    label="Invoice date"
                    value={formatDate(invoice.invoiceDate)}
                />
                <HeaderMetric
                    label="Due date"
                    value={
                        invoice.dueDate
                            ? formatDate(invoice.dueDate)
                            : 'Not set'
                    }
                />
                <HeaderMetric
                    label="Invoice total"
                    value={formatMoney(invoice.total)}
                    strong
                />
            </div>
        </header>
    )
}

function HeaderMetric({
    label,
    value,
    strong = false,
}: {
    label: string
    value: string
    strong?: boolean
}) {
    return (
        <div className="bg-white px-6 py-4">
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </p>
            <p
                className={[
                    'mt-1 text-sm text-gray-900',
                    strong ? 'text-lg font-semibold' : 'font-medium',
                ].join(' ')}
            >
                {value}
            </p>
        </div>
    )
}

function LocationCard({
    location,
    canUpdate,
    creatingManual,
    restoringAdditional,
    updatingLine,
    deletingLine,
    onRestoreAdditional,
    onCreateManual,
    onUpdateLine,
    onDeleteLine,
}: {
    location: InvoiceLocation
    canUpdate: boolean
    creatingManual: boolean
    restoringAdditional: boolean
    updatingLine: boolean
    deletingLine: boolean
    onRestoreAdditional: (sourceId: string) => Promise<void>
    onCreateManual: (
        description: string,
        quantity: string,
        unitPrice: string,
    ) => Promise<void>
    onUpdateLine: (
        line: InvoiceLine,
        description: string,
        quantity: string,
        unitPrice: string,
    ) => Promise<void>
    onDeleteLine: (line: InvoiceLine) => Promise<void>
}) {
    const [showManualForm, setShowManualForm] =
        useState(false)

    return (
        <article className="overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 bg-gray-50 px-6 py-5">
                <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <h2 className="text-base font-semibold text-gray-900">
                                {location.locationName}
                            </h2>
                            {location.siteName && (
                                <span className="rounded-md bg-white px-2 py-1 text-xs font-semibold text-gray-600 ring-1 ring-inset ring-gray-200">
                                    {location.siteName}
                                </span>
                            )}
                        </div>

                        <p className="mt-2 text-sm text-gray-500">
                            PO {location.purchaseOrderNumber ?? '—'}
                            {' • '}
                            Sales tax {formatPercent(location.salesTaxRate)}
                        </p>

                        {formatLocationAddress(location) && (
                            <p className="mt-1 text-sm text-gray-500">
                                {formatLocationAddress(location)}
                            </p>
                        )}
                    </div>

                    <div className="text-left sm:text-right">
                        <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Block total
                        </p>
                        <p className="mt-1 text-lg font-semibold text-gray-900">
                            {formatMoney(location.total)}
                        </p>
                    </div>
                </div>
            </div>

            <div className="divide-y divide-gray-200">
                <section>
                    <SectionHeader
                        title="Labor"
                        subtitle={`${location.shifts.length} shift${location.shifts.length === 1 ? '' : 's'}`}
                    />

                    {location.shifts.length === 0 ? (
                        <EmptySection text="No labor lines in this block." />
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="min-w-full divide-y divide-gray-200">
                                <thead className="bg-gray-50/70">
                                    <tr>
                                        <Th>Shift / Employee</Th>
                                        <Th>Rate type</Th>
                                        <Th align="right">Hours</Th>
                                        <Th align="right">Rate</Th>
                                        <Th align="right">Amount</Th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-gray-100">
                                    {location.shifts.flatMap(
                                        (shift) =>
                                            shift.lines.map(
                                                (line, index) => (
                                                    <tr key={line.id}>
                                                        <Td>
                                                            {index === 0 ? (
                                                                <div>
                                                                    <p className="font-medium text-gray-900">
                                                                        {formatDate(shift.shiftDate)}
                                                                    </p>
                                                                    <p className="mt-0.5 text-xs text-gray-500">
                                                                        {shift.employeeName ?? 'Unassigned'}
                                                                    </p>
                                                                </div>
                                                            ) : (
                                                                <span className="text-gray-300">↳</span>
                                                            )}
                                                        </Td>
                                                        <Td>
                                                            <LineTypeBadge type={line.type} />
                                                        </Td>
                                                        <Td align="right">
                                                            {formatQuantity(line.quantity)}
                                                        </Td>
                                                        <Td align="right">
                                                            {formatMoney(line.unitPrice)}
                                                        </Td>
                                                        <Td align="right">
                                                            <span className="font-medium text-gray-900">
                                                                {formatMoney(line.amount)}
                                                            </span>
                                                        </Td>
                                                    </tr>
                                                ),
                                            ),
                                    )}
                                </tbody>
                            </table>
                        </div>
                    )}
                </section>

                <section>
                    <SectionHeader
                        title="Additional items"
                        subtitle="Inherited from the active Contract Version and stored as invoice snapshots."
                    />

                    {location.additionalItems.length === 0 ? (
                        <EmptySection text="No Additional Items in this block." />
                    ) : (
                        <div className="divide-y divide-gray-100">
                            {location.additionalItems.map(
                                (line) => (
                                    <EditableLineRow
                                        key={line.id}
                                        line={line}
                                        canUpdate={canUpdate}
                                        busy={updatingLine || deletingLine}
                                        onSave={onUpdateLine}
                                        onDelete={onDeleteLine}
                                    />
                                ),
                            )}
                        </div>
                    )}

                    {canUpdate &&
                        location.availableAdditionalItems.length > 0 && (
                            <div className="border-t border-gray-100 bg-gray-50/50 px-6 py-4">
                                <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                                    Removed contract items available to restore
                                </p>

                                <div className="mt-3 space-y-2">
                                    {location.availableAdditionalItems.map((item) => (
                                        <div
                                            key={item.sourceId}
                                            className="flex flex-col gap-3 rounded-lg border border-gray-200 bg-white px-4 py-3 sm:flex-row sm:items-center sm:justify-between"
                                        >
                                            <div>
                                                <p className="text-sm font-semibold text-gray-900">
                                                    {item.itemName}
                                                </p>
                                                <p className="mt-0.5 text-xs text-gray-500">
                                                    {formatQuantity(item.quantity)} × {formatMoney(item.unitPrice)}
                                                </p>
                                            </div>

                                            <button
                                                type="button"
                                                disabled={restoringAdditional}
                                                onClick={() => onRestoreAdditional(item.sourceId)}
                                                className="inline-flex h-9 items-center justify-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                                            >
                                                {restoringAdditional ? 'Restoring...' : 'Restore'}
                                            </button>
                                        </div>
                                    ))}
                                </div>
                            </div>
                        )}
                </section>

                <section>
                    <SectionHeader
                        title="Manual adjustments"
                        subtitle="Draft-only charges or adjustments that do not modify the Contract."
                        action={
                            canUpdate ? (
                                <button
                                    type="button"
                                    onClick={() =>
                                        setShowManualForm((value) => !value)
                                    }
                                    className="inline-flex h-9 items-center gap-2 rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                                >
                                    <Plus className="size-4" />
                                    Add line
                                </button>
                            ) : null
                        }
                    />

                    {showManualForm && canUpdate && (
                        <ManualLineForm
                            saving={creatingManual}
                            onCancel={() => setShowManualForm(false)}
                            onSave={async (
                                description,
                                quantity,
                                unitPrice,
                            ) => {
                                await onCreateManual(
                                    description,
                                    quantity,
                                    unitPrice,
                                )
                                setShowManualForm(false)
                            }}
                        />
                    )}

                    {location.manualItems.length === 0 ? (
                        <EmptySection text="No manual adjustments in this block." />
                    ) : (
                        <div className="divide-y divide-gray-100">
                            {location.manualItems.map(
                                (line) => (
                                    <EditableLineRow
                                        key={line.id}
                                        line={line}
                                        canUpdate={canUpdate}
                                        busy={updatingLine || deletingLine}
                                        onSave={onUpdateLine}
                                        onDelete={onDeleteLine}
                                    />
                                ),
                            )}
                        </div>
                    )}
                </section>
            </div>

            <div className="grid gap-px border-t border-gray-200 bg-gray-200 sm:grid-cols-3">
                <BlockTotal
                    label="Subtotal"
                    value={formatMoney(location.subtotal)}
                />
                <BlockTotal
                    label={`Sales tax (${formatPercent(location.salesTaxRate)})`}
                    value={formatMoney(location.salesTaxAmount)}
                />
                <BlockTotal
                    label="Location / Site total"
                    value={formatMoney(location.total)}
                    strong
                />
            </div>
        </article>
    )
}

function SectionHeader({
    title,
    subtitle,
    action,
}: {
    title: string
    subtitle: string
    action?: React.ReactNode
}) {
    return (
        <div className="flex flex-col gap-3 px-6 py-4 sm:flex-row sm:items-center sm:justify-between">
            <div>
                <h3 className="text-sm font-semibold text-gray-900">
                    {title}
                </h3>
                <p className="mt-0.5 text-xs text-gray-500">
                    {subtitle}
                </p>
            </div>
            {action}
        </div>
    )
}

function EmptySection({ text }: { text: string }) {
    return (
        <div className="px-6 pb-5 text-sm text-gray-500">
            {text}
        </div>
    )
}

function EditableLineRow({
    line,
    canUpdate,
    busy,
    onSave,
    onDelete,
}: {
    line: InvoiceLine
    canUpdate: boolean
    busy: boolean
    onSave: (
        line: InvoiceLine,
        description: string,
        quantity: string,
        unitPrice: string,
    ) => Promise<void>
    onDelete: (line: InvoiceLine) => Promise<void>
}) {
    const [editing, setEditing] =
        useState(false)
    const [description, setDescription] =
        useState(line.description)
    const [quantity, setQuantity] =
        useState(line.quantity)
    const [unitPrice, setUnitPrice] =
        useState(line.unitPrice)

    useEffect(
        () => {
            setDescription(line.description)
            setQuantity(line.quantity)
            setUnitPrice(line.unitPrice)
        },
        [line],
    )

    if (editing && canUpdate) {
        return (
            <div className="bg-gray-50/60 px-6 py-5">
                <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_140px_160px_auto] lg:items-end">
                    <label className="block">
                        <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Description
                        </span>
                        <input
                            value={description}
                            disabled={line.type === 'ADDITIONAL_ITEM'}
                            onChange={(event) => setDescription(event.target.value)}
                            className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 disabled:bg-gray-100 disabled:text-gray-500"
                        />
                    </label>

                    <label className="block">
                        <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Quantity
                        </span>
                        <input
                            type="number"
                            min="0.0001"
                            step="0.0001"
                            value={quantity}
                            onChange={(event) => setQuantity(event.target.value)}
                            className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                        />
                    </label>

                    <label className="block">
                        <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Unit price
                        </span>
                        <input
                            type="number"
                            min="0"
                            step="0.01"
                            value={unitPrice}
                            onChange={(event) => setUnitPrice(event.target.value)}
                            className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                        />
                    </label>

                    <div className="flex gap-2">
                        <button
                            type="button"
                            disabled={busy || !description.trim() || !quantity || !unitPrice}
                            onClick={async () => {
                                await onSave(
                                    line,
                                    description,
                                    quantity,
                                    unitPrice,
                                )
                                setEditing(false)
                            }}
                            className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white disabled:opacity-50"
                        >
                            Save
                        </button>
                        <button
                            type="button"
                            disabled={busy}
                            onClick={() => setEditing(false)}
                            className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 disabled:opacity-50"
                        >
                            Cancel
                        </button>
                    </div>
                </div>
            </div>
        )
    }

    return (
        <div className="flex flex-col gap-4 px-6 py-4 sm:flex-row sm:items-center sm:justify-between">
            <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                    <p className="truncate text-sm font-semibold text-gray-900">
                        {line.description}
                    </p>
                    <LineTypeBadge type={line.type} />
                </div>
                <p className="mt-1 text-sm text-gray-500">
                    {formatQuantity(line.quantity)} × {formatMoney(line.unitPrice)}
                    {' = '}
                    <span className="font-medium text-gray-700">
                        {formatMoney(line.amount)}
                    </span>
                </p>
            </div>

            {canUpdate && (
                <div className="flex gap-3">
                    <button
                        type="button"
                        disabled={busy}
                        onClick={() => setEditing(true)}
                        className="text-sm font-semibold text-gray-700 hover:text-gray-900 disabled:opacity-50"
                    >
                        Edit
                    </button>
                    <button
                        type="button"
                        disabled={busy}
                        onClick={() => onDelete(line)}
                        className="text-sm font-semibold text-red-600 hover:text-red-700 disabled:opacity-50"
                    >
                        Remove
                    </button>
                </div>
            )}
        </div>
    )
}

function ManualLineForm({
    saving,
    onCancel,
    onSave,
}: {
    saving: boolean
    onCancel: () => void
    onSave: (
        description: string,
        quantity: string,
        unitPrice: string,
    ) => Promise<void>
}) {
    const [description, setDescription] =
        useState('')
    const [quantity, setQuantity] =
        useState('1')
    const [unitPrice, setUnitPrice] =
        useState('0.00')

    const canSave =
        Boolean(
            description.trim() &&
            Number(quantity) > 0 &&
            Number(unitPrice) >= 0 &&
            !saving,
        )

    return (
        <div className="border-t border-gray-100 bg-gray-50/60 px-6 py-5">
            <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_140px_160px_auto] lg:items-end">
                <label className="block">
                    <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                        Description
                    </span>
                    <input
                        autoFocus
                        value={description}
                        onChange={(event) => setDescription(event.target.value)}
                        placeholder="e.g. Special event coordination"
                        className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                    />
                </label>

                <label className="block">
                    <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                        Quantity
                    </span>
                    <input
                        type="number"
                        min="0.0001"
                        step="0.0001"
                        value={quantity}
                        onChange={(event) => setQuantity(event.target.value)}
                        className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                    />
                </label>

                <label className="block">
                    <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                        Unit price
                    </span>
                    <input
                        type="number"
                        min="0"
                        step="0.01"
                        value={unitPrice}
                        onChange={(event) => setUnitPrice(event.target.value)}
                        className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                    />
                </label>

                <div className="flex gap-2">
                    <button
                        type="button"
                        disabled={!canSave}
                        onClick={() =>
                            onSave(
                                description.trim(),
                                quantity,
                                unitPrice,
                            )
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white disabled:opacity-50"
                    >
                        {saving ? 'Adding...' : 'Add'}
                    </button>
                    <button
                        type="button"
                        disabled={saving}
                        onClick={onCancel}
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 disabled:opacity-50"
                    >
                        Cancel
                    </button>
                </div>
            </div>
        </div>
    )
}

function TotalsCard({ invoice }: { invoice: InvoiceDetail }) {
    return (
        <div className="rounded-2xl border border-gray-200 bg-white p-6 shadow-xs">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                Invoice totals
            </h2>

            <div className="mt-5 space-y-3 text-sm">
                <TotalRow
                    label="Subtotal"
                    value={formatMoney(invoice.subtotal)}
                />
                <TotalRow
                    label="Sales tax"
                    value={formatMoney(invoice.salesTaxTotal)}
                />
                <div className="border-t border-gray-200 pt-4">
                    <TotalRow
                        label="Total"
                        value={formatMoney(invoice.total)}
                        strong
                    />
                </div>
            </div>
        </div>
    )
}

function DraftSettingsCard({
    invoice,
    canUpdate,
    dueDate,
    notes,
    saving,
    error,
    onDueDateChange,
    onNotesChange,
    onSave,
}: {
    invoice: InvoiceDetail
    canUpdate: boolean
    dueDate: string
    notes: string
    saving: boolean
    error: string | null
    onDueDateChange: (value: string) => void
    onNotesChange: (value: string) => void
    onSave: () => void
}) {
    return (
        <div className="rounded-2xl border border-gray-200 bg-white p-6 shadow-xs">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                Billing details
            </h2>

            <div className="mt-5 space-y-5">
                <div>
                    <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                        Bill to
                    </p>
                    <p className="mt-1 text-sm font-semibold text-gray-900">
                        {invoice.billingName}
                    </p>
                    {billingAddressLines(invoice).map((line) => (
                        <p key={line} className="text-sm text-gray-500">
                            {line}
                        </p>
                    ))}
                </div>

                <div>
                    <span className="text-sm font-medium text-gray-700">
                        Due date
                    </span>
                    {canUpdate ? (
                        <div className="mt-1">
                            <DatePicker
                                value={dueDate}
                                onChange={onDueDateChange}
                                placeholder="Select due date"
                            />
                        </div>
                    ) : (
                        <p className="mt-1 text-sm text-gray-900">
                            {invoice.dueDate
                                ? formatDate(invoice.dueDate)
                                : '—'}
                        </p>
                    )}
                </div>

                <label className="block">
                    <span className="text-sm font-medium text-gray-700">
                        Notes
                    </span>
                    {canUpdate ? (
                        <textarea
                            rows={5}
                            value={notes}
                            onChange={(event) => onNotesChange(event.target.value)}
                            className="mt-1 block w-full rounded-lg border border-gray-300 px-3 py-2 text-sm text-gray-900"
                        />
                    ) : (
                        <p className="mt-1 whitespace-pre-wrap text-sm text-gray-600">
                            {invoice.notes || '—'}
                        </p>
                    )}
                </label>

                {canUpdate && (
                    <button
                        type="button"
                        onClick={onSave}
                        disabled={saving}
                        className="inline-flex h-10 w-full items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                    >
                        {saving ? 'Saving...' : 'Save Draft details'}
                    </button>
                )}

                {error && (
                    <p className="text-sm text-red-600">
                        {error}
                    </p>
                )}
            </div>
        </div>
    )
}

function SnapshotCard({ invoice }: { invoice: InvoiceDetail }) {
    return (
        <div className="rounded-2xl border border-gray-200 bg-white p-6 shadow-xs">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                Snapshot traceability
            </h2>
            <dl className="mt-4 space-y-3 text-sm">
                <SnapshotRow label="Contract version" value={`v${invoice.contractVersion}`} />
                <SnapshotRow label="Invoice run" value={invoice.invoiceRunId} mono />
                <SnapshotRow label="Created" value={formatDateTime(invoice.createdAt)} />
                {invoice.finalizedAt && (
                    <SnapshotRow label="Finalized" value={formatDateTime(invoice.finalizedAt)} />
                )}
                {invoice.voidedAt && (
                    <SnapshotRow label="Voided" value={formatDateTime(invoice.voidedAt)} />
                )}
            </dl>
        </div>
    )
}

function SnapshotRow({
    label,
    value,
    mono = false,
}: {
    label: string
    value: string
    mono?: boolean
}) {
    return (
        <div>
            <dt className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </dt>
            <dd
                className={[
                    'mt-1 break-all text-gray-700',
                    mono ? 'font-mono text-xs' : '',
                ].join(' ')}
            >
                {value}
            </dd>
        </div>
    )
}

function BlockTotal({
    label,
    value,
    strong = false,
}: {
    label: string
    value: string
    strong?: boolean
}) {
    return (
        <div className="bg-gray-50 px-6 py-4">
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </p>
            <p
                className={[
                    'mt-1 text-sm text-gray-900',
                    strong ? 'text-base font-semibold' : 'font-medium',
                ].join(' ')}
            >
                {value}
            </p>
        </div>
    )
}

function LineTypeBadge({ type }: { type: InvoiceLine['type'] }) {
    const label =
        type === 'DOUBLE_TIME'
            ? 'Double Time'
            : type === 'ADDITIONAL_ITEM'
                ? 'Additional Item'
                : type.charAt(0) + type.slice(1).toLowerCase()

    return (
        <span className="inline-flex rounded-full bg-gray-100 px-2 py-0.5 text-xs font-semibold text-gray-600">
            {label}
        </span>
    )
}

function StatusBadge({ status }: { status: InvoiceStatus }) {
    const classes =
        status === 'FINALIZED'
            ? 'bg-green-50 text-green-700 ring-green-600/20'
            : status === 'VOID'
                ? 'bg-gray-100 text-gray-600 ring-gray-500/20'
                : 'bg-yellow-50 text-yellow-700 ring-yellow-600/20'

    return (
        <span
            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${classes}`}
        >
            {status}
        </span>
    )
}

function ErrorBanner({ message }: { message: string }) {
    return (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {message}
        </div>
    )
}

function BackLink() {
    return (
        <Link
            to="/billing/invoices"
            className="inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
        >
            <ArrowLeft className="size-4" />
            Back to invoices
        </Link>
    )
}

function Th({
    children,
    align = 'left',
}: {
    children: React.ReactNode
    align?: 'left' | 'right'
}) {
    return (
        <th
            className={[
                'px-6 py-3 text-xs font-semibold uppercase tracking-wide text-gray-500',
                align === 'right' ? 'text-right' : 'text-left',
            ].join(' ')}
        >
            {children}
        </th>
    )
}

function Td({
    children,
    align = 'left',
}: {
    children: React.ReactNode
    align?: 'left' | 'right'
}) {
    return (
        <td
            className={[
                'px-6 py-3 text-sm text-gray-600',
                align === 'right' ? 'text-right' : 'text-left',
            ].join(' ')}
        >
            {children}
        </td>
    )
}

function TotalRow({
    label,
    value,
    strong = false,
}: {
    label: string
    value: string
    strong?: boolean
}) {
    return (
        <div className="flex items-center justify-between gap-4">
            <span className={strong ? 'font-semibold text-gray-900' : 'text-gray-600'}>
                {label}
            </span>
            <span className={strong ? 'text-lg font-semibold text-gray-900' : 'font-medium text-gray-900'}>
                {value}
            </span>
        </div>
    )
}

function billingAddressLines(invoice: InvoiceDetail) {
    const cityLine = [
        invoice.billingCity,
        invoice.billingState,
        invoice.billingPostalCode,
    ]
        .filter(Boolean)
        .join(', ')

    return [
        invoice.billingAddressLine1,
        invoice.billingAddressLine2,
        cityLine || null,
        invoice.billingCountry,
    ].filter((value): value is string => Boolean(value))
}

function formatLocationAddress(location: InvoiceLocation) {
    const cityLine = [
        location.city,
        location.state,
        location.postalCode,
    ]
        .filter(Boolean)
        .join(', ')

    return [
        location.addressLine1,
        location.addressLine2,
        cityLine || null,
    ]
        .filter(Boolean)
        .join(' • ')
}

function apiErrorMessage(error: unknown, fallback: string) {
    return error instanceof ApiError
        ? error.message
        : fallback
}

function formatMoney(value: string) {
    return new Intl.NumberFormat('en-US', {
        style: 'currency',
        currency: 'USD',
    }).format(Number(value))
}

function formatPercent(value: string) {
    return `${Number(value).toLocaleString('en-US', {
        maximumFractionDigits: 4,
    })}%`
}

function formatQuantity(value: string) {
    return Number(value).toLocaleString('en-US', {
        maximumFractionDigits: 4,
    })
}

function formatDate(value: string) {
    return new Intl.DateTimeFormat('en-US', {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        timeZone: 'UTC',
    }).format(new Date(`${value}T00:00:00Z`))
}

function formatDateTime(value: string) {
    return new Intl.DateTimeFormat('en-US', {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: 'numeric',
        minute: '2-digit',
    }).format(new Date(value))
}
