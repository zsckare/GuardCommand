import {
    useMemo,
    useState,
} from 'react'

import {
    useQuery,
} from '@tanstack/react-query'

import {
    DatePicker,
} from '@/components/ui/DatePicker'

import {
    useClients,
} from '@/clients/hooks/useClients'

import {
    useLocations,
} from '@/locations/hooks/useLocations'

import {
    analyticsApi,
} from '../api/api'

function iso(
    date: Date,
) {
    const year =
        date.getFullYear()
    const month =
        String(
            date.getMonth() + 1,
        ).padStart(2, '0')
    const day =
        String(
            date.getDate(),
        ).padStart(2, '0')

    return `${year}-${month}-${day}`
}

export function ProfitabilityPage() {
    const defaults =
        useMemo(
            () => {
                const to =
                    new Date()

                const from =
                    new Date(to)

                from.setDate(
                    from.getDate() -
                        30,
                )

                return {
                    from:
                        iso(from),
                    to:
                        iso(to),
                }
            },
            [],
        )

    const [
        from,
        setFrom,
    ] = useState(
        defaults.from,
    )

    const [
        to,
        setTo,
    ] = useState(
        defaults.to,
    )

    const [
        clientId,
        setClientId,
    ] = useState('')

    const [
        locationId,
        setLocationId,
    ] = useState('')

    const clients =
        useClients()

    const locations =
        useLocations(
            clientId,
        )

    const query =
        useQuery({
            queryKey: [
                'analytics',
                'profitability',
                from,
                to,
                clientId,
                locationId,
            ],
            queryFn: () =>
                analyticsApi.profitability({
                    from,
                    to,
                    clientId:
                        clientId ||
                        undefined,
                    locationId:
                        locationId ||
                        undefined,
                }),
            enabled:
                Boolean(
                    from &&
                    to &&
                    from <= to,
                ),
        })

    const data =
        query.data

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <div className="flex flex-col gap-4 xl:flex-row xl:items-end xl:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-950">
                        Profitability
                    </h1>

                    <p className="mt-1 max-w-3xl text-sm text-gray-500">
                        Finalized Billing revenue versus finalized Payroll labor cost, including Salary allocation and previous-period comparison.
                    </p>
                </div>

                <div className="grid gap-2 sm:grid-cols-2 xl:grid-cols-4">
                    <DatePicker
                        value={
                            from
                        }
                        max={
                            to
                        }
                        onChange={
                            setFrom
                        }
                        ariaLabel="Profitability start date"
                    />

                    <DatePicker
                        value={
                            to
                        }
                        min={
                            from
                        }
                        onChange={
                            setTo
                        }
                        ariaLabel="Profitability end date"
                    />

                    <select
                        value={
                            clientId
                        }
                        onChange={(
                            event,
                        ) => {
                            setClientId(
                                event
                                    .target
                                    .value,
                            )
                            setLocationId(
                                '',
                            )
                        }}
                        className="h-11 rounded-lg border border-gray-300 bg-white px-3 text-sm"
                    >
                        <option value="">
                            All Clients
                        </option>
                        {(clients.data ??
                            []).map(
                            (client) => (
                                <option
                                    key={
                                        client.id
                                    }
                                    value={
                                        client.id
                                    }
                                >
                                    {client.name}
                                </option>
                            ),
                        )}
                    </select>

                    <select
                        value={
                            locationId
                        }
                        disabled={
                            !clientId
                        }
                        onChange={(
                            event,
                        ) =>
                            setLocationId(
                                event
                                    .target
                                    .value,
                            )
                        }
                        className="h-11 rounded-lg border border-gray-300 bg-white px-3 text-sm disabled:bg-gray-50 disabled:text-gray-400"
                    >
                        <option value="">
                            All Locations
                        </option>
                        {(locations.data ??
                            []).map(
                            (location) => (
                                <option
                                    key={
                                        location.id
                                    }
                                    value={
                                        location.id
                                    }
                                >
                                    {location.name}
                                </option>
                            ),
                        )}
                    </select>
                </div>
            </div>

            {query.isError && (
                <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                    Profitability could not be calculated for this range.
                </div>
            )}

            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
                <Metric
                    label="Revenue"
                    value={`$${data?.revenue ?? '0.00'}`}
                    change={
                        data?.comparison
                            ?.revenueChangePercent
                    }
                />
                <Metric
                    label="Labor Cost"
                    value={`$${data?.laborCost ?? '0.00'}`}
                    change={
                        data?.comparison
                            ?.laborCostChangePercent
                    }
                    inverse
                />
                <Metric
                    label="Gross Profit"
                    value={`$${data?.grossProfit ?? '0.00'}`}
                    change={
                        data?.comparison
                            ?.grossProfitChangePercent
                    }
                />
                <Metric
                    label="Margin"
                    value={`${data?.grossMarginPercent ?? '0.00'}%`}
                    change={
                        data?.comparison
                            ?.marginPointChange
                    }
                    changeSuffix=" pts"
                />
                <Metric
                    label="OT Cost"
                    value={`$${data?.overtimeCost ?? '0.00'}`}
                />
            </div>

            {data && (
                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                    <SmallMetric
                        label="Additional Items Revenue"
                        value={`$${data.additionalItemsRevenue}`}
                    />
                    <SmallMetric
                        label="Unallocated Salary"
                        value={`$${data.unallocatedSalaryCost}`}
                    />
                    <SmallMetric
                        label="Hours billed"
                        value={
                            data.hoursBilled
                        }
                    />
                    <SmallMetric
                        label="Hours paid"
                        value={
                            data.hoursPaid
                        }
                    />
                </div>
            )}

            {data?.comparison && (
                <p className="text-xs text-gray-500">
                    Comparison period:{' '}
                    {data.comparison.from}
                    {' — '}
                    {data.comparison.to}
                </p>
            )}

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">
                <div className="overflow-x-auto">
                    <table className="w-full min-w-[1000px] text-left text-sm">
                        <thead className="bg-gray-50 text-xs font-semibold uppercase tracking-wide text-gray-500">
                            <tr>
                                <th className="px-5 py-3">
                                    Client / Location / Site
                                </th>
                                <th className="px-3 py-3">
                                    Revenue
                                </th>
                                <th className="px-3 py-3">
                                    Add. Items
                                </th>
                                <th className="px-3 py-3">
                                    Labor
                                </th>
                                <th className="px-3 py-3">
                                    OT
                                </th>
                                <th className="px-3 py-3">
                                    Profit
                                </th>
                                <th className="px-5 py-3 text-right">
                                    Margin
                                </th>
                            </tr>
                        </thead>

                        <tbody>
                            {(data?.rows ??
                                []).map(
                                (row) => (
                                    <tr
                                        key={`${row.clientId}-${row.locationId}-${row.siteId ?? 'location'}`}
                                        className="border-t border-gray-100"
                                    >
                                        <td className="px-5 py-4">
                                            <div className="font-semibold text-gray-950">
                                                {row.clientName}
                                            </div>
                                            <div className="mt-0.5 text-xs text-gray-500">
                                                {row.locationName}
                                                {row.siteName
                                                    ? ` · ${row.siteName}`
                                                    : ''}
                                            </div>
                                        </td>
                                        <td className="px-3 py-4">
                                            ${row.revenue}
                                        </td>
                                        <td className="px-3 py-4">
                                            ${row.additionalItemsRevenue}
                                        </td>
                                        <td className="px-3 py-4">
                                            ${row.laborCost}
                                        </td>
                                        <td className="px-3 py-4">
                                            ${row.overtimeCost}
                                        </td>
                                        <td className="px-3 py-4 font-semibold text-gray-900">
                                            ${row.grossProfit}
                                        </td>
                                        <td className="px-5 py-4 text-right">
                                            {row.grossMarginPercent}%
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

function Metric({
    label,
    value,
    change,
    changeSuffix = '%',
    inverse = false,
}: {
    label: string
    value: string
    change?:
        | string
        | null
    changeSuffix?: string
    inverse?: boolean
}) {
    const numeric =
        change == null
            ? null
            : Number(change)

    const positive =
        numeric != null &&
        numeric > 0

    const negative =
        numeric != null &&
        numeric < 0

    const good =
        inverse
            ? negative
            : positive

    const bad =
        inverse
            ? positive
            : negative

    return (
        <div className="rounded-xl border border-gray-200 bg-white p-5">
            <p className="text-sm text-gray-500">
                {label}
            </p>
            <p className="mt-2 text-2xl font-semibold text-gray-950">
                {value}
            </p>

            {numeric != null && (
                <p
                    className={[
                        'mt-2 text-xs font-semibold',
                        good
                            ? 'text-emerald-700'
                            : bad
                                ? 'text-red-700'
                                : 'text-gray-500',
                    ].join(' ')}
                >
                    {numeric > 0
                        ? '+'
                        : ''}
                    {change}
                    {changeSuffix}
                    {' vs previous period'}
                </p>
            )}
        </div>
    )
}

function SmallMetric({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-gray-50 p-4">
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </p>
            <p className="mt-2 text-lg font-semibold text-gray-950">
                {value}
            </p>
        </div>
    )
}
