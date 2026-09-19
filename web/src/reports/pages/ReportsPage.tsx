import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { DatePicker } from '@/components/ui/DatePicker'
import { reportsApi } from '../api/reportsApi'

type Kind = 'operations' | 'labor' | 'billing' | 'hr'
const config = {
    operations: { title: 'Operations Reports', description: 'Shift coverage, attendance, incidents and patrol execution.' },
    labor: { title: 'Labor & Payroll Reports', description: 'Persisted Regular, OT, Double Time and Holiday hours by employee.' },
    billing: { title: 'Billing & Financial Reports', description: 'Invoice volume and finalized revenue by client.' },
    hr: { title: 'Compliance & HR Reports', description: 'Credential and training health across the workforce.' },
} as const
function iso(d: Date) { return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}` }
function Card({ label, value }: { label: string; value: string | number }) { return <div className="rounded-xl border border-gray-200 bg-white p-4"><div className="text-xs font-medium uppercase tracking-wide text-gray-500">{label}</div><div className="mt-2 text-2xl font-semibold text-gray-950">{value}</div></div> }
export function ReportsPage({ kind }: { kind: Kind }) {
    const defaults = useMemo(() => { const to = new Date(), from = new Date(to); from.setDate(from.getDate() - 30); return { from: iso(from), to: iso(to) } }, [])
    const [from, setFrom] = useState(defaults.from); const [to, setTo] = useState(defaults.to)
    const query = useQuery({ queryKey: ['reports', kind, from, to], queryFn: () => reportsApi[kind](from, to) as Promise<any>, enabled: Boolean(from && to && from <= to) })
    const d: any = query.data
    return <section className="mx-auto max-w-7xl space-y-6">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between"><div><h1 className="text-2xl font-semibold text-gray-950">{config[kind].title}</h1><p className="mt-1 text-sm text-gray-500">{config[kind].description}</p></div><div className="grid gap-2 sm:grid-cols-2"><DatePicker value={from} max={to} onChange={setFrom} ariaLabel="Report start date" /><DatePicker value={to} min={from} onChange={setTo} ariaLabel="Report end date" /></div></div>
        {query.isLoading && <div className="rounded-xl border border-gray-200 bg-white p-8 text-sm text-gray-500">Loading report…</div>}
        {query.isError && <div className="rounded-xl border border-red-200 bg-white p-8 text-sm text-red-700">Unable to load this report.</div>}
        {d && <>{kind === 'operations' && <><div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-6"><Card label="Scheduled" value={d.scheduledShifts} /><Card label="Open" value={d.openShifts} /><Card label="Clocked" value={d.clockedShifts} /><Card label="Incidents" value={d.incidents} /><Card label="Patrols" value={d.patrols} /><Card label="Completed" value={d.completedPatrols} /></div><Table headers={['Client', 'Location', 'Scheduled', 'Open', 'Clocked', 'Incidents', 'Patrols', 'Completed']} rows={d.rows.map((r: any) => [r.clientName, r.locationName, r.scheduledShifts, r.openShifts, r.clockedShifts, r.incidents, r.patrols, r.completedPatrols])} /></>}
            {kind === 'labor' && <><div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5"><Card label="Regular" value={d.regularHours} /><Card label="OT" value={d.overtimeHours} /><Card label="Double Time" value={d.doubleTimeHours} /><Card label="Holiday" value={d.holidayHours} /><Card label="Total" value={d.totalHours} /></div><Table headers={['Employee', 'Regular', 'OT', 'Double Time', 'Holiday', 'Total']} rows={d.rows.map((r: any) => [r.employeeName, r.regularHours, r.overtimeHours, r.doubleTimeHours, r.holidayHours, r.totalHours])} /></>}
            {kind === 'billing' && <><div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3"><Card label="Invoices" value={d.invoiceCount} /><Card label="Finalized" value={d.finalizedInvoices} /><Card label="Finalized Revenue" value={`$${d.revenue}`} /></div><Table headers={['Client', 'Invoices', 'Finalized', 'Revenue']} rows={d.rows.map((r: any) => [r.clientName, r.invoiceCount, r.finalizedInvoices, `$${r.revenue}`])} /></>}
            {kind === 'hr' && <><div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-6"><Card label="Credentials Active" value={d.credentialsActive} /><Card label="Expiring 30d" value={d.credentialsExpiring} /><Card label="Expired" value={d.credentialsExpired} /><Card label="Training Current" value={d.trainingCompleted} /><Card label="Training Overdue" value={d.trainingOverdue} /><Card label="Training Expired" value={d.trainingExpired} /></div><Table headers={['Employee', 'Credentials', 'Expiring', 'Expired', 'Training Current', 'Overdue', 'Training Expired']} rows={d.rows.map((r: any) => [r.employeeName, r.credentialsActive, r.credentialsExpiring, r.credentialsExpired, r.trainingCompleted, r.trainingOverdue, r.trainingExpired])} /></>}</>}
    </section>
}
function Table({ headers, rows }: { headers: string[]; rows: (string | number)[][] }) { return <div className="overflow-x-auto rounded-xl border border-gray-200 bg-white"><table className="min-w-full text-sm"><thead className="border-b border-gray-200 bg-gray-50"><tr>{headers.map(h => <th key={h} className="px-4 py-3 text-left font-medium text-gray-600">{h}</th>)}</tr></thead><tbody className="divide-y divide-gray-100">{rows.map((r, i) => <tr key={i}>{r.map((v, j) => <td key={j} className="px-4 py-3 text-gray-700">{v}</td>)}</tr>)}{rows.length === 0 && <tr><td colSpan={headers.length} className="px-4 py-10 text-center text-gray-500">No data for this period.</td></tr>}</tbody></table></div> }
