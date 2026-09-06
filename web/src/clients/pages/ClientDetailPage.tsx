import {
    ArrowLeft,
    Building07,
    Edit03,
    Plus,
} from '@untitledui/icons'
import {
    Link,
    useParams,
    useSearchParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { ClientContractsTab } from '../../contracts/components/ClientContractsTab'
import { ClientPostOrdersTab } from '../../post-orders/components/ClientPostOrdersTab'
import { ClientTasksTab } from '../../client-tasks/components/ClientTasksTab'
import { ClientPatrolsTab } from '../../patrols/components/ClientPatrolsTab'
import { ClientPortalAdminPanel } from '../../client-portal/admin/ClientPortalAdminPanel'
import { useLocations } from '../../locations/hooks/useLocations'
import { useClient } from '../hooks/useClient'



export function ClientDetailPage() {
    const { clientId = '' } = useParams()
    const { hasPermission } = useAuth()

    const [
        searchParams,
        setSearchParams,
    ] = useSearchParams()

    function handleTabChange(
        tab:
            | 'general'
            | 'contracts'
            | 'post-orders'
            | 'tasks'
            | 'patrols'
            | 'portal',
    ) {
        if (tab === 'general') {
            setSearchParams({})
            return
        }

        setSearchParams({
            tab,
        })
    }


    const clientQuery =
        useClient(clientId)

    const locationsQuery =
        useLocations(clientId)

    const canUpdate =
        hasPermission(
            'client.update',
        )

    const canCreateLocation =
        hasPermission(
            'location.create',
        )

    const canViewContracts =
        hasPermission(
            'contract.view',
        )

    const canManagePortal =
        hasPermission(
            'client.portal.manage',
        )

    const requestedTab =
        searchParams.get('tab')

    const activeTab =
        requestedTab === 'contracts' &&
            canViewContracts
            ? 'contracts'
            : requestedTab ===
                'post-orders'
                ? 'post-orders'
                : requestedTab ===
                    'tasks'
                    ? 'tasks'
                    : requestedTab ===
                        'patrols'
                        ? 'patrols'
                        : requestedTab ===
                            'portal' &&
                            canManagePortal
                            ? 'portal'
                            : 'general'

    if (
        clientQuery.isLoading ||
        locationsQuery.isLoading
    ) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading client...
            </div>
        )
    }

    if (
        clientQuery.isError ||
        !clientQuery.data
    ) {
        const error =
            clientQuery.error

        return (
            <section className="mx-auto max-w-4xl">
                <Link
                    to="/clients"
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Clients
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load client
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {error instanceof ApiError
                            ? error.message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const client =
        clientQuery.data

    const locations =
        locationsQuery.data ?? []

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to="/clients"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Clients
            </Link>

            <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex items-start gap-4">
                    <div className="flex size-12 shrink-0 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                        <Building07 className="size-6 text-gray-600" />
                    </div>

                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <h1 className="text-2xl font-semibold text-gray-900">
                                {client.name}
                            </h1>

                            <StatusBadge
                                status={
                                    client.status
                                }
                            />
                        </div>

                        <p className="mt-1 font-mono text-sm text-gray-500">
                            {client.code}
                        </p>
                    </div>
                </div>

                {canUpdate && (
                    <Link
                        to={`/clients/${client.id}/edit`}
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        <Edit03 className="size-4" />
                        Edit client
                    </Link>
                )}
            </div>

            <div className="mb-6 border-b border-gray-200">
                <nav className="-mb-px flex gap-6">
                    <button
                        type="button"
                        onClick={() =>
                            handleTabChange(
                                'general',
                            )
                        }
                        className={[
                            'border-b-2 px-1 pb-3 text-sm font-semibold transition',
                            activeTab ===
                                'general'
                                ? 'border-gray-900 text-gray-900'
                                : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700',
                        ].join(' ')}
                    >
                        General
                    </button>

                    {canViewContracts && (
                        <button
                            type="button"
                            onClick={() =>
                                handleTabChange(
                                    'contracts',
                                )
                            }
                            className={[
                                'border-b-2 px-1 pb-3 text-sm font-semibold transition',
                                activeTab ===
                                    'contracts'
                                    ? 'border-gray-900 text-gray-900'
                                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700',
                            ].join(' ')}
                        >
                            Contracts
                        </button>
                    )}

                    <button
                        type="button"
                        onClick={() =>
                            handleTabChange(
                                'post-orders',
                            )
                        }
                        className={[
                            'border-b-2 px-1 pb-3 text-sm font-semibold transition',
                            activeTab ===
                                'post-orders'
                                ? 'border-gray-900 text-gray-900'
                                : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700',
                        ].join(' ')}
                    >
                        Post Orders
                    </button>

                    <button
                        type="button"
                        onClick={() =>
                            handleTabChange(
                                'patrols',
                            )
                        }
                        className={[
                            'border-b-2 px-1 pb-3 text-sm font-semibold transition',
                            activeTab ===
                                'patrols'
                                ? 'border-gray-900 text-gray-900'
                                : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700',
                        ].join(' ')}
                    >
                        Patrols
                    </button>

                    {canManagePortal && (
                        <button
                            type="button"
                            onClick={() =>
                                handleTabChange(
                                    'portal',
                                )
                            }
                            className={[
                                'border-b-2 px-1 pb-3 text-sm font-semibold transition',
                                activeTab ===
                                    'portal'
                                    ? 'border-gray-900 text-gray-900'
                                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700',
                            ].join(' ')}
                        >
                            Portal Access
                        </button>
                    )}


                    <button
                        type="button"
                        onClick={() =>
                            handleTabChange(
                                'tasks',
                            )
                        }
                        className={[
                            'border-b-2 px-1 pb-3 text-sm font-semibold transition',
                            activeTab ===
                                'tasks'
                                ? 'border-gray-900 text-gray-900'
                                : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700',
                        ].join(' ')}
                    >
                        Tasks
                    </button>
                </nav>
            </div>

            {activeTab ===
                'general' && (
                    <>
                        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                            <div className="border-b border-gray-200 px-6 py-5">
                                <h2 className="text-base font-semibold text-gray-900">
                                    Client information
                                </h2>

                                <p className="mt-1 text-sm text-gray-500">
                                    Basic client details.
                                </p>
                            </div>

                            <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                                <InfoItem
                                    label="Client code"
                                    value={
                                        client.code
                                    }
                                />

                                <InfoItem
                                    label="Status"
                                    value={formatStatus(
                                        client.status,
                                    )}
                                />

                                <InfoItem
                                    label="Client name"
                                    value={
                                        client.name
                                    }
                                />
                            </div>
                        </div>

                        <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                            <div className="border-b border-gray-200 px-6 py-5">
                                <h2 className="text-base font-semibold text-gray-900">
                                    Contact information
                                </h2>

                                <p className="mt-1 text-sm text-gray-500">
                                    Primary contact and billing details.
                                </p>
                            </div>

                            <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                                <InfoItem
                                    label="Contact name"
                                    value={
                                        client.contactName ??
                                        '—'
                                    }
                                />

                                <InfoItem
                                    label="Contact email"
                                    value={
                                        client.contactEmail ??
                                        '—'
                                    }
                                />

                                <InfoItem
                                    label="Contact phone"
                                    value={
                                        client.contactPhone ??
                                        '—'
                                    }
                                />

                                <InfoItem
                                    label="Billing email"
                                    value={
                                        client.billingEmail ??
                                        '—'
                                    }
                                />
                            </div>
                        </div>

                        <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                            <div className="border-b border-gray-200 px-6 py-5">
                                <h2 className="text-base font-semibold text-gray-900">
                                    Address
                                </h2>

                                <p className="mt-1 text-sm text-gray-500">
                                    Client billing or corporate address.
                                </p>
                            </div>

                            <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                                <InfoItem
                                    label="Address"
                                    value={
                                        client.address ??
                                        '—'
                                    }
                                />

                                <InfoItem
                                    label="Apt / Suite"
                                    value={
                                        client.aptSuite ??
                                        '—'
                                    }
                                />
                            </div>
                        </div>

                        <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                            <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                                <div>
                                    <div className="flex items-center gap-2">
                                        <h2 className="text-base font-semibold text-gray-900">
                                            Locations
                                        </h2>

                                        {!locationsQuery.isLoading && (
                                            <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                                                {
                                                    locations.length
                                                }
                                            </span>
                                        )}
                                    </div>

                                    <p className="mt-1 text-sm text-gray-500">
                                        Locations assigned to this client.
                                    </p>
                                </div>

                                {canCreateLocation && (
                                    <Link
                                        to={`/clients/${client.id}/locations/new`}
                                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                                    >
                                        <Plus className="size-4" />
                                        Add location
                                    </Link>
                                )}
                            </div>

                            {locationsQuery.isError && (
                                <div className="px-6 py-12 text-center">
                                    <p className="text-sm font-semibold text-gray-900">
                                        Unable to load locations
                                    </p>

                                    <p className="mt-1 text-sm text-gray-500">
                                        {locationsQuery.error instanceof
                                            ApiError
                                            ? locationsQuery
                                                .error
                                                .message
                                            : 'An unexpected error occurred.'}
                                    </p>
                                </div>
                            )}

                            {!locationsQuery.isError &&
                                locations.length ===
                                0 && (
                                    <div className="px-6 py-12 text-center">
                                        <p className="text-sm font-semibold text-gray-900">
                                            No locations yet
                                        </p>

                                        <p className="mt-1 text-sm text-gray-500">
                                            Add the first location for this client.
                                        </p>

                                        {canCreateLocation && (
                                            <Link
                                                to={`/clients/${client.id}/locations/new`}
                                                className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                                            >
                                                <Plus className="size-4" />
                                                Add location
                                            </Link>
                                        )}
                                    </div>
                                )}

                            {!locationsQuery.isError &&
                                locations.length >
                                0 && (
                                    <div className="divide-y divide-gray-200">
                                        {locations.map(
                                            (
                                                location,
                                            ) => (
                                                <div
                                                    key={
                                                        location.id
                                                    }
                                                    className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-center sm:justify-between"
                                                >
                                                    <div className="min-w-0">
                                                        <div className="flex flex-wrap items-center gap-2">
                                                            <p className="text-sm font-semibold text-gray-900">
                                                                {
                                                                    location.name
                                                                }
                                                            </p>

                                                            <StatusBadge
                                                                status={
                                                                    location.status
                                                                }
                                                            />
                                                        </div>

                                                        <p className="mt-1 text-sm text-gray-500">
                                                            {formatLocationAddress(
                                                                location,
                                                            )}
                                                        </p>
                                                    </div>

                                                    <Link
                                                        to={`/locations/${location.id}`}
                                                        className="shrink-0 text-sm font-semibold text-gray-600 hover:text-gray-900"
                                                    >
                                                        View
                                                    </Link>
                                                </div>
                                            ),
                                        )}
                                    </div>
                                )}
                        </div>
                    </>
                )}

            {activeTab ===
                'contracts' &&
                canViewContracts && (
                    <ClientContractsTab
                        clientId={
                            client.id
                        }
                    />
                )}

            {activeTab ===
                'post-orders' && (
                    <ClientPostOrdersTab
                        clientId={
                            client.id
                        }
                        locations={
                            locations
                        }
                        canManage={
                            canUpdate
                        }
                    />
                )}

            {activeTab ===
                'patrols' && (
                    <ClientPatrolsTab
                        clientId={
                            client.id
                        }
                        locations={
                            locations
                        }
                        canManage={
                            canUpdate
                        }
                    />
                )}

            {activeTab ===
                'tasks' && (
                    <ClientTasksTab
                        clientId={
                            client.id
                        }
                        locations={
                            locations
                        }
                        canManage={
                            canUpdate
                        }
                    />
                )}


            {activeTab ===
                'portal' &&
                canManagePortal && (
                    <ClientPortalAdminPanel
                        clientId={
                            client.id
                        }
                    />
                )}
        </section>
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

    return (
        <span
            className={[
                'inline-flex items-center gap-1.5 rounded-full px-2 py-1 text-xs font-medium',
                active
                    ? 'bg-green-50 text-green-700'
                    : 'bg-gray-100 text-gray-600',
            ].join(' ')}
        >
            <span
                className={[
                    'size-1.5 rounded-full',
                    active
                        ? 'bg-green-500'
                        : 'bg-gray-400',
                ].join(' ')}
            />

            {formatStatus(status)}
        </span>
    )
}

function formatStatus(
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

function formatLocationAddress(
    location: {
        addressLine1: string | null
        city: string | null
        state: string | null
        postalCode: string | null
        country: string | null
    },
): string {
    const cityState = [
        location.city,
        location.state,
    ]
        .filter(Boolean)
        .join(', ')

    return (
        [
            location.addressLine1,
            cityState || null,
            location.postalCode,
            location.country,
        ]
            .filter(Boolean)
            .join(' · ') ||
        'No address provided'
    )
}