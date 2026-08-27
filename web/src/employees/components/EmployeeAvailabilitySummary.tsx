import { Calendar } from '@untitledui/icons'

import { useEmployeeAvailability } from '../hooks/useEmployeeAvailability'
import { useEmployeeAvailabilityExceptions } from '../hooks/useEmployeeAvailabilityExceptions'
import type {
    EmployeeAvailabilityException,
} from '../types'
import {
    AVAILABILITY_DAYS,
    availabilityRange,
    formatAvailabilityDate,
    formatTime,
    rulesForDay,
} from './employeeAvailabilityUtils'

type EmployeeAvailabilitySummaryProps = {
    employeeId: string
}

export function EmployeeAvailabilitySummary({
    employeeId,
}: EmployeeAvailabilitySummaryProps) {
    const availabilityQuery =
        useEmployeeAvailability(employeeId)

    const range = availabilityRange(90)

    const exceptionsQuery =
        useEmployeeAvailabilityExceptions(
            employeeId,
            range.from,
            range.to,
        )

    const isLoading =
        availabilityQuery.isLoading ||
        exceptionsQuery.isLoading

    const isError =
        availabilityQuery.isError ||
        exceptionsQuery.isError

    const rules =
        availabilityQuery.data?.rules ?? []

    const exceptions =
        exceptionsQuery.data ?? []

    return (
        <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-5">
                <div className="flex items-center gap-2">
                    <Calendar className="size-5 text-gray-500" />

                    <h2 className="text-base font-semibold text-gray-900">
                        Availability
                    </h2>
                </div>

                <p className="mt-1 text-sm text-gray-500">
                    Recurring weekly availability and
                    upcoming date exceptions.
                </p>
            </div>

            {isLoading && (
                <div className="px-6 py-10 text-sm text-gray-500">
                    Loading availability...
                </div>
            )}

            {isError && (
                <div className="px-6 py-10">
                    <p className="text-sm font-medium text-red-700">
                        Unable to load employee availability.
                    </p>
                </div>
            )}

            {!isLoading && !isError && (
                <>
                    <div className="px-6 py-6">
                        <h3 className="text-sm font-semibold text-gray-900">
                            Weekly availability
                        </h3>

                        {rules.length === 0 ? (
                            <div className="mt-4 rounded-lg border border-gray-200 bg-gray-50 px-4 py-3">
                                <p className="text-sm font-medium text-gray-900">
                                    Available by default
                                </p>
                                <p className="mt-1 text-sm text-gray-500">
                                    No recurring restrictions are configured.
                                </p>
                            </div>
                        ) : (
                            <div className="mt-4 divide-y divide-gray-200 rounded-lg border border-gray-200">
                                {AVAILABILITY_DAYS.map(
                                    (day) => {
                                        const dayRules =
                                            rulesForDay(
                                                rules,
                                                day.value,
                                            )

                                        return (
                                            <div
                                                key={day.value}
                                                className="grid gap-2 px-4 py-3 sm:grid-cols-[120px_1fr] sm:items-start"
                                            >
                                                <p className="text-sm font-medium text-gray-900">
                                                    {day.label}
                                                </p>

                                                {dayRules.length === 0 ? (
                                                    <p className="text-sm text-gray-500">
                                                        Unavailable
                                                    </p>
                                                ) : (
                                                    <div className="flex flex-wrap gap-2">
                                                        {dayRules.map(
                                                            (rule) => (
                                                                <span
                                                                    key={rule.id}
                                                                    className="rounded-md bg-gray-100 px-2.5 py-1 text-sm text-gray-700"
                                                                >
                                                                    {formatTime(
                                                                        rule.startTime,
                                                                    )}
                                                                    {' – '}
                                                                    {formatTime(
                                                                        rule.endTime,
                                                                    )}
                                                                </span>
                                                            ),
                                                        )}
                                                    </div>
                                                )}
                                            </div>
                                        )
                                    },
                                )}
                            </div>
                        )}
                    </div>

                    <div className="border-t border-gray-200 px-6 py-6">
                        <div className="flex items-center justify-between gap-4">
                            <div>
                                <h3 className="text-sm font-semibold text-gray-900">
                                    Upcoming exceptions
                                </h3>
                                <p className="mt-1 text-sm text-gray-500">
                                    Next 90 days.
                                </p>
                            </div>

                            <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                                {exceptions.length}
                            </span>
                        </div>

                        {exceptions.length === 0 ? (
                            <p className="mt-4 text-sm text-gray-500">
                                No upcoming availability exceptions.
                            </p>
                        ) : (
                            <div className="mt-4 divide-y divide-gray-200 rounded-lg border border-gray-200">
                                {exceptions.map(
                                    (exception) => (
                                        <ExceptionSummary
                                            key={exception.date}
                                            exception={exception}
                                        />
                                    ),
                                )}
                            </div>
                        )}
                    </div>
                </>
            )}
        </div>
    )
}

function ExceptionSummary({
    exception,
}: {
    exception: EmployeeAvailabilityException
}) {
    return (
        <div className="flex flex-col gap-2 px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
            <p className="text-sm font-medium text-gray-900">
                {formatAvailabilityDate(
                    exception.date,
                )}
            </p>

            {!exception.available ? (
                <span className="w-fit rounded-full bg-red-50 px-2.5 py-1 text-xs font-medium text-red-700">
                    Unavailable
                </span>
            ) : (
                <div className="flex flex-wrap gap-2">
                    {exception.windows.map(
                        (window) => (
                            <span
                                key={window.id}
                                className="rounded-md bg-gray-100 px-2.5 py-1 text-sm text-gray-700"
                            >
                                {formatTime(
                                    window.startTime,
                                )}
                                {' – '}
                                {formatTime(
                                    window.endTime,
                                )}
                            </span>
                        ),
                    )}
                </div>
            )}
        </div>
    )
}
