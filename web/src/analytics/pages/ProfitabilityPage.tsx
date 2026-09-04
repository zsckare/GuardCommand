import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'

import { DatePicker } from '@/components/ui/DatePicker'
import { analyticsApi } from '../api/api'

function iso(date: Date) {
    return date.toISOString().slice(0, 10)
}

export function ProfitabilityPage() {
    const defaults = useMemo(() => {
        const to = new Date()
        const from = new Date(to)
        from.setDate(from.getDate() - 30)

        return {
            from: iso(from),
            to: iso(to),
        }
    }, [])

    const [from, setFrom] =
        useState(defaults.from)

    const [to, setTo] =
        useState(defaults.to)

    const query =
        useQuery({
            queryKey: [
                'analytics',
                'profitability',
                from,
                to,
            ],
            queryFn: () =>
                analyticsApi.profitability(
                    from,
                    to,
                ),
            enabled:
                Boolean(from && to),
        })

    const data =
        query.data

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <div className="flex flex-wrap items-end justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-semibold">
                        Profitability
                    </h1>

                    <p className="mt-1 text-sm text-gray-500">
                        Finalized Billing revenue versus finalized Payroll labor cost.
                    </p>
                </div>

                <div className="grid min-w-[360px] gap-2 sm:grid-cols-2">
                    <DatePicker
                        value={from}
                        max={to}
                        onChange={setFrom}
                        ariaLabel="Profitability from date"
                    />

                    <DatePicker
                        value={to}
                        min={from}
                        onChange={setTo}
                        ariaLabel="Profitability to date"
                    />
                </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-5">
                {[
                    [
                        'Revenue',
                        `$${data?.revenue ?? '0.00'}`,
                    ],
                    [
                        'Labor Cost',
                        `$${data?.laborCost ?? '0.00'}`,
                    ],
                    [
                        'Gross Profit',
                        `$${data?.grossProfit ?? '0.00'}`,
                    ],
                    [
                        'Margin',
                        `${data?.grossMarginPercent ?? '0.00'}%`,
                    ],
                    [
                        'OT Cost',
                        `$${data?.overtimeCost ?? '0.00'}`,
                    ],
                ].map(
                    ([
                        label,
                        value,
                    ]) => (
                        <div
                            key={label}
                            className="rounded-xl border bg-white p-5"
                        >
                            <p className="text-sm text-gray-500">
                                {label}
                            </p>

                            <p className="mt-2 text-2xl font-semibold">
                                {value}
                            </p>
                        </div>
                    ),
                )}
            </div>

            <div className="overflow-hidden rounded-xl border bg-white">
                <table className="w-full text-left text-sm">
                    <thead className="bg-gray-50">
                        <tr>
                            <th className="px-5 py-3">
                                Client / Location
                            </th>
                            <th>
                                Revenue
                            </th>
                            <th>
                                Labor
                            </th>
                            <th>
                                OT
                            </th>
                            <th>
                                Profit
                            </th>
                            <th>
                                Margin
                            </th>
                        </tr>
                    </thead>

                    <tbody>
                        {(data?.rows ?? []).map(
                            (row) => (
                                <tr
                                    key={`${row.clientId}-${row.locationId}`}
                                    className="border-t"
                                >
                                    <td className="px-5 py-4">
                                        <div className="font-semibold">
                                            {row.clientName}
                                        </div>

                                        <div className="text-xs text-gray-500">
                                            {row.locationName}
                                        </div>
                                    </td>
                                    <td>
                                        ${row.revenue}
                                    </td>
                                    <td>
                                        ${row.laborCost}
                                    </td>
                                    <td>
                                        ${row.overtimeCost}
                                    </td>
                                    <td>
                                        ${row.grossProfit}
                                    </td>
                                    <td>
                                        {row.grossMarginPercent}%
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
