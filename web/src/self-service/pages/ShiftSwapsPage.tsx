import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { selfServiceApi } from '../api/api';


export function ShiftSwapsPage() {
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['self-service','swaps'], queryFn: selfServiceApi.swaps })
  const decide = useMutation({ mutationFn: ({ id, action }: { id: string; action: 'approve'|'reject' }) => action === 'approve' ? selfServiceApi.approveSwap(id) : selfServiceApi.rejectSwap(id), onSuccess: async () => { await queryClient.invalidateQueries({ queryKey: ['self-service','swaps'] }) } })
  return <section className="mx-auto max-w-6xl space-y-6"><header><h1 className="text-2xl font-semibold">Shift Swaps</h1><p className="mt-1 text-sm text-gray-500">Employee-to-employee swaps requiring supervisor approval.</p></header><div className="overflow-hidden rounded-xl border bg-white"><table className="w-full text-left text-sm"><thead className="bg-gray-50"><tr><th className="px-5 py-3">Requester</th><th>Shift</th><th>Accepted by</th><th>Status</th><th></th></tr></thead><tbody>{(query.data ?? []).map((swap) => <tr key={swap.id} className="border-t"><td className="px-5 py-4 font-semibold">{swap.requestedByEmployeeName}</td><td className="font-mono text-xs">{swap.shiftId}</td><td className="font-mono text-xs">{swap.acceptedByEmployeeId ?? '—'}</td><td>{swap.status}</td><td className="pr-5 text-right">{swap.status === 'ACCEPTED' && <div className="flex justify-end gap-2"><button onClick={() => decide.mutate({ id: swap.id, action: 'reject' })} className="rounded-lg border px-3 py-1.5 font-semibold">Reject</button><button onClick={() => decide.mutate({ id: swap.id, action: 'approve' })} className="rounded-lg bg-gray-900 px-3 py-1.5 font-semibold text-white">Approve</button></div>}</td></tr>)}</tbody></table></div></section>
}
