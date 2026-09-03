import {
    ArrowLeft,
    File06,
} from '@untitledui/icons'
import {
    useEffect,
    useMemo,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import {
    Link,
    useNavigate,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import {
    ContractAdditionalItemsEditor,
    buildContractAdditionalItemKey,
    type SelectedContractAdditionalItem,
} from '../../additional-items/components/ContractAdditionalItemsEditor'
import { useHolidays } from '../../payroll/holidays/hooks/useHolidays'
import { useContractVersion } from '../hooks/useContractVersion'
import { useUpdateContractVersion } from '../hooks/useUpdateContractVersion'
import type {
    ContractHolidayRateType,
    InvoiceGenerationFrequency,
    InvoiceGenerationMode,
} from '../types'

type SelectedHoliday = {
    holidayId: string
    rateType: ContractHolidayRateType
}

export function EditContractVersionPage() {
    const {
        clientId = '',
        versionId = '',
    } = useParams()

    const navigate =
        useNavigate()

    const versionQuery =
        useContractVersion(
            versionId,
        )

    const updateVersion =
        useUpdateContractVersion()

    const currentYear =
        new Date().getFullYear()

    const holidaysQuery =
        useHolidays(
            currentYear,
        )

    const [
        invoiceGenerationFrequency,
        setInvoiceGenerationFrequency,
    ] =
        useState<InvoiceGenerationFrequency>(
            'WEEKLY',
        )

    const [
        invoiceGenerationMode,
        setInvoiceGenerationMode,
    ] =
        useState<InvoiceGenerationMode>(
            'SINGLE_SITE',
        )

    const [
        allowEarlyCheckIn,
        setAllowEarlyCheckIn,
    ] = useState(false)

    const [
        overtimeMultiplier,
        setOvertimeMultiplier,
    ] = useState('1.00')

    const [
        doubleTimeMultiplier,
        setDoubleTimeMultiplier,
    ] = useState('1.00')

    const [
        effectiveDate,
        setEffectiveDate,
    ] = useState('')

    const [
        selectedHolidays,
        setSelectedHolidays,
    ] =
        useState<
            Record<
                string,
                SelectedHoliday
            >
        >({})

    const [
        selectedAdditionalItems,
        setSelectedAdditionalItems,
    ] = useState<Record<string, SelectedContractAdditionalItem>>({})

    const [
        validationError,
        setValidationError,
    ] =
        useState<string | null>(
            null,
        )

    useEffect(() => {
        const version =
            versionQuery.data

        if (!version) {
            return
        }

        setInvoiceGenerationFrequency(
            version
                .invoiceGenerationFrequency,
        )

        setInvoiceGenerationMode(
            version
                .invoiceGenerationMode,
        )

        setAllowEarlyCheckIn(
            version.allowEarlyCheckIn,
        )

        setOvertimeMultiplier(
            version.overtimeMultiplier,
        )

        setDoubleTimeMultiplier(
            version.doubleTimeMultiplier,
        )

        setEffectiveDate(
            version.effectiveDate ??
            '',
        )

        setSelectedHolidays(
            Object.fromEntries(
                version.holidays.map(
                    (holiday) => [
                        holiday.holidayId,
                        {
                            holidayId:
                                holiday.holidayId,

                            rateType:
                                holiday.rateType,
                        },
                    ],
                ),
            ),
        )

        setSelectedAdditionalItems(
            Object.fromEntries(
                version.additionalItems.map((item) => [
                    item.locationId
                        ? buildContractAdditionalItemKey(
                            item.locationId,
                            item.additionalItemId,
                        )
                        : `legacy:${item.id}`,
                    {
                        locationId: item.locationId ?? '',
                        additionalItemId: item.additionalItemId,
                        quantity: item.quantity,
                        unitPrice: item.unitPrice,
                    },
                ]),
            ),
        )
    }, [versionQuery.data])

    const activeHolidays =
        useMemo(
            () =>
                (
                    holidaysQuery.data ??
                    []
                ).filter(
                    (holiday) =>
                        holiday.active,
                ),
            [
                holidaysQuery.data,
            ],
        )

    function toggleHoliday(
        holidayId: string,
    ) {
        setSelectedHolidays(
            (current) => {
                const next = {
                    ...current,
                }

                if (
                    next[holidayId]
                ) {
                    delete next[
                        holidayId
                    ]
                } else {
                    next[holidayId] =
                    {
                        holidayId,
                        rateType:
                            'HOLIDAY',
                    }
                }

                return next
            },
        )
    }

    function updateHolidayRateType(
        holidayId: string,
        rateType:
            ContractHolidayRateType,
    ) {
        setSelectedHolidays(
            (current) => ({
                ...current,

                [holidayId]: {
                    holidayId,
                    rateType,
                },
            }),
        )
    }

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        const overtime =
            Number(
                overtimeMultiplier,
            )

        if (
            Number.isNaN(
                overtime,
            ) ||
            overtime < 1
        ) {
            setValidationError(
                'Overtime multiplier must be at least 1.',
            )
            return
        }

        const doubleTime =
            Number(
                doubleTimeMultiplier,
            )

        if (
            Number.isNaN(
                doubleTime,
            ) ||
            doubleTime < 1
        ) {
            setValidationError(
                'Double time multiplier must be at least 1.',
            )
            return
        }

        for (const item of Object.values(selectedAdditionalItems)) {
            if (!item.locationId) {
                setValidationError('Every Additional Item must be assigned to a Location.')
                return
            }

            if (!Number.isInteger(item.quantity) || item.quantity <= 0) {
                setValidationError('Additional Item quantity must be greater than zero.')
                return
            }

            const unitPrice = Number(item.unitPrice)
            if (!Number.isFinite(unitPrice) || unitPrice < 0) {
                setValidationError('Additional Item unit price cannot be negative.')
                return
            }
        }

        try {
            await updateVersion
                .mutateAsync({
                    versionId,

                    request: {
                        invoiceGenerationFrequency,

                        invoiceGenerationMode,

                        allowEarlyCheckIn,

                        overtimeMultiplier:
                            overtimeMultiplier.trim(),

                        doubleTimeMultiplier:
                            doubleTimeMultiplier.trim(),

                        effectiveDate:
                            effectiveDate ||
                            null,

                        holidays:
                            Object.values(
                                selectedHolidays,
                            ),

                        additionalItems:
                            Object.values(
                                selectedAdditionalItems,
                            ),
                    },
                })

            navigate(
                `/clients/${clientId}?tab=contracts`,
                {
                    replace: true,
                },
            )
        } catch {
            // Error rendered below.
        }
    }

    const apiError =
        updateVersion.error instanceof
            ApiError
            ? updateVersion.error
            : null

    if (
        versionQuery.isLoading
    ) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading contract draft...
            </div>
        )
    }

    if (
        versionQuery.isError ||
        !versionQuery.data
    ) {
        return (
            <section className="mx-auto max-w-4xl">
                <Link
                    to={`/clients/${clientId}?tab=contracts`}
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Contracts
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load contract draft
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {versionQuery.error instanceof
                            ApiError
                            ? versionQuery
                                .error
                                .message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const version =
        versionQuery.data

    if (
        version.status !==
        'DRAFT'
    ) {
        return (
            <section className="mx-auto max-w-4xl">
                <Link
                    to={`/clients/${clientId}?tab=contracts`}
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Contracts
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        This version cannot be edited
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        Only draft contract
                        versions can be edited.
                    </p>
                </div>
            </section>
        )
    }

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to={`/clients/${clientId}?tab=contracts`}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Contracts
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <File06 className="size-6 text-gray-600" />
                </div>

                <div className="flex flex-wrap items-center gap-3">
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Edit contract draft
                    </h1>

                    <span className="rounded-full bg-yellow-50 px-2.5 py-1 text-xs font-semibold text-yellow-700">
                        Version{' '}
                        {version.version}
                    </span>
                </div>

                <p className="mt-1 text-sm text-gray-600">
                    Update the draft
                    contract configuration
                    before activation.
                </p>
            </div>

            {(validationError ||
                updateVersion.isError) && (
                    <div
                        role="alert"
                        className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                    >
                        <p className="text-sm font-semibold text-red-800">
                            Unable to update contract
                        </p>

                        <p className="mt-1 text-sm text-red-700">
                            {validationError ??
                                apiError?.message ??
                                'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

            <form
                onSubmit={
                    handleSubmit
                }
                className="space-y-6"
            >
                <FormCard
                    title="Invoice configuration"
                    description="Configure how invoices are generated for this contract."
                >
                    <FormField
                        label="Invoice frequency"
                    >
                        <select
                            value={
                                invoiceGenerationFrequency
                            }
                            onChange={(
                                event,
                            ) =>
                                setInvoiceGenerationFrequency(
                                    event
                                        .target
                                        .value as InvoiceGenerationFrequency,
                                )
                            }
                            className={
                                inputClasses
                            }
                        >
                            <option value="WEEKLY">
                                Weekly
                            </option>

                            <option value="BIWEEKLY">
                                Every two weeks
                            </option>

                            <option value="MONTHLY">
                                Monthly
                            </option>
                        </select>
                    </FormField>

                    <FormField
                        label="Invoice generation"
                    >
                        <select
                            value={
                                invoiceGenerationMode
                            }
                            onChange={(
                                event,
                            ) =>
                                setInvoiceGenerationMode(
                                    event
                                        .target
                                        .value as InvoiceGenerationMode,
                                )
                            }
                            className={
                                inputClasses
                            }
                        >
                            <option value="SINGLE_SITE">
                                Single Site
                            </option>

                            <option value="COMBINED_BY_CLIENT">
                                Combined By Client
                            </option>
                        </select>
                    </FormField>
                </FormCard>

                <FormCard
                    title="Time configuration"
                    description="Configure timekeeping rules for this contract."
                >
                    <FormField
                        label="Allow early check in"
                        description="Allow employees to check in before their scheduled start time."
                    >
                        <label className="inline-flex cursor-pointer items-center gap-3">
                            <input
                                type="checkbox"
                                checked={
                                    allowEarlyCheckIn
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setAllowEarlyCheckIn(
                                        event
                                            .target
                                            .checked,
                                    )
                                }
                                className="size-4 rounded border-gray-300"
                            />

                            <span className="text-sm font-medium text-gray-700">
                                {allowEarlyCheckIn
                                    ? 'On'
                                    : 'Off'}
                            </span>
                        </label>
                    </FormField>
                </FormCard>

                <FormCard
                    title="Rate multipliers"
                    description="Configure overtime and double-time multipliers."
                >
                    <FormField
                        label="Overtime multiplier"
                    >
                        <MultiplierInput
                            value={
                                overtimeMultiplier
                            }
                            onChange={
                                setOvertimeMultiplier
                            }
                        />
                    </FormField>

                    <FormField
                        label="Double time multiplier"
                    >
                        <MultiplierInput
                            value={
                                doubleTimeMultiplier
                            }
                            onChange={
                                setDoubleTimeMultiplier
                            }
                        />
                    </FormField>
                </FormCard>

                <FormCard
                    title="Effective date"
                    description="Configure when this contract version becomes effective."
                >
                    <FormField
                        label="Effective date"
                    >
                        <input
                            type="date"
                            value={
                                effectiveDate
                            }
                            onChange={(
                                event,
                            ) =>
                                setEffectiveDate(
                                    event
                                        .target
                                        .value,
                                )
                            }
                            className={
                                inputClasses
                            }
                        />
                    </FormField>
                </FormCard>

                <ContractAdditionalItemsEditor
                    clientId={clientId}
                    value={selectedAdditionalItems}
                    onChange={setSelectedAdditionalItems}
                />

                <FormCard
                    title="Holidays"
                    description="Select active company holidays that apply to this contract version."
                >
                    {holidaysQuery.isLoading && (
                        <p className="text-sm text-gray-500">
                            Loading holidays...
                        </p>
                    )}

                    {holidaysQuery.isError && (
                        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                            <p className="text-sm text-red-700">
                                Unable to load
                                holidays.
                            </p>
                        </div>
                    )}

                    {!holidaysQuery.isLoading &&
                        !holidaysQuery.isError &&
                        activeHolidays.length ===
                        0 && (
                            <div className="rounded-lg border border-gray-200 bg-gray-50 px-4 py-5">
                                <p className="text-sm font-semibold text-gray-900">
                                    No active holidays
                                </p>

                                <p className="mt-1 text-sm text-gray-500">
                                    There are no
                                    active company
                                    holidays for{' '}
                                    {currentYear}.
                                </p>
                            </div>
                        )}

                    {!holidaysQuery.isLoading &&
                        !holidaysQuery.isError &&
                        activeHolidays.length >
                        0 && (
                            <div className="divide-y divide-gray-200 rounded-lg border border-gray-200">
                                {activeHolidays.map(
                                    (
                                        holiday,
                                    ) => {
                                        const selected =
                                            selectedHolidays[
                                            holiday
                                                .id
                                            ]

                                        return (
                                            <div
                                                key={
                                                    holiday.id
                                                }
                                                className="flex flex-col gap-4 px-4 py-4 sm:flex-row sm:items-center sm:justify-between"
                                            >
                                                <label className="flex cursor-pointer items-start gap-3">
                                                    <input
                                                        type="checkbox"
                                                        checked={
                                                            Boolean(
                                                                selected,
                                                            )
                                                        }
                                                        onChange={() =>
                                                            toggleHoliday(
                                                                holiday.id,
                                                            )
                                                        }
                                                        className="mt-0.5 size-4 rounded border-gray-300"
                                                    />

                                                    <div>
                                                        <p className="text-sm font-medium text-gray-900">
                                                            {
                                                                holiday.name
                                                            }
                                                        </p>

                                                        <p className="mt-0.5 text-xs text-gray-500">
                                                            {formatDate(
                                                                holiday.date,
                                                            )}
                                                        </p>
                                                    </div>
                                                </label>

                                                {selected && (
                                                    <select
                                                        value={
                                                            selected.rateType
                                                        }
                                                        onChange={(
                                                            event,
                                                        ) =>
                                                            updateHolidayRateType(
                                                                holiday.id,
                                                                event
                                                                    .target
                                                                    .value as ContractHolidayRateType,
                                                            )
                                                        }
                                                        className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm font-medium text-gray-700 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                                                    >
                                                        <option value="HOLIDAY">
                                                            Holiday Rate
                                                        </option>

                                                        <option value="REGULAR">
                                                            Regular Rate
                                                        </option>
                                                    </select>
                                                )}
                                            </div>
                                        )
                                    },
                                )}
                            </div>
                        )}
                </FormCard>

                <div className="flex items-center justify-end gap-3">
                    <Link
                        to={`/clients/${clientId}?tab=contracts`}
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            updateVersion
                                .isPending
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {updateVersion.isPending
                            ? 'Saving...'
                            : 'Save changes'}
                    </button>
                </div>
            </form>
        </section>
    )
}

function MultiplierInput({
    value,
    onChange,
}: {
    value: string
    onChange: (
        value: string,
    ) => void
}) {
    return (
        <div className="relative">
            <input
                type="number"
                min="1"
                step="0.01"
                value={value}
                onChange={(event) =>
                    onChange(
                        event.target.value,
                    )
                }
                className={`${inputClasses} pr-8`}
            />

            <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-gray-500">
                x
            </span>
        </div>
    )
}

type FormCardProps = {
    title: string
    description: string
    children: ReactNode
}

function FormCard({
    title,
    description,
    children,
}: FormCardProps) {
    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-5">
                <h2 className="text-base font-semibold text-gray-900">
                    {title}
                </h2>

                <p className="mt-1 text-sm text-gray-500">
                    {description}
                </p>
            </div>

            <div className="space-y-6 px-6 py-6">
                {children}
            </div>
        </div>
    )
}

type FormFieldProps = {
    label: string
    description?: string
    children: ReactNode
}

function FormField({
    label,
    description,
    children,
}: FormFieldProps) {
    return (
        <div className="grid gap-2 sm:grid-cols-[220px_1fr] sm:gap-6">
            <div>
                <label className="text-sm font-semibold text-gray-700">
                    {label}
                </label>

                {description && (
                    <p className="mt-1 text-sm text-gray-500">
                        {description}
                    </p>
                )}
            </div>

            <div>
                {children}
            </div>
        </div>
    )
}

function formatDate(
    value: string,
): string {
    const [
        year,
        month,
        day,
    ] = value
        .split('-')
        .map(Number)

    return new Intl.DateTimeFormat(
        'en-US',
        {
            month: 'long',
            day: 'numeric',
            year: 'numeric',
        },
    ).format(
        new Date(
            year,
            month - 1,
            day,
        ),
    )
}

const inputClasses = [
    'h-10 w-full rounded-lg',
    'border border-gray-300',
    'bg-white px-3',
    'text-sm text-gray-900',
    'shadow-xs outline-none',
    'placeholder:text-gray-400',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
].join(' ')