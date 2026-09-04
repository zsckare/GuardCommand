import {
    File06,
    Plus,
} from '@untitledui/icons'
import type {
    ReactNode,
} from 'react'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useActivateContractVersion } from '../hooks/useActivateContractVersion'
import { useClientContract } from '../hooks/useClientContract'
import { useContractVersions } from '../hooks/useContractVersions'
import { useCreateContractRevision } from '../hooks/useCreateContractRevision'
import type {
    ContractVersion,
} from '../types'

type ClientContractsTabProps = {
    clientId: string
}

export function ClientContractsTab({
    clientId,
}: ClientContractsTabProps) {
    const { hasPermission } =
        useAuth()

    const contractQuery =
        useClientContract(
            clientId,
        )

    const versionsQuery =
        useContractVersions(
            contractQuery.data?.id ?? '',
        )

    const activateVersion =
        useActivateContractVersion()

    const createRevision =
        useCreateContractRevision()

    const canCreate =
        hasPermission(
            'contract.create',
        )

    const canUpdate =
        hasPermission(
            'contract.update',
        )

    const canActivate =
        hasPermission(
            'contract.activate',
        )

    async function handleCreateRevision(
        contractId: string,
    ) {
        try {
            await createRevision
                .mutateAsync({
                    contractId,
                    request: {},
                })
        } catch {
            // Mutation error rendered below.
        }
    }

    async function handleActivate(
        versionId: string,
    ) {
        try {
            await activateVersion
                .mutateAsync(
                    versionId,
                )
        } catch {
            // Mutation error rendered below.
        }
    }

    if (
        contractQuery.isLoading
    ) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                <p className="text-sm text-gray-500">
                    Loading contract...
                </p>
            </div>
        )
    }

    /*
     * A 404 means this client simply
     * does not have a contract yet.
     */
    if (
        contractQuery.isError
    ) {
        const error =
            contractQuery.error

        const noContract =
            error instanceof ApiError &&
            error.status === 404

        if (noContract) {
            return (
                <EmptyContractState
                    clientId={
                        clientId
                    }
                    canCreate={
                        canCreate
                    }
                />
            )
        }

        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                <p className="text-sm font-semibold text-gray-900">
                    Unable to load contract
                </p>

                <p className="mt-1 text-sm text-gray-500">
                    {error instanceof
                        ApiError
                        ? error.message
                        : 'An unexpected error occurred.'}
                </p>
            </div>
        )
    }

    const contract =
        contractQuery.data

    if (!contract) {
        return (
            <EmptyContractState
                clientId={
                    clientId
                }
                canCreate={
                    canCreate
                }
            />
        )
    }


    const activeVersion =
        contract.activeVersion

    const draftVersion =
        contract.draftVersion

    return (
        <div className="space-y-6">
            {createRevision.isError && (
                <div
                    role="alert"
                    className="rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                >
                    <p className="text-sm font-semibold text-red-800">
                        Unable to create revision
                    </p>

                    <p className="mt-1 text-sm text-red-700">
                        {createRevision.error instanceof
                            ApiError
                            ? createRevision
                                .error
                                .message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            )}

            {activateVersion.isError && (
                <div
                    role="alert"
                    className="rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                >
                    <p className="text-sm font-semibold text-red-800">
                        Unable to activate contract
                    </p>

                    <p className="mt-1 text-sm text-red-700">
                        {activateVersion.error instanceof
                            ApiError
                            ? activateVersion
                                .error
                                .message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            )}

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Contract
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Commercial and billing
                            configuration for this
                            client.
                        </p>
                    </div>

                    {activeVersion &&
                        !draftVersion &&
                        canUpdate && (
                            <button
                                type="button"
                                disabled={
                                    createRevision
                                        .isPending
                                }
                                onClick={() =>
                                    void handleCreateRevision(
                                        contract.id,
                                    )
                                }
                                className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                {createRevision
                                    .isPending
                                    ? 'Creating revision...'
                                    : 'Create revision'}
                            </button>
                        )}
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Contract number"
                        value={
                            contract
                                .contractNumber
                        }
                    />

                    <InfoItem
                        label="Contract name"
                        value={
                            contract.name
                        }
                    />

                    <InfoItem
                        label="Active version"
                        value={
                            activeVersion
                                ? `Version ${activeVersion.version}`
                                : 'None'
                        }
                    />

                    <InfoItem
                        label="Draft version"
                        value={
                            draftVersion
                                ? `Version ${draftVersion.version}`
                                : 'None'
                        }
                    />
                </div>
            </div>

            {activeVersion && (
                <ContractVersionCard
                    version={
                        activeVersion
                    }
                    title="Active version"
                    description="This is the version currently in effect for this client."
                />
            )}

            {draftVersion && (
                <ContractVersionCard
                    version={
                        draftVersion
                    }
                    title="Draft version"
                    description="This version contains changes that are not active yet."
                    actions={
                        <div className="flex items-center gap-2">
                            {canUpdate && (
                                <Link
                                    to={`/clients/${clientId}/contracts/${contract.id}/versions/${draftVersion.id}/edit`}
                                    className="inline-flex h-9 items-center justify-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                                >
                                    Edit draft
                                </Link>
                            )}

                            {canActivate && (
                                <button
                                    type="button"
                                    disabled={
                                        activateVersion
                                            .isPending
                                    }
                                    onClick={() =>
                                        void handleActivate(
                                            draftVersion.id,
                                        )
                                    }
                                    className="inline-flex h-9 items-center justify-center rounded-lg bg-gray-900 px-3 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                                >
                                    {activateVersion
                                        .isPending
                                        ? 'Activating...'
                                        : 'Activate'}
                                </button>
                            )}
                        </div>
                    }
                />
            )}

            {!activeVersion &&
                !draftVersion && (
                    <div className="rounded-xl border border-gray-200 bg-white px-6 py-12 text-center shadow-xs">
                        <p className="text-sm font-semibold text-gray-900">
                            No contract versions
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            This contract does
                            not have any versions
                            configured.
                        </p>
                    </div>
                )}

            <ContractVersionHistory
                clientId={clientId}
                contractId={contract.id}
                versions={
                    versionsQuery.data ?? []
                }
                isLoading={
                    versionsQuery.isLoading
                }
                isError={
                    versionsQuery.isError
                }
            />
        </div>
    )
}

function EmptyContractState({
    clientId,
    canCreate,
}: {
    clientId: string
    canCreate: boolean
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
            <div className="mx-auto flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                <File06 className="size-6 text-gray-500" />
            </div>

            <h2 className="mt-4 text-sm font-semibold text-gray-900">
                No contract configured
            </h2>

            <p className="mx-auto mt-1 max-w-md text-sm text-gray-500">
                Create the first contract
                for this client to configure
                invoice rules, multipliers
                and holidays.
            </p>

            {canCreate && (
                <Link
                    to={`/clients/${clientId}/contracts/new`}
                    className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                >
                    <Plus className="size-4" />

                    Create contract
                </Link>
            )}
        </div>
    )
}

function ContractVersionCard({
    version,
    title,
    description,
    actions,
}: {
    version: ContractVersion
    title: string
    description: string
    actions?: ReactNode
}) {
    return (
        <div className="space-y-6">
            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <h2 className="text-base font-semibold text-gray-900">
                                {title}
                            </h2>

                            <StatusBadge
                                status={
                                    version.status
                                }
                            />
                        </div>

                        <p className="mt-1 text-sm text-gray-500">
                            {description}
                        </p>
                    </div>

                    <div className="flex items-center gap-3">
                        <div className="text-sm font-semibold text-gray-700">
                            Version{' '}
                            {version.version}
                        </div>

                        {actions}
                    </div>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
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
                            version
                                .effectiveDate
                                ? formatDate(
                                    version
                                        .effectiveDate,
                                )
                                : 'Not configured'
                        }
                    />
                </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Invoice configuration
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Rules used when
                        generating invoices for
                        this contract version.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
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
                            version
                                .allowEarlyCheckIn
                                ? 'On'
                                : 'Off'
                        }
                    />
                </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Multipliers
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Billing multipliers
                        for this contract
                        version.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Overtime multiplier"
                        value={`${version.overtimeMultiplier}x`}
                    />

                    <InfoItem
                        label="Double time multiplier"
                        value={`${version.doubleTimeMultiplier}x`}
                    />
                </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Additional Items
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Billable items configured for this contract version.
                    </p>
                </div>

                {version.additionalItems.length === 0 ? (
                    <div className="px-6 py-12 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            No Additional Items selected
                        </p>
                    </div>
                ) : (
                    <div className="divide-y divide-gray-200">
                        {version.additionalItems.map((item) => (
                            <div
                                key={item.id}
                                className="flex flex-col gap-3 px-6 py-4 sm:flex-row sm:items-center sm:justify-between"
                            >
                                <div>
                                    <p className="text-xs font-medium uppercase tracking-wide text-gray-500">
                                        {item.locationName ?? 'Unassigned Location'}
                                    </p>
                                    <p className="mt-1 text-sm font-medium text-gray-900">
                                        {item.itemName}
                                    </p>
                                    {item.itemDescription && (
                                        <p className="mt-0.5 text-xs text-gray-500">
                                            {item.itemDescription}
                                        </p>
                                    )}
                                </div>
                                <div className="text-sm text-gray-600">
                                    {item.quantity} × {formatCurrency(item.unitPrice)} ={' '}
                                    <span className="font-semibold text-gray-900">
                                        {formatCurrency(item.lineTotal)}
                                    </span>
                                </div>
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
                        Holidays configured
                        for this contract
                        version.
                    </p>
                </div>

                {version.holidays
                    .length === 0 ? (
                    <div className="px-6 py-12 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            No holidays selected
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            This contract
                            version does not
                            have any holiday
                            rules configured.
                        </p>
                    </div>
                ) : (
                    <div className="divide-y divide-gray-200">
                        {version.holidays.map(
                            (
                                holiday,
                            ) => (
                                <div
                                    key={
                                        holiday.id
                                    }
                                    className="flex items-center justify-between gap-4 px-6 py-4"
                                >
                                    <div>
                                        <p className="text-sm font-medium text-gray-900">
                                            {
                                                holiday
                                                    .holidayName
                                            }
                                        </p>

                                        <p className="mt-0.5 text-xs text-gray-500">
                                            {formatDate(
                                                holiday
                                                    .holidayDate,
                                            )}
                                        </p>
                                    </div>

                                    <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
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
    )
}

function ContractVersionHistory({
    clientId,
    contractId,
    versions,
    isLoading,
    isError,
}: {
    clientId: string
    contractId: string
    versions: ContractVersion[]
    isLoading: boolean
    isError: boolean
}) {
    if (isLoading) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-10 text-center shadow-xs">
                <p className="text-sm text-gray-500">
                    Loading version history...
                </p>
            </div>
        )
    }

    if (isError) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-10 text-center shadow-xs">
                <p className="text-sm font-semibold text-gray-900">
                    Unable to load version history
                </p>

                <p className="mt-1 text-sm text-gray-500">
                    An unexpected error occurred
                    while loading contract
                    versions.
                </p>
            </div>
        )
    }

    if (
        versions.length === 0
    ) {
        return null
    }

    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-5">
                <h2 className="text-base font-semibold text-gray-900">
                    Version history
                </h2>

                <p className="mt-1 text-sm text-gray-500">
                    Previous and current
                    versions of this client
                    contract.
                </p>
            </div>

            <div className="divide-y divide-gray-200">
                {versions.map(
                    (version) => (
                        <div
                            key={
                                version.id
                            }
                            className="flex flex-col gap-3 px-6 py-4 sm:flex-row sm:items-center sm:justify-between"
                        >
                            <div>
                                <div className="flex flex-wrap items-center gap-2">
                                    <p className="text-sm font-semibold text-gray-900">
                                        Version{' '}
                                        {
                                            version.version
                                        }
                                    </p>

                                    <StatusBadge
                                        status={
                                            version.status
                                        }
                                    />
                                </div>

                                <p className="mt-1 text-xs text-gray-500">
                                    {version
                                        .effectiveDate
                                        ? `Effective ${formatDate(
                                            version
                                                .effectiveDate,
                                        )}`
                                        : 'No effective date configured'}
                                </p>
                            </div>

                            <div className="flex items-center gap-4">
                                <div className="text-sm text-gray-500">
                                    {formatValue(
                                        version
                                            .invoiceGenerationFrequency,
                                    )}

                                    {' · '}

                                    {formatValue(
                                        version
                                            .invoiceGenerationMode,
                                    )}
                                </div>

                                <Link
                                    to={`/clients/${clientId}/contracts/${contractId}/versions/${version.id}`}
                                    className="inline-flex h-9 items-center justify-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                                >
                                    View
                                </Link>
                            </div>
                        </div>
                    ),
                )}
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
    const draft =
        status === 'DRAFT'

    const active =
        status === 'ACTIVE'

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

            {formatValue(status)}
        </span>
    )
}

function formatCurrency(value: string) {
    const number = Number(value)

    return new Intl.NumberFormat('en-US', {
        style: 'currency',
        currency: 'USD',
    }).format(Number.isFinite(number) ? number : 0)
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