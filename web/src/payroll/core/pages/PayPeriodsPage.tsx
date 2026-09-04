import { DatePicker } from '@/components/ui/DatePicker'
import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { payrollCoreApi } from '../api/api'

export function PayPeriodsPage() {
  const queryClient = useQueryClient()
  const periods = useQuery({ queryKey: ['payroll', 'periods'], queryFn: payrollCoreApi.periods })
  const [form, setForm] = useState({ startDate: '', endDate: '', payDate: '', frequency: 'WEEKLY' })
  const create = useMutation({
    mutationFn: () => payrollCoreApi.createPeriod(form),
    onSuccess: async () => {
      setForm({ startDate: '', endDate: '', payDate: '', frequency: 'WEEKLY' })
      await queryClient.invalidateQueries({ queryKey: ['payroll', 'periods'] })
    },
  })

  return <section className="mx-auto max-w-6xl space-y-6">
    <header><h1 className="text-2xl font-semibold text-gray-900">Pay Periods</h1><p className="mt-1 text-sm text-gray-500">Define auditable Payroll periods before generating Payroll Runs.</p></header>
    <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
      <div className="grid gap-4 md:grid-cols-4">
        <DateField label="Start date" value={form.startDate} onChange={(value) => setForm({ ...form, startDate: value })} />
        <DateField label="End date" value={form.endDate} onChange={(value) => setForm({ ...form, endDate: value })} />
        <DateField label="Pay date" value={form.payDate} onChange={(value) => setForm({ ...form, payDate: value })} />
        <label className="text-sm font-medium text-gray-700">Frequency<select className="mt-1 h-10 w-full rounded-lg border border-gray-300 px-3" value={form.frequency} onChange={(e) => setForm({ ...form, frequency: e.target.value })}><option>WEEKLY</option><option>BIWEEKLY</option><option>SEMIMONTHLY</option><option>MONTHLY</option></select></label>
      </div>
      <button disabled={!form.startDate || !form.endDate || !form.payDate || create.isPending} onClick={() => create.mutate()} className="mt-4 rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">Create period</button>
      {create.isError && <p className="mt-3 text-sm text-red-600">{create.error instanceof Error ? create.error.message : 'Unable to create period.'}</p>}
    </div>
    <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs"><table className="w-full text-left text-sm"><thead className="bg-gray-50 text-gray-600"><tr><th className="px-5 py-3">Period</th><th>Pay date</th><th>Frequency</th><th>Status</th></tr></thead><tbody>{(periods.data ?? []).map((period) => <tr key={period.id} className="border-t border-gray-100"><td className="px-5 py-4 font-medium">{period.startDate} — {period.endDate}</td><td>{period.payDate}</td><td>{period.frequency}</td><td>{period.status}</td></tr>)}</tbody></table>{periods.isLoading && <p className="p-6 text-sm text-gray-500">Loading pay periods...</p>}</div>
  </section>
}

function DateField({
  label,
  value,
  onChange,
}: {
  label: string
  value: string
  onChange: (value: string) => void
}) {
  return (
    <label className="text-sm font-medium text-gray-700">
      {label}
      <div className="mt-1">
        <DatePicker value={value} onChange={onChange} />
      </div>
    </label>
  )
}
