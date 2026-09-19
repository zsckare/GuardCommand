import type { ReactNode } from 'react'

import {
    useEffect,
    useState,
} from 'react'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { DatePicker } from '../../components/ui/DatePicker'
import { useFeedback } from '../../components/ui/FeedbackProvider'
import {
    downloadCreditMemoPdf,
    downloadPaymentReceipt,
} from '../api/billingFinanceApi'
import {
    useArCollectionActivities,
    useCreateArCollectionActivity,
    useCreateCreditMemo,
    useCreateInvoicePayment,
    useCreditMemos,
    useDeleteCreditMemo,
    useDeleteInvoicePayment,
    useFinalizeCreditMemo,
    useInvoicePayments,
    useInvoicePaymentSummary,
    useUpdateCreditMemo,
    useVoidCreditMemo,
} from '../hooks/useBillingFinance'
import type {
    ArCollectionActivityType,
    CreditMemo,
    InvoiceDetail,
    InvoicePaymentMethod,
} from '../types'

export function InvoiceFinancePanel({ invoice }: { invoice: InvoiceDetail }) {
    const { hasPermission } = useAuth()
    const { confirm } = useFeedback()
    const enabled = invoice.status === 'FINALIZED' || invoice.status === 'VOID'

    const summaryQuery = useInvoicePaymentSummary(
        invoice.id,
        enabled && hasPermission('billing.payment.view'),
    )
    const paymentsQuery = useInvoicePayments(invoice.id, enabled && hasPermission('billing.payment.view'))
    const creditsQuery = useCreditMemos(invoice.id, enabled && hasPermission('billing.credit.view'))
    const collectionsQuery = useArCollectionActivities(invoice.id, enabled && hasPermission('billing.collections.view'))

    const createPayment = useCreateInvoicePayment(invoice.id)
    const createCollection = useCreateArCollectionActivity(invoice.id)
    const deletePayment = useDeleteInvoicePayment(invoice.id)
    const createCredit = useCreateCreditMemo(invoice.id)
    const updateCredit = useUpdateCreditMemo(invoice.id)
    const finalizeCredit = useFinalizeCreditMemo(invoice.id)
    const voidCredit = useVoidCreditMemo(invoice.id)
    const deleteCredit = useDeleteCreditMemo(invoice.id)

    const [showPaymentForm, setShowPaymentForm] = useState(false)
    const [showCollectionForm, setShowCollectionForm] = useState(false)
    const [collectionType, setCollectionType] = useState<ArCollectionActivityType>('NOTE')
    const [collectionNote, setCollectionNote] = useState('')
    const [promisedPaymentDate, setPromisedPaymentDate] = useState('')
    const [nextFollowUpDate, setNextFollowUpDate] = useState('')
    const [showCreditForm, setShowCreditForm] = useState(false)
    const [editingCredit, setEditingCredit] = useState<CreditMemo | null>(null)
    const [documentError, setDocumentError] = useState<string | null>(null)
    const [downloadingId, setDownloadingId] = useState<string | null>(null)

    const [paymentDate, setPaymentDate] = useState(today())
    const [paymentAmount, setPaymentAmount] = useState('')
    const [paymentMethod, setPaymentMethod] = useState<InvoicePaymentMethod>('ACH')
    const [paymentReference, setPaymentReference] = useState('')
    const [paymentNotes, setPaymentNotes] = useState('')

    const [creditDate, setCreditDate] = useState(today())
    const [creditReason, setCreditReason] = useState('')
    const [creditDescription, setCreditDescription] = useState('')
    const [creditQuantity, setCreditQuantity] = useState('1')
    const [creditUnitPrice, setCreditUnitPrice] = useState('')
    const [creditTaxRate, setCreditTaxRate] = useState('0')

    useEffect(() => {
        if (!editingCredit) return
        setCreditDate(editingCredit.creditDate)
        setCreditReason(editingCredit.reason)
        setCreditDescription(editingCredit.description)
        setCreditQuantity(editingCredit.quantity)
        setCreditUnitPrice(editingCredit.unitPrice)
        setCreditTaxRate(editingCredit.salesTaxRate)
        setShowCreditForm(true)
    }, [editingCredit])

    if (!enabled) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                <h3 className="text-sm font-semibold text-gray-900">Accounts Receivable</h3>
                <p className="mt-2 text-sm text-gray-500">Payments and Credit Memos become available after the invoice is finalized.</p>
            </div>
        )
    }

    const summary = summaryQuery.data
    const canTransact = invoice.status === 'FINALIZED'
    const canCreatePayment = canTransact && hasPermission('billing.payment.create')
    const canCreateCredit = canTransact && hasPermission('billing.credit.create')

    function resetCreditForm() {
        setEditingCredit(null)
        setShowCreditForm(false)
        setCreditDate(today())
        setCreditReason('')
        setCreditDescription('')
        setCreditQuantity('1')
        setCreditUnitPrice('')
        setCreditTaxRate('0')
    }

    return (
        <div className="space-y-6">
            {summary && (
                <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                    <div className="flex items-center justify-between gap-3">
                        <div>
                            <h3 className="text-sm font-semibold text-gray-900">Accounts Receivable</h3>
                            <p className="mt-1 text-xs text-gray-500">Derived from payments and finalized Credit Memos.</p>
                        </div>
                        <PaymentStatusBadge status={summary.paymentStatus} />
                    </div>
                    <div className="mt-4 space-y-2">
                        <MoneyRow label="Invoice total" value={summary.invoiceTotal} />
                        <MoneyRow label="Credits" value={summary.creditedTotal} />
                        <MoneyRow label="Paid" value={summary.paidTotal} />
                        <div className="border-t border-gray-200 pt-2"><MoneyRow label="Balance due" value={summary.balanceDue} strong /></div>
                    </div>
                </div>
            )}

            {hasPermission('billing.collections.view') && (
                <div className="rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="flex items-center justify-between gap-3 border-b border-gray-200 px-5 py-4">
                        <div><h3 className="text-sm font-semibold text-gray-900">Collections</h3><p className="mt-1 text-xs text-gray-500">Follow-up history, payment promises and disputes for this invoice.</p></div>
                        {canTransact && hasPermission('billing.collections.manage') && (
                            <button type="button" className={secondaryButton} onClick={() => setShowCollectionForm((value) => !value)}>+ Activity</button>
                        )}
                    </div>
                    {showCollectionForm && canTransact && hasPermission('billing.collections.manage') && (
                        <div className="space-y-3 border-b border-gray-200 bg-gray-50/60 px-5 py-4">
                            <Field label="Activity type"><select className={inputClass} value={collectionType} onChange={(event) => setCollectionType(event.target.value as ArCollectionActivityType)}><option value="NOTE">Note</option><option value="EMAIL">Email</option><option value="PHONE_CALL">Phone call</option><option value="PAYMENT_PROMISE">Payment promise</option><option value="DISPUTE">Dispute</option><option value="OTHER">Other</option></select></Field>
                            <Field label="Note"><textarea className={inputClass} rows={3} value={collectionNote} onChange={(event) => setCollectionNote(event.target.value)} /></Field>
                            <div className="grid gap-3 sm:grid-cols-2"><Field label="Promised payment date"><DatePicker value={promisedPaymentDate} onChange={setPromisedPaymentDate} /></Field><Field label="Next follow-up"><DatePicker value={nextFollowUpDate} onChange={setNextFollowUpDate} /></Field></div>
                            {createCollection.isError && <ErrorText error={createCollection.error} />}
                            <div className="flex justify-end gap-2"><button type="button" className={secondaryButton} onClick={() => setShowCollectionForm(false)}>Cancel</button><button type="button" className={primaryButton} disabled={createCollection.isPending || !collectionNote.trim()} onClick={async () => { await createCollection.mutateAsync({ activityType: collectionType, note: collectionNote, promisedPaymentDate: promisedPaymentDate || null, nextFollowUpDate: nextFollowUpDate || null }); setCollectionNote(''); setPromisedPaymentDate(''); setNextFollowUpDate(''); setShowCollectionForm(false) }}>{createCollection.isPending ? 'Saving...' : 'Save activity'}</button></div>
                        </div>
                    )}
                    {collectionsQuery.data?.length ? <div className="divide-y divide-gray-100">{collectionsQuery.data.map((activity) => <div key={activity.id} className="px-5 py-4"><div className="flex items-start justify-between gap-3"><div><p className="text-sm font-semibold text-gray-900">{activity.activityType.replaceAll('_', ' ')}</p><p className="mt-1 text-sm text-gray-600">{activity.note}</p><p className="mt-2 text-xs text-gray-500">{activity.createdByName ?? 'User'} • {dateTime(activity.createdAt)}</p></div></div>{(activity.promisedPaymentDate || activity.nextFollowUpDate) && <div className="mt-2 flex flex-wrap gap-3 text-xs text-gray-500">{activity.promisedPaymentDate && <span>Promise: {date(activity.promisedPaymentDate)}</span>}{activity.nextFollowUpDate && <span>Follow-up: {date(activity.nextFollowUpDate)}</span>}</div>}</div>)}</div> : <div className="px-5 py-8 text-center text-sm text-gray-500">No collection activity.</div>}
                </div>
            )}

            {hasPermission('billing.payment.view') && (
                <div className="rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="flex items-center justify-between gap-3 border-b border-gray-200 px-5 py-4">
                        <div><h3 className="text-sm font-semibold text-gray-900">Payments</h3><p className="mt-1 text-xs text-gray-500">Recorded payments against this invoice.</p></div>
                        {canCreatePayment && summary?.paymentStatus !== 'PAID' && (
                            <button type="button" onClick={() => setShowPaymentForm((v) => !v)} className={secondaryButton}>+ Record payment</button>
                        )}
                    </div>

                    {showPaymentForm && canCreatePayment && (
                        <div className="space-y-3 border-b border-gray-200 bg-gray-50/60 px-5 py-4">
                            <Field label="Payment date"><DatePicker value={paymentDate} onChange={setPaymentDate} /></Field>
                            <Field label="Amount"><input className={inputClass} inputMode="decimal" value={paymentAmount} onChange={(e) => setPaymentAmount(e.target.value)} /></Field>
                            <Field label="Method">
                                <select className={inputClass} value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value as InvoicePaymentMethod)}>
                                    <option value="ACH">ACH</option><option value="CHECK">Check</option><option value="WIRE">Wire</option><option value="CREDIT_CARD">Credit card</option><option value="CASH">Cash</option><option value="OTHER">Other</option>
                                </select>
                            </Field>
                            <Field label="Reference"><input className={inputClass} value={paymentReference} onChange={(e) => setPaymentReference(e.target.value)} /></Field>
                            <Field label="Notes"><textarea className={inputClass} rows={2} value={paymentNotes} onChange={(e) => setPaymentNotes(e.target.value)} /></Field>
                            {createPayment.isError && <ErrorText error={createPayment.error} />}
                            <div className="flex justify-end gap-2">
                                <button type="button" className={secondaryButton} onClick={() => setShowPaymentForm(false)}>Cancel</button>
                                <button
                                    type="button"
                                    className={primaryButton}
                                    disabled={createPayment.isPending || !paymentAmount.trim()}
                                    onClick={async () => {
                                        await createPayment.mutateAsync({
                                            paymentDate,
                                            amount: paymentAmount,
                                            method: paymentMethod,
                                            reference: paymentReference || null,
                                            notes: paymentNotes || null,
                                        })
                                        setPaymentAmount('')
                                        setPaymentReference('')
                                        setPaymentNotes('')
                                        setShowPaymentForm(false)
                                    }}
                                >{createPayment.isPending ? 'Saving...' : 'Record payment'}</button>
                            </div>
                        </div>
                    )}

                    {paymentsQuery.data?.length ? (
                        <div className="divide-y divide-gray-100">
                            {paymentsQuery.data.map((payment) => (
                                <div key={payment.id} className="flex items-start justify-between gap-4 px-5 py-4">
                                    <div><p className="text-sm font-semibold text-gray-900">{money(payment.amount)}</p><p className="mt-1 text-xs text-gray-500">{date(payment.paymentDate)} • {payment.method.replace('_', ' ')}{payment.reference ? ` • ${payment.reference}` : ''}</p>{payment.notes && <p className="mt-1 text-xs text-gray-500">{payment.notes}</p>}</div>
                                    <div className="flex items-center gap-3">
                                        <button
                                            type="button"
                                            className="text-xs font-semibold text-blue-700 hover:text-blue-800 disabled:opacity-50"
                                            disabled={downloadingId === payment.id}
                                            onClick={async () => {
                                                setDocumentError(null)
                                                setDownloadingId(payment.id)
                                                try {
                                                    const blob = await downloadPaymentReceipt(payment.id)
                                                    saveBlob(blob, `payment-receipt-${invoice.invoiceNumber ?? invoice.id}-${payment.id.slice(0, 8)}.pdf`)
                                                } catch (error) {
                                                    setDocumentError(error instanceof ApiError ? error.message : 'Unable to download payment receipt.')
                                                } finally {
                                                    setDownloadingId(null)
                                                }
                                            }}
                                        >{downloadingId === payment.id ? 'Preparing...' : 'Receipt PDF'}</button>
                                        {hasPermission('billing.payment.delete') && invoice.status === 'FINALIZED' && (
                                            <button
                                                type="button"
                                                className="text-xs font-semibold text-red-600 hover:text-red-700"
                                                onClick={async () => {
                                                    const ok = await confirm({ title: 'Delete payment?', description: 'This payment entry will be permanently removed and the invoice balance will increase.', confirmLabel: 'Delete Payment', tone: 'danger' })
                                                    if (ok) await deletePayment.mutateAsync(payment.id)
                                                }}
                                            >Delete</button>
                                        )}
                                    </div>
                                </div>
                            ))}
                        </div>
                    ) : <div className="px-5 py-8 text-center text-sm text-gray-500">No payments recorded.</div>}
                </div>
            )}

            {documentError && (
                <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-xs font-medium text-red-700">{documentError}</div>
            )}

            {hasPermission('billing.credit.view') && (
                <div className="rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="flex items-center justify-between gap-3 border-b border-gray-200 px-5 py-4">
                        <div><h3 className="text-sm font-semibold text-gray-900">Credit Memos</h3><p className="mt-1 text-xs text-gray-500">Post-finalization financial adjustments without editing the invoice snapshot.</p></div>
                        {canCreateCredit && <button type="button" className={secondaryButton} onClick={() => { resetCreditForm(); setShowCreditForm(true) }}>+ Credit memo</button>}
                    </div>

                    {showCreditForm && canTransact && (
                        <div className="space-y-3 border-b border-gray-200 bg-gray-50/60 px-5 py-4">
                            <p className="text-sm font-semibold text-gray-900">{editingCredit ? 'Edit Draft Credit Memo' : 'New Credit Memo'}</p>
                            <Field label="Credit date"><DatePicker value={creditDate} onChange={setCreditDate} /></Field>
                            <Field label="Reason"><input className={inputClass} value={creditReason} onChange={(e) => setCreditReason(e.target.value)} /></Field>
                            <Field label="Description"><input className={inputClass} value={creditDescription} onChange={(e) => setCreditDescription(e.target.value)} /></Field>
                            <div className="grid grid-cols-3 gap-2">
                                <Field label="Quantity"><input className={inputClass} inputMode="decimal" value={creditQuantity} onChange={(e) => setCreditQuantity(e.target.value)} /></Field>
                                <Field label="Unit price"><input className={inputClass} inputMode="decimal" value={creditUnitPrice} onChange={(e) => setCreditUnitPrice(e.target.value)} /></Field>
                                <Field label="Tax %"><input className={inputClass} inputMode="decimal" value={creditTaxRate} onChange={(e) => setCreditTaxRate(e.target.value)} /></Field>
                            </div>
                            {(createCredit.isError || updateCredit.isError) && <ErrorText error={createCredit.error ?? updateCredit.error} />}
                            <div className="flex justify-end gap-2">
                                <button type="button" className={secondaryButton} onClick={resetCreditForm}>Cancel</button>
                                <button
                                    type="button"
                                    className={primaryButton}
                                    disabled={createCredit.isPending || updateCredit.isPending || !creditReason.trim() || !creditDescription.trim() || !creditUnitPrice.trim()}
                                    onClick={async () => {
                                        const request = { creditDate, reason: creditReason, description: creditDescription, quantity: creditQuantity, unitPrice: creditUnitPrice, salesTaxRate: creditTaxRate }
                                        if (editingCredit) await updateCredit.mutateAsync({ creditMemoId: editingCredit.id, request })
                                        else await createCredit.mutateAsync(request)
                                        resetCreditForm()
                                    }}
                                >{createCredit.isPending || updateCredit.isPending ? 'Saving...' : editingCredit ? 'Save changes' : 'Create Draft'}</button>
                            </div>
                        </div>
                    )}

                    {creditsQuery.data?.length ? (
                        <div className="divide-y divide-gray-100">
                            {creditsQuery.data.map((memo) => (
                                <div key={memo.id} className="px-5 py-4">
                                    <div className="flex items-start justify-between gap-4">
                                        <div><div className="flex items-center gap-2"><p className="text-sm font-semibold text-gray-900">{memo.creditNumber ?? 'Draft Credit Memo'}</p><CreditStatusBadge status={memo.status} /></div><p className="mt-1 text-xs text-gray-500">{date(memo.creditDate)} • {memo.reason}</p><p className="mt-1 text-xs text-gray-500">{memo.description}</p></div>
                                        <p className="text-sm font-semibold text-gray-900">{money(memo.total)}</p>
                                    </div>
                                    <div className="mt-3 flex flex-wrap justify-end gap-3 text-xs font-semibold">
                                        <button
                                            type="button"
                                            className="text-blue-700 hover:text-blue-800 disabled:opacity-50"
                                            disabled={downloadingId === memo.id}
                                            onClick={async () => {
                                                setDocumentError(null)
                                                setDownloadingId(memo.id)
                                                try {
                                                    const blob = await downloadCreditMemoPdf(memo.id)
                                                    saveBlob(blob, `${memo.creditNumber ?? `draft-credit-${memo.id.slice(0, 8)}`}.pdf`)
                                                } catch (error) {
                                                    setDocumentError(error instanceof ApiError ? error.message : 'Unable to download Credit Memo PDF.')
                                                } finally {
                                                    setDownloadingId(null)
                                                }
                                            }}
                                        >{downloadingId === memo.id ? 'Preparing...' : 'PDF'}</button>
                                        {memo.status === 'DRAFT' && hasPermission('billing.credit.update') && <button type="button" className="text-blue-700 hover:text-blue-800" onClick={() => setEditingCredit(memo)}>Edit</button>}
                                        {memo.status === 'DRAFT' && hasPermission('billing.credit.finalize') && <button type="button" className="text-blue-700 hover:text-blue-800" onClick={async () => { const ok = await confirm({ title: 'Finalize Credit Memo?', description: 'This will assign a Credit Memo number and apply the credit to Accounts Receivable.', confirmLabel: 'Finalize Credit Memo' }); if (ok) await finalizeCredit.mutateAsync(memo.id) }}>Finalize</button>}
                                        {memo.status !== 'VOID' && hasPermission('billing.credit.void') && <button type="button" className="text-red-600 hover:text-red-700" onClick={async () => { const ok = await confirm({ title: 'Void Credit Memo?', description: memo.status === 'FINALIZED' ? 'The finalized credit will stop reducing the invoice balance.' : 'This Draft Credit Memo will be marked Void.', confirmLabel: 'Void Credit Memo', tone: 'danger' }); if (ok) await voidCredit.mutateAsync(memo.id) }}>Void</button>}
                                        {(memo.status === 'DRAFT' || memo.status === 'VOID') && hasPermission('billing.credit.update') && <button type="button" className="text-red-600 hover:text-red-700" onClick={async () => { const ok = await confirm({ title: 'Delete Credit Memo?', description: 'This Credit Memo will be permanently deleted.', confirmLabel: 'Delete Credit Memo', tone: 'danger' }); if (ok) await deleteCredit.mutateAsync(memo.id) }}>Delete</button>}
                                    </div>
                                </div>
                            ))}
                        </div>
                    ) : <div className="px-5 py-8 text-center text-sm text-gray-500">No Credit Memos.</div>}
                </div>
            )}
        </div>
    )
}

function Field({ label, children }: { label: string; children: ReactNode }) { return <label className="block"><span className="text-xs font-semibold text-gray-600">{label}</span><div className="mt-1">{children}</div></label> }
function MoneyRow({ label, value, strong = false }: { label: string; value: string; strong?: boolean }) { return <div className="flex items-center justify-between gap-4"><span className={`text-sm ${strong ? 'font-semibold text-gray-900' : 'text-gray-500'}`}>{label}</span><span className={`text-sm ${strong ? 'font-semibold text-gray-900' : 'text-gray-700'}`}>{money(value)}</span></div> }
function PaymentStatusBadge({ status }: { status: string }) { const cls = status === 'PAID' ? 'bg-green-50 text-green-700' : status === 'PARTIALLY_PAID' ? 'bg-amber-50 text-amber-700' : 'bg-gray-100 text-gray-700'; return <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${cls}`}>{status.replace('_', ' ')}</span> }
function CreditStatusBadge({ status }: { status: string }) { return <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-semibold text-gray-600">{status}</span> }
function ErrorText({ error }: { error: unknown }) { return <p className="text-xs font-medium text-red-600">{error instanceof ApiError ? error.message : 'Unable to complete this action.'}</p> }

const inputClass = 'block min-h-10 w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-xs outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100'
const secondaryButton = 'inline-flex h-9 items-center justify-center rounded-lg border border-gray-300 bg-white px-3 text-xs font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50'
const primaryButton = 'inline-flex h-9 items-center justify-center rounded-lg bg-blue-700 px-3 text-xs font-semibold text-white shadow-xs hover:bg-blue-800 disabled:opacity-50'
const today = () => {
    const date = new Date()
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')

    return `${year}-${month}-${day}`
}
const dateTime = (value: string) => new Intl.DateTimeFormat('en-US', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
const money = (value: string) => new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(Number(value))
const date = (value: string) => new Intl.DateTimeFormat('en-US', { dateStyle: 'medium' }).format(new Date(`${value}T00:00:00`))


function saveBlob(blob: Blob, fileName: string) {
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = fileName
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    URL.revokeObjectURL(url)
}
