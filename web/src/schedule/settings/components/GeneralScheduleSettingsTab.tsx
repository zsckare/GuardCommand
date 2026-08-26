// src/schedule/settings/components/GeneralScheduleSettingsTab.tsx

import {
    useEffect,
    useState,
    type FormEvent,
} from 'react'

import {
    ApiError,
} from '../../../api/apiError'

import {
    useScheduleGeneralSettings,
} from '../hooks/useScheduleGeneralSettings'

import {
    useUpdateScheduleGeneralSettings,
} from '../hooks/useUpdateScheduleGeneralSettings'

import type {
    ScheduleGeneralSettings,
} from '../types'

const WEEK_DAYS: Array<{
    value:
    ScheduleGeneralSettings['weekStartDay']
    label: string
}> = [
        {
            value: 'MONDAY',
            label: 'Monday',
        },
        {
            value: 'TUESDAY',
            label: 'Tuesday',
        },
        {
            value: 'WEDNESDAY',
            label: 'Wednesday',
        },
        {
            value: 'THURSDAY',
            label: 'Thursday',
        },
        {
            value: 'FRIDAY',
            label: 'Friday',
        },
        {
            value: 'SATURDAY',
            label: 'Saturday',
        },
        {
            value: 'SUNDAY',
            label: 'Sunday',
        },
    ]

export function GeneralScheduleSettingsTab() {
    const settingsQuery =
        useScheduleGeneralSettings()

    const updateSettings =
        useUpdateScheduleGeneralSettings()

    const [
        weekStartDay,
        setWeekStartDay,
    ] = useState<
        ScheduleGeneralSettings['weekStartDay']
    >('MONDAY')

    const [
        weekStartTime,
        setWeekStartTime,
    ] = useState('00:00')

    const [
        payrollSplitDay,
        setPayrollSplitDay,
    ] = useState(false)

    const [
        billingSplitDay,
        setBillingSplitDay,
    ] = useState(false)

    const [
        useMilitaryTime,
        setUseMilitaryTime,
    ] = useState(false)

    useEffect(() => {
        if (!settingsQuery.data) {
            return
        }

        setWeekStartDay(
            settingsQuery.data.weekStartDay,
        )

        setWeekStartTime(
            normalizeTimeForInput(
                settingsQuery.data.weekStartTime,
            ),
        )

        setPayrollSplitDay(
            settingsQuery.data.payrollSplitDay,
        )

        setBillingSplitDay(
            settingsQuery.data.billingSplitDay,
        )

        setUseMilitaryTime(
            settingsQuery.data.useMilitaryTime,
        )
    }, [
        settingsQuery.data,
    ])

    if (settingsQuery.isLoading) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center text-sm text-gray-500 shadow-xs">
                Loading schedule settings...
            </div>
        )
    }

    if (
        settingsQuery.isError ||
        !settingsQuery.data
    ) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                <p className="text-sm font-semibold text-gray-900">
                    Unable to load schedule settings
                </p>

                <p className="mt-1 text-sm text-gray-500">
                    {settingsQuery.error instanceof
                        ApiError
                        ? settingsQuery.error.message
                        : 'An unexpected error occurred.'}
                </p>
            </div>
        )
    }

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        try {
            await updateSettings.mutateAsync({
                weekStartDay,

                /*
                 * Backend accepts HH:mm.
                 * We normalize it to HH:mm:ss
                 * for a consistent API payload.
                 */
                weekStartTime:
                    normalizeTimeForApi(
                        weekStartTime,
                    ),

                payrollSplitDay,
                billingSplitDay,
                useMilitaryTime,
            })
        } catch {
            // Rendered below.
        }
    }

    const apiError =
        updateSettings.error instanceof
            ApiError
            ? updateSettings.error
            : null

    return (
        <form
            onSubmit={handleSubmit}
            className="space-y-6"
        >
            {updateSettings.isError && (
                <div
                    role="alert"
                    className="rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                >
                    <p className="text-sm font-semibold text-red-800">
                        Unable to save schedule settings
                    </p>

                    <p className="mt-1 text-sm text-red-700">
                        {apiError?.message ??
                            'An unexpected error occurred.'}
                    </p>
                </div>
            )}

            {updateSettings.isSuccess && (
                <div
                    role="status"
                    className="rounded-lg border border-green-200 bg-green-50 px-4 py-3"
                >
                    <p className="text-sm font-medium text-green-800">
                        Schedule settings saved.
                    </p>
                </div>
            )}

            <SettingsCard
                title="Schedule Week"
                description="Configure when the company's scheduling week begins."
            >
                <div className="grid gap-5 sm:grid-cols-2">
                    <label>
                        <span className="text-sm font-medium text-gray-700">
                            Week Starts On
                        </span>

                        <select
                            value={weekStartDay}
                            onChange={(event) =>
                                setWeekStartDay(
                                    event.target.value as
                                    ScheduleGeneralSettings['weekStartDay'],
                                )
                            }
                            className="mt-2 h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                        >
                            {WEEK_DAYS.map(
                                (day) => (
                                    <option
                                        key={day.value}
                                        value={day.value}
                                    >
                                        {day.label}
                                    </option>
                                ),
                            )}
                        </select>
                    </label>

                    <label>
                        <span className="text-sm font-medium text-gray-700">
                            Week Starts At
                        </span>

                        <input
                            type="time"
                            value={weekStartTime}
                            onChange={(event) =>
                                setWeekStartTime(
                                    event.target.value,
                                )
                            }
                            className="mt-2 h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                        />
                    </label>
                </div>
            </SettingsCard>

            <SettingsCard
                title="Day Splitting"
                description="Configure company-level payroll and billing day splitting options."
            >
                <div className="space-y-6">
                    <ToggleSetting
                        title="Payroll Split Day"
                        description="Enable payroll day splitting for scheduling."
                        checked={
                            payrollSplitDay
                        }
                        onChange={
                            setPayrollSplitDay
                        }
                    />

                    <Divider />

                    <ToggleSetting
                        title="Billing Split Day"
                        description="Enable billing day splitting for scheduling."
                        checked={
                            billingSplitDay
                        }
                        onChange={
                            setBillingSplitDay
                        }
                    />
                </div>
            </SettingsCard>

            <SettingsCard
                title="Time Display"
                description="Configure how times are displayed throughout the Schedule module."
            >
                <ToggleSetting
                    title="Use Military Time"
                    description={
                        useMilitaryTime
                            ? 'Times will be displayed using the 24-hour format, such as 16:30.'
                            : 'Times will be displayed using the 12-hour AM/PM format, such as 4:30 PM.'
                    }
                    checked={
                        useMilitaryTime
                    }
                    onChange={
                        setUseMilitaryTime
                    }
                />
            </SettingsCard>

            <div className="flex justify-end">
                <button
                    type="submit"
                    disabled={
                        updateSettings.isPending
                    }
                    className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {updateSettings.isPending
                        ? 'Saving...'
                        : 'Save Changes'}
                </button>
            </div>
        </form>
    )
}

function SettingsCard({
    title,
    description,
    children,
}: {
    title: string
    description: string
    children:
    React.ReactNode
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

            <div className="px-6 py-6">
                {children}
            </div>
        </div>
    )
}

function ToggleSetting({
    title,
    description,
    checked,
    onChange,
}: {
    title: string
    description: string
    checked: boolean
    onChange:
    (checked: boolean) => void
}) {
    return (
        <div className="flex items-start justify-between gap-6">
            <div>
                <p className="text-sm font-semibold text-gray-900">
                    {title}
                </p>

                <p className="mt-1 text-sm text-gray-500">
                    {description}
                </p>
            </div>

            <Toggle
                checked={checked}
                onChange={onChange}
            />
        </div>
    )
}

function Toggle({
    checked,
    onChange,
}: {
    checked: boolean
    onChange:
    (checked: boolean) => void
}) {
    return (
        <button
            type="button"
            role="switch"
            aria-checked={checked}
            onClick={() =>
                onChange(!checked)
            }
            className={[
                'relative inline-flex h-6 w-11 shrink-0 rounded-full transition',
                checked
                    ? 'bg-gray-900'
                    : 'bg-gray-200',
            ].join(' ')}
        >
            <span
                className={[
                    'pointer-events-none inline-block size-5 translate-y-0.5 rounded-full bg-white shadow-sm transition',
                    checked
                        ? 'translate-x-5'
                        : 'translate-x-0.5',
                ].join(' ')}
            />
        </button>
    )
}

function Divider() {
    return (
        <div className="border-t border-gray-200" />
    )
}

function normalizeTimeForInput(
    value: string,
): string {
    if (
        /^\d{2}:\d{2}:\d{2}$/.test(
            value,
        )
    ) {
        return value.substring(
            0,
            5,
        )
    }

    if (
        /^\d{2}:\d{2}$/.test(
            value,
        )
    ) {
        return value
    }

    return '00:00'
}

function normalizeTimeForApi(
    value: string,
): string {
    if (
        /^\d{2}:\d{2}:\d{2}$/.test(
            value,
        )
    ) {
        return value
    }

    if (
        /^\d{2}:\d{2}$/.test(
            value,
        )
    ) {
        return `${value}:00`
    }

    return '00:00:00'
}