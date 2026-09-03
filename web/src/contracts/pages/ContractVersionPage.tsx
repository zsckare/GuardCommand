import {
    ArrowLeft,
    File06,
} from '@untitledui/icons'
import {
    Link,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useContractVersion } from '../hooks/useContractVersion'

export function ContractVersionPage() {
    const {
        clientId = '',
        versionId = '',
    } = useParams()

    const versionQuery =
        useContractVersion(
            versionId,
        )

    if (versionQuery.isLoading) {
        return (
            <div className="py-16 text-center">
                <p className="text-sm text-gray-500">
                    Loading contract version...
                </p>
            </div>
        )
    }

    if (
        versionQuery.isError ||
        !versionQuery.data
    ) {
        return (
            <section className="mx-auto max-w-4xl">
                <BackLink
                    clientId={
                        clientId
                    }
                />

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load contract version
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

    return (
        <section className="mx-auto max-w-4xl">
            <BackLink
                clientId={
                    clientId
                }
            />

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <File06 className="size-6 text-gray-600" />
                </div>

                <div className="flex flex-wrap items-center gap-3">
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Contract Version{' '}
                        {version.version}
                    </h1>

                    <StatusBadge
                        status={
                            version.status
                        }
                    />
                </div>

                <p className="mt-1 text-sm text-gray-600">
                    View the configuration
                    stored for this contract
                    version.
                </p>
            </div>

            <div className="space-y-6">
                <Card
                    title="Version information"
                    description="General information about this contract version."
                >
                    <InfoItem
                        label="Version"
                        value={`Version ${version.version}`}
                    />

                    <InfoItem
                        label="Status"
                        value={formatValue(
                            version.status,
                        )}
                    />

                    <InfoItem
                        label="Effective date"
                        value={
                            version.effectiveDate
                                ? formatDate(
                                    version.effectiveDate,
                                )
                                : 'Not configured'
                        }
                    />
                </Card>

                <Card
                    title="Invoice configuration"
                    description="Invoice generation rules stored in this version."
                >
                    <InfoItem
                        label="Invoice frequency"
                        value={formatValue(
                            version
                                .invoiceGenerationFrequency,
                        )}
                    />

                    <InfoItem
                        label="Invoice generation"
                        value={formatValue(
                            version
                                .invoiceGenerationMode,
                        )}
                    />

                    <InfoItem
                        label="Allow early check in"
                        value={
                            version.allowEarlyCheckIn
                                ? 'On'
                                : 'Off'
                        }
                    />
                </Card>

                <Card
                    title="Rate multipliers"
                    description="Overtime and double-time configuration stored in this version."
                >
                    <InfoItem
                        label="Overtime multiplier"
                        value={`${version.overtimeMultiplier}x`}
                    />

                    <InfoItem
                        label="Double time multiplier"
                        value={`${version.doubleTimeMultiplier}x`}
                    />
                </Card>

                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            Additional Items
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Billable items stored in this contract version.
                        </p>
                    </div>

                    {version.additionalItems.length === 0 ? (
                        <div className="px-6 py-12 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                No Additional Items
                            </p>
                            <p className="mt-1 text-sm text-gray-500">
                                This version does not contain any Additional Items.
                            </p>
                        </div>
                    ) : (
                        <div className="divide-y divide-gray-200">
                            {version.additionalItems.map((item) => (
                                <div
                                    key={item.id}
                                    className="grid gap-4 px-6 py-4 sm:grid-cols-[minmax(0,1fr)_100px_130px_130px] sm:items-center"
                                >
                                    <div className="min-w-0">
                                        <p className="text-sm font-medium text-gray-900">
                                            {item.itemName}
                                        </p>
                                        {item.itemDescription && (
                                            <p className="mt-0.5 text-xs text-gray-500">
                                                {item.itemDescription}
                                            </p>
                                        )}
                                    </div>
                                    <InfoValue label="Qty" value={String(item.quantity)} />
                                    <InfoValue label="Unit price" value={formatCurrency(item.unitPrice)} />
                                    <InfoValue label="Total" value={formatCurrency(item.lineTotal)} />
                                </div>
                            ))}
                        </div>
                    )}
                </div>

                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            Holidays
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Holiday rules stored
                            in this contract
                            version.
                        </p>
                    </div>

                    {version.holidays.length ===
                        0 ? (
                        <div className="px-6 py-12 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                No holidays selected
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                This version does
                                not contain any
                                holiday rules.
                            </p>
                        </div>
                    ) : (
                        <div className="divide-y divide-gray-200">
                            {version.holidays.map(
                                (holiday) => (
                                    <div
                                        key={
                                            holiday.id
                                        }
                                        className="flex flex-col gap-3 px-6 py-4 sm:flex-row sm:items-center sm:justify-between"
                                    >
                                        <div>
                                            <p className="text-sm font-medium text-gray-900">
                                                {
                                                    holiday.holidayName
                                                }
                                            </p>

                                            <p className="mt-0.5 text-xs text-gray-500">
                                                {formatDate(
                                                    holiday.holidayDate,
                                                )}
                                            </p>
                                        </div>

                                        <span className="w-fit rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                                            {holiday.rateType ===
                                                'HOLIDAY'
                                                ? 'Holiday rate'
                                                : 'Regular rate'}
                                        </span>
                                    </div>
                                ),
                            )}
                        </div>
                    )}
                </div>
            </div>

            <div className="mt-6 flex justify-end">
                <Link
                    to={`/clients/${clientId}?tab=contracts`}
                    className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                >
                    Back to contract
                </Link>
            </div>
        </section>
    )
}

function InfoValue({ label, value }: { label: string; value: string }) {
    return (
        <div>
            <p className="text-xs font-medium uppercase tracking-wide text-gray-500">{label}</p>
            <p className="mt-1 text-sm font-semibold text-gray-900">{value}</p>
        </div>
    )
}

function formatCurrency(value: string) {
    const number = Number(value)

    return new Intl.NumberFormat('en-US', {
        style: 'currency',
        currency: 'USD',
    }).format(Number.isFinite(number) ? number : 0)
}

function BackLink({
    clientId,
}: {
    clientId: string
}) {
    return (
        <Link
            to={`/clients/${clientId}?tab=contracts`}
            className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
        >
            <ArrowLeft className="size-4" />

            Contracts
        </Link>
    )
}

function Card({
    title,
    description,
    children,
}: {
    title: string
    description: string
    children: React.ReactNode
}) {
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

            <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                {children}
            </div>
        </div>
    )
}

function InfoItem({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div>
            <p className="text-xs font-medium text-gray-500">
                {label}
            </p>

            <p className="mt-1 text-sm font-medium text-gray-900">
                {value}
            </p>
        </div>
    )
}

function StatusBadge({
    status,
}: {
    status: string
}) {
    const active =
        status === 'ACTIVE'

    const draft =
        status === 'DRAFT'

    const classes =
        active
            ? 'bg-green-50 text-green-700'
            : draft
                ? 'bg-yellow-50 text-yellow-700'
                : 'bg-gray-100 text-gray-600'

    const dotClasses =
        active
            ? 'bg-green-500'
            : draft
                ? 'bg-yellow-500'
                : 'bg-gray-400'

    return (
        <span
            className={[
                'inline-flex items-center gap-1.5 rounded-full px-2 py-1 text-xs font-medium',
                classes,
            ].join(' ')}
        >
            <span
                className={[
                    'size-1.5 rounded-full',
                    dotClasses,
                ].join(' ')}
            />

            {formatValue(
                status,
            )}
        </span>
    )
}

function formatValue(
    value: string,
): string {
    return value
        .toLowerCase()
        .replaceAll('_', ' ')
        .replace(
            /\b\w/g,
            (letter) =>
                letter.toUpperCase(),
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