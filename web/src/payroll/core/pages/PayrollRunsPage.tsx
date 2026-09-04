import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { payrollCoreApi } from '../api/api'

export function PayrollRunsPage() {
  const queryClient = useQueryClient()
  const periods = useQuery({ queryKey: ['payroll', 'periods'], queryFn: payrollCoreApi.periods })
  const runs = useQuery({ queryKey: ['payroll', 'runs'], queryFn: payrollCoreApi.runs })
  const generate = useMutation({ mutationFn: payrollCoreApi.generateRun, onSuccess: async () => { await Promise.all([queryClient.invalidateQueries({ queryKey: ['payroll', 'runs'] }), queryClient.invalidateQueries({ queryKey: ['payroll', 'periods'] })]) } })
  const openPeriods = (periods.data ?? []).filter((period) => period.status === 'OPEN')

  return <section className="mx-auto max-w-7xl space-y-6"><header><h1 className="text-2xl font-semibold text-gray-900">Payroll Runs</h1><p className="mt-1 text-sm text-gray-500">Generate Payroll from persisted Shift Hours Calculation results.</p></header>
    {openPeriods.length > 0 && <div className="rounded-xl border border-gray-200 bg-white p-6"><h2 className="font-semibold">Open periods</h2><div className="mt-4 flex flex-wrap gap-2">{openPeriods.map((period) => <button key={period.id} onClick={() => generate.mutate(period.id)} className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-semibold hover:bg-gray-50">Generate {period.startDate} — {period.endDate}</button>)}</div>{generate.isError && <p className="mt-3 text-sm text-red-600">{generate.error instanceof Error ? generate.error.message : 'Unable to generate Payroll.'}</p>}</div>}
    <div className="overflow-hidden rounded-xl border border-gray-200 bg-white"><table className="w-full text-left text-sm"><thead className="bg-gray-50"><tr><th className="px-5 py-3">Period</th><th>Status</th><th>Employees</th><th>Regular</th><th>OT</th><th>DBL</th><th>Gross</th></tr></thead><tbody>{(runs.data ?? []).map((run) => <tr key={run.id} className="border-t border-gray-100"><td className="px-5 py-4"><Link className="font-semibold text-gray-900 hover:underline" to={`/payroll/runs/${run.id}`}>{run.startDate} — {run.endDate}</Link></td><td>{run.status}</td><td>{run.employeeCount}</td><td>{run.regularHours}</td><td>{run.overtimeHours}</td><td>{run.doubleTimeHours}</td><td>${run.grossPay}</td></tr>)}</tbody></table></div>
  </section>
}
