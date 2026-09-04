import { DatePicker } from '@/components/ui/DatePicker'
import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { payrollCoreApi } from '../api/api'

export function EmployeePayRatesPage() {
    const { employeeId = '' } = useParams()
    const queryClient = useQueryClient()
    const rates = useQuery({ queryKey: ['payroll', 'rates', employeeId], queryFn: () => payrollCoreApi.payRates(employeeId), enabled: Boolean(employeeId) })
    const [form, setForm] = useState({ effectiveFrom: '', effectiveTo: '', hourlyRate: '' })
    const create = useMutation({ mutationFn: () => payrollCoreApi.createPayRate({ employeeId, effectiveFrom: form.effectiveFrom, effectiveTo: form.effectiveTo || undefined, payType: 'HOURLY', hourlyRate: form.hourlyRate }), onSuccess: async () => { setForm({ effectiveFrom: '', effectiveTo: '', hourlyRate: '' }); await queryClient.invalidateQueries({ queryKey: ['payroll', 'rates', employeeId] }) } })
    return <section className="mx-auto max-w-4xl space-y-6"><Link to={`/employees/${employeeId}`} className="text-sm font-semibold text-gray-600">← Employee</Link><header><h1 className="text-2xl font-semibold">Pay Rate History</h1><p className="mt-1 text-sm text-gray-500">Effective-dated compensation used by Payroll snapshots.</p></header><div className="rounded-xl border bg-white p-5"><div className="grid gap-3 sm:grid-cols-3"><DatePicker value={form.effectiveFrom} onChange={(value) => setForm({ ...form, effectiveFrom: value })} /><DatePicker value={form.effectiveTo} onChange={(value) => setForm({ ...form, effectiveTo: value })} /><input placeholder="Hourly rate" className="rounded-lg border px-3 py-2" value={form.hourlyRate} onChange={(e) => setForm({ ...form, hourlyRate: e.target.value })} /></div><button onClick={() => create.mutate()} disabled={!form.effectiveFrom || !form.hourlyRate} className="mt-3 rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">Add pay rate</button></div><div className="overflow-hidden rounded-xl border bg-white"><table className="w-full text-left text-sm"><thead className="bg-gray-50"><tr><th className="px-5 py-3">Effective</th><th>Type</th><th>Rate</th></tr></thead><tbody>{(rates.data ?? []).map((rate) => <tr key={rate.id} className="border-t"><td className="px-5 py-4">{rate.effectiveFrom} — {rate.effectiveTo ?? 'Present'}</td><td>{rate.payType}</td><td>{rate.hourlyRate ? `$${rate.hourlyRate}/hr` : rate.salaryAmount ? `$${rate.salaryAmount}` : '—'}</td></tr>)}</tbody></table></div></section>
}
