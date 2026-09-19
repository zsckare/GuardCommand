import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { payrollCoreApi } from '../api/api'

export function EmployeePayrollHistoryPanel({ employeeId }: { employeeId: string }) {
    const history = useQuery({ queryKey: ['payroll', 'employee-history', employeeId], queryFn: () => payrollCoreApi.employeeHistory(employeeId), enabled: Boolean(employeeId) })
    return <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
        <div className="border-b border-gray-200 px-6 py-5"><h2 className="text-base font-semibold text-gray-900">Payroll History</h2><p className="mt-1 text-sm text-gray-500">Finalized and historical Payroll earnings for this employee.</p></div>
        {history.isLoading && <p className="p-6 text-sm text-gray-500">Loading Payroll history...</p>}
        {history.isError && <p className="m-6 rounded-lg bg-red-50 p-3 text-sm text-red-700">Unable to load Payroll history.</p>}
        {history.data && history.data.length === 0 && <p className="p-6 text-sm text-gray-500">No Payroll history is available for this employee.</p>}
        {history.data && history.data.length > 0 && <div className="overflow-x-auto"><table className="w-full min-w-[850px] text-left text-sm"><thead className="bg-gray-50 text-xs font-semibold uppercase text-gray-500"><tr><th className="px-5 py-3">Period</th><th className="px-3 py-3">Status</th><th className="px-3 py-3">REG / OT / DBL / HOL</th><th className="px-3 py-3">Adjustments</th><th className="px-5 py-3 text-right">Gross</th></tr></thead><tbody>{history.data.map(item => <tr key={item.runId} className="border-t"><td className="px-5 py-4"><Link to={`/payroll/runs/${item.runId}`} className="font-semibold text-gray-900 hover:underline">{item.startDate} — {item.endDate}</Link><p className="mt-1 text-xs text-gray-500">Pay date {item.payDate}</p></td><td className="px-3 py-4">{item.runStatus}</td><td className="px-3 py-4">{item.regularHours} / {item.overtimeHours} / {item.doubleTimeHours} / {item.holidayHours}</td><td className="px-3 py-4">{money(item.otherEarnings)}</td><td className="px-5 py-4 text-right font-semibold">{money(item.grossPay)}</td></tr>)}</tbody></table></div>}
    </div>
}
function money(value: string) { const n = Number(value); return Number.isFinite(n) ? n.toLocaleString(undefined, { style: 'currency', currency: 'USD' }) : `$${value}` }
