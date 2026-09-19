import {
    useMemo,
    useState,
} from 'react'

import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    Link,
} from 'react-router-dom'

import {
    useFeedback,
} from '@/components/ui/FeedbackProvider'

import {
    payrollCoreApi,
} from '../api/api'

import type {
    PayrollPeriod,
    PayrollReadiness,
} from '../types'

/**
 * Payroll Runs now uses an explicit readiness gate.
 *
 * Generation still performs every backend validation, but supervisors can
 * inspect missing attendance, incomplete Payroll time and Pay Rate problems
 * before starting a run instead of discovering them one error at a time.
 */
export function PayrollRunsPage() {
    const queryClient =
        useQueryClient()

    const {
        notify,
    } = useFeedback()

    const [
        selectedPeriodId,
        setSelectedPeriodId,
    ] = useState<string | null>(
        null,
    )

    const dashboard =
        useQuery({
            queryKey: [
                'payroll',
                'dashboard',
            ],
            queryFn:
                payrollCoreApi.dashboard,
        })

    const activeRunValidation =
        useQuery({
            queryKey: [
                'payroll',
                'run-validation',
                dashboard.data?.activeRun?.id,
            ],
            queryFn: () =>
                payrollCoreApi.validation(
                    dashboard.data!.activeRun!.id,
                ),
            enabled:
                Boolean(dashboard.data?.activeRun?.id),
        })

    const periods =
        useQuery({
            queryKey: [
                'payroll',
                'periods',
            ],
            queryFn:
                payrollCoreApi.periods,
        })

    const runs =
        useQuery({
            queryKey: [
                'payroll',
                'runs',
            ],
            queryFn:
                payrollCoreApi.runs,
        })

    const readiness =
        useQuery({
            queryKey: [
                'payroll',
                'readiness',
                selectedPeriodId,
            ],
            queryFn: () =>
                payrollCoreApi.readiness(
                    selectedPeriodId!,
                ),
            enabled:
                selectedPeriodId != null,
        })

    const generate =
        useMutation({
            mutationFn:
                payrollCoreApi.generateRun,
            onSuccess: async (
                run,
            ) => {
                notify({
                    tone: 'success',
                    title:
                        'Payroll Run generated',
                    message:
                        `${run.run.employeeCount} employees are included in the draft run.`,
                })

                setSelectedPeriodId(
                    null,
                )

                await Promise.all([
                    queryClient.invalidateQueries({
                        queryKey: [
                            'payroll',
                            'runs',
                        ],
                    }),
                    queryClient.invalidateQueries({
                        queryKey: [
                            'payroll',
                            'periods',
                        ],
                    }),
                ])
            },
        })

    const openPeriods =
        useMemo(
            () =>
                (
                    periods.data ??
                    []
                ).filter(
                    (period) =>
                        period.status ===
                        'OPEN',
                ),
            [periods.data],
        )

    const selectedPeriod =
        openPeriods.find(
            (period) =>
                period.id ===
                selectedPeriodId,
        ) ?? null

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <header>
                <h1 className="text-2xl font-semibold text-gray-900">
                    Payroll Control Center
                </h1>

                <p className="mt-1 max-w-3xl text-sm text-gray-500">
                    Prepare, validate, review, finalize and export Payroll from persisted Shift Hours Calculation results.
                </p>
            </header>

            {dashboard.data && (
                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                    <DashboardMetric label="Draft Runs" value={dashboard.data.draftRuns} />
                    <DashboardMetric label="In Review" value={dashboard.data.reviewRuns} />
                    <DashboardMetric label="Finalized" value={dashboard.data.finalizedRuns} />
                    <DashboardMetric label="Needs Attention" value={dashboard.data.runsRequiringAttention} attention={dashboard.data.runsRequiringAttention > 0} />
                </div>
            )}

            {dashboard.data?.activeRun && (
                <Link to={`/payroll/runs/${dashboard.data.activeRun.id}`} className="block rounded-xl border border-gray-900 bg-gray-900 p-5 text-white">
                    <p className="text-xs font-semibold uppercase tracking-wide text-gray-300">Active Payroll Run</p>
                    <div className="mt-2 flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
                        <div><p className="text-lg font-semibold">{dashboard.data.activeRun.startDate} — {dashboard.data.activeRun.endDate}</p><p className="mt-1 text-sm text-gray-300">{dashboard.data.activeRun.status} · Pay date {dashboard.data.activeRun.payDate}</p></div>
                        <p className="text-xl font-semibold">${dashboard.data.activeRun.grossPay}</p>
                    </div>
                </Link>
            )}

            {activeRunValidation.data && activeRunValidation.data.issues.length > 0 && (
                <div className="rounded-xl border border-gray-200 bg-white">
                    <div className="border-b border-gray-200 px-5 py-4">
                        <h2 className="font-semibold text-gray-950">Payroll Exceptions Center</h2>
                        <p className="mt-1 text-sm text-gray-500">Issues requiring attention in the active Payroll Run.</p>
                    </div>
                    <div className="divide-y divide-gray-100">
                        {activeRunValidation.data.issues.map((issue, index) => (
                            <div key={`${issue.code}-${index}`} className="flex gap-3 px-5 py-4">
                                <span className={`mt-1.5 size-2 shrink-0 rounded-full ${issue.severity === 'BLOCKING' ? 'bg-red-500' : 'bg-amber-500'}`} />
                                <div>
                                    <p className="text-sm font-medium text-gray-900">{issue.message}</p>
                                    <p className="mt-1 text-xs text-gray-500">{issue.severity} · {issue.code}{issue.employeeName ? ` · ${issue.employeeName}` : ''}</p>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>
            )}

            {openPeriods.length > 0 && (
                <div className="rounded-xl border border-gray-200 bg-white p-6">
                    <div className="flex flex-col gap-1">
                        <h2 className="font-semibold text-gray-950">
                            Open periods
                        </h2>

                        <p className="text-sm text-gray-500">
                            Run readiness first. Blocking issues must be resolved before Payroll can be generated.
                        </p>
                    </div>

                    <div className="mt-4 grid gap-3 lg:grid-cols-2">
                        {openPeriods.map(
                            (period) => (
                                <PeriodCard
                                    key={
                                        period.id
                                    }
                                    period={
                                        period
                                    }
                                    selected={
                                        selectedPeriodId ===
                                        period.id
                                    }
                                    onReview={() =>
                                        setSelectedPeriodId(
                                            period.id,
                                        )
                                    }
                                />
                            ),
                        )}
                    </div>
                </div>
            )}

            {selectedPeriod && (
                <ReadinessPanel
                    period={
                        selectedPeriod
                    }
                    readiness={
                        readiness.data
                    }
                    loading={
                        readiness.isLoading ||
                        readiness.isFetching
                    }
                    error={
                        readiness.isError
                    }
                    generating={
                        generate.isPending
                    }
                    generationError={
                        generate.isError
                            ? generate.error instanceof
                              Error
                                ? generate.error.message
                                : 'Unable to generate Payroll.'
                            : null
                    }
                    onRefresh={() =>
                        readiness.refetch()
                    }
                    onGenerate={() =>
                        generate.mutate(
                            selectedPeriod.id,
                        )
                    }
                    onClose={() =>
                        setSelectedPeriodId(
                            null,
                        )
                    }
                />
            )}

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                <div className="border-b border-gray-200 px-5 py-4">
                    <h2 className="font-semibold text-gray-950">
                        Payroll history
                    </h2>
                </div>

                <div className="overflow-x-auto">
                    <table className="w-full min-w-[850px] text-left text-sm">
                        <thead className="bg-gray-50 text-xs font-semibold uppercase tracking-wide text-gray-500">
                            <tr>
                                <th className="px-5 py-3">
                                    Period
                                </th>
                                <th className="px-3 py-3">
                                    Status
                                </th>
                                <th className="px-3 py-3">
                                    Employees
                                </th>
                                <th className="px-3 py-3">
                                    Regular
                                </th>
                                <th className="px-3 py-3">
                                    OT
                                </th>
                                <th className="px-3 py-3">
                                    DBL
                                </th>
                                <th className="px-5 py-3 text-right">
                                    Gross
                                </th>
                            </tr>
                        </thead>

                        <tbody>
                            {(runs.data ?? []).map(
                                (run) => (
                                    <tr
                                        key={
                                            run.id
                                        }
                                        className="border-t border-gray-100"
                                    >
                                        <td className="px-5 py-4">
                                            <Link
                                                className="font-semibold text-gray-900 hover:underline"
                                                to={`/payroll/runs/${run.id}`}
                                            >
                                                {run.startDate}
                                                {' — '}
                                                {run.endDate}
                                            </Link>
                                        </td>
                                        <td className="px-3 py-4">
                                            <StatusBadge
                                                status={
                                                    run.status
                                                }
                                            />
                                        </td>
                                        <td className="px-3 py-4 text-gray-700">
                                            {run.employeeCount}
                                        </td>
                                        <td className="px-3 py-4 text-gray-700">
                                            {run.regularHours}
                                        </td>
                                        <td className="px-3 py-4 text-gray-700">
                                            {run.overtimeHours}
                                        </td>
                                        <td className="px-3 py-4 text-gray-700">
                                            {run.doubleTimeHours}
                                        </td>
                                        <td className="px-5 py-4 text-right font-semibold text-gray-950">
                                            ${run.grossPay}
                                        </td>
                                    </tr>
                                ),
                            )}
                        </tbody>
                    </table>
                </div>
            </div>
        </section>
    )
}

function PeriodCard({
    period,
    selected,
    onReview,
}: {
    period: PayrollPeriod
    selected: boolean
    onReview: () => void
}) {
    return (
        <button
            type="button"
            onClick={
                onReview
            }
            className={[
                'rounded-xl border p-4 text-left transition',
                selected
                    ? 'border-brand-300 bg-brand-50'
                    : 'border-gray-200 bg-white hover:border-gray-300 hover:bg-gray-50',
            ].join(' ')}
        >
            <p className="font-semibold text-gray-950">
                {period.startDate}
                {' — '}
                {period.endDate}
            </p>

            <div className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-xs text-gray-500">
                <span>
                    Pay date:{' '}
                    {period.payDate}
                </span>
                <span>
                    {period.frequency}
                </span>
            </div>

            <p className="mt-3 text-sm font-semibold text-brand-700">
                Review readiness
            </p>
        </button>
    )
}

function ReadinessPanel({
    period,
    readiness,
    loading,
    error,
    generating,
    generationError,
    onRefresh,
    onGenerate,
    onClose,
}: {
    period: PayrollPeriod
    readiness:
        | PayrollReadiness
        | undefined
    loading: boolean
    error: boolean
    generating: boolean
    generationError:
        | string
        | null
    onRefresh: () => void
    onGenerate: () => void
    onClose: () => void
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white">
            <div className="flex flex-col gap-3 border-b border-gray-200 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h2 className="font-semibold text-gray-950">
                        Payroll Readiness
                    </h2>
                    <p className="mt-1 text-sm text-gray-500">
                        {period.startDate}
                        {' — '}
                        {period.endDate}
                    </p>
                </div>

                <div className="flex gap-2">
                    <button
                        type="button"
                        onClick={
                            onRefresh
                        }
                        disabled={
                            loading
                        }
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50"
                    >
                        Refresh
                    </button>

                    <button
                        type="button"
                        onClick={
                            onClose
                        }
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                    >
                        Close
                    </button>
                </div>
            </div>

            {loading && (
                <div className="px-5 py-8 text-center text-sm text-gray-500">
                    Checking Payroll inputs...
                </div>
            )}

            {error && !loading && (
                <div className="m-5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                    Payroll readiness could not be calculated.
                </div>
            )}

            {readiness && !loading && (
                <>
                    <div className="grid gap-3 px-5 py-5 sm:grid-cols-2 lg:grid-cols-4">
                        <Metric
                            label="Employees"
                            value={
                                readiness.employees
                            }
                        />
                        <Metric
                            label="Source periods"
                            value={
                                readiness.sourcePeriods
                            }
                        />
                        <Metric
                            label="Blocking"
                            value={
                                readiness.blockingIssues
                            }
                            danger={
                                readiness.blockingIssues >
                                0
                            }
                        />
                        <Metric
                            label="Warnings"
                            value={
                                readiness.warnings
                            }
                            warning={
                                readiness.warnings >
                                0
                            }
                        />
                    </div>

                    <div className="border-t border-gray-100 px-5 py-5">
                        <div
                            className={
                                readiness.ready
                                    ? 'rounded-xl border border-emerald-200 bg-emerald-50 p-4'
                                    : 'rounded-xl border border-red-200 bg-red-50 p-4'
                            }
                        >
                            <p
                                className={
                                    readiness.ready
                                        ? 'font-semibold text-emerald-800'
                                        : 'font-semibold text-red-800'
                                }
                            >
                                {readiness.ready
                                    ? 'Ready to generate'
                                    : 'Payroll is not ready'}
                            </p>

                            <p className="mt-1 text-sm text-gray-700">
                                {readiness.ready
                                    ? 'No blocking Payroll inputs were found. The backend will validate again during generation.'
                                    : 'Resolve every blocking issue before generating this Payroll Run.'}
                            </p>
                        </div>

                        {readiness.issues.length >
                            0 && (
                            <div className="mt-4 overflow-hidden rounded-xl border border-gray-200">
                                {readiness.issues.map(
                                    (
                                        issue,
                                        index,
                                    ) => (
                                        <div
                                            key={`${issue.code}-${issue.employeeId ?? 'company'}-${issue.shiftId ?? index}`}
                                            className="flex gap-3 border-t border-gray-100 px-4 py-3 first:border-t-0"
                                        >
                                            <span
                                                className={
                                                    issue.severity ===
                                                    'BLOCKING'
                                                        ? 'mt-0.5 size-2 shrink-0 rounded-full bg-red-500'
                                                        : 'mt-0.5 size-2 shrink-0 rounded-full bg-amber-500'
                                                }
                                            />

                                            <div>
                                                <p className="text-sm font-medium text-gray-900">
                                                    {issue.message}
                                                </p>

                                                <p className="mt-1 text-xs text-gray-500">
                                                    {issue.code}
                                                </p>
                                            </div>
                                        </div>
                                    ),
                                )}
                            </div>
                        )}

                        {generationError && (
                            <p className="mt-4 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">
                                {generationError}
                            </p>
                        )}

                        <div className="mt-5 flex justify-end">
                            <button
                                type="button"
                                onClick={
                                    onGenerate
                                }
                                disabled={
                                    !readiness.ready ||
                                    generating
                                }
                                className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                {generating
                                    ? 'Generating...'
                                    : 'Generate Payroll Run'}
                            </button>
                        </div>
                    </div>
                </>
            )}
        </div>
    )
}

function Metric({
    label,
    value,
    danger = false,
    warning = false,
}: {
    label: string
    value: number
    danger?: boolean
    warning?: boolean
}) {
    const classes =
        danger
            ? 'border-red-200 bg-red-50'
            : warning
                ? 'border-amber-200 bg-amber-50'
                : 'border-gray-200 bg-gray-50'

    return (
        <div
            className={`rounded-xl border p-4 ${classes}`}
        >
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </p>

            <p className="mt-2 text-2xl font-semibold text-gray-950">
                {value}
            </p>
        </div>
    )
}

function DashboardMetric({
    label,
    value,
    attention = false,
}: {
    label: string
    value: number
    attention?: boolean
}) {
    return (
        <div className={`rounded-xl border p-4 ${attention ? 'border-amber-200 bg-amber-50' : 'border-gray-200 bg-white'}`}>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">{label}</p>
            <p className="mt-2 text-2xl font-semibold text-gray-950">{value}</p>
        </div>
    )
}

function StatusBadge({
    status,
}: {
    status: string
}) {
    const classes =
        status === 'FINALIZED'
            ? 'bg-emerald-50 text-emerald-700'
            : status === 'VOID'
                ? 'bg-gray-100 text-gray-500'
                : status === 'REVIEW'
                    ? 'bg-amber-50 text-amber-700'
                    : 'bg-blue-50 text-blue-700'

    return (
        <span
            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${classes}`}
        >
            {status}
        </span>
    )
}
