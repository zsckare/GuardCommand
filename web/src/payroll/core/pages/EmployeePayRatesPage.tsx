import {
    useState,
} from 'react'

import type {
    ReactNode,
} from 'react'

import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    Link,
    useParams,
} from 'react-router-dom'

import {
    DatePicker,
} from '@/components/ui/DatePicker'

import {
    useFeedback,
} from '@/components/ui/FeedbackProvider'

import {
    payrollCoreApi,
} from '../api/api'

type PayType =
    | 'HOURLY'
    | 'SALARY'

type PayFrequency =
    | 'WEEKLY'
    | 'BIWEEKLY'
    | 'SEMIMONTHLY'
    | 'MONTHLY'

type PayRateForm = {
    effectiveFrom: string
    effectiveTo: string
    payType: PayType
    hourlyRate: string
    salaryAmount: string
    payFrequency: PayFrequency
}

const emptyForm: PayRateForm = {
    effectiveFrom: '',
    effectiveTo: '',
    payType: 'HOURLY',
    hourlyRate: '',
    salaryAmount: '',
    payFrequency: 'BIWEEKLY',
}

/**
 * Effective-dated employee compensation history.
 *
 * Salary Amount means the amount paid for one Payroll Period using the selected
 * Pay Frequency. Payroll generation requires that Salary frequency to match the
 * Payroll Period frequency and snapshots the rate used by the finalized run.
 */
export function EmployeePayRatesPage() {
    const {
        employeeId = '',
    } = useParams()

    const queryClient =
        useQueryClient()

    const {
        notify,
    } = useFeedback()

    const [
        form,
        setForm,
    ] =
        useState<PayRateForm>(
            emptyForm,
        )

    const rates =
        useQuery({
            queryKey: [
                'payroll',
                'rates',
                employeeId,
            ],
            queryFn: () =>
                payrollCoreApi.payRates(
                    employeeId,
                ),
            enabled:
                Boolean(employeeId),
        })

    const create =
        useMutation({
            mutationFn: () =>
                payrollCoreApi.createPayRate({
                    employeeId,
                    effectiveFrom:
                        form.effectiveFrom,
                    effectiveTo:
                        form.effectiveTo ||
                        undefined,
                    payType:
                        form.payType,
                    hourlyRate:
                        form.payType ===
                        'HOURLY'
                            ? form.hourlyRate
                            : undefined,
                    salaryAmount:
                        form.payType ===
                        'SALARY'
                            ? form.salaryAmount
                            : undefined,
                    payFrequency:
                        form.payType ===
                        'SALARY'
                            ? form.payFrequency
                            : undefined,
                }),
            onSuccess: async () => {
                setForm(
                    emptyForm,
                )

                notify({
                    tone: 'success',
                    title:
                        'Pay Rate added',
                    message:
                        'The effective-dated compensation record is available to future Payroll Runs.',
                })

                await queryClient.invalidateQueries({
                    queryKey: [
                        'payroll',
                        'rates',
                        employeeId,
                    ],
                })
            },
        })

    const canSubmit =
        Boolean(
            form.effectiveFrom &&
            (
                (
                    form.payType ===
                    'HOURLY' &&
                    form.hourlyRate
                ) ||
                (
                    form.payType ===
                    'SALARY' &&
                    form.salaryAmount &&
                    form.payFrequency
                )
            ),
        )

    return (
        <section className="mx-auto max-w-5xl space-y-6">
            <Link
                to={`/employees/${employeeId}`}
                className="text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                ← Employee
            </Link>

            <header>
                <h1 className="text-2xl font-semibold text-gray-950">
                    Pay Rate History
                </h1>

                <p className="mt-1 max-w-3xl text-sm text-gray-500">
                    Effective-dated Hourly or Salary compensation used by immutable Payroll snapshots.
                </p>
            </header>

            <div className="rounded-xl border border-gray-200 bg-white p-5">
                <h2 className="font-semibold text-gray-950">
                    Add Pay Rate
                </h2>

                <div className="mt-4 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
                    <Field label="Effective from">
                        <DatePicker
                            value={
                                form.effectiveFrom
                            }
                            max={
                                form.effectiveTo ||
                                undefined
                            }
                            onChange={(
                                value,
                            ) =>
                                setForm({
                                    ...form,
                                    effectiveFrom:
                                        value,
                                })
                            }
                            ariaLabel="Pay Rate effective from"
                        />
                    </Field>

                    <Field label="Effective to">
                        <DatePicker
                            value={
                                form.effectiveTo
                            }
                            min={
                                form.effectiveFrom ||
                                undefined
                            }
                            onChange={(
                                value,
                            ) =>
                                setForm({
                                    ...form,
                                    effectiveTo:
                                        value,
                                })
                            }
                            placeholder="No end date"
                            ariaLabel="Pay Rate effective to"
                        />
                    </Field>

                    <Field label="Pay Type">
                        <select
                            value={
                                form.payType
                            }
                            onChange={(
                                event,
                            ) => {
                                const payType =
                                    event
                                        .target
                                        .value as PayType

                                setForm({
                                    ...form,
                                    payType,
                                    hourlyRate:
                                        payType ===
                                        'HOURLY'
                                            ? form.hourlyRate
                                            : '',
                                    salaryAmount:
                                        payType ===
                                        'SALARY'
                                            ? form.salaryAmount
                                            : '',
                                })
                            }}
                            className={
                                inputClasses
                            }
                        >
                            <option value="HOURLY">
                                Hourly
                            </option>
                            <option value="SALARY">
                                Salary
                            </option>
                        </select>
                    </Field>

                    {form.payType ===
                    'HOURLY' ? (
                        <Field label="Hourly Rate">
                            <input
                                type="number"
                                min="0"
                                step="0.01"
                                value={
                                    form.hourlyRate
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setForm({
                                        ...form,
                                        hourlyRate:
                                            event
                                                .target
                                                .value,
                                    })
                                }
                                placeholder="25.00"
                                className={
                                    inputClasses
                                }
                            />
                        </Field>
                    ) : (
                        <>
                            <Field label="Salary Amount">
                                <input
                                    type="number"
                                    min="0"
                                    step="0.01"
                                    value={
                                        form.salaryAmount
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setForm({
                                            ...form,
                                            salaryAmount:
                                                event
                                                    .target
                                                    .value,
                                        })
                                    }
                                    placeholder="2500.00"
                                    className={
                                        inputClasses
                                    }
                                />
                            </Field>

                            <Field label="Pay Frequency">
                                <select
                                    value={
                                        form.payFrequency
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setForm({
                                            ...form,
                                            payFrequency:
                                                event
                                                    .target
                                                    .value as PayFrequency,
                                        })
                                    }
                                    className={
                                        inputClasses
                                    }
                                >
                                    <option value="WEEKLY">
                                        Weekly
                                    </option>
                                    <option value="BIWEEKLY">
                                        Biweekly
                                    </option>
                                    <option value="SEMIMONTHLY">
                                        Semimonthly
                                    </option>
                                    <option value="MONTHLY">
                                        Monthly
                                    </option>
                                </select>
                            </Field>
                        </>
                    )}
                </div>

                {form.payType ===
                    'SALARY' && (
                    <p className="mt-3 rounded-lg border border-blue-200 bg-blue-50 px-3 py-2 text-sm text-blue-800">
                        Salary Amount is the amount paid once per Payroll Period. Its Pay Frequency must match the Payroll Period frequency.
                    </p>
                )}

                {create.isError && (
                    <p className="mt-3 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
                        Unable to add Pay Rate. Verify the effective dates, amount, and overlap with existing rates.
                    </p>
                )}

                <button
                    type="button"
                    onClick={() =>
                        create.mutate()
                    }
                    disabled={
                        !canSubmit ||
                        create.isPending
                    }
                    className="mt-4 rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {create.isPending
                        ? 'Adding...'
                        : 'Add Pay Rate'}
                </button>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                <table className="w-full text-left text-sm">
                    <thead className="bg-gray-50 text-xs font-semibold uppercase tracking-wide text-gray-500">
                        <tr>
                            <th className="px-5 py-3">
                                Effective
                            </th>
                            <th className="px-3 py-3">
                                Type
                            </th>
                            <th className="px-3 py-3">
                                Compensation
                            </th>
                        </tr>
                    </thead>

                    <tbody>
                        {(rates.data ??
                            []).map(
                            (rate) => (
                                <tr
                                    key={
                                        rate.id
                                    }
                                    className="border-t border-gray-100"
                                >
                                    <td className="px-5 py-4 text-gray-700">
                                        {rate.effectiveFrom}
                                        {' — '}
                                        {rate.effectiveTo ??
                                            'Present'}
                                    </td>

                                    <td className="px-3 py-4 font-semibold text-gray-900">
                                        {rate.payType}
                                    </td>

                                    <td className="px-3 py-4 text-gray-700">
                                        {rate.payType ===
                                        'HOURLY'
                                            ? `$${rate.hourlyRate ?? '0.00'}/hr`
                                            : `$${rate.salaryAmount ?? '0.00'} / ${formatFrequency(rate.payFrequency)}`}
                                    </td>
                                </tr>
                            ),
                        )}
                    </tbody>
                </table>
            </div>
        </section>
    )
}

function Field({
    label,
    children,
}: {
    label: string
    children: ReactNode
}) {
    return (
        <label className="block">
            <span className="mb-1 block text-sm font-medium text-gray-700">
                {label}
            </span>
            {children}
        </label>
    )
}

function formatFrequency(
    value:
        | string
        | null
        | undefined,
) {
    return (
        value
            ?.replaceAll(
                '_',
                ' ',
            )
            .toLowerCase() ??
        'period'
    )
}

const inputClasses =
    'h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 outline-none focus:border-brand-500'
