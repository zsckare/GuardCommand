import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAccountsReceivable } from '../hooks/useBillingFinance'

export function AccountsReceivablePage() {
    const query = useAccountsReceivable()

    if (query.isLoading) {
        return <div className="py-16 text-center text-sm text-gray-500">Loading Accounts Receivable...</div>
    }

    if (query.isError || !query.data) {
        return <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{query.error instanceof ApiError ? query.error.message : 'Unable to load Accounts Receivable.'}</div>
    }

    const ar = query.data

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
                <div>
                    <p className="text-sm font-semibold text-blue-700">Billing</p>
                    <h1 className="mt-1 text-2xl font-semibold text-gray-900">Accounts Receivable</h1>
                    <p className="mt-2 text-sm text-gray-500">Outstanding balances after finalized Credit Memos and recorded payments.</p>
                </div>
                <div className="text-left sm:text-right">
                    <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Outstanding</p>
                    <p className="mt-1 text-3xl font-semibold text-gray-900">{money(ar.outstandingTotal)}</p>
                    <p className="mt-1 text-sm text-red-600">{money(ar.overdueTotal)} overdue</p>
                </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
                <Bucket label="Current" value={ar.current} />
                <Bucket label="1–30 days" value={ar.days1To30} />
                <Bucket label="31–60 days" value={ar.days31To60} />
                <Bucket label="61–90 days" value={ar.days61To90} />
                <Bucket label="90+ days" value={ar.days90Plus} />
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-4">
                    <h2 className="text-base font-semibold text-gray-900">Outstanding invoices</h2>
                    <p className="mt-1 text-sm text-gray-500">{ar.outstandingInvoiceCount} invoice{ar.outstandingInvoiceCount === 1 ? '' : 's'} with an open balance.</p>
                </div>
                {ar.invoices.length === 0 ? (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">No outstanding invoices.</div>
                ) : (
                    <div className="overflow-x-auto">
                        <table className="min-w-full divide-y divide-gray-200">
                            <thead className="bg-gray-50"><tr><Th>Invoice</Th><Th>Client</Th><Th>Due</Th><Th>Aging</Th><Th align="right">Original</Th><Th align="right">Credits</Th><Th align="right">Paid</Th><Th align="right">Balance</Th></tr></thead>
                            <tbody className="divide-y divide-gray-100">
                                {ar.invoices.map((invoice) => (
                                    <tr key={invoice.invoiceId}>
                                        <Td><Link className="font-semibold text-blue-700 hover:text-blue-800" to={`/billing/invoices/${invoice.invoiceId}`}>{invoice.invoiceNumber}</Link></Td>
                                        <Td>{invoice.clientName}</Td>
                                        <Td>{date(invoice.dueDate ?? invoice.invoiceDate)}</Td>
                                        <Td>{bucketLabel(invoice.agingBucket, invoice.daysOverdue)}</Td>
                                        <Td align="right">{money(invoice.originalTotal)}</Td>
                                        <Td align="right">{money(invoice.creditedTotal)}</Td>
                                        <Td align="right">{money(invoice.paidTotal)}</Td>
                                        <Td align="right"><span className="font-semibold text-gray-900">{money(invoice.balanceDue)}</span></Td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </section>
    )
}

function Bucket({ label, value }: { label: string; value: string }) {
    return <div className="rounded-xl border border-gray-200 bg-white px-5 py-4 shadow-xs"><p className="text-xs font-semibold uppercase tracking-wide text-gray-500">{label}</p><p className="mt-2 text-xl font-semibold text-gray-900">{money(value)}</p></div>
}
function Th({ children, align = 'left' }: { children: ReactNode; align?: 'left' | 'right' }) { return <th className={`px-4 py-3 text-xs font-semibold uppercase tracking-wide text-gray-500 ${align === 'right' ? 'text-right' : 'text-left'}`}>{children}</th> }
function Td({ children, align = 'left' }: { children: ReactNode; align?: 'left' | 'right' }) { return <td className={`whitespace-nowrap px-4 py-3 text-sm text-gray-600 ${align === 'right' ? 'text-right' : 'text-left'}`}>{children}</td> }
const money = (value: string) => new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(Number(value))
const date = (value: string) => new Intl.DateTimeFormat('en-US', { dateStyle: 'medium' }).format(new Date(`${value}T00:00:00`))
const bucketLabel = (bucket: string, days: number) => bucket === 'CURRENT' ? 'Current' : `${days} day${days === 1 ? '' : 's'} overdue`
