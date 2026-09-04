import {
    Link,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useInvoiceRun } from '../hooks/useBillingFinance'

export function InvoiceRunDetailPage() {
    const { runId = '' } = useParams()
    const query = useInvoiceRun(runId)

    if (query.isLoading) return <div className="py-16 text-center text-sm text-gray-500">Loading Invoice Run...</div>
    if (query.isError || !query.data) return <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{query.error instanceof ApiError ? query.error.message : 'Unable to load Invoice Run.'}</div>

    const run = query.data

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <Link to="/billing/invoices/generate" className="text-sm font-semibold text-blue-700 hover:text-blue-800">← Back to Invoice Generator</Link>

            <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                        <p className="text-sm font-semibold text-blue-700">Invoice Run</p>
                        <h1 className="mt-1 text-2xl font-semibold text-gray-900">{date(run.periodFrom)} – {date(run.periodTo)}</h1>
                        <p className="mt-2 text-sm text-gray-500">Created {dateTime(run.createdAt)}{run.createdByName ? ` by ${run.createdByName}` : ''}</p>
                    </div>
                    <span className="rounded-full bg-gray-100 px-3 py-1 text-xs font-semibold text-gray-700">{run.status}</span>
                </div>

                <div className="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                    <Metric label="Generated invoices" value={String(run.generatedInvoiceCount)} />
                    <Metric label="Original subtotal" value={money(run.subtotal)} />
                    <Metric label="Original sales tax" value={money(run.salesTaxTotal)} />
                    <Metric label="Original total" value={money(run.total)} />
                </div>
                <p className="mt-4 text-xs text-gray-500">Run totals are the historical result of generation. Draft edits or deleted invoices do not rewrite these batch metrics.</p>
                {run.status === 'FAILED' && run.failureMessage && (
                    <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                        <p className="text-xs font-semibold uppercase tracking-wide text-red-700">Generation error</p>
                        <p className="mt-1 whitespace-pre-wrap text-sm text-red-800">{run.failureMessage}</p>
                    </div>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-4"><h2 className="text-base font-semibold text-gray-900">Invoices still associated with this run</h2></div>
                {run.invoices.length === 0 ? (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">No invoice snapshots from this run remain.</div>
                ) : (
                    <div className="divide-y divide-gray-100">
                        {run.invoices.map((invoice) => (
                            <Link key={invoice.id} to={`/billing/invoices/${invoice.id}`} className="flex flex-col gap-2 px-6 py-4 hover:bg-gray-50 sm:flex-row sm:items-center sm:justify-between">
                                <div><p className="font-semibold text-gray-900">{invoice.invoiceNumber ?? `Draft ${invoice.id.slice(0, 8)}`}</p><p className="mt-1 text-sm text-gray-500">{invoice.clientName} • Contract {invoice.contractNumber}{invoice.scopeLabel ? ` • ${invoice.scopeLabel}` : ''}</p></div>
                                <div className="text-left sm:text-right"><p className="text-sm font-semibold text-gray-900">{money(invoice.total)}</p><p className="mt-1 text-xs text-gray-500">{invoice.status}</p></div>
                            </Link>
                        ))}
                    </div>
                )}
            </div>
        </section>
    )
}

function Metric({ label, value }: { label: string; value: string }) { return <div className="rounded-lg bg-gray-50 px-4 py-3"><p className="text-xs font-semibold uppercase tracking-wide text-gray-500">{label}</p><p className="mt-1 text-lg font-semibold text-gray-900">{value}</p></div> }
const money = (value: string) => new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(Number(value))
const date = (value: string) => new Intl.DateTimeFormat('en-US', { dateStyle: 'medium' }).format(new Date(`${value}T00:00:00`))
const dateTime = (value: string) => new Intl.DateTimeFormat('en-US', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
