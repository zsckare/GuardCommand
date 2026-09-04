import {
    File06,
    Plus,
} from '@untitledui/icons'
import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useClients } from '../../clients/hooks/useClients'
import { useInvoices } from '../hooks/useInvoices'
import type { InvoiceStatus } from '../types'

export function InvoicesPage() {
    const { hasPermission } =
        useAuth()

    const [
        status,
        setStatus,
    ] = useState('')

    const [
        clientId,
        setClientId,
    ] = useState('')

    const [
        periodFrom,
        setPeriodFrom,
    ] = useState('')

    const [
        periodTo,
        setPeriodTo,
    ] = useState('')

    const filters =
        useMemo(
            () => ({
                status:
                    status || undefined,
                clientId:
                    clientId || undefined,
                periodFrom:
                    periodFrom || undefined,
                periodTo:
                    periodTo || undefined,
            }),
            [
                status,
                clientId,
                periodFrom,
                periodTo,
            ],
        )

    const invoicesQuery =
        useInvoices(filters)

    const clientsQuery =
        useClients()

    const canGenerate =
        hasPermission(
            'billing.invoice.generate',
        )

    const invoices =
        invoicesQuery.data ?? []

    const draftTotal =
        invoices
            .filter(
                (invoice) =>
                    invoice.status ===
                    'DRAFT',
            )
            .reduce(
                (sum, invoice) =>
                    sum +
                    Number(
                        invoice.total
                    ),
                0,
            )

    const finalizedTotal =
        invoices
            .filter(
                (invoice) =>
                    invoice.status ===
                    'FINALIZED',
            )
            .reduce(
                (sum, invoice) =>
                    sum +
                    Number(
                        invoice.total
                    ),
                0,
            )

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <header className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Invoices
                    </h1>

                    <p className="mt-1 text-sm text-gray-600">
                        Review generated billing, finalize invoices, manage Drafts, and download customer PDFs.
                    </p>
                </div>

                {canGenerate && (
                    <Link
                        to="/billing/invoices/generate"
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                    >
                        <Plus className="size-4" />
                        Generate invoices
                    </Link>
                )}
            </header>

            <div className="grid gap-4 sm:grid-cols-3">
                <MetricCard
                    label="Invoices shown"
                    value={String(
                        invoices.length
                    )}
                />

                <MetricCard
                    label="Draft total"
                    value={formatCurrency(
                        draftTotal
                    )}
                />

                <MetricCard
                    label="Finalized total"
                    value={formatCurrency(
                        finalizedTotal
                    )}
                />
            </div>

            <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                <div className="grid gap-4 md:grid-cols-4">
                    <label className="block">
                        <span className="text-sm font-medium text-gray-700">
                            Status
                        </span>

                        <select
                            value={status}
                            onChange={(event) =>
                                setStatus(
                                    event.target.value
                                )
                            }
                            className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                        >
                            <option value="">
                                All statuses
                            </option>
                            <option value="DRAFT">
                                Draft
                            </option>
                            <option value="FINALIZED">
                                Finalized
                            </option>
                            <option value="VOID">
                                Void
                            </option>
                        </select>
                    </label>

                    <label className="block">
                        <span className="text-sm font-medium text-gray-700">
                            Client
                        </span>

                        <select
                            value={clientId}
                            onChange={(event) =>
                                setClientId(
                                    event.target.value
                                )
                            }
                            className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                        >
                            <option value="">
                                All clients
                            </option>

                            {(clientsQuery.data ?? [])
                                .map((client) => (
                                    <option
                                        key={client.id}
                                        value={client.id}
                                    >
                                        {client.name}
                                    </option>
                                ))}
                        </select>
                    </label>

                    <label className="block">
                        <span className="text-sm font-medium text-gray-700">
                            Period from
                        </span>

                        <input
                            type="date"
                            value={periodFrom}
                            onChange={(event) =>
                                setPeriodFrom(
                                    event.target.value
                                )
                            }
                            className="mt-1 block h-10 w-full rounded-lg border border-gray-300 px-3 text-sm text-gray-900"
                        />
                    </label>

                    <label className="block">
                        <span className="text-sm font-medium text-gray-700">
                            Period to
                        </span>

                        <input
                            type="date"
                            value={periodTo}
                            onChange={(event) =>
                                setPeriodTo(
                                    event.target.value
                                )
                            }
                            className="mt-1 block h-10 w-full rounded-lg border border-gray-300 px-3 text-sm text-gray-900"
                        />
                    </label>
                </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                {invoicesQuery.isLoading && (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">
                        Loading invoices...
                    </div>
                )}

                {invoicesQuery.isError && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load invoices
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {invoicesQuery.error instanceof ApiError
                                ? invoicesQuery.error.message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!invoicesQuery.isLoading &&
                    !invoicesQuery.isError &&
                    invoices.length === 0 && (
                        <div className="px-6 py-16 text-center">
                            <div className="mx-auto flex size-12 items-center justify-center rounded-full bg-gray-100">
                                <File06 className="size-6 text-gray-500" />
                            </div>

                            <p className="mt-4 text-sm font-semibold text-gray-900">
                                No invoices found
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Generate a billing run or adjust the filters.
                            </p>
                        </div>
                    )}

                {!invoicesQuery.isLoading &&
                    !invoicesQuery.isError &&
                    invoices.length > 0 && (
                        <div className="overflow-x-auto">
                            <table className="min-w-full divide-y divide-gray-200">
                                <thead className="bg-gray-50">
                                    <tr>
                                        <Header>
                                            Invoice
                                        </Header>
                                        <Header>
                                            Client
                                        </Header>
                                        <Header>
                                            Scope
                                        </Header>
                                        <Header>
                                            Period
                                        </Header>
                                        <Header>
                                            Status
                                        </Header>
                                        <Header align="right">
                                            Total
                                        </Header>
                                    </tr>
                                </thead>

                                <tbody className="divide-y divide-gray-200 bg-white">
                                    {invoices.map(
                                        (invoice) => (
                                            <tr
                                                key={invoice.id}
                                                className="hover:bg-gray-50"
                                            >
                                                <Cell>
                                                    <Link
                                                        to={`/billing/invoices/${invoice.id}`}
                                                        className="font-semibold text-gray-900 hover:underline"
                                                    >
                                                        {invoice.invoiceNumber ??
                                                            'Draft'}
                                                    </Link>

                                                    <div className="mt-1 text-xs text-gray-500">
                                                        {formatDate(
                                                            invoice.invoiceDate
                                                        )}
                                                    </div>
                                                </Cell>

                                                <Cell>
                                                    <div className="font-medium text-gray-900">
                                                        {invoice.clientName}
                                                    </div>

                                                    <div className="mt-1 text-xs text-gray-500">
                                                        {invoice.contractNumber}
                                                    </div>
                                                </Cell>

                                                <Cell>
                                                    {invoice.scopeLabel ??
                                                        '—'}
                                                </Cell>

                                                <Cell>
                                                    {formatDate(
                                                        invoice.periodFrom
                                                    )}
                                                    {' – '}
                                                    {formatDate(
                                                        invoice.periodTo
                                                    )}
                                                </Cell>

                                                <Cell>
                                                    <StatusBadge
                                                        status={invoice.status}
                                                    />
                                                </Cell>

                                                <Cell align="right">
                                                    <span className="font-semibold text-gray-900">
                                                        {formatCurrency(
                                                            Number(
                                                                invoice.total
                                                            )
                                                        )}
                                                    </span>
                                                </Cell>
                                            </tr>
                                        )
                                    )}
                                </tbody>
                            </table>
                        </div>
                    )}
            </div>
        </section>
    )
}

function MetricCard({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
            <p className="text-sm text-gray-500">
                {label}
            </p>

            <p className="mt-2 text-2xl font-semibold text-gray-900">
                {value}
            </p>
        </div>
    )
}

function Header({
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

function Cell({
    children,
    align = 'left',
}: {
    children: React.ReactNode
    align?: 'left' | 'right'
}) {
    return (
        <td
            className={[
                'whitespace-nowrap px-6 py-4 text-sm text-gray-600',
                align === 'right'
                    ? 'text-right'
                    : 'text-left',
            ].join(' ')}
        >
            {children}
        </td>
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

function formatCurrency(
    value: number,
) {
    return new Intl.NumberFormat(
        'en-US',
        {
            style: 'currency',
            currency: 'USD',
        },
    ).format(value)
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
