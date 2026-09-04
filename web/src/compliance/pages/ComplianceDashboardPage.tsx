import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { complianceApi }  from '../api/api'

export function ComplianceDashboardPage() {
  const query = useQuery({ queryKey: ['compliance', 'dashboard'], queryFn: complianceApi.dashboard })
  const data = query.data
  return <section className="mx-auto max-w-7xl space-y-6"><div className="flex flex-wrap items-end justify-between gap-4"><div><h1 className="text-2xl font-semibold text-gray-900">Compliance</h1><p className="mt-1 text-sm text-gray-500">Credentials, expirations and assignment readiness.</p></div><Link to="/compliance/credential-types" className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-semibold">Credential Types</Link></div>
    <div className="grid gap-4 sm:grid-cols-4">{[['Expired',data?.expiredCount ?? 0],['Expiring ≤7d',data?.expiring7DaysCount ?? 0],['Expiring ≤30d',data?.expiring30DaysCount ?? 0],['Expiring ≤90d',data?.expiring90DaysCount ?? 0]].map(([label,value]) => <div key={label} className="rounded-xl border bg-white p-5"><p className="text-sm text-gray-500">{label}</p><p className="mt-2 text-3xl font-semibold">{value}</p></div>)}</div>
    <div className="overflow-hidden rounded-xl border bg-white"><table className="w-full text-left text-sm"><thead className="bg-gray-50"><tr><th className="px-5 py-3">Employee</th><th>Credential</th><th>Issue</th><th>Expiration</th></tr></thead><tbody>{(data?.issues ?? []).map((issue, index) => <tr key={`${issue.employeeId}-${issue.credentialTypeId}-${index}`} className="border-t"><td className="px-5 py-4"><Link className="font-semibold hover:underline" to={`/employees/${issue.employeeId}/credentials`}>{issue.employeeName}</Link></td><td>{issue.credentialTypeName}</td><td>{issue.issue}</td><td>{issue.expirationDate ?? '—'}</td></tr>)}</tbody></table>{query.isLoading && <p className="p-6 text-sm text-gray-500">Loading compliance...</p>}</div>
  </section>
}
