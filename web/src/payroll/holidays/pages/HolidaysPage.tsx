import {
    Calendar,
    Plus,
} from '@untitledui/icons'
import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'

import { ApiError } from '../../../api/apiError'
import { useAuth } from '../../../auth/hooks/useAuth'
import { useHolidayYears } from '../hooks/useHolidayYears'
import { useHolidays } from '../hooks/useHolidays'

export function HolidaysPage() {
    const { hasPermission } = useAuth()

    const currentYear =
        new Date().getFullYear()

    const yearsQuery =
        useHolidayYears()

    const [
        selectedYear,
        setSelectedYear,
    ] = useState(currentYear)

    const availableYears =
        useMemo(() => {
            const years =
                yearsQuery.data ?? []

            if (
                !years.includes(currentYear)
            ) {
                return [
                    currentYear,
                    ...years,
                ].sort(
                    (a, b) => b - a,
                )
            }

            return [...years].sort(
                (a, b) => b - a,
            )
        }, [
            yearsQuery.data,
            currentYear,
        ])

    useEffect(() => {
        if (
            availableYears.length === 0
        ) {
            return
        }

        if (
            availableYears.includes(
                currentYear,
            )
        ) {
            setSelectedYear(
                currentYear,
            )
            return
        }

        setSelectedYear(
            availableYears[0],
        )
    }, [
        availableYears,
        currentYear,
    ])

    const holidaysQuery =
        useHolidays(
            selectedYear,
        )

    const canCreate =
        hasPermission(
            'payroll.holiday.create',
        )

    const canUpdate =
        hasPermission(
            'payroll.holiday.update',
        )

    return (
        <section className="mx-auto max-w-6xl">
            <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Holidays
                    </h1>

                    <p className="mt-1 text-sm text-gray-600">
                        Manage company holidays used
                        by payroll.
                    </p>
                </div>

                {canCreate && (
                    <Link
                        to="/payroll/holidays/new"
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                    >
                        <Plus className="size-4" />
                        Add holiday
                    </Link>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Company holidays
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Holidays configured for{' '}
                            {selectedYear}.
                        </p>
                    </div>

                    <div className="flex items-center gap-3">
                        <label
                            htmlFor="holiday-year"
                            className="text-sm font-medium text-gray-700"
                        >
                            Year
                        </label>

                        <select
                            id="holiday-year"
                            value={selectedYear}
                            onChange={(event) =>
                                setSelectedYear(
                                    Number(
                                        event.target.value,
                                    ),
                                )
                            }
                            className="h-10 min-w-28 rounded-lg border border-gray-300 bg-white px-3 text-sm font-medium text-gray-700 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                        >
                            {availableYears.map(
                                (year) => (
                                    <option
                                        key={year}
                                        value={year}
                                    >
                                        {year}
                                    </option>
                                ),
                            )}
                        </select>
                    </div>
                </div>

                {holidaysQuery.isLoading && (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">
                        Loading holidays...
                    </div>
                )}

                {holidaysQuery.isError && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load holidays
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {holidaysQuery.error instanceof
                                ApiError
                                ? holidaysQuery.error
                                    .message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!holidaysQuery.isLoading &&
                    !holidaysQuery.isError &&
                    (holidaysQuery.data
                        ?.length ?? 0) === 0 && (
                        <EmptyState
                            year={selectedYear}
                            canCreate={
                                canCreate &&
                                selectedYear ===
                                currentYear
                            }
                        />
                    )}

                {!holidaysQuery.isLoading &&
                    !holidaysQuery.isError &&
                    (holidaysQuery.data
                        ?.length ?? 0) > 0 && (
                        <div className="divide-y divide-gray-200">
                            {holidaysQuery.data?.map(
                                (holiday) => (
                                    <div
                                        key={holiday.id}
                                        className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-center sm:justify-between"
                                    >
                                        <div className="flex min-w-0 items-center gap-4">
                                            <div className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-gray-100">
                                                <Calendar className="size-5 text-gray-500" />
                                            </div>

                                            <div className="min-w-0">
                                                <div className="flex flex-wrap items-center gap-2">
                                                    <p className="truncate text-sm font-semibold text-gray-900">
                                                        {
                                                            holiday.name
                                                        }
                                                    </p>

                                                    <StatusBadge
                                                        active={
                                                            holiday.active
                                                        }
                                                    />
                                                </div>

                                                <p className="mt-1 text-sm text-gray-500">
                                                    {formatDate(
                                                        holiday.date,
                                                    )}
                                                </p>
                                            </div>
                                        </div>

                                        {canUpdate && (
                                            <Link
                                                to={`/payroll/holidays/${holiday.id}/edit`}
                                                className="shrink-0 text-sm font-semibold text-gray-600 hover:text-gray-900"
                                            >
                                                Edit
                                            </Link>
                                        )}
                                    </div>
                                ),
                            )}
                        </div>
                    )}
            </div>
        </section>
    )
}

function EmptyState({
    year,
    canCreate,
}: {
    year: number
    canCreate: boolean
}) {
    return (
        <div className="px-6 py-16 text-center">
            <div className="mx-auto flex size-12 items-center justify-center rounded-full bg-gray-100">
                <Calendar className="size-6 text-gray-500" />
            </div>

            <p className="mt-4 text-sm font-semibold text-gray-900">
                No holidays for {year}
            </p>

            <p className="mt-1 text-sm text-gray-500">
                No company holidays have been
                configured for this year.
            </p>

            {canCreate && (
                <Link
                    to="/payroll/holidays/new"
                    className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                >
                    <Plus className="size-4" />
                    Add holiday
                </Link>
            )}
        </div>
    )
}

function StatusBadge({
    active,
}: {
    active: boolean
}) {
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

            {active
                ? 'Active'
                : 'Inactive'}
        </span>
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

    const date =
        new Date(
            year,
            month - 1,
            day,
        )

    return new Intl.DateTimeFormat(
        'en-US',
        {
            month: 'long',
            day: 'numeric',
            year: 'numeric',
        },
    ).format(date)
}