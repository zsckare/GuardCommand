import {
    ArrowLeft,
    Edit03,
    MarkerPin01,
} from '@untitledui/icons'
import {
    Link,
    useParams,
} from 'react-router-dom'
import { Plus } from '@untitledui/icons'
import { useSites } from '../../sites/hooks/useSites'
import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useEmployees } from '../../employees/hooks/useEmployees'
import { useClient } from '../../clients/hooks/useClient'
import { useLocation } from '../hooks/useLocation'
import { useBranch } from '../../branches/hooks/useBranch'

export function LocationDetailPage() {
    const { locationId = '' } = useParams()
    const { hasPermission } = useAuth()

    const locationQuery =
        useLocation(locationId)

    const employeesQuery =
        useEmployees()

    const location =
        locationQuery.data

    const branchQuery =
        useBranch(
            locationQuery.data?.branchId ?? '',
        )
    const clientQuery =
        useClient(
            location?.clientId ?? '',
        )

    const canUpdate =
        hasPermission('location.update')

    const sitesQuery =
        useSites(locationId)

    const canCreateSite =
        hasPermission('site.create')
    if (
        locationQuery.isLoading ||
        employeesQuery.isLoading ||
        (
            location &&
            clientQuery.isLoading
        )
    ) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading location...
            </div>
        )
    }

    if (
        locationQuery.isError ||
        !location
    ) {
        const error =
            locationQuery.error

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
                        Unable to load location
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

    const supervisor =
        employeesQuery.data?.find(
            (employee) =>
                employee.id ===
                location.supervisorEmployeeId,
        )

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to={
                    client
                        ? `/clients/${client.id}`
                        : '/clients'
                }
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                {client?.name ?? 'Client'}
            </Link>

            <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex items-start gap-4">
                    <div className="flex size-12 shrink-0 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                        <MarkerPin01 className="size-6 text-gray-600" />
                    </div>

                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <h1 className="text-2xl font-semibold text-gray-900">
                                {location.name}
                            </h1>

                            <StatusBadge
                                status={location.status}
                            />
                        </div>

                        <p className="mt-1 text-sm text-gray-500">
                            {client?.name ??
                                'Client unavailable'}
                        </p>
                    </div>
                </div>

                {canUpdate && (
                    <Link
                        to={`/locations/${location.id}/edit`}
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        <Edit03 className="size-4" />
                        Edit location
                    </Link>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Location information
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Basic operational details.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Name"
                        value={location.name}
                    />

                    <InfoItem
                        label="Status"
                        value={formatStatus(
                            location.status,
                        )}
                    />

                    <InfoItem
                        label="Supervisor"
                        value={
                            supervisor
                                ? `${supervisor.firstName} ${supervisor.lastName}`
                                : 'Not assigned'
                        }
                    />

                    <InfoItem
                        label="Timezone"
                        value={
                            location.timezone ??
                            'Not configured'
                        }

                    />
                    <InfoItem
                        label="Branch"
                        value={
                            location.branchId
                                ? branchQuery.isLoading
                                    ? 'Loading...'
                                    : branchQuery.data
                                        ? `${branchQuery.data.code} — ${branchQuery.data.name}`
                                        : 'Unable to load branch'
                                : 'Not assigned'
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
                        Physical address for this location.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Address line 1"
                        value={
                            location.addressLine1 ??
                            '—'
                        }
                    />

                    <InfoItem
                        label="Address line 2"
                        value={
                            location.addressLine2 ??
                            '—'
                        }
                    />

                    <InfoItem
                        label="City"
                        value={
                            location.city ?? '—'
                        }
                    />

                    <InfoItem
                        label="State"
                        value={
                            location.state ?? '—'
                        }
                    />

                    <InfoItem
                        label="Postal code"
                        value={
                            location.postalCode ??
                            '—'
                        }
                    />

                    <InfoItem
                        label="Country"
                        value={
                            location.country ??
                            '—'
                        }
                    />
                </div>
            </div>

            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Rates
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Default pay and billing rates.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Pay rate"
                        value={
                            location.payRate
                                ? formatCurrency(
                                    location.payRate,
                                )
                                : 'Not configured'
                        }
                    />

                    <InfoItem
                        label="Bill rate"
                        value={
                            location.billRate
                                ? formatCurrency(
                                    location.billRate,
                                )
                                : 'Not configured'
                        }
                    />
                </div>
            </div>

            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Billing
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Invoice settings for this location.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="PO number"
                        value={
                            location.purchaseOrderNumber ||
                            'Not configured'
                        }
                    />

                    <InfoItem
                        label="Sales tax rate"
                        value={`${formatDecimal(
                            location.salesTaxRate,
                        )}%`}
                    />
                </div>
            </div>

            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Geofence
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Geographic restrictions for this location.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Status"
                        value={
                            location.geofenceActive
                                ? 'Enabled'
                                : 'Disabled'
                        }
                    />

                    <InfoItem
                        label="Radius"
                        value={
                            location.geofenceActive &&
                                location.geofenceRadius
                                ? `${formatDecimal(
                                    location.geofenceRadius,
                                )} mi`
                                : '—'
                        }
                    />
                </div>
            </div>

            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                    <div>
                        <div className="flex items-center gap-2">
                            <h2 className="text-base font-semibold text-gray-900">
                                Sites
                            </h2>

                            {!sitesQuery.isLoading && (
                                <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                                    {sitesQuery.data?.length ?? 0}
                                </span>
                            )}
                        </div>

                        <p className="mt-1 text-sm text-gray-500">
                            Sites assigned to this location.
                        </p>
                    </div>

                    {canCreateSite && (
                        <Link
                            to={`/locations/${location.id}/sites/new`}
                            className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                        >
                            <Plus className="size-4" />
                            Add site
                        </Link>
                    )}
                </div>

                {sitesQuery.isError && (
                    <div className="px-6 py-12 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load sites
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {sitesQuery.error instanceof ApiError
                                ? sitesQuery.error.message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!sitesQuery.isError &&
                    (sitesQuery.data?.length ?? 0) === 0 && (
                        <div className="px-6 py-12 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                No sites yet
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Add the first site for this location.
                            </p>

                            {canCreateSite && (
                                <Link
                                    to={`/locations/${location.id}/sites/new`}
                                    className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                                >
                                    <Plus className="size-4" />
                                    Add site
                                </Link>
                            )}
                        </div>
                    )}

                {!sitesQuery.isError &&
                    (sitesQuery.data?.length ?? 0) > 0 && (
                        <div className="divide-y divide-gray-200">
                            {sitesQuery.data?.map((site) => (
                                <div
                                    key={site.id}
                                    className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-center sm:justify-between"
                                >
                                    <div className="min-w-0">
                                        <div className="flex flex-wrap items-center gap-2">
                                            <p className="text-sm font-semibold text-gray-900">
                                                {site.name}
                                            </p>

                                            <StatusBadge
                                                status={site.status}
                                            />
                                        </div>

                                        <div className="mt-1 flex flex-wrap gap-x-4 gap-y-1 text-sm text-gray-500">
                                            <span>
                                                Pay:{' '}
                                                {site.payRate
                                                    ? formatCurrency(
                                                        site.payRate,
                                                    )
                                                    : 'Location default'}
                                            </span>

                                            <span>
                                                Bill:{' '}
                                                {site.billRate
                                                    ? formatCurrency(
                                                        site.billRate,
                                                    )
                                                    : 'Location default'}
                                            </span>

                                            {site.geofenceActive && (
                                                <span>
                                                    Geofence:{' '}
                                                    {site.geofenceRadius
                                                        ? `${formatDecimal(
                                                            site.geofenceRadius,
                                                        )} mi`
                                                        : 'Enabled'}
                                                </span>
                                            )}
                                        </div>
                                    </div>

                                    <Link
                                        to={`/sites/${site.id}`}
                                        className="shrink-0 text-sm font-semibold text-gray-600 hover:text-gray-900"
                                    >
                                        View
                                    </Link>
                                </div>
                            ))}
                        </div>
                    )}
            </div>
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
        .replace(/\b\w/g, (letter) =>
            letter.toUpperCase(),
        )
}

function formatCurrency(
    value: string,
): string {
    const amount =
        Number.parseFloat(value)

    if (Number.isNaN(amount)) {
        return value
    }

    return new Intl.NumberFormat(
        'en-US',
        {
            style: 'currency',
            currency: 'USD',
            minimumFractionDigits: 2,
            maximumFractionDigits: 2,
        },
    ).format(amount)
}

function formatDecimal(
    value: string,
): string {
    const amount =
        Number.parseFloat(value)

    if (Number.isNaN(amount)) {
        return value
    }

    return amount.toFixed(2)
}