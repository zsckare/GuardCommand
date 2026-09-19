import { type FormEvent, type ReactNode, useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { useFeedback } from '@/components/ui/FeedbackProvider'
import { payrollCoreApi } from '../api/api'
import type { PayrollEmployeeDetail, PayrollFinalizationSummary, PayrollReadinessIssue } from '../types'

export function PayrollRunDetailPage() {
    const { runId = '' } = useParams()
    const queryClient = useQueryClient()
    const { notify } = useFeedback()
    const [adjustingEmployee, setAdjustingEmployee] = useState<PayrollEmployeeDetail | null>(null)
    const [showFinalize, setShowFinalize] = useState(false)
    const [showVoid, setShowVoid] = useState(false)

    const run = useQuery({ queryKey: ['payroll', 'run', runId], queryFn: () => payrollCoreApi.run(runId), enabled: Boolean(runId) })
    const validation = useQuery({ queryKey: ['payroll', 'run-validation', runId], queryFn: () => payrollCoreApi.validation(runId), enabled: Boolean(runId) })
    const finalization = useQuery({ queryKey: ['payroll', 'finalization-summary', runId], queryFn: () => payrollCoreApi.finalizationSummary(runId), enabled: Boolean(runId) && showFinalize })

    const refresh = async () => Promise.all([
        queryClient.invalidateQueries({ queryKey: ['payroll', 'run', runId] }),
        queryClient.invalidateQueries({ queryKey: ['payroll', 'run-validation', runId] }),
        queryClient.invalidateQueries({ queryKey: ['payroll', 'finalization-summary', runId] }),
        queryClient.invalidateQueries({ queryKey: ['payroll', 'runs'] }),
        queryClient.invalidateQueries({ queryKey: ['payroll', 'dashboard'] }),
    ])

    const review = useMutation({ mutationFn: () => payrollCoreApi.review(runId), onSuccess: async () => { notify({ tone: 'success', title: 'Payroll moved to Review', message: 'The run is ready for final validation.' }); await refresh() } })
    const finalize = useMutation({ mutationFn: () => payrollCoreApi.finalize(runId), onSuccess: async () => { setShowFinalize(false); notify({ tone: 'success', title: 'Payroll finalized', message: 'The Payroll Run is now locked.' }); await refresh() } })
    const voidRun = useMutation({ mutationFn: (reason: string) => payrollCoreApi.voidRun(runId, reason), onSuccess: async () => { setShowVoid(false); notify({ tone: 'success', title: 'Payroll voided', message: 'The source periods were released and the reason was recorded.' }); await refresh() } })

    if (run.isLoading) return <p className="p-8 text-sm text-gray-500">Loading Payroll Run...</p>
    if (!run.data) return <p className="p-8 text-sm text-red-600">Unable to load Payroll Run.</p>

    const detail = run.data
    const runValidation = validation.data
    const canEdit = detail.run.status === 'DRAFT' || detail.run.status === 'REVIEW'
    const canFinalize = detail.run.status === 'REVIEW' && runValidation?.readyToFinalize === true
    const adjustmentTotal = detail.employees.reduce((sum, employee) => sum + Number(employee.otherEarnings || 0), 0)

    return <section className="mx-auto max-w-7xl space-y-6">
        <header>
            <Link to="/payroll/runs" className="text-sm font-semibold text-gray-600 hover:text-gray-900">← Payroll Control Center</Link>
            <div className="mt-4 flex flex-col gap-4 xl:flex-row xl:items-start xl:justify-between">
                <div><div className="flex flex-wrap items-center gap-3"><h1 className="text-2xl font-semibold text-gray-950">{detail.run.startDate} — {detail.run.endDate}</h1><StatusBadge status={detail.run.status} /></div><p className="mt-1 text-sm text-gray-500">Pay date {detail.run.payDate} · {detail.run.employeeCount} employees</p></div>
                <div className="flex flex-wrap gap-2">
                    <button onClick={() => void download(payrollCoreApi.exportCsv(runId), `payroll-${detail.run.startDate}-${detail.run.endDate}.csv`)} className="rounded-lg border px-3 py-2 text-sm font-semibold">CSV</button>
                    <button onClick={() => void download(payrollCoreApi.registerPdf(runId), `payroll-register-${detail.run.startDate}-${detail.run.endDate}.pdf`)} className="rounded-lg border px-3 py-2 text-sm font-semibold">Register PDF</button>
                    {detail.run.status === 'DRAFT' && <button disabled={review.isPending} onClick={() => review.mutate()} className="rounded-lg border px-3 py-2 text-sm font-semibold disabled:opacity-50">Move to Review</button>}
                    {detail.run.status === 'REVIEW' && <button disabled={!canFinalize} onClick={() => setShowFinalize(true)} className="rounded-lg bg-gray-900 px-3 py-2 text-sm font-semibold text-white disabled:opacity-40">Finalize</button>}
                    {detail.run.status === 'FINALIZED' && <button onClick={() => setShowVoid(true)} className="rounded-lg border border-red-300 px-3 py-2 text-sm font-semibold text-red-700">Void</button>}
                </div>
            </div>
        </header>

        <Lifecycle status={detail.run.status} />
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4"><Kpi label="Employees" value={String(detail.run.employeeCount)} /><Kpi label="Total hours" value={hours(detail)} /><Kpi label="Adjustments" value={money(adjustmentTotal)} /><Kpi label="Gross payroll" value={money(detail.run.grossPay)} strong /></div>
        <AuditTrail run={detail.run} />
        <ValidationPanel loading={validation.isLoading} error={validation.isError} status={detail.run.status} ready={runValidation?.readyToFinalize ?? false} blocking={runValidation?.blockingIssues ?? 0} warnings={runValidation?.warnings ?? 0} issues={runValidation?.issues ?? []} onRefresh={() => void validation.refetch()} />

        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white"><div className="border-b px-5 py-4"><h2 className="font-semibold">Employee Earnings</h2><p className="mt-1 text-sm text-gray-500">Gross earnings with persisted hour sources and rate snapshots.</p></div><div className="divide-y">{detail.employees.map(employee => <EmployeePayrollCard key={employee.id} employee={employee} editable={canEdit} onAdjust={() => setAdjustingEmployee(employee)} />)}</div></div>

        {adjustingEmployee && <AdjustmentModal runId={runId} employee={adjustingEmployee} onClose={() => setAdjustingEmployee(null)} onSaved={async () => { setAdjustingEmployee(null); await refresh() }} />}
        {showFinalize && <FinalizeDialog summary={finalization.data} loading={finalization.isLoading} error={finalization.isError} pending={finalize.isPending} onClose={() => setShowFinalize(false)} onConfirm={() => finalize.mutate()} />}
        {showVoid && <VoidDialog pending={voidRun.isPending} onClose={() => setShowVoid(false)} onConfirm={reason => voidRun.mutate(reason)} />}
    </section>
}

function AuditTrail({ run }: { run: import('../types').PayrollRunSummary }) {
    const events = [
        ['Generated', run.createdAt, run.generatedByEmployeeName],
        ['Reviewed', run.reviewedAt, run.reviewedByEmployeeName],
        ['Finalized', run.finalizedAt, run.finalizedByEmployeeName],
        ['Voided', run.voidedAt, run.voidedByEmployeeName],
    ].filter(([, at]) => Boolean(at))
    return <div className="rounded-xl border bg-white p-5"><h2 className="font-semibold">Payroll Audit Trail</h2><div className="mt-4 grid gap-3 md:grid-cols-4">{events.map(([label, at, by]) => <div key={label ?? ''} className="rounded-lg bg-gray-50 p-3"><p className="text-xs font-semibold uppercase text-gray-500">{label}</p><p className="mt-1 text-sm font-medium">{by || 'System / unknown'}</p><p className="mt-1 text-xs text-gray-500">{at}</p></div>)}</div>{run.voidReason && <div className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-800"><span className="font-semibold">Void reason:</span> {run.voidReason}</div>}</div>
}

function FinalizeDialog({ summary, loading, error, pending, onClose, onConfirm }: { summary?: PayrollFinalizationSummary; loading: boolean; error: boolean; pending: boolean; onClose: () => void; onConfirm: () => void }) {
    return <Modal title="Finalize Payroll" onClose={onClose}>{loading && <p className="text-sm text-gray-500">Preparing finalization summary...</p>}{error && <p className="rounded-lg bg-red-50 p-3 text-sm text-red-700">Unable to prepare finalization summary.</p>}{summary && <><p className="text-sm text-gray-600">Review exactly what will be locked. Finalization revalidates the run on the backend.</p><div className="mt-4 grid grid-cols-2 gap-3"><Kpi label="Employees" value={String(summary.employeeCount)} /><Kpi label="Total hours" value={summary.totalHours} /><Kpi label="Hourly / Salary" value={`${summary.hourlyEmployees} / ${summary.salaryEmployees}`} /><Kpi label="Adjustments" value={money(summary.totalAdjustments)} /><div className="col-span-2"><Kpi label="Gross payroll" value={money(summary.grossPay)} strong /></div></div>{summary.validation.issues.length > 0 && <div className="mt-4 rounded-lg border p-3"><p className="text-sm font-semibold">Validation: {summary.validation.blockingIssues} blocking · {summary.validation.warnings} warnings</p></div>}<div className="mt-6 flex justify-end gap-2"><button onClick={onClose} className="rounded-lg border px-4 py-2 text-sm font-semibold">Cancel</button><button disabled={!summary.validation.readyToFinalize || pending} onClick={onConfirm} className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-40">{pending ? 'Finalizing...' : 'Finalize Payroll'}</button></div></>}</Modal>
}

function VoidDialog({ pending, onClose, onConfirm }: { pending: boolean; onClose: () => void; onConfirm: (reason: string) => void }) {
    const [reason, setReason] = useState('')
    const valid = reason.trim().length >= 5
    return <Modal title="Void Payroll" onClose={onClose}><p className="text-sm text-gray-600">Voiding releases the source periods. The reason becomes part of the permanent Payroll audit trail.</p><label className="mt-4 block text-sm font-medium">Reason<textarea rows={4} value={reason} onChange={e => setReason(e.target.value)} className="mt-1 w-full rounded-lg border px-3 py-2" placeholder="Explain why this finalized Payroll must be voided." /></label><div className="mt-6 flex justify-end gap-2"><button onClick={onClose} className="rounded-lg border px-4 py-2 text-sm font-semibold">Cancel</button><button disabled={!valid || pending} onClick={() => onConfirm(reason.trim())} className="rounded-lg bg-red-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-40">{pending ? 'Voiding...' : 'Void Payroll'}</button></div></Modal>
}

function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) { return <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"><div className="w-full max-w-xl rounded-xl bg-white p-6 shadow-xl"><div className="mb-5 flex items-center justify-between"><h2 className="text-lg font-semibold">{title}</h2><button onClick={onClose} className="text-sm font-semibold text-gray-500">Close</button></div>{children}</div></div> }
function Lifecycle({ status }: { status: string }) { const steps = ['DRAFT', 'REVIEW', 'FINALIZED']; const current = steps.indexOf(status); return <div className="rounded-xl border bg-white p-4"><div className="grid grid-cols-3 gap-2">{steps.map((step, index) => <div key={step} className={`rounded-lg px-3 py-2 text-center text-xs font-semibold ${index <= current ? 'bg-gray-900 text-white' : 'bg-gray-100 text-gray-500'}`}>{index + 1}. {step}</div>)}</div>{status === 'VOID' && <p className="mt-3 text-sm font-semibold text-red-700">This Payroll Run has been voided.</p>}</div> }
function ValidationPanel({ loading, error, status, ready, blocking, warnings, issues, onRefresh }: { loading: boolean; error: boolean; status: string; ready: boolean; blocking: number; warnings: number; issues: PayrollReadinessIssue[]; onRefresh: () => void }) { return <div className="rounded-xl border bg-white"><div className="flex items-center justify-between border-b px-5 py-4"><div><h2 className="font-semibold">Run Validation</h2><p className="mt-1 text-sm text-gray-500">Backend validation runs again before Finalize.</p></div><button onClick={onRefresh} className="rounded-lg border px-3 py-2 text-sm font-semibold">Refresh</button></div>{loading && <p className="p-5 text-sm text-gray-500">Validating...</p>}{error && <p className="m-5 rounded-lg bg-red-50 p-3 text-sm text-red-700">Unable to validate.</p>}{!loading && !error && <div className="p-5"><div className="grid gap-3 sm:grid-cols-3"><Kpi label="Blocking" value={String(blocking)} /><Kpi label="Warnings" value={String(warnings)} /><Kpi label="Finalize status" value={status === 'REVIEW' ? (ready ? 'READY' : 'BLOCKED') : status} /></div>{issues.length > 0 && <div className="mt-4 overflow-hidden rounded-lg border">{issues.map((issue, i) => <div key={`${issue.code}-${i}`} className="border-t p-3 first:border-t-0"><p className="text-sm font-medium">{issue.message}</p><p className="mt-1 text-xs text-gray-500">{issue.severity} · {issue.code}{issue.employeeName ? ` · ${issue.employeeName}` : ''}</p></div>)}</div>}</div>}</div> }
function EmployeePayrollCard({ employee, editable, onAdjust }: { employee: PayrollEmployeeDetail; editable: boolean; onAdjust: () => void }) { return <div className="p-5"><div className="flex justify-between gap-3"><div><h3 className="font-semibold">{employee.employeeName}</h3><p className="text-sm text-gray-500">{employee.employeeNumber} · {employee.payType}</p></div><div className="text-right"><p className="text-xs uppercase text-gray-500">Gross pay</p><p className="text-xl font-semibold">{money(employee.grossPay)}</p>{editable && <button onClick={onAdjust} className="mt-2 rounded-lg border px-3 py-2 text-sm font-semibold">Add adjustment</button>}</div></div><div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-5"><Earning label="Regular" hours={employee.regularHours} amount={employee.regularAmount} /><Earning label="Overtime" hours={employee.overtimeHours} amount={employee.overtimeAmount} /><Earning label="Double Time" hours={employee.doubleTimeHours} amount={employee.doubleTimeAmount} /><Earning label="Holiday" hours={employee.holidayHours} amount={employee.holidayAmount} /><Earning label="Adjustments" amount={employee.otherEarnings} /></div><details className="mt-4"><summary className="cursor-pointer text-sm font-semibold">Source hours & rate snapshots ({employee.sources.length})</summary><div className="mt-2 overflow-x-auto rounded-lg border"><table className="w-full min-w-[800px] text-left text-xs"><thead className="bg-gray-50"><tr><th className="p-3">Period</th><th className="p-3">Shift</th><th className="p-3">Rate snapshot</th><th className="p-3">REG</th><th className="p-3">OT</th><th className="p-3">DBL</th><th className="p-3">HOL</th></tr></thead><tbody>{employee.sources.map(s => <tr key={s.periodId} className="border-t"><td className="p-3">{s.periodStartUtc}<br />{s.periodEndUtc}</td><td className="p-3 font-mono">{s.shiftId}</td><td className="p-3">{s.payType}{s.hourlyRate ? ` · ${money(s.hourlyRate)}/hr` : ''}{s.salaryAmount ? ` · ${money(s.salaryAmount)}` : ''}</td><td className="p-3">{s.regularHours}</td><td className="p-3">{s.overtimeHours}</td><td className="p-3">{s.doubleTimeHours}</td><td className="p-3">{s.holidayHours}</td></tr>)}</tbody></table></div></details></div> }
function AdjustmentModal({ runId, employee, onClose, onSaved }: { runId: string; employee: PayrollEmployeeDetail; onClose: () => void; onSaved: () => Promise<void> }) { const { notify } = useFeedback(); const [type, setType] = useState('BONUS'); const [description, setDescription] = useState(''); const [amount, setAmount] = useState(''); const valid = useMemo(() => description.trim().length > 0 && Number.isFinite(Number(amount)) && Number(amount) !== 0, [description, amount]); const mutation = useMutation({ mutationFn: () => payrollCoreApi.addAdjustment(runId, employee.employeeId, { type, description: description.trim(), amount }), onSuccess: async () => { notify({ tone: 'success', title: 'Adjustment added', message: `Adjustment added for ${employee.employeeName}.` }); await onSaved() } }); const submit = (e: FormEvent) => { e.preventDefault(); if (valid) mutation.mutate() }; return <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"><form onSubmit={submit} className="w-full max-w-lg rounded-xl bg-white p-6"><h2 className="text-lg font-semibold">Add Payroll Adjustment</h2><p className="text-sm text-gray-500">{employee.employeeName}</p><div className="mt-5 space-y-4"><label className="block text-sm font-medium">Type<select value={type} onChange={e => setType(e.target.value)} className="mt-1 w-full rounded-lg border px-3 py-2"><option value="BONUS">Bonus</option><option value="REIMBURSEMENT">Reimbursement</option><option value="CORRECTION">Correction</option><option value="OTHER_EARNING">Other Earning</option><option value="DEDUCTION">Deduction</option></select></label><label className="block text-sm font-medium">Description<input value={description} onChange={e => setDescription(e.target.value)} className="mt-1 w-full rounded-lg border px-3 py-2" /></label><label className="block text-sm font-medium">Amount<input type="number" step="0.01" value={amount} onChange={e => setAmount(e.target.value)} className="mt-1 w-full rounded-lg border px-3 py-2" /></label></div><div className="mt-6 flex justify-end gap-2"><button type="button" onClick={onClose} className="rounded-lg border px-4 py-2 text-sm font-semibold">Cancel</button><button disabled={!valid || mutation.isPending} className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-40">Add Adjustment</button></div></form></div> }
function Earning({ label, hours: h, amount }: { label: string; hours?: string; amount: string }) { return <div className="rounded-lg bg-gray-50 p-3"><p className="text-xs font-medium uppercase text-gray-500">{label}</p>{h != null && <p className="mt-1 text-sm text-gray-600">{h} h</p>}<p className="mt-1 font-semibold">{money(amount)}</p></div> }
function Kpi({ label, value, strong = false }: { label: string; value: string; strong?: boolean }) { return <div className={`rounded-xl border p-4 ${strong ? 'border-gray-900 bg-gray-900 text-white' : 'bg-white'}`}><p className={`text-xs font-semibold uppercase ${strong ? 'text-gray-300' : 'text-gray-500'}`}>{label}</p><p className="mt-2 text-xl font-semibold">{value}</p></div> }
function StatusBadge({ status }: { status: string }) { return <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold">{status}</span> }
function money(value: string | number) { const n = Number(value); return Number.isFinite(n) ? n.toLocaleString(undefined, { style: 'currency', currency: 'USD' }) : `$${value}` }
function hours(detail: import('../types').PayrollRunDetail) { return detail.employees.reduce((sum, e) => sum + Number(e.regularHours) + Number(e.overtimeHours) + Number(e.doubleTimeHours) + Number(e.holidayHours), 0).toFixed(2) }
async function download(source: Promise<Blob>, fileName: string) { const blob = await source; const url = URL.createObjectURL(blob); const a = document.createElement('a'); a.href = url; a.download = fileName; document.body.appendChild(a); a.click(); a.remove(); URL.revokeObjectURL(url) }
