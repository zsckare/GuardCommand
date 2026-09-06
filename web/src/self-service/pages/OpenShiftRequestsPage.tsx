import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { useAuth } from '@/auth/hooks/useAuth'
import { useFeedback } from '@/components/ui/FeedbackProvider'

import { selfServiceApi } from '../api/api'
import type { OpenShiftRequest, ShiftEligibility } from '../types'

type Filter = 'ACTION_REQUIRED' | 'COMPLETED' | 'ALL'
type Decision = { request: OpenShiftRequest; action: 'approve' | 'reject' } | null

/** Administrative Open Shift queue with live Eligibility Engine results. */
export function OpenShiftRequestsPage() {
    const queryClient = useQueryClient()
    const { hasPermission } = useAuth()
    const { notify } = useFeedback()
    const canDecide = hasPermission('schedule.open_shift.approve')
    const [filter, setFilter] = useState<Filter>('ACTION_REQUIRED')
    const [search, setSearch] = useState('')
    const [decision, setDecision] = useState<Decision>(null)
    const [note, setNote] = useState('')

    const query = useQuery({ queryKey: ['self-service', 'open-shift-requests'], queryFn: selfServiceApi.openShiftRequests })
    const decide = useMutation({
        mutationFn: ({ id, action, note }: { id: string; action: 'approve' | 'reject'; note: string }) =>
            action === 'approve' ? selfServiceApi.approveOpenShift(id, note) : selfServiceApi.rejectOpenShift(id, note),
        onSuccess: async (_request, variables) => {
            notify({ tone: 'success', title: variables.action === 'approve' ? 'Open Shift assigned' : 'Request rejected', message: variables.action === 'approve' ? 'The employee was assigned after eligibility revalidation.' : 'The Open Shift request was rejected.' })
            setDecision(null); setNote('')
            await queryClient.invalidateQueries({ queryKey: ['self-service', 'open-shift-requests'] })
        },
    })

    const requests = query.data ?? []
    const groups = useMemo(() => groupByShift(requests), [requests])
    const needle = search.trim().toLowerCase()
    const visible = useMemo(() => groups.map((group) => ({ ...group, requests: group.requests.filter((request) => {
        const filterOk = filter === 'ALL' || (filter === 'ACTION_REQUIRED' && request.status === 'REQUESTED') || (filter === 'COMPLETED' && request.status !== 'REQUESTED')
        const searchOk = !needle || [request.employeeName, request.clientName, request.locationName, request.siteName, request.status].filter(Boolean).some((value) => value!.toLowerCase().includes(needle))
        return filterOk && searchOk
    }) })).filter((group) => group.requests.length > 0), [groups, filter, needle])
    const pending = requests.filter((request) => request.status === 'REQUESTED')
    const blocked = pending.filter((request) => request.currentEligibility?.eligible === false)

    return <section className="mx-auto max-w-7xl space-y-6">
        <header className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between"><div><h1 className="text-2xl font-semibold text-gray-950">Open Shift Requests</h1><p className="mt-1 max-w-3xl text-sm text-gray-500">Compare requests using current availability, conflicts, credentials and projected weekly hours before assigning a Shift.</p></div><button type="button" onClick={() => query.refetch()} disabled={query.isFetching} className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 disabled:opacity-50">{query.isFetching ? 'Refreshing...' : 'Refresh'}</button></header>
        <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4"><Metric label="Pending requests" value={pending.length}/><Metric label="Open Shifts" value={groups.filter((group) => group.requests.some((request) => request.status === 'REQUESTED')).length}/><Metric label="Blocked now" value={blocked.length} danger={blocked.length > 0}/><Metric label="Completed" value={requests.length - pending.length}/></div>
        <div className="flex flex-col gap-3 rounded-xl border border-gray-200 bg-white p-4 lg:flex-row lg:items-center lg:justify-between"><div className="flex flex-wrap gap-2"><FilterButton active={filter === 'ACTION_REQUIRED'} onClick={() => setFilter('ACTION_REQUIRED')}>Action Required</FilterButton><FilterButton active={filter === 'COMPLETED'} onClick={() => setFilter('COMPLETED')}>Completed</FilterButton><FilterButton active={filter === 'ALL'} onClick={() => setFilter('ALL')}>All</FilterButton></div><input type="search" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search employee, client, location..." className="h-10 w-full rounded-lg border border-gray-300 px-3 text-sm lg:max-w-sm"/></div>
        {query.isLoading && <Message>Loading Open Shift requests...</Message>}
        {query.isError && <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">Unable to load Open Shift requests.</div>}
        {!query.isLoading && !query.isError && visible.length === 0 && <Message>No Open Shift requests match this view.</Message>}
        <div className="space-y-5">{visible.map((group) => <ShiftGroup key={group.shiftId} requests={group.requests} canDecide={canDecide} disabled={decide.isPending} onDecision={(request, action) => { setDecision({ request, action }); setNote(''); decide.reset() }}/>)}</div>
        {decision && <DecisionDialog decision={decision} note={note} pending={decide.isPending} error={decide.isError} onNoteChange={setNote} onClose={() => { if (decide.isPending) return; setDecision(null); setNote(''); decide.reset() }} onSubmit={() => decide.mutate({ id: decision.request.id, action: decision.action, note: note.trim() })}/>} 
    </section>
}

function ShiftGroup({ requests, canDecide, disabled, onDecision }: { requests: OpenShiftRequest[]; canDecide: boolean; disabled: boolean; onDecision: (request: OpenShiftRequest, action: 'approve' | 'reject') => void }) {
    const first = requests[0]
    return <article className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-sm"><div className="flex flex-col gap-3 border-b border-gray-200 bg-gray-50 px-5 py-4 sm:flex-row sm:items-center sm:justify-between"><div><p className="font-semibold text-gray-950">{formatDate(first.startLocalDateTime)} · {formatTime(first.startLocalDateTime)} – {formatTime(first.endLocalDateTime)}</p><p className="mt-1 text-sm text-gray-700">{first.clientName} · {first.locationName}{first.siteName ? ` · ${first.siteName}` : ''}</p>{first.locationTimezone && <p className="mt-1 text-xs text-gray-400">Shift local time · {first.locationTimezone}</p>}</div><p className="text-sm font-semibold text-gray-700">{requests.length} request{requests.length === 1 ? '' : 's'}</p></div><div className="divide-y divide-gray-100">{requests.map((request) => <div key={request.id} className="grid gap-4 px-5 py-4 xl:grid-cols-[220px_minmax(0,1fr)_auto] xl:items-center"><div><p className="font-semibold text-gray-950">{request.employeeName}</p><p className="mt-1 text-xs text-gray-500">Requested {formatInstant(request.requestedAt)}</p><div className="mt-2"><Status status={request.status}/></div></div>{request.status === 'REQUESTED' ? <Eligibility eligibility={request.currentEligibility}/> : <div className="rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-sm text-gray-700">{request.decisionNote?.trim() || 'No decision note.'}{(request.decidedByEmployeeName || request.decidedAt) && <p className="mt-1 text-xs text-gray-500">{request.decidedByEmployeeName ?? 'Supervisor'}{request.decidedAt ? ` · ${formatInstant(request.decidedAt)}` : ''}</p>}</div>}{request.status === 'REQUESTED' && (canDecide ? <div className="flex gap-2"><button type="button" onClick={() => onDecision(request, 'reject')} disabled={disabled} className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-semibold text-gray-700 disabled:opacity-50">Reject</button><button type="button" onClick={() => onDecision(request, 'approve')} disabled={disabled || request.currentEligibility?.eligible === false} className="rounded-lg bg-gray-900 px-3 py-2 text-sm font-semibold text-white disabled:opacity-50">Review & Assign</button></div> : <p className="text-xs text-gray-500">Approval permission required.</p>)}</div>)}</div></article>
}

function Eligibility({ eligibility }: { eligibility?: ShiftEligibility | null }) {
    if (!eligibility) return <div className="rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-xs text-gray-600">Eligibility will be revalidated before assignment.</div>
    const blockers = eligibility.reasons.filter((reason) => reason.blocking); const warnings = eligibility.reasons.filter((reason) => !reason.blocking)
    return <div className={eligibility.eligible ? 'rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2' : 'rounded-lg border border-red-200 bg-red-50 px-3 py-2'}><p className={eligibility.eligible ? 'text-xs font-semibold text-emerald-800' : 'text-xs font-semibold text-red-800'}>{eligibility.eligible ? 'Eligible now' : 'Blocked'}</p>{eligibility.projectedWeeklyHours && <p className="mt-1 text-xs text-gray-700">Projected weekly hours: <strong>{eligibility.projectedWeeklyHours}</strong></p>}{blockers.map((reason) => <p key={reason.code} className="mt-1 text-xs text-red-700">• {reason.message}</p>)}{warnings.map((reason) => <p key={reason.code} className="mt-1 text-xs text-amber-700">⚠ {reason.message}</p>)}</div>
}

function DecisionDialog({ decision, note, pending, error, onNoteChange, onClose, onSubmit }: { decision: Exclude<Decision, null>; note: string; pending: boolean; error: boolean; onNoteChange: (value: string) => void; onClose: () => void; onSubmit: () => void }) {
    const approving = decision.action === 'approve'; const eligibility = decision.request.currentEligibility
    return <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"><div className="w-full max-w-xl rounded-2xl bg-white shadow-xl"><div className="border-b border-gray-200 px-5 py-4"><h2 className="text-lg font-semibold text-gray-950">{approving ? 'Assign Open Shift?' : 'Reject Open Shift Request?'}</h2><p className="mt-1 text-sm text-gray-500">{decision.request.employeeName}</p></div><div className="space-y-4 px-5 py-5"><div className="rounded-xl bg-gray-50 p-4 text-sm"><p className="font-semibold">{formatDate(decision.request.startLocalDateTime)} · {formatTime(decision.request.startLocalDateTime)} – {formatTime(decision.request.endLocalDateTime)}</p><p className="mt-1 text-gray-600">{decision.request.clientName} · {decision.request.locationName}{decision.request.siteName ? ` · ${decision.request.siteName}` : ''}</p></div>{approving && <Eligibility eligibility={eligibility}/>}<textarea value={note} onChange={(event) => onNoteChange(event.target.value)} maxLength={500} rows={4} placeholder="Supervisor note" className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm"/>{error && <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">The request changed or eligibility is no longer valid. Refresh and review again.</p>}</div><div className="flex justify-end gap-2 border-t border-gray-200 px-5 py-4"><button type="button" onClick={onClose} disabled={pending} className="rounded-lg border px-4 py-2 text-sm font-semibold">Cancel</button><button type="button" onClick={onSubmit} disabled={pending || (approving && eligibility?.eligible === false)} className={approving ? 'rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50' : 'rounded-lg bg-red-600 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50'}>{pending ? 'Saving...' : approving ? 'Assign Shift' : 'Reject Request'}</button></div></div></div>
}

function groupByShift(requests: OpenShiftRequest[]) { const map = new Map<string, OpenShiftRequest[]>(); requests.forEach((r) => map.set(r.shiftId, [...(map.get(r.shiftId) ?? []), r])); return Array.from(map.entries()).map(([shiftId, rows]) => ({ shiftId, requests: rows.sort((a, b) => { const ae = a.currentEligibility?.eligible ? 1 : 0; const be = b.currentEligibility?.eligible ? 1 : 0; if (ae !== be) return be - ae; return Number(a.currentEligibility?.projectedWeeklyHours ?? Number.MAX_SAFE_INTEGER) - Number(b.currentEligibility?.projectedWeeklyHours ?? Number.MAX_SAFE_INTEGER) }) })).sort((a, b) => a.requests[0].startLocalDateTime.localeCompare(b.requests[0].startLocalDateTime)) }
function Metric({ label, value, danger = false }: { label: string; value: number; danger?: boolean }) { return <div className={danger ? 'rounded-xl border border-red-200 bg-red-50 p-4' : 'rounded-xl border border-gray-200 bg-white p-4'}><p className="text-xs font-semibold uppercase tracking-wide text-gray-500">{label}</p><p className="mt-2 text-3xl font-semibold text-gray-950">{value}</p></div> }
function FilterButton({ active, onClick, children }: { active: boolean; onClick: () => void; children: string }) { return <button type="button" onClick={onClick} className={active ? 'rounded-full bg-gray-900 px-3 py-1.5 text-sm font-semibold text-white' : 'rounded-full border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-600'}>{children}</button> }
function Message({ children }: { children: string }) { return <div className="rounded-xl border border-gray-200 bg-white p-8 text-center text-sm text-gray-500">{children}</div> }
function Status({ status }: { status: string }) { const cls = status === 'APPROVED' ? 'bg-emerald-50 text-emerald-700' : status === 'REJECTED' ? 'bg-red-50 text-red-700' : status === 'REQUESTED' ? 'bg-amber-50 text-amber-800' : 'bg-gray-100 text-gray-600'; return <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${cls}`}>{status}</span> }
function localDate(value: string) { const [d, t='00:00:00'] = value.split('T'); const [y,m,day]=d.split('-').map(Number); const [h=0,min=0,sec=0]=t.split(':').map(Number); return new Date(y,m-1,day,h,min,sec) }
function formatDate(value: string) { return localDate(value).toLocaleDateString('en-US',{weekday:'short',month:'short',day:'numeric',year:'numeric'}) }
function formatTime(value: string) { return localDate(value).toLocaleTimeString('en-US',{hour:'numeric',minute:'2-digit'}) }
function formatInstant(value: string) { const d=new Date(value); return Number.isNaN(d.getTime()) ? value : d.toLocaleString('en-US',{month:'short',day:'numeric',year:'numeric',hour:'numeric',minute:'2-digit'}) }
