import { useMemo, useState, type ReactNode } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'

import { ApiError } from '../../../api/apiError'
import { useAuth } from '../../../auth/hooks/useAuth'
import { useBranches } from '../../../branches/hooks/useBranches'
import { DatePicker } from '../../../components/ui/DatePicker'
import {
    getTimekeepingDashboard,
    lockTimekeepingPeriod,
} from '../api/timekeepingApi'

export function TimeAttendanceDashboardPage() {
    const navigate = useNavigate()
    const queryClient = useQueryClient()
    const { hasPermission } = useAuth()
    const canLock = hasPermission('payroll.timekeeping.lock')
    const week = useMemo(() => getCurrentWeek(), [])
    const [from, setFrom] = useState(week.from)
    const [to, setTo] = useState(week.to)
    const [branchId, setBranchId] = useState('')
    const [lockReason, setLockReason] = useState('')
    const [message, setMessage] = useState<string | null>(null)
    const branchesQuery = useBranches()

    const dashboardQuery = useQuery({
        queryKey: ['payroll', 'timekeeping', 'dashboard', from, to, branchId || null],
        queryFn: () => getTimekeepingDashboard({ from, to, branchId: branchId || undefined }),
        enabled: Boolean(from && to),
    })

    const lockMutation = useMutation({
        mutationFn: () => lockTimekeepingPeriod({
            from,
            to,
            branchId: branchId || undefined,
            reason: lockReason.trim(),
        }),
        onSuccess: async () => {
            setLockReason('')
            setMessage('Period locked successfully.')
            await queryClient.invalidateQueries({ queryKey: ['payroll', 'timekeeping'] })
        },
        onError: (error) => setMessage(getErrorMessage(error)),
    })

    const data = dashboardQuery.data
    const cards = data ? [
        ['Total shifts', data.totalShifts],
        ['Missing punches', data.missingPunches],
        ['Pending review', data.pendingReview],
        ['Approved', data.approved],
        ['Adjusted', data.adjusted],
        ['Blocking exceptions', data.blockingExceptions],
        ['Locked periods', data.activeLocks],
    ] : []

    return (
        <section className="mx-auto max-w-[1500px] space-y-6">
            <header className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">Time &amp; Attendance</h1>
                    <p className="mt-1 text-sm text-gray-600">
                        Review attendance exceptions, approve Timesheets, and lock completed periods before Payroll.
                    </p>
                </div>
                <button
                    type="button"
                    onClick={() => navigate(`/payroll/timesheets?from=${from}&to=${to}${branchId ? `&branchId=${branchId}` : ''}`)}
                    className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white hover:bg-gray-800"
                >
                    Open Timesheets
                </button>
            </header>

            <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                <div className="grid gap-4 md:grid-cols-3">
                    <Field label="From"><DatePicker value={from} max={to} onChange={setFrom} ariaLabel="Attendance start date" /></Field>
                    <Field label="To"><DatePicker value={to} min={from} onChange={setTo} ariaLabel="Attendance end date" /></Field>
                    <Field label="Branch">
                        <select value={branchId} onChange={(event) => setBranchId(event.target.value)} className={inputClasses}>
                            <option value="">All accessible Branches</option>
                            {(branchesQuery.data ?? []).map((branch) => <option key={branch.id} value={branch.id}>{branch.name}</option>)}
                        </select>
                    </Field>
                </div>
            </div>

            {dashboardQuery.isLoading && <div className="rounded-xl border border-gray-200 bg-white p-10 text-center text-sm text-gray-500">Loading Time &amp; Attendance...</div>}
            {dashboardQuery.isError && <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">{getErrorMessage(dashboardQuery.error)}</div>}

            {data && (
                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-7">
                    {cards.map(([label, value]) => (
                        <div key={String(label)} className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
                            <p className="text-sm font-medium text-gray-500">{label}</p>
                            <p className="mt-2 text-2xl font-semibold text-gray-900">{value}</p>
                        </div>
                    ))}
                </div>
            )}

            {canLock && (
                <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                    <h2 className="text-base font-semibold text-gray-900">Period Lock</h2>
                    <p className="mt-1 text-sm text-gray-500">
                        All Timesheets in the selected period must be approved and free of blocking Payroll exceptions.
                    </p>
                    <div className="mt-4 flex flex-col gap-3 lg:flex-row lg:items-end">
                        <label className="flex-1">
                            <span className="mb-1.5 block text-sm font-medium text-gray-700">Reason</span>
                            <input
                                value={lockReason}
                                onChange={(event) => setLockReason(event.target.value)}
                                placeholder="Reason for locking this period"
                                className={inputClasses}
                            />
                        </label>
                        <button
                            type="button"
                            disabled={lockMutation.isPending || lockReason.trim().length < 3}
                            onClick={() => { setMessage(null); lockMutation.mutate() }}
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {lockMutation.isPending ? 'Locking...' : 'Lock Period'}
                        </button>
                    </div>
                    {message && <p className="mt-3 text-sm text-gray-700">{message}</p>}
                </div>
            )}
        </section>
    )
}

function Field({ label, children }: { label: string; children: ReactNode }) {
    return <label className="block"><span className="mb-1.5 block text-sm font-medium text-gray-700">{label}</span>{children}</label>
}

function getCurrentWeek() {
    const now = new Date()
    const day = now.getDay()
    const mondayOffset = day === 0 ? -6 : 1 - day
    const monday = new Date(now)
    monday.setDate(now.getDate() + mondayOffset)
    const sunday = new Date(monday)
    sunday.setDate(monday.getDate() + 6)
    return { from: formatDate(monday), to: formatDate(sunday) }
}

function formatDate(date: Date) {
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
}

function getErrorMessage(error: unknown) {
    if (error instanceof ApiError) return error.message
    if (error instanceof Error) return error.message
    return 'Unable to complete the request.'
}

const inputClasses = 'h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-500'
