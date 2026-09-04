import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { payrollCoreApi }  from '../api/api'

export function PayrollRunDetailPage() {
    const { runId = '' } = useParams()
    const queryClient = useQueryClient()
    const run = useQuery({ queryKey: ['payroll', 'run', runId], queryFn: () => payrollCoreApi.run(runId), enabled: Boolean(runId) })
    const action = useMutation({ mutationFn: (kind: 'review' | 'finalize' | 'void') => kind === 'review' ? payrollCoreApi.review(runId) : kind === 'finalize' ? payrollCoreApi.finalize(runId) : payrollCoreApi.voidRun(runId), onSuccess: async () => { await Promise.all([queryClient.invalidateQueries({ queryKey: ['payroll', 'run', runId] }), queryClient.invalidateQueries({ queryKey: ['payroll', 'runs'] })]) } })
    if (run.isLoading) return <p className="p-8 text-sm text-gray-500">Loading Payroll Run...</p>
    if (!run.data) return <p className="p-8 text-sm text-red-600">Unable to load Payroll Run.</p>
    const detail = run.data
    return <section className="mx-auto max-w-7xl space-y-6"><div><Link to="/payroll/runs" className="text-sm font-semibold text-gray-600">← Payroll Runs</Link><div className="mt-4 flex items-start justify-between gap-4"><div><h1 className="text-2xl font-semibold">{detail.run.startDate} — {detail.run.endDate}</h1><p className="mt-1 text-sm text-gray-500">Status: {detail.run.status} · Pay date {detail.run.payDate}</p></div><div className="flex flex-wrap gap-2"><button onClick={() => void download(payrollCoreApi.exportCsv(runId), `payroll-${detail.run.startDate}-${detail.run.endDate}.csv`)} className="rounded-lg border px-3 py-2 text-sm font-semibold">CSV</button><button onClick={() => void download(payrollCoreApi.registerPdf(runId), `payroll-register-${detail.run.startDate}-${detail.run.endDate}.pdf`)} className="rounded-lg border px-3 py-2 text-sm font-semibold">Register PDF</button>{detail.run.status === 'DRAFT' && <button onClick={() => action.mutate('review')} className="rounded-lg border px-3 py-2 text-sm font-semibold">Move to Review</button>}{['DRAFT', 'REVIEW'].includes(detail.run.status) && <button onClick={() => action.mutate('finalize')} className="rounded-lg bg-gray-900 px-3 py-2 text-sm font-semibold text-white">Finalize</button>}{detail.run.status !== 'VOID' && <button onClick={() => action.mutate('void')} className="rounded-lg border border-red-300 px-3 py-2 text-sm font-semibold text-red-700">Void</button>}</div></div></div>
        <div className="grid gap-4 sm:grid-cols-5">{[['Regular', detail.run.regularHours], ['OT', detail.run.overtimeHours], ['Double Time', detail.run.doubleTimeHours], ['Holiday', detail.run.holidayHours], ['Gross', `$${detail.run.grossPay}`]].map(([label, value]) => <div key={label} className="rounded-xl border bg-white p-4"><p className="text-xs font-medium uppercase text-gray-500">{label}</p><p className="mt-2 text-xl font-semibold">{value}</p></div>)}</div>
        <div className="space-y-4">{detail.employees.map((employee) => <div key={employee.id} className="rounded-xl border bg-white p-5"><div className="flex justify-between"><div><h2 className="font-semibold">{employee.employeeName}</h2><p className="text-sm text-gray-500">{employee.employeeNumber} · ${employee.hourlyRate ?? '—'}/hr</p></div><p className="text-lg font-semibold">${employee.grossPay}</p></div><div className="mt-4 grid grid-cols-2 gap-3 text-sm md:grid-cols-4"><Metric label="Regular" value={`${employee.regularHours} h / $${employee.regularAmount}`} /><Metric label="OT" value={`${employee.overtimeHours} h / $${employee.overtimeAmount}`} /><Metric label="Double Time" value={`${employee.doubleTimeHours} h / $${employee.doubleTimeAmount}`} /><Metric label="Holiday" value={`${employee.holidayHours} h / $${employee.holidayAmount}`} /></div><details className="mt-4"><summary className="cursor-pointer text-sm font-semibold text-gray-700">Hour sources ({employee.sources.length})</summary><div className="mt-2 space-y-2 text-xs text-gray-600">{employee.sources.map((source) => <div key={source.periodId} className="rounded-lg bg-gray-50 p-3">Shift {source.shiftId} · {source.periodStartUtc} · R {source.regularHours} / OT {source.overtimeHours} / DBL {source.doubleTimeHours}</div>)}</div></details></div>)}</div>
    </section>
}
function Metric({ label, value }: { label: string; value: string }) { return <div className="rounded-lg bg-gray-50 p-3"><p className="text-xs text-gray-500">{label}</p><p className="mt-1 font-semibold">{value}</p></div> }

async function download(source: Promise<Blob>, fileName: string) {
    const blob = await source
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = fileName
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    URL.revokeObjectURL(url)
}
