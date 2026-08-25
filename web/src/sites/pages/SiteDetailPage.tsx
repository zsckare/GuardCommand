import {
    ArrowLeft,
    Building02,
    Edit03,
} from '@untitledui/icons'
import {
    Link,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useLocation } from '../../locations/hooks/useLocation'
import { useSite } from '../hooks/useSite'

export function SiteDetailPage() {
    const { siteId = '' } = useParams()
    const { hasPermission } = useAuth()

    const siteQuery =
        useSite(siteId)

    const site =
        siteQuery.data

    const locationQuery =
        useLocation(
            site?.locationId ?? '',
        )

    const canUpdate =
        hasPermission('site.update')

    if (
        siteQuery.isLoading ||
        (
            site &&
            locationQuery.isLoading
        )
    ) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading site...
            </div>
        )
    }

    if (
        siteQuery.isError ||
        !site
    ) {
        const error =
            siteQuery.error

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
                        Unable to load site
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

    const location =
        locationQuery.data

    const effectivePayRate =
        site.payRate ??
        location?.payRate ??
        null

    const effectiveBillRate =
        site.billRate ??
        location?.billRate ??
        null

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to={
                    location
                        ? `/locations/${location.id}`
                        : '/clients'
                }
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                {location?.name ??
                    'Location'}
            </Link>

            <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex items-start gap-4">
                    <div className="flex size-12 shrink-0 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                        <Building02 className="size-6 text-gray-600" />
                    </div>

                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <h1 className="text-2xl font-semibold text-gray-900">
                                {site.name}
                            </h1>

                            <StatusBadge
                                status={
                                    site.status
                                }
                            />
                        </div>

                        <p className="mt-1 text-sm text-gray-500">
                            {location?.name ??
                                'Location unavailable'}
                        </p>
                    </div>
                </div>

                {canUpdate && (
                    <Link
                        to={`/sites/${site.id}/edit`}
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        <Edit03 className="size-4" />
                        Edit site
                    </Link>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Site information
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Basic operational details.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Name"
                        value={site.name}
                    />

                    <InfoItem
                        label="Status"
                        value={formatStatus(
                            site.status,
                        )}
                    />

                    <InfoItem
                        label="Location"
                        value={
                            location?.name ??
                            'Unavailable'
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
                        Site-specific rates and effective
                        location defaults.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <RateItem
                        label="Pay rate"
                        siteValue={
                            site.payRate
                        }
                        locationValue={
                            location?.payRate ??
                            null
                        }
                        effectiveValue={
                            effectivePayRate
                        }
                    />

                    <RateItem
                        label="Bill rate"
                        siteValue={
                            site.billRate
                        }
                        locationValue={
                            location?.billRate ??
                            null
                        }
                        effectiveValue={
                            effectiveBillRate
                        }
                    />
                </div>
            </div>

            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Geofence
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Geographic restrictions for this
                        site.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Status"
                        value={
                            site.geofenceActive
                                ? 'Enabled'
                                : 'Disabled'
                        }
                    />

                    <InfoItem
                        label="Radius"
                        value={
                            site.geofenceActive &&
                            site.geofenceRadius
                                ? `${formatDecimal(
                                      site.geofenceRadius,
                                  )} mi`
                                : '—'
                        }
                    />
                </div>
            </div>
        </section>
    )
}

function RateItem({
    label,
    siteValue,
    locationValue,
    effectiveValue,
}: {
    label: string
    siteValue: string | null
    locationValue: string | null
    effectiveValue: string | null
}) {
    return (
        <div>
            <p className="text-xs font-medium text-gray-500">
                {label}
            </p>

            <p className="mt-1 text-sm font-medium text-gray-900">
                {effectiveValue
                    ? formatCurrency(
                          effectiveValue,
                      )
                    : 'Not configured'}
            </p>

            <p className="mt-1 text-xs text-gray-500">
                {siteValue
                    ? 'Site override'
                    : locationValue
                      ? 'Inherited from location'
                      : 'No rate configured'}
            </p>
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