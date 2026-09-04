import {
    ArrowLeft,
} from '@untitledui/icons'
import {
    useEffect,
    useState,
} from 'react'
import {
    Link,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { getInvoicePdf } from '../api/invoicesApi'
import {
    useDeleteInvoiceLine,
    useFinalizeInvoice,
    useInvoice,
    useUpdateInvoice,
    useVoidInvoice,
} from '../hooks/useInvoices'
import type {
    InvoiceDetail,
    InvoiceLine,
    InvoiceStatus,
} from '../types'

export function InvoiceDetailPage() {
    const {
        invoiceId = '',
    } = useParams()

    const {
        hasPermission,
    } = useAuth()

    const invoiceQuery =
        useInvoice(invoiceId)

    const updateMutation =
        useUpdateInvoice(
            invoiceId
        )

    const deleteLineMutation =
        useDeleteInvoiceLine(
            invoiceId
        )

    const finalizeMutation =
        useFinalizeInvoice(
            invoiceId
        )

    const voidMutation =
        useVoidInvoice(
            invoiceId
        )

    const [
        dueDate,
        setDueDate,
    ] = useState('')

    const [
        notes,
        setNotes,
    ] = useState('')

    const [
        isDownloading,
        setIsDownloading,
    ] = useState(false)

    useEffect(
        () => {
            if (
                !invoiceQuery.data
            ) {
                return
            }

            setDueDate(
                invoiceQuery.data
                    .dueDate ??
                    ''
            )

            setNotes(
                invoiceQuery.data
                    .notes ??
                    ''
            )
        },
        [
            invoiceQuery.data,
        ],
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
                        {invoiceQuery.error instanceof ApiError
                            ? invoiceQuery.error.message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const invoice =
        invoiceQuery.data

    const isDraft =
        invoice.status ===
        'DRAFT'

    const canUpdate =
        isDraft &&
        hasPermission(
            'billing.invoice.update',
        )

    const canFinalize =
        isDraft &&
        hasPermission(
            'billing.invoice.finalize',
        )

    const canVoid =
        invoice.status !==
            'VOID' &&
        hasPermission(
            'billing.invoice.void',
        )

    async function downloadPdf() {
        setIsDownloading(true)

        try {
            const blob =
                await getInvoicePdf(
                    invoiceId
                )

            const url =
                URL.createObjectURL(
                    blob
                )

            const anchor =
                document.createElement(
                    'a'
                )

            anchor.href = url
            anchor.download =
                `${invoice.invoiceNumber ?? `draft-${invoice.id}`}.pdf`

            document.body
                .appendChild(anchor)

            anchor.click()
            anchor.remove()

            URL.revokeObjectURL(
                url
            )
        } finally {
            setIsDownloading(false)
        }
    }

    async function saveMetadata() {
        await updateMutation
            .mutateAsync({
                dueDate:
                    dueDate || null,
                notes:
                    notes || null,
            })
    }

    async function finalize() {
        if (
            !window.confirm(
                'Finalize this invoice? An invoice number will be assigned and the financial snapshot will be locked.'
            )
        ) {
            return
        }

        await finalizeMutation
            .mutateAsync()
    }

    async function voidInvoice() {
        const message =
            invoice.status ===
            'DRAFT'
                ? 'Void this Draft? Its consumed billing periods will be released and can be invoiced again.'
                : 'Void this finalized invoice? Its billing periods will remain processed.'

        if (
            !window.confirm(
                message
            )
        ) {
            return
        }

        await voidMutation
            .mutateAsync()
    }

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <BackLink />

            <header className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                <div className="flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                        <div className="flex flex-wrap items-center gap-3">
                            <h1 className="text-2xl font-semibold text-gray-900">
                                {invoice.invoiceNumber ??
                                    'Draft invoice'}
                            </h1>

                            <StatusBadge
                                status={
                                    invoice.status
                                }
                            />
                        </div>

                        <p className="mt-2 text-sm text-gray-600">
                            {invoice.clientName}
                            {' • '}
                            {invoice.contractNumber}
                            {' • Version '}
                            {invoice.contractVersion}
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            Billing period{' '}
                            {formatDate(
                                invoice.periodFrom
                            )}
                            {' – '}
                            {formatDate(
                                invoice.periodTo
                            )}
                        </p>
                    </div>

                    <div className="flex flex-wrap gap-2">
                        <button
                            type="button"
                            onClick={downloadPdf}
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
                                onClick={finalize}
                                disabled={
                                    finalizeMutation
                                        .isPending
                                }
                                className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                            >
                                {finalizeMutation
                                    .isPending
                                    ? 'Finalizing...'
                                    : 'Finalize'}
                            </button>
                        )}

                        {canVoid && (
                            <button
                                type="button"
                                onClick={voidInvoice}
                                disabled={
                                    voidMutation
                                        .isPending
                                }
                                className="inline-flex h-10 items-center rounded-lg border border-red-300 bg-white px-4 text-sm font-semibold text-red-700 shadow-xs hover:bg-red-50 disabled:opacity-50"
                            >
                                {voidMutation
                                    .isPending
                                    ? 'Voiding...'
                                    : 'Void'}
                            </button>
                        )}
                    </div>
                </div>
            </header>

            <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_360px]">
                <div className="space-y-6">
                    {invoice.locations.map(
                        (
                            location,
                        ) => (
                            <div
                                key={location.id}
                                className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs"
                            >
                                <div className="border-b border-gray-200 bg-gray-50 px-6 py-4">
                                    <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                                        <div>
                                            <h2 className="text-base font-semibold text-gray-900">
                                                {location.locationName}
                                                {location.siteName
                                                    ? ` / ${location.siteName}`
                                                    : ''}
                                            </h2>

                                            <p className="mt-1 text-sm text-gray-500">
                                                PO:{' '}
                                                {location.purchaseOrderNumber ??
                                                    '—'}
                                                {' • '}
                                                Sales tax:{' '}
                                                {formatPercent(
                                                    location.salesTaxRate
                                                )}
                                            </p>
                                        </div>

                                        <div className="text-left sm:text-right">
                                            <p className="text-sm text-gray-500">
                                                Location total
                                            </p>

                                            <p className="text-base font-semibold text-gray-900">
                                                {formatMoney(
                                                    location.total
                                                )}
                                            </p>
                                        </div>
                                    </div>
                                </div>

                                {location.shifts.length >
                                    0 && (
                                    <div className="border-b border-gray-200">
                                        <div className="px-6 py-4">
                                            <h3 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                                                Labor
                                            </h3>
                                        </div>

                                        <div className="overflow-x-auto">
                                            <table className="min-w-full divide-y divide-gray-200">
                                                <thead className="bg-gray-50">
                                                    <tr>
                                                        <Th>
                                                            Shift
                                                        </Th>
                                                        <Th>
                                                            Employee
                                                        </Th>
                                                        <Th>
                                                            Type
                                                        </Th>
                                                        <Th align="right">
                                                            Hours
                                                        </Th>
                                                        <Th align="right">
                                                            Rate
                                                        </Th>
                                                        <Th align="right">
                                                            Amount
                                                        </Th>
                                                    </tr>
                                                </thead>

                                                <tbody className="divide-y divide-gray-200">
                                                    {location.shifts.flatMap(
                                                        (
                                                            shift,
                                                        ) =>
                                                            shift.lines.map(
                                                                (
                                                                    line,
                                                                    index,
                                                                ) => (
                                                                    <tr
                                                                        key={line.id}
                                                                    >
                                                                        <Td>
                                                                            {index ===
                                                                            0
                                                                                ? formatDate(
                                                                                      shift.shiftDate
                                                                                  )
                                                                                : ''}
                                                                        </Td>

                                                                        <Td>
                                                                            {index ===
                                                                            0
                                                                                ? shift.employeeName ??
                                                                                  'Unassigned'
                                                                                : ''}
                                                                        </Td>

                                                                        <Td>
                                                                            {line.description}
                                                                        </Td>

                                                                        <Td align="right">
                                                                            {formatQuantity(
                                                                                line.quantity
                                                                            )}
                                                                        </Td>

                                                                        <Td align="right">
                                                                            {formatMoney(
                                                                                line.unitPrice
                                                                            )}
                                                                        </Td>

                                                                        <Td align="right">
                                                                            {formatMoney(
                                                                                line.amount
                                                                            )}
                                                                        </Td>
                                                                    </tr>
                                                                )
                                                            )
                                                    )}
                                                </tbody>
                                            </table>
                                        </div>
                                    </div>
                                )}

                                {location.additionalItems
                                    .length >
                                    0 && (
                                    <div>
                                        <div className="px-6 py-4">
                                            <h3 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                                                Additional Items
                                            </h3>

                                            {canUpdate && (
                                                <p className="mt-1 text-sm text-gray-500">
                                                    Generated items can be removed from this Draft without changing the Contract.
                                                </p>
                                            )}
                                        </div>

                                        <div className="divide-y divide-gray-200">
                                            {location.additionalItems.map(
                                                (
                                                    line,
                                                ) => (
                                                    <AdditionalItemRow
                                                        key={line.id}
                                                        line={line}
                                                        canDelete={
                                                            canUpdate
                                                        }
                                                        deleting={
                                                            deleteLineMutation.isPending
                                                        }
                                                        onDelete={() => {
                                                            if (
                                                                window.confirm(
                                                                    `Remove "${line.description}" from this Draft invoice?`
                                                                )
                                                            ) {
                                                                deleteLineMutation
                                                                    .mutate(
                                                                        line.id
                                                                    )
                                                            }
                                                        }}
                                                    />
                                                )
                                            )}
                                        </div>
                                    </div>
                                )}

                                <div className="border-t border-gray-200 bg-gray-50 px-6 py-4">
                                    <div className="ml-auto grid max-w-sm gap-2 text-sm">
                                        <TotalRow
                                            label="Subtotal"
                                            value={formatMoney(
                                                location.subtotal
                                            )}
                                        />

                                        <TotalRow
                                            label={`Sales tax (${formatPercent(
                                                location.salesTaxRate
                                            )})`}
                                            value={formatMoney(
                                                location.salesTaxAmount
                                            )}
                                        />

                                        <TotalRow
                                            label="Total"
                                            value={formatMoney(
                                                location.total
                                            )}
                                            strong
                                        />
                                    </div>
                                </div>
                            </div>
                        )
                    )}
                </div>

                <aside className="space-y-6">
                    <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                            Invoice totals
                        </h2>

                        <div className="mt-4 space-y-3">
                            <TotalRow
                                label="Subtotal"
                                value={formatMoney(
                                    invoice.subtotal
                                )}
                            />

                            <TotalRow
                                label="Sales tax"
                                value={formatMoney(
                                    invoice.salesTaxTotal
                                )}
                            />

                            <div className="border-t border-gray-200 pt-3">
                                <TotalRow
                                    label="Total"
                                    value={formatMoney(
                                        invoice.total
                                    )}
                                    strong
                                />
                            </div>
                        </div>
                    </div>

                    <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                            Bill to
                        </h2>

                        <div className="mt-4 text-sm text-gray-600">
                            <p className="font-semibold text-gray-900">
                                {invoice.billingName}
                            </p>

                            {billingAddressLines(
                                invoice
                            ).map(
                                (
                                    line,
                                ) => (
                                    <p
                                        key={line}
                                        className="mt-1"
                                    >
                                        {line}
                                    </p>
                                )
                            )}
                        </div>
                    </div>

                    <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                            Invoice settings
                        </h2>

                        <div className="mt-4 space-y-4">
                            <label className="block">
                                <span className="text-sm font-medium text-gray-700">
                                    Invoice date
                                </span>

                                <div className="mt-1 text-sm text-gray-900">
                                    {formatDate(
                                        invoice.invoiceDate
                                    )}
                                </div>
                            </label>

                            <label className="block">
                                <span className="text-sm font-medium text-gray-700">
                                    Due date
                                </span>

                                {canUpdate ? (
                                    <input
                                        type="date"
                                        min={
                                            invoice.invoiceDate
                                        }
                                        value={dueDate}
                                        onChange={(event) =>
                                            setDueDate(
                                                event.target.value
                                            )
                                        }
                                        className="mt-1 block h-10 w-full rounded-lg border border-gray-300 px-3 text-sm text-gray-900"
                                    />
                                ) : (
                                    <div className="mt-1 text-sm text-gray-900">
                                        {invoice.dueDate
                                            ? formatDate(
                                                  invoice.dueDate
                                              )
                                            : '—'}
                                    </div>
                                )}
                            </label>

                            <label className="block">
                                <span className="text-sm font-medium text-gray-700">
                                    Notes
                                </span>

                                {canUpdate ? (
                                    <textarea
                                        rows={5}
                                        value={notes}
                                        onChange={(event) =>
                                            setNotes(
                                                event.target.value
                                            )
                                        }
                                        className="mt-1 block w-full rounded-lg border border-gray-300 px-3 py-2 text-sm text-gray-900"
                                    />
                                ) : (
                                    <p className="mt-1 whitespace-pre-wrap text-sm text-gray-600">
                                        {invoice.notes ||
                                            '—'}
                                    </p>
                                )}
                            </label>

                            {canUpdate && (
                                <button
                                    type="button"
                                    onClick={saveMetadata}
                                    disabled={
                                        updateMutation
                                            .isPending
                                    }
                                    className="inline-flex h-10 w-full items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                                >
                                    {updateMutation
                                        .isPending
                                        ? 'Saving...'
                                        : 'Save Draft'}
                                </button>
                            )}

                            {updateMutation.isError && (
                                <p className="text-sm text-red-600">
                                    {updateMutation.error instanceof ApiError
                                        ? updateMutation.error.message
                                        : 'Unable to save invoice.'}
                                </p>
                            )}
                        </div>
                    </div>
                </aside>
            </div>
        </section>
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

function AdditionalItemRow({
    line,
    canDelete,
    deleting,
    onDelete,
}: {
    line: InvoiceLine
    canDelete: boolean
    deleting: boolean
    onDelete: () => void
}) {
    return (
        <div className="flex flex-col gap-4 px-6 py-4 sm:flex-row sm:items-center sm:justify-between">
            <div>
                <p className="text-sm font-semibold text-gray-900">
                    {line.description}
                </p>

                <p className="mt-1 text-sm text-gray-500">
                    {formatQuantity(
                        line.quantity
                    )}
                    {' × '}
                    {formatMoney(
                        line.unitPrice
                    )}
                    {' = '}
                    {formatMoney(
                        line.amount
                    )}
                </p>
            </div>

            {canDelete && (
                <button
                    type="button"
                    onClick={onDelete}
                    disabled={deleting}
                    className="text-sm font-semibold text-red-600 hover:text-red-700 disabled:opacity-50"
                >
                    Remove
                </button>
            )}
        </div>
    )
}

function StatusBadge({
    status,
}: {
    status: InvoiceStatus
}) {
    const classes =
        status === 'FINALIZED'
            ? 'bg-green-50 text-green-700 ring-green-600/20'
            : status === 'VOID'
                ? 'bg-gray-100 text-gray-600 ring-gray-500/20'
                : 'bg-yellow-50 text-yellow-700 ring-yellow-600/20'

    return (
        <span
            className={`inline-flex rounded-full px-2 py-1 text-xs font-semibold ring-1 ring-inset ${classes}`}
        >
            {status}
        </span>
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
                align === 'right'
                    ? 'text-right'
                    : 'text-left',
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
                'whitespace-nowrap px-6 py-3 text-sm text-gray-600',
                align === 'right'
                    ? 'text-right'
                    : 'text-left',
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
            <span
                className={
                    strong
                        ? 'font-semibold text-gray-900'
                        : 'text-gray-600'
                }
            >
                {label}
            </span>

            <span
                className={
                    strong
                        ? 'text-base font-semibold text-gray-900'
                        : 'font-medium text-gray-900'
                }
            >
                {value}
            </span>
        </div>
    )
}

function billingAddressLines(
    invoice: InvoiceDetail,
) {
    const cityLine =
        [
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
    ].filter(
        (
            value,
        ): value is string =>
            Boolean(value)
    )
}

function formatMoney(
    value: string,
) {
    return new Intl.NumberFormat(
        'en-US',
        {
            style: 'currency',
            currency: 'USD',
        },
    ).format(
        Number(value)
    )
}

function formatPercent(
    value: string,
) {
    return `${Number(value).toLocaleString(
        'en-US',
        {
            maximumFractionDigits: 4,
        },
    )}%`
}

function formatQuantity(
    value: string,
) {
    return Number(value)
        .toLocaleString(
            'en-US',
            {
                maximumFractionDigits: 4,
            },
        )
}

function formatDate(
    value: string,
) {
    return new Intl.DateTimeFormat(
        'en-US',
        {
            year: 'numeric',
            month: 'short',
            day: 'numeric',
            timeZone: 'UTC',
        },
    ).format(
        new Date(
            `${value}T00:00:00Z`
        )
    )
}
