import {
    ArrowLeft,
} from '@untitledui/icons'

import {
    useMemo,
    useState,
} from 'react'

import type {
    FormEvent,
} from 'react'

import {
    Link,
    useNavigate,
} from 'react-router-dom'

import {
    ApiError,
} from '../../api/apiError'

import {
    DatePicker,
} from '../../components/ui/DatePicker'

import {
    useBillingReadiness,
    useGenerateInvoices,
    useInvoiceRuns,
} from '../hooks/useInvoices'

import type {
    BillingReadiness,
    GenerateInvoicesRequest,
    InvoiceGenerationFrequency,
} from '../types'

export function InvoiceGeneratorPage() {
    const navigate =
        useNavigate()

    const generation =
        useGenerateInvoices()

    const runsQuery =
        useInvoiceRuns()

    const [
        frequency,
        setFrequency,
    ] =
        useState<InvoiceGenerationFrequency>(
            'WEEKLY',
        )

    const [
        periodFrom,
        setPeriodFrom,
    ] = useState('')

    const [
        periodTo,
        setPeriodTo,
    ] = useState('')

    const [
        invoiceDate,
        setInvoiceDate,
    ] = useState('')

    const request =
        useMemo<
            GenerateInvoicesRequest
        >(
            () => ({
                frequency,
                periodFrom,
                periodTo,
                invoiceDate:
                    invoiceDate ||
                    null,
            }),
            [
                frequency,
                periodFrom,
                periodTo,
                invoiceDate,
            ],
        )

    const canCheck =
        Boolean(
            periodFrom &&
            periodTo &&
            periodFrom <=
                periodTo,
        )

    const readiness =
        useBillingReadiness(
            request,
            canCheck,
        )

    const canSubmit =
        Boolean(
            canCheck &&
            readiness.data
                ?.ready &&
            !generation.isPending,
        )

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        if (!canSubmit) {
            return
        }

        const result =
            await generation
                .mutateAsync(
                    request,
                )

        if (
            result.generatedInvoiceCount ===
            1
        ) {
            navigate(
                `/billing/invoices/${result.generatedInvoiceIds[0]}`,
            )

            return
        }

        navigate(
            '/billing/invoices',
        )
    }

    return (
        <section className="mx-auto max-w-6xl space-y-6">
            <Link
                to="/billing/invoices"
                className="inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Back to invoices
            </Link>

            <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_380px]">
                <form
                    onSubmit={
                        handleSubmit
                    }
                    className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs"
                >
                    <div>
                        <h1 className="text-2xl font-semibold text-gray-900">
                            Generate invoices
                        </h1>

                        <p className="mt-1 text-sm text-gray-600">
                            Validate Billing inputs before consuming unprocessed BILLING Shift Hours and Contract Additional Items.
                        </p>
                    </div>

                    <div className="mt-8 space-y-5">
                        <label className="block">
                            <span className="text-sm font-medium text-gray-700">
                                Contract frequency
                            </span>

                            <select
                                value={
                                    frequency
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setFrequency(
                                        event
                                            .target
                                            .value as InvoiceGenerationFrequency,
                                    )
                                }
                                className="mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900"
                            >
                                <option value="WEEKLY">
                                    Weekly
                                </option>
                                <option value="BIWEEKLY">
                                    Biweekly
                                </option>
                                <option value="MONTHLY">
                                    Monthly
                                </option>
                            </select>

                            <p className="mt-1 text-xs text-gray-500">
                                Only active Contract Versions with this frequency are included.
                            </p>
                        </label>

                        <div className="grid gap-4 sm:grid-cols-2">
                            <div>
                                <span className="text-sm font-medium text-gray-700">
                                    Period from
                                </span>

                                <div className="mt-1">
                                    <DatePicker
                                        value={
                                            periodFrom
                                        }
                                        max={
                                            periodTo ||
                                            undefined
                                        }
                                        onChange={(
                                            value,
                                        ) => {
                                            setPeriodFrom(
                                                value,
                                            )

                                            if (
                                                periodTo &&
                                                periodTo <
                                                    value
                                            ) {
                                                setPeriodTo(
                                                    value,
                                                )
                                            }
                                        }}
                                        placeholder="Select period start"
                                        ariaLabel="Billing period start date"
                                    />
                                </div>
                            </div>

                            <div>
                                <span className="text-sm font-medium text-gray-700">
                                    Period to
                                </span>

                                <div className="mt-1">
                                    <DatePicker
                                        value={
                                            periodTo
                                        }
                                        min={
                                            periodFrom ||
                                            undefined
                                        }
                                        onChange={
                                            setPeriodTo
                                        }
                                        placeholder="Select period end"
                                        ariaLabel="Billing period end date"
                                    />
                                </div>
                            </div>
                        </div>

                        <div>
                            <span className="text-sm font-medium text-gray-700">
                                Invoice date
                            </span>

                            <div className="mt-1">
                                <DatePicker
                                    value={
                                        invoiceDate
                                    }
                                    onChange={
                                        setInvoiceDate
                                    }
                                    placeholder="Use period end date"
                                    ariaLabel="Invoice date"
                                />
                            </div>

                            <p className="mt-1 text-xs text-gray-500">
                                If empty, GuardCommand uses the period end date.
                            </p>
                        </div>

                        {canCheck && (
                            <BillingReadinessPanel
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
                                onRefresh={() =>
                                    readiness.refetch()
                                }
                            />
                        )}

                        {generation.isError && (
                            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                                {generation.error instanceof
                                ApiError
                                    ? generation
                                          .error
                                          .message
                                    : 'Unable to generate invoices.'}
                            </div>
                        )}

                        <div className="rounded-lg border border-yellow-200 bg-yellow-50 px-4 py-3">
                            <p className="text-sm font-semibold text-yellow-900">
                                Generation consumes Billing periods
                            </p>

                            <p className="mt-1 text-sm text-yellow-800">
                                The exact Shift Hours periods used by each Draft are marked processed in the same transaction. Voiding that Draft releases only those periods.
                            </p>
                        </div>
                    </div>

                    <div className="mt-8 flex justify-end gap-3 border-t border-gray-200 pt-5">
                        <Link
                            to="/billing/invoices"
                            className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                        >
                            Cancel
                        </Link>

                        <button
                            type="submit"
                            disabled={
                                !canSubmit
                            }
                            title={
                                canCheck &&
                                readiness.data &&
                                !readiness.data
                                    .ready
                                    ? 'Resolve Billing readiness blockers first.'
                                    : undefined
                            }
                            className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {generation.isPending
                                ? 'Generating...'
                                : 'Generate Drafts'}
                        </button>
                    </div>
                </form>

                <aside className="rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-5 py-4">
                        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                            Recent runs
                        </h2>
                    </div>

                    {runsQuery.isLoading && (
                        <div className="px-5 py-10 text-center text-sm text-gray-500">
                            Loading runs...
                        </div>
                    )}

                    {!runsQuery.isLoading &&
                        (runsQuery.data
                            ?.length ??
                            0) ===
                            0 && (
                            <div className="px-5 py-10 text-center text-sm text-gray-500">
                                No invoice runs yet.
                            </div>
                        )}

                    <div className="divide-y divide-gray-200">
                        {(runsQuery.data ??
                            [])
                            .slice(0, 10)
                            .map(
                                (run) => (
                                    <Link
                                        key={
                                            run.id
                                        }
                                        to={`/billing/invoice-runs/${run.id}`}
                                        className="block px-5 py-4 hover:bg-gray-50"
                                    >
                                        <div className="flex items-center justify-between gap-3">
                                            <span className="text-sm font-semibold text-gray-900">
                                                {run.periodFrom}
                                                {' – '}
                                                {run.periodTo}
                                            </span>

                                            <span className="text-xs font-semibold text-gray-500">
                                                {run.status}
                                            </span>
                                        </div>

                                        <div className="mt-3 grid grid-cols-2 gap-3 rounded-lg bg-gray-50 p-3 text-xs">
                                            <RunMetric
                                                label="Invoices"
                                                value={String(
                                                    run.generatedInvoiceCount,
                                                )}
                                            />
                                            <RunMetric
                                                label="Subtotal"
                                                value={formatCurrency(
                                                    Number(
                                                        run.subtotal,
                                                    ),
                                                )}
                                                align="right"
                                            />
                                            <RunMetric
                                                label="Sales tax"
                                                value={formatCurrency(
                                                    Number(
                                                        run.salesTaxTotal,
                                                    ),
                                                )}
                                            />
                                            <RunMetric
                                                label="Total"
                                                value={formatCurrency(
                                                    Number(
                                                        run.total,
                                                    ),
                                                )}
                                                align="right"
                                                strong
                                            />
                                        </div>
                                    </Link>
                                ),
                            )}
                    </div>
                </aside>
            </div>
        </section>
    )
}

function BillingReadinessPanel({
    readiness,
    loading,
    error,
    onRefresh,
}: {
    readiness:
        | BillingReadiness
        | undefined
    loading: boolean
    error: boolean
    onRefresh: () => void
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-gray-50 p-4">
            <div className="flex items-start justify-between gap-4">
                <div>
                    <p className="text-sm font-semibold text-gray-900">
                        Billing Readiness
                    </p>
                    <p className="mt-1 text-xs text-gray-500">
                        Read-only preflight. No Invoice Run or processed flag is created here.
                    </p>
                </div>

                <button
                    type="button"
                    onClick={
                        onRefresh
                    }
                    disabled={
                        loading
                    }
                    className="rounded-lg border border-gray-300 bg-white px-2.5 py-1.5 text-xs font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50"
                >
                    Refresh
                </button>
            </div>

            {loading && (
                <p className="mt-4 text-sm text-gray-500">
                    Checking Billing inputs...
                </p>
            )}

            {error && !loading && (
                <p className="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
                    Billing readiness could not be calculated.
                </p>
            )}

            {readiness && !loading && (
                <>
                    <div className="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-5">
                        <ReadinessMetric
                            label="Clients"
                            value={
                                readiness.eligibleClients
                            }
                        />
                        <ReadinessMetric
                            label="Shifts"
                            value={
                                readiness.billableShifts
                            }
                        />
                        <ReadinessMetric
                            label="Items"
                            value={
                                readiness.additionalItems
                            }
                        />
                        <ReadinessMetric
                            label="Blocking"
                            value={
                                readiness.blockingIssues
                            }
                            danger={
                                readiness.blockingIssues >
                                0
                            }
                        />
                        <ReadinessMetric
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

                    <div
                        className={
                            readiness.ready
                                ? 'mt-4 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2'
                                : 'mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2'
                        }
                    >
                        <p
                            className={
                                readiness.ready
                                    ? 'text-sm font-semibold text-emerald-800'
                                    : 'text-sm font-semibold text-red-800'
                            }
                        >
                            {readiness.ready
                                ? 'Ready to generate'
                                : 'Billing is not ready'}
                        </p>
                    </div>

                    {readiness.issues.length >
                        0 && (
                        <div className="mt-3 max-h-64 space-y-2 overflow-y-auto">
                            {readiness.issues.map(
                                (
                                    issue,
                                    index,
                                ) => (
                                    <div
                                        key={`${issue.code}-${issue.shiftId ?? issue.locationId ?? index}`}
                                        className="rounded-lg border border-gray-200 bg-white px-3 py-2"
                                    >
                                        <div className="flex gap-2">
                                            <span
                                                className={
                                                    issue.severity ===
                                                    'BLOCKING'
                                                        ? 'mt-1.5 size-2 shrink-0 rounded-full bg-red-500'
                                                        : 'mt-1.5 size-2 shrink-0 rounded-full bg-amber-500'
                                                }
                                            />

                                            <div>
                                                <p className="text-sm text-gray-800">
                                                    {issue.message}
                                                </p>
                                                <p className="mt-1 text-[11px] font-semibold text-gray-400">
                                                    {issue.code}
                                                </p>
                                            </div>
                                        </div>
                                    </div>
                                ),
                            )}
                        </div>
                    )}
                </>
            )}
        </div>
    )
}

function ReadinessMetric({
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
    return (
        <div
            className={[
                'rounded-lg border px-3 py-2',
                danger
                    ? 'border-red-200 bg-red-50'
                    : warning
                        ? 'border-amber-200 bg-amber-50'
                        : 'border-gray-200 bg-white',
            ].join(' ')}
        >
            <p className="text-[11px] font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </p>
            <p className="mt-1 text-lg font-semibold text-gray-950">
                {value}
            </p>
        </div>
    )
}

function RunMetric({
    label,
    value,
    align = 'left',
    strong = false,
}: {
    label: string
    value: string
    align?: 'left' | 'right'
    strong?: boolean
}) {
    return (
        <div
            className={
                align === 'right'
                    ? 'text-right'
                    : 'text-left'
            }
        >
            <p className="text-gray-500">
                {label}
            </p>

            <p
                className={
                    strong
                        ? 'mt-0.5 font-semibold text-gray-900'
                        : 'mt-0.5 font-medium text-gray-700'
                }
            >
                {value}
            </p>
        </div>
    )
}

function formatCurrency(
    value: number,
) {
    return new Intl.NumberFormat(
        'en-US',
        {
            style: 'currency',
            currency: 'USD',
        },
    ).format(value)
}
