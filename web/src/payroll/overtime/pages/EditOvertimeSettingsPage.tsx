import {
    ArrowLeft,
} from '@untitledui/icons'
import {
    useEffect,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import {
    Link,
    useNavigate,
    useParams,
} from 'react-router-dom'

import {
    ApiError,
} from '../../../api/apiError'
import {
    useOvertimeSetting,
} from '../hooks/useOvertimeSetting'
import {
    useUpdateOvertimeSetting,
} from '../hooks/useUpdateOvertimeSetting'
import type {
    OvertimeRule,
} from '../types'

export function EditOvertimeSettingsPage() {
    const {
        stateCode = '',
    } = useParams()

    const navigate =
        useNavigate()

    const settingsQuery =
        useOvertimeSetting(
            stateCode,
        )

    const updateSettings =
        useUpdateOvertimeSetting()

    const [
        dailyOvertime,
        setDailyOvertime,
    ] = useState<OvertimeRule>(
        emptyRule(),
    )

    const [
        dailyDoubleOvertime,
        setDailyDoubleOvertime,
    ] = useState<OvertimeRule>(
        emptyRule(),
    )

    const [
        weeklyOvertime,
        setWeeklyOvertime,
    ] = useState<OvertimeRule>(
        emptyRule(),
    )

    const [
        weeklyDoubleOvertime,
        setWeeklyDoubleOvertime,
    ] = useState<OvertimeRule>(
        emptyRule(),
    )

    const [
        seventhDayOvertime,
        setSeventhDayOvertime,
    ] = useState<OvertimeRule>(
        emptyRule(),
    )

    const [
        seventhDayDoubleOvertime,
        setSeventhDayDoubleOvertime,
    ] = useState<OvertimeRule>(
        emptyRule(),
    )

    const [
        allowPyramidOvertime,
        setAllowPyramidOvertime,
    ] = useState(false)

    const [
        validationError,
        setValidationError,
    ] = useState<
        string | null
    >(null)

    useEffect(() => {
        if (!settingsQuery.data) {
            return
        }

        setDailyOvertime(
            settingsQuery.data
                .dailyOvertime,
        )

        setDailyDoubleOvertime(
            settingsQuery.data
                .dailyDoubleOvertime,
        )

        setWeeklyOvertime(
            settingsQuery.data
                .weeklyOvertime,
        )

        setWeeklyDoubleOvertime(
            settingsQuery.data
                .weeklyDoubleOvertime,
        )

        setSeventhDayOvertime(
            settingsQuery.data
                .seventhDayOvertime,
        )

        setSeventhDayDoubleOvertime(
            settingsQuery.data
                .seventhDayDoubleOvertime,
        )

        setAllowPyramidOvertime(
            settingsQuery.data
                .allowPyramidOvertime,
        )
    }, [
        settingsQuery.data,
    ])

    if (settingsQuery.isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading overtime settings...
            </div>
        )
    }

    if (
        settingsQuery.isError ||
        !settingsQuery.data
    ) {
        return (
            <section className="mx-auto max-w-4xl">
                <BackLink />

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load overtime
                        settings
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {settingsQuery.error instanceof
                        ApiError
                            ? settingsQuery
                                .error.message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const settings =
        settingsQuery.data

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        const rules = [
            dailyOvertime,
            dailyDoubleOvertime,
            weeklyOvertime,
            weeklyDoubleOvertime,
            seventhDayOvertime,
            seventhDayDoubleOvertime,
        ]

        const hasInvalidNumber =
            rules.some(
                (rule) =>
                    !isValidNumber(
                        rule.minimumHours,
                        true,
                    ) ||
                    !isValidNumber(
                        rule.multiplier,
                        false,
                    ),
            )

        if (hasInvalidNumber) {
            setValidationError(
                'Minimum hours and multipliers must contain valid values.',
            )
            return
        }

        try {
            await updateSettings
                .mutateAsync({
                    stateCode:
                        settings.stateCode,

                    request: {
                        dailyOvertime,

                        dailyDoubleOvertime: {
                            ...dailyDoubleOvertime,
                            active:
                                dailyOvertime.active &&
                                dailyDoubleOvertime.active,
                        },

                        weeklyOvertime,

                        weeklyDoubleOvertime: {
                            ...weeklyDoubleOvertime,
                            active:
                                weeklyOvertime.active &&
                                weeklyDoubleOvertime.active,
                        },

                        seventhDayOvertime: {
                            ...seventhDayOvertime,
                            minimumHours:
                                '0',
                        },

                        seventhDayDoubleOvertime: {
                            ...seventhDayDoubleOvertime,

                            active:
                                seventhDayOvertime.active &&
                                seventhDayDoubleOvertime.active,

                            minimumHours:
                                '8',
                        },

                        allowPyramidOvertime,
                    },
                })

            navigate(
                '/payroll/overtime-settings',
                {
                    replace: true,
                },
            )
        } catch {
            // Mutation error rendered below.
        }
    }

    const apiError =
        updateSettings.error instanceof
        ApiError
            ? updateSettings.error
            : null

    return (
        <section className="mx-auto max-w-4xl">
            <BackLink />

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white text-sm font-bold text-gray-600 shadow-xs">
                    {settings.stateCode}
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    {settings.stateName}
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Configure overtime rules
                    for {settings.stateName}.
                </p>
            </div>

            {(validationError ||
                updateSettings.isError) && (
                    <div
                        role="alert"
                        className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                    >
                        <p className="text-sm font-semibold text-red-800">
                            Unable to save overtime
                            settings
                        </p>

                        <p className="mt-1 text-sm text-red-700">
                            {validationError ??
                                apiError?.message ??
                                'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

            <form
                onSubmit={handleSubmit}
                className="space-y-6"
            >
                <SettingsCard
                    title="Daily overtime"
                    description="Rules based on hours worked within a single day."
                >
                    <OvertimeRuleFields
                        title="Daily Overtime"
                        rule={
                            dailyOvertime
                        }
                        onChange={
                            setDailyOvertime
                        }
                        onDeactivate={() =>
                            setDailyDoubleOvertime(
                                (current) => ({
                                    ...current,
                                    active: false,
                                }),
                            )
                        }
                    />

                    <Divider />

                    <OvertimeRuleFields
                        title="Daily Double Overtime"
                        rule={
                            dailyDoubleOvertime
                        }
                        onChange={
                            setDailyDoubleOvertime
                        }
                        activeDisabled={
                            !dailyOvertime.active
                        }
                    />
                </SettingsCard>

                <SettingsCard
                    title="Weekly overtime"
                    description="Rules based on total hours worked during the workweek."
                >
                    <OvertimeRuleFields
                        title="Weekly Overtime"
                        rule={
                            weeklyOvertime
                        }
                        onChange={
                            setWeeklyOvertime
                        }
                        onDeactivate={() =>
                            setWeeklyDoubleOvertime(
                                (current) => ({
                                    ...current,
                                    active: false,
                                }),
                            )
                        }
                    />

                    <Divider />

                    <OvertimeRuleFields
                        title="Weekly Double Overtime"
                        rule={
                            weeklyDoubleOvertime
                        }
                        onChange={
                            setWeeklyDoubleOvertime
                        }
                        activeDisabled={
                            !weeklyOvertime.active
                        }
                    />
                </SettingsCard>

                <SettingsCard
                    title="7th day overtime"
                    description="Rules applied to qualifying work performed on the seventh consecutive day."
                >
                    <OvertimeRuleFields
                        title="7th Day Overtime"
                        rule={{
                            ...seventhDayOvertime,
                            minimumHours:
                                '0',
                        }}
                        onChange={
                            setSeventhDayOvertime
                        }
                        minimumHoursReadonly
                        onDeactivate={() =>
                            setSeventhDayDoubleOvertime(
                                (current) => ({
                                    ...current,
                                    active: false,
                                }),
                            )
                        }
                    />

                    <Divider />

                    <OvertimeRuleFields
                        title="7th Day Double Overtime"
                        rule={{
                            ...seventhDayDoubleOvertime,
                            minimumHours:
                                '8',
                        }}
                        onChange={
                            setSeventhDayDoubleOvertime
                        }
                        minimumHoursReadonly
                        activeDisabled={
                            !seventhDayOvertime.active
                        }
                    />
                </SettingsCard>

                <SettingsCard
                    title="Overtime calculation"
                    description="Control how overlapping overtime rules are handled."
                >
                    <div className="flex items-start justify-between gap-6">
                        <div>
                            <p className="text-sm font-semibold text-gray-900">
                                Allow Pyramid OT
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Allow eligible
                                overtime rules to
                                accumulate when more
                                than one rule applies.
                            </p>
                        </div>

                        <Toggle
                            checked={
                                allowPyramidOvertime
                            }
                            onChange={
                                setAllowPyramidOvertime
                            }
                        />
                    </div>
                </SettingsCard>

                <div className="flex items-center justify-end gap-3">
                    <Link
                        to="/payroll/overtime-settings"
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            updateSettings
                                .isPending
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {updateSettings.isPending
                            ? 'Saving...'
                            : 'Save changes'}
                    </button>
                </div>
            </form>
        </section>
    )
}

function BackLink() {
    return (
        <Link
            to="/payroll/overtime-settings"
            className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
        >
            <ArrowLeft className="size-4" />
            Overtime Settings
        </Link>
    )
}

type SettingsCardProps = {
    title: string
    description: string
    children: ReactNode
}

function SettingsCard({
    title,
    description,
    children,
}: SettingsCardProps) {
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

            <div className="space-y-6 px-6 py-6">
                {children}
            </div>
        </div>
    )
}

type OvertimeRuleFieldsProps = {
    title: string
    rule: OvertimeRule
    onChange:
        (rule: OvertimeRule) => void
    activeDisabled?: boolean
    minimumHoursReadonly?: boolean
    onDeactivate?: () => void
}

function OvertimeRuleFields({
    title,
    rule,
    onChange,
    activeDisabled = false,
    minimumHoursReadonly = false,
    onDeactivate,
}: OvertimeRuleFieldsProps) {

    function handleActiveChange(
        active: boolean,
    ) {
        onChange({
            ...rule,
            active,
        })

        if (!active) {
            onDeactivate?.()
        }
    }

    return (
        <div>
            <div className="flex items-center justify-between gap-6">
                <div>
                    <p className="text-sm font-semibold text-gray-900">
                        {title}
                    </p>

                    {activeDisabled && (
                        <p className="mt-1 text-xs text-gray-500">
                            Enable the parent
                            overtime rule first.
                        </p>
                    )}
                </div>

                <Toggle
                    checked={
                        rule.active
                    }
                    disabled={
                        activeDisabled
                    }
                    onChange={
                        handleActiveChange
                    }
                />
            </div>

            <div className="mt-5 grid gap-4 sm:grid-cols-2">
                <NumberField
                    label="Minimum Hours"
                    value={
                        rule.minimumHours
                    }
                    readonly={
                        minimumHoursReadonly
                    }
                    onChange={(value) =>
                        onChange({
                            ...rule,
                            minimumHours:
                                value,
                        })
                    }
                />

                <NumberField
                    label="Multiplier"
                    value={
                        rule.multiplier
                    }
                    onChange={(value) =>
                        onChange({
                            ...rule,
                            multiplier:
                                value,
                        })
                    }
                />
            </div>
        </div>
    )
}

function NumberField({
    label,
    value,
    readonly = false,
    onChange,
}: {
    label: string
    value: string
    readonly?: boolean
    onChange:
        (value: string) => void
}) {
    return (
        <label>
            <span className="text-sm font-medium text-gray-700">
                {label}
            </span>

            <input
                type="number"
                min="0"
                step="0.01"
                value={value}
                readOnly={readonly}
                onChange={(event) =>
                    onChange(
                        event.target.value,
                    )
                }
                className={[
                    'mt-2 h-10 w-full rounded-lg border px-3 text-sm shadow-xs outline-none',
                    readonly
                        ? 'cursor-not-allowed border-gray-200 bg-gray-50 text-gray-500'
                        : 'border-gray-300 bg-white text-gray-900 focus:border-gray-400 focus:ring-2 focus:ring-gray-100',
                ].join(' ')}
            />
        </label>
    )
}

function Toggle({
    checked,
    disabled = false,
    onChange,
}: {
    checked: boolean
    disabled?: boolean
    onChange:
        (checked: boolean) => void
}) {
    return (
        <button
            type="button"
            role="switch"
            aria-checked={checked}
            disabled={disabled}
            onClick={() =>
                onChange(!checked)
            }
            className={[
                'relative inline-flex h-6 w-11 shrink-0 rounded-full transition',
                checked
                    ? 'bg-gray-900'
                    : 'bg-gray-200',
                disabled
                    ? 'cursor-not-allowed opacity-50'
                    : 'cursor-pointer',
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

function emptyRule():
    OvertimeRule {
    return {
        active: false,
        minimumHours: '0',
        multiplier: '1',
    }
}

function isValidNumber(
    value: string,
    allowZero: boolean,
): boolean {
    const parsed =
        Number(value)

    if (
        !Number.isFinite(parsed)
    ) {
        return false
    }

    return allowZero
        ? parsed >= 0
        : parsed > 0
}