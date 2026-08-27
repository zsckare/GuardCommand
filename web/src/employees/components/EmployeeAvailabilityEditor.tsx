import {
    Calendar,
    Plus,
    Trash01,
} from '@untitledui/icons'
import {
    useEffect,
    useMemo,
    useState,
    type ReactNode,
} from 'react'

import { ApiError } from '../../api/apiError'
import { useDeleteEmployeeAvailabilityException } from '../hooks/useDeleteEmployeeAvailabilityException'
import { useEmployeeAvailability } from '../hooks/useEmployeeAvailability'
import { useEmployeeAvailabilityExceptions } from '../hooks/useEmployeeAvailabilityExceptions'
import { useUpdateEmployeeAvailability } from '../hooks/useUpdateEmployeeAvailability'
import { useUpdateEmployeeAvailabilityException } from '../hooks/useUpdateEmployeeAvailabilityException'
import type {
    EmployeeAvailabilityDay,
    EmployeeAvailabilityRuleRequest,
} from '../types'
import {
    AVAILABILITY_DAYS,
    availabilityRange,
    formatAvailabilityDate,
    formatTime,
} from './employeeAvailabilityUtils'

type EmployeeAvailabilityEditorProps = {
    employeeId: string
}

type AvailabilityMode =
    | 'DEFAULT'
    | 'WEEKLY'

type DraftWindow = {
    id: string
    startTime: string
    endTime: string
}

type DraftByDay = Record<
    EmployeeAvailabilityDay,
    DraftWindow[]
>

const EMPTY_DRAFT: DraftByDay = {
    MONDAY: [],
    TUESDAY: [],
    WEDNESDAY: [],
    THURSDAY: [],
    FRIDAY: [],
    SATURDAY: [],
    SUNDAY: [],
}

export function EmployeeAvailabilityEditor({
    employeeId,
}: EmployeeAvailabilityEditorProps) {
    const availabilityQuery =
        useEmployeeAvailability(employeeId)

    const updateAvailability =
        useUpdateEmployeeAvailability()

    const range = availabilityRange(365)

    const exceptionsQuery =
        useEmployeeAvailabilityExceptions(
            employeeId,
            range.from,
            range.to,
        )

    const updateException =
        useUpdateEmployeeAvailabilityException()

    const deleteException =
        useDeleteEmployeeAvailabilityException()

    const [mode, setMode] =
        useState<AvailabilityMode>('DEFAULT')

    const [draftByDay, setDraftByDay] =
        useState<DraftByDay>(EMPTY_DRAFT)

    const [validationError, setValidationError] =
        useState<string | null>(null)

    const [exceptionDate, setExceptionDate] =
        useState('')

    const [exceptionAvailable, setExceptionAvailable] =
        useState(false)

    const [exceptionWindows, setExceptionWindows] =
        useState<DraftWindow[]>([])

    const [exceptionError, setExceptionError] =
        useState<string | null>(null)

    useEffect(() => {
        const rules =
            availabilityQuery.data?.rules

        if (!rules) {
            return
        }

        if (rules.length === 0) {
            setMode('DEFAULT')
            setDraftByDay(EMPTY_DRAFT)
            return
        }

        const next: DraftByDay = {
            MONDAY: [],
            TUESDAY: [],
            WEDNESDAY: [],
            THURSDAY: [],
            FRIDAY: [],
            SATURDAY: [],
            SUNDAY: [],
        }

        for (const rule of rules) {
            next[rule.dayOfWeek].push({
                id: rule.id,
                startTime: rule.startTime,
                endTime: rule.endTime,
            })
        }

        for (const day of AVAILABILITY_DAYS) {
            next[day.value].sort((a, b) =>
                a.startTime.localeCompare(
                    b.startTime,
                ),
            )
        }

        setMode('WEEKLY')
        setDraftByDay(next)
    }, [availabilityQuery.data])

    const draftRules = useMemo(
        () =>
            AVAILABILITY_DAYS.flatMap(
                (day) =>
                    draftByDay[day.value].map(
                        (window) => ({
                            dayOfWeek:
                                day.value,
                            startTime:
                                window.startTime,
                            endTime:
                                window.endTime,
                        }),
                    ),
            ),
        [draftByDay],
    )

    const hasChanges = useMemo(() => {
        const original =
            availabilityQuery.data?.rules ?? []

        if (
            mode === 'DEFAULT' &&
            original.length === 0
        ) {
            return false
        }

        if (
            mode === 'DEFAULT' &&
            original.length > 0
        ) {
            return true
        }

        if (original.length !== draftRules.length) {
            return true
        }

        const originalValues = original
            .map(
                (rule) =>
                    `${rule.dayOfWeek}|${rule.startTime}|${rule.endTime}`,
            )
            .sort()

        const draftValues = draftRules
            .map(
                (rule) =>
                    `${rule.dayOfWeek}|${rule.startTime}|${rule.endTime}`,
            )
            .sort()

        return originalValues.some(
            (value, index) =>
                value !== draftValues[index],
        )
    }, [
        availabilityQuery.data,
        draftRules,
        mode,
    ])

    function selectMode(
        nextMode: AvailabilityMode,
    ) {
        setMode(nextMode)
        setValidationError(null)
        updateAvailability.reset()
    }

    function addWindow(
        day: EmployeeAvailabilityDay,
    ) {
        setDraftByDay((current) => ({
            ...current,
            [day]: [
                ...current[day],
                {
                    id: createDraftId(),
                    startTime: '09:00',
                    endTime: '17:00',
                },
            ],
        }))

        setValidationError(null)
    }

    function updateWindow(
        day: EmployeeAvailabilityDay,
        id: string,
        field: 'startTime' | 'endTime',
        value: string,
    ) {
        setDraftByDay((current) => ({
            ...current,
            [day]: current[day].map(
                (window) =>
                    window.id === id
                        ? {
                            ...window,
                            [field]: value,
                        }
                        : window,
            ),
        }))

        setValidationError(null)
    }

    function removeWindow(
        day: EmployeeAvailabilityDay,
        id: string,
    ) {
        setDraftByDay((current) => ({
            ...current,
            [day]: current[day].filter(
                (window) =>
                    window.id !== id,
            ),
        }))

        setValidationError(null)
    }

    async function handleSaveAvailability() {
        setValidationError(null)

        const rules: EmployeeAvailabilityRuleRequest[] =
            mode === 'DEFAULT'
                ? []
                : draftRules

        if (
            mode === 'WEEKLY' &&
            rules.length === 0
        ) {
            setValidationError(
                'Add at least one weekly availability window, or use Available by default.',
            )
            return
        }

        for (const rule of rules) {
            if (
                !rule.startTime ||
                !rule.endTime
            ) {
                setValidationError(
                    'Every availability window requires a start and end time.',
                )
                return
            }
        }

        try {
            await updateAvailability.mutateAsync({
                employeeId,
                request: { rules },
            })
        } catch {
            // Mutation error is rendered below.
        }
    }

    function resetAvailability() {
        const rules =
            availabilityQuery.data?.rules ?? []

        if (rules.length === 0) {
            setMode('DEFAULT')
            setDraftByDay(EMPTY_DRAFT)
        } else {
            const next: DraftByDay = {
                MONDAY: [],
                TUESDAY: [],
                WEDNESDAY: [],
                THURSDAY: [],
                FRIDAY: [],
                SATURDAY: [],
                SUNDAY: [],
            }

            for (const rule of rules) {
                next[rule.dayOfWeek].push({
                    id: rule.id,
                    startTime: rule.startTime,
                    endTime: rule.endTime,
                })
            }

            setMode('WEEKLY')
            setDraftByDay(next)
        }

        setValidationError(null)
        updateAvailability.reset()
    }

    function addExceptionWindow() {
        setExceptionWindows((current) => [
            ...current,
            {
                id: createDraftId(),
                startTime: '09:00',
                endTime: '17:00',
            },
        ])
        setExceptionError(null)
    }

    function updateExceptionWindow(
        id: string,
        field: 'startTime' | 'endTime',
        value: string,
    ) {
        setExceptionWindows((current) =>
            current.map((window) =>
                window.id === id
                    ? {
                        ...window,
                        [field]: value,
                    }
                    : window,
            ),
        )
        setExceptionError(null)
    }

    function removeExceptionWindow(id: string) {
        setExceptionWindows((current) =>
            current.filter(
                (window) => window.id !== id,
            ),
        )
        setExceptionError(null)
    }

    async function handleSaveException() {
        setExceptionError(null)

        if (!exceptionDate) {
            setExceptionError(
                'Choose a date for the exception.',
            )
            return
        }

        if (
            exceptionAvailable &&
            exceptionWindows.length === 0
        ) {
            setExceptionError(
                'Add at least one available window for this date.',
            )
            return
        }

        try {
            await updateException.mutateAsync({
                employeeId,
                date: exceptionDate,
                request: {
                    available:
                        exceptionAvailable,
                    windows:
                        exceptionAvailable
                            ? exceptionWindows.map(
                                (window) => ({
                                    startTime:
                                        window.startTime,
                                    endTime:
                                        window.endTime,
                                }),
                            )
                            : [],
                },
            })

            setExceptionDate('')
            setExceptionAvailable(false)
            setExceptionWindows([])
        } catch {
            // Mutation error is rendered below.
        }
    }

    async function handleDeleteException(
        date: string,
    ) {
        try {
            await deleteException.mutateAsync({
                employeeId,
                date,
            })
        } catch {
            // Mutation error is rendered below.
        }
    }

    const availabilityApiError =
        updateAvailability.error instanceof ApiError
            ? updateAvailability.error
            : null

    const exceptionApiError =
        updateException.error instanceof ApiError
            ? updateException.error
            : deleteException.error instanceof ApiError
                ? deleteException.error
                : null

    const exceptions =
        exceptionsQuery.data ?? []

    if (
        availabilityQuery.isLoading ||
        exceptionsQuery.isLoading
    ) {
        return (
            <AvailabilityCard>
                <div className="px-6 py-10 text-sm text-gray-500">
                    Loading availability...
                </div>
            </AvailabilityCard>
        )
    }

    if (
        availabilityQuery.isError ||
        exceptionsQuery.isError
    ) {
        return (
            <AvailabilityCard>
                <div className="px-6 py-10">
                    <p className="text-sm font-medium text-red-700">
                        Unable to load employee availability.
                    </p>
                </div>
            </AvailabilityCard>
        )
    }

    return (
        <AvailabilityCard>
            <div className="px-6 py-6">
                <h3 className="text-sm font-semibold text-gray-900">
                    Weekly availability
                </h3>

                <p className="mt-1 text-sm text-gray-500">
                    Define when this employee can normally be scheduled.
                </p>

                <div className="mt-5 grid gap-3 sm:grid-cols-2">
                    <ModeOption
                        active={mode === 'DEFAULT'}
                        title="Available by default"
                        description="No recurring restrictions. The employee can be scheduled unless a date exception says otherwise."
                        onClick={() =>
                            selectMode('DEFAULT')
                        }
                    />

                    <ModeOption
                        active={mode === 'WEEKLY'}
                        title="Use weekly schedule"
                        description="Only the configured weekly windows are considered available."
                        onClick={() =>
                            selectMode('WEEKLY')
                        }
                    />
                </div>

                {mode === 'WEEKLY' && (
                    <div className="mt-6 divide-y divide-gray-200 rounded-lg border border-gray-200">
                        {AVAILABILITY_DAYS.map(
                            (day) => (
                                <div
                                    key={day.value}
                                    className="grid gap-4 px-4 py-4 lg:grid-cols-[110px_1fr_auto] lg:items-start"
                                >
                                    <div>
                                        <p className="text-sm font-semibold text-gray-900">
                                            {day.label}
                                        </p>

                                        {draftByDay[
                                            day.value
                                        ].length === 0 && (
                                            <p className="mt-1 text-xs text-gray-500">
                                                Unavailable
                                            </p>
                                        )}
                                    </div>

                                    <div className="space-y-3">
                                        {draftByDay[
                                            day.value
                                        ].map(
                                            (window) => (
                                                <TimeWindowEditor
                                                    key={window.id}
                                                    window={window}
                                                    onChange={(
                                                        field,
                                                        value,
                                                    ) =>
                                                        updateWindow(
                                                            day.value,
                                                            window.id,
                                                            field,
                                                            value,
                                                        )
                                                    }
                                                    onRemove={() =>
                                                        removeWindow(
                                                            day.value,
                                                            window.id,
                                                        )
                                                    }
                                                />
                                            ),
                                        )}
                                    </div>

                                    <button
                                        type="button"
                                        onClick={() =>
                                            addWindow(
                                                day.value,
                                            )
                                        }
                                        className="inline-flex h-9 w-fit items-center justify-center gap-2 rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                                    >
                                        <Plus className="size-4" />
                                        Add hours
                                    </button>
                                </div>
                            ),
                        )}
                    </div>
                )}

                {(validationError ||
                    updateAvailability.isError) && (
                    <ErrorAlert
                        message={
                            validationError ??
                            availabilityApiError?.message ??
                            'Unable to update availability.'
                        }
                    />
                )}

                {updateAvailability.isSuccess &&
                    !validationError && (
                        <SuccessAlert message="Availability updated successfully." />
                    )}

                <div className="mt-6 flex justify-end gap-3 border-t border-gray-200 pt-5">
                    <button
                        type="button"
                        onClick={resetAvailability}
                        disabled={
                            !hasChanges ||
                            updateAvailability.isPending
                        }
                        className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        Cancel
                    </button>

                    <button
                        type="button"
                        onClick={handleSaveAvailability}
                        disabled={
                            !hasChanges ||
                            updateAvailability.isPending
                        }
                        className="inline-flex h-10 items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {updateAvailability.isPending
                            ? 'Saving...'
                            : 'Save availability'}
                    </button>
                </div>
            </div>

            <div className="border-t border-gray-200 px-6 py-6">
                <div>
                    <h3 className="text-sm font-semibold text-gray-900">
                        Date exceptions
                    </h3>

                    <p className="mt-1 text-sm text-gray-500">
                        Override the recurring schedule for a specific date.
                    </p>
                </div>

                <div className="mt-5 rounded-lg border border-gray-200 bg-gray-50 p-4">
                    <div className="grid gap-4 sm:grid-cols-2">
                        <label className="block">
                            <span className="text-sm font-medium text-gray-700">
                                Date
                            </span>
                            <input
                                type="date"
                                min={range.from}
                                value={exceptionDate}
                                onChange={(event) => {
                                    setExceptionDate(
                                        event.target.value,
                                    )
                                    setExceptionError(null)
                                }}
                                className={inputClasses}
                            />
                        </label>

                        <label className="block">
                            <span className="text-sm font-medium text-gray-700">
                                Availability
                            </span>
                            <select
                                value={
                                    exceptionAvailable
                                        ? 'AVAILABLE'
                                        : 'UNAVAILABLE'
                                }
                                onChange={(event) => {
                                    const available =
                                        event.target.value ===
                                        'AVAILABLE'
                                    setExceptionAvailable(
                                        available,
                                    )
                                    setExceptionWindows(
                                        available
                                            ? [
                                                {
                                                    id: createDraftId(),
                                                    startTime: '09:00',
                                                    endTime: '17:00',
                                                },
                                            ]
                                            : [],
                                    )
                                    setExceptionError(null)
                                }}
                                className={inputClasses}
                            >
                                <option value="UNAVAILABLE">
                                    Unavailable all day
                                </option>
                                <option value="AVAILABLE">
                                    Available during specific hours
                                </option>
                            </select>
                        </label>
                    </div>

                    {exceptionAvailable && (
                        <div className="mt-4 space-y-3">
                            {exceptionWindows.map(
                                (window) => (
                                    <TimeWindowEditor
                                        key={window.id}
                                        window={window}
                                        onChange={(
                                            field,
                                            value,
                                        ) =>
                                            updateExceptionWindow(
                                                window.id,
                                                field,
                                                value,
                                            )
                                        }
                                        onRemove={() =>
                                            removeExceptionWindow(
                                                window.id,
                                            )
                                        }
                                    />
                                ),
                            )}

                            <button
                                type="button"
                                onClick={addExceptionWindow}
                                className="inline-flex h-9 items-center justify-center gap-2 rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                            >
                                <Plus className="size-4" />
                                Add hours
                            </button>
                        </div>
                    )}

                    {(exceptionError ||
                        updateException.isError) && (
                        <ErrorAlert
                            message={
                                exceptionError ??
                                exceptionApiError?.message ??
                                'Unable to save availability exception.'
                            }
                        />
                    )}

                    {updateException.isSuccess && (
                        <SuccessAlert message="Availability exception saved successfully." />
                    )}

                    <div className="mt-4 flex justify-end">
                        <button
                            type="button"
                            onClick={handleSaveException}
                            disabled={
                                !exceptionDate ||
                                updateException.isPending
                            }
                            className="inline-flex h-10 items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {updateException.isPending
                                ? 'Saving...'
                                : 'Add exception'}
                        </button>
                    </div>
                </div>

                <div className="mt-6">
                    <div className="flex items-center justify-between gap-4">
                        <h4 className="text-sm font-semibold text-gray-900">
                            Upcoming exceptions
                        </h4>

                        <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                            {exceptions.length}
                        </span>
                    </div>

                    {deleteException.isError && (
                        <ErrorAlert
                            message={
                                exceptionApiError?.message ??
                                'Unable to remove availability exception.'
                            }
                        />
                    )}

                    {exceptions.length === 0 ? (
                        <p className="mt-4 text-sm text-gray-500">
                            No upcoming availability exceptions.
                        </p>
                    ) : (
                        <div className="mt-4 divide-y divide-gray-200 rounded-lg border border-gray-200">
                            {exceptions.map(
                                (exception) => (
                                    <div
                                        key={exception.date}
                                        className="flex flex-col gap-3 px-4 py-3 sm:flex-row sm:items-center sm:justify-between"
                                    >
                                        <div>
                                            <p className="text-sm font-medium text-gray-900">
                                                {formatAvailabilityDate(
                                                    exception.date,
                                                )}
                                            </p>

                                            <div className="mt-1 flex flex-wrap gap-2">
                                                {!exception.available ? (
                                                    <span className="text-sm text-red-700">
                                                        Unavailable all day
                                                    </span>
                                                ) : (
                                                    exception.windows.map(
                                                        (window) => (
                                                            <span
                                                                key={window.id}
                                                                className="text-sm text-gray-500"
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
                                                    )
                                                )}
                                            </div>
                                        </div>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                handleDeleteException(
                                                    exception.date,
                                                )
                                            }
                                            disabled={
                                                deleteException.isPending
                                            }
                                            className="inline-flex size-9 shrink-0 items-center justify-center rounded-lg border border-gray-300 bg-white text-gray-600 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                                            aria-label={`Remove exception for ${exception.date}`}
                                        >
                                            <Trash01 className="size-4" />
                                        </button>
                                    </div>
                                ),
                            )}
                        </div>
                    )}
                </div>
            </div>
        </AvailabilityCard>
    )
}

function AvailabilityCard({
    children,
}: {
    children: ReactNode
}) {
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
                    Manage the employee's recurring availability and date-specific overrides.
                </p>
            </div>

            {children}
        </div>
    )
}

function ModeOption({
    active,
    title,
    description,
    onClick,
}: {
    active: boolean
    title: string
    description: string
    onClick: () => void
}) {
    return (
        <button
            type="button"
            onClick={onClick}
            className={[
                'rounded-lg border p-4 text-left transition',
                active
                    ? 'border-gray-900 bg-gray-50 ring-1 ring-gray-900'
                    : 'border-gray-200 bg-white hover:bg-gray-50',
            ].join(' ')}
        >
            <p className="text-sm font-semibold text-gray-900">
                {title}
            </p>
            <p className="mt-1 text-sm text-gray-500">
                {description}
            </p>
        </button>
    )
}

function TimeWindowEditor({
    window,
    onChange,
    onRemove,
}: {
    window: DraftWindow
    onChange: (
        field: 'startTime' | 'endTime',
        value: string,
    ) => void
    onRemove: () => void
}) {
    return (
        <div className="flex flex-wrap items-center gap-2">
            <input
                type="time"
                value={window.startTime}
                onChange={(event) =>
                    onChange(
                        'startTime',
                        event.target.value,
                    )
                }
                className="h-9 rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
            />

            <span className="text-sm text-gray-500">
                to
            </span>

            <input
                type="time"
                value={window.endTime}
                onChange={(event) =>
                    onChange(
                        'endTime',
                        event.target.value,
                    )
                }
                className="h-9 rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
            />

            <button
                type="button"
                onClick={onRemove}
                className="inline-flex size-9 items-center justify-center rounded-lg border border-gray-300 bg-white text-gray-600 shadow-xs hover:bg-gray-50"
                aria-label="Remove availability window"
            >
                <Trash01 className="size-4" />
            </button>
        </div>
    )
}

function ErrorAlert({ message }: { message: string }) {
    return (
        <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {message}
        </div>
    )
}

function SuccessAlert({ message }: { message: string }) {
    return (
        <div className="mt-4 rounded-lg border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700">
            {message}
        </div>
    )
}

function createDraftId(): string {
    return `${Date.now()}-${Math.random()}`
}

const inputClasses =
    'mt-1 block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100'
