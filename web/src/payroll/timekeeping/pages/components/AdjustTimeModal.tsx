import {
    useMemo,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import type { TimekeepingShiftRow } from '../../types'
import { ApiError } from '@/api/apiError'
import { useCorrectBillingTime, useCorrectPayrollTime } from '../../hooks/useTimekeeping'

type AdjustTimeMode =
    | 'PAYROLL'
    | 'BILLING'

type AdjustTimeModalProps = {
    shift: TimekeepingShiftRow
    mode: AdjustTimeMode
    onClose: () => void
    onSaved: () => void
}

/**
 * Administrative correction modal.
 *
 * The user edits wall-clock values in the Shift Location timezone. Before the
 * API request is sent, those values are converted back to UTC ISO timestamps.
 */
export function AdjustTimeModal({
    shift,
    mode,
    onClose,
    onSaved,
}: AdjustTimeModalProps) {
    const timeZone =
        shift.locationTimeZone ||
        'UTC'

    const initialValues =
        useMemo(
            () => {
                const financialClockIn =
                    mode === 'PAYROLL'
                        ? shift.payrollClockInUtc
                        : shift.billingClockInUtc

                const financialClockOut =
                    mode === 'PAYROLL'
                        ? shift.payrollClockOutUtc
                        : shift.billingClockOutUtc

                const fallbackClockIn =
                    financialClockIn ??
                    shift.actualClockInUtc

                const fallbackClockOut =
                    financialClockOut ??
                    shift.actualClockOutUtc

                return {
                    clockIn:
                        fallbackClockIn
                            ? utcToZonedLocalInput(
                                fallbackClockIn,
                                timeZone,
                            )
                            : '',
                    clockOut:
                        fallbackClockOut
                            ? utcToZonedLocalInput(
                                fallbackClockOut,
                                timeZone,
                            )
                            : '',
                }
            },
            [
                mode,
                shift.actualClockInUtc,
                shift.actualClockOutUtc,
                shift.billingClockInUtc,
                shift.billingClockOutUtc,
                shift.payrollClockInUtc,
                shift.payrollClockOutUtc,
                timeZone,
            ],
        )

    const [
        clockIn,
        setClockIn,
    ] = useState(
        initialValues.clockIn,
    )

    const [
        clockOut,
        setClockOut,
    ] = useState(
        initialValues.clockOut,
    )

    const [
        reason,
        setReason,
    ] = useState('')

    const [
        validationError,
        setValidationError,
    ] =
        useState<string | null>(
            null,
        )

    const payrollMutation =
        useCorrectPayrollTime()

    const billingMutation =
        useCorrectBillingTime()

    const mutation =
        mode === 'PAYROLL'
            ? payrollMutation
            : billingMutation

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        if (
            !clockIn ||
            !clockOut
        ) {
            setValidationError(
                'Clock In and Clock Out are required.',
            )
            return
        }

        if (!reason.trim()) {
            setValidationError(
                'A correction reason is required.',
            )
            return
        }

        let clockInUtc: string
        let clockOutUtc: string

        try {
            clockInUtc =
                zonedLocalInputToUtc(
                    clockIn,
                    timeZone,
                )

            clockOutUtc =
                zonedLocalInputToUtc(
                    clockOut,
                    timeZone,
                )
        } catch {
            setValidationError(
                'Unable to interpret the selected time in the Location timezone.',
            )
            return
        }

        if (
            new Date(
                clockOutUtc,
            ).getTime() <=
            new Date(
                clockInUtc,
            ).getTime()
        ) {
            setValidationError(
                'Clock Out must be after Clock In.',
            )
            return
        }

        try {
            if (mode === 'PAYROLL') {
                await payrollMutation
                    .mutateAsync({
                        shiftId:
                            shift.shiftId,
                        request: {
                            expectedVersion:
                                shift.version,
                            payrollClockInUtc:
                                clockInUtc,
                            payrollClockOutUtc:
                                clockOutUtc,
                            reason:
                                reason.trim(),
                        },
                    })
            } else {
                await billingMutation
                    .mutateAsync({
                        shiftId:
                            shift.shiftId,
                        request: {
                            expectedVersion:
                                shift.version,
                            billingClockInUtc:
                                clockInUtc,
                            billingClockOutUtc:
                                clockOutUtc,
                            reason:
                                reason.trim(),
                        },
                    })
            }

            onSaved()
        } catch {
            // The mutation error is rendered below.
        }
    }

    const apiError =
        mutation.error instanceof
            ApiError
            ? mutation.error.message
            : mutation.isError
                ? 'An unexpected error occurred.'
                : null

    const title =
        mode === 'PAYROLL'
            ? 'Adjust Payroll Time'
            : 'Adjust Billing Time'

    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
            onMouseDown={(
                event,
            ) => {
                if (
                    event.target ===
                    event.currentTarget &&
                    !mutation.isPending
                ) {
                    onClose()
                }
            }}
        >
            <div className="w-full max-w-xl overflow-hidden rounded-xl bg-white shadow-xl">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-lg font-semibold text-gray-900">
                        {title}
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        {shift.employeeName}
                        {' · '}
                        {shift.clientName}
                        {' · '}
                        {shift.locationName}
                    </p>
                </div>

                <form
                    onSubmit={
                        handleSubmit
                    }
                >
                    <div className="space-y-5 px-6 py-5">
                        <div className="rounded-lg bg-gray-50 px-4 py-3">
                            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                                Location timezone
                            </p>

                            <p className="mt-1 text-sm font-medium text-gray-900">
                                {timeZone}
                            </p>
                        </div>

                        <div className="grid gap-4 sm:grid-cols-2">
                            <FormField
                                label="Clock In"
                            >
                                <input
                                    type="datetime-local"
                                    value={
                                        clockIn
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setClockIn(
                                            event.target.value,
                                        )
                                    }
                                    required
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>

                            <FormField
                                label="Clock Out"
                            >
                                <input
                                    type="datetime-local"
                                    value={
                                        clockOut
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setClockOut(
                                            event.target.value,
                                        )
                                    }
                                    required
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>
                        </div>

                        <FormField
                            label="Reason"
                        >
                            <textarea
                                value={
                                    reason
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setReason(
                                        event.target.value,
                                    )
                                }
                                rows={4}
                                maxLength={
                                    1000
                                }
                                required
                                placeholder={
                                    mode === 'PAYROLL'
                                        ? 'Explain why Payroll time is being adjusted.'
                                        : 'Explain why Billing time is being adjusted.'
                                }
                                className="w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                            />
                        </FormField>

                        {(validationError ||
                            apiError) && (
                                <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                                    <p className="text-sm font-semibold text-red-800">
                                        Unable to save correction
                                    </p>

                                    <p className="mt-1 text-sm text-red-700">
                                        {validationError ??
                                            apiError}
                                    </p>
                                </div>
                            )}
                    </div>

                    <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                        <button
                            type="button"
                            onClick={
                                onClose
                            }
                            disabled={
                                mutation.isPending
                            }
                            className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                mutation.isPending
                            }
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white hover:bg-gray-800 disabled:opacity-50"
                        >
                            {mutation.isPending
                                ? 'Saving...'
                                : 'Save correction'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    )
}

function FormField({
    label,
    children,
}: {
    label: string
    children: ReactNode
}) {
    return (
        <label className="block">
            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                {label}
            </span>

            {children}
        </label>
    )
}

function utcToZonedLocalInput(
    value: string,
    timeZone: string,
): string {
    const parts =
        getZonedParts(
            new Date(value),
            timeZone,
            false,
        )

    return `${parts.year}-${parts.month}-${parts.day}T${parts.hour}:${parts.minute}`
}

/**
 * Converts a datetime-local wall clock value in an arbitrary IANA timezone
 * into UTC. The small iteration is needed because Intl exposes formatting but
 * not direct timezone-aware parsing.
 */
function zonedLocalInputToUtc(
    localValue: string,
    timeZone: string,
): string {
    const match =
        /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/
            .exec(
                localValue,
            )

    if (!match) {
        throw new Error(
            'Invalid datetime-local value.',
        )
    }

    const targetUtcLike =
        Date.UTC(
            Number(
                match[1],
            ),
            Number(
                match[2],
            ) - 1,
            Number(
                match[3],
            ),
            Number(
                match[4],
            ),
            Number(
                match[5],
            ),
        )

    let candidate =
        targetUtcLike

    for (
        let iteration = 0;
        iteration < 4;
        iteration += 1
    ) {
        const parts =
            getZonedParts(
                new Date(
                    candidate,
                ),
                timeZone,
                true,
            )

        const wallClockUtcLike =
            Date.UTC(
                Number(
                    parts.year,
                ),
                Number(
                    parts.month,
                ) - 1,
                Number(
                    parts.day,
                ),
                Number(
                    parts.hour,
                ),
                Number(
                    parts.minute,
                ),
                Number(
                    parts.second,
                ),
            )

        const difference =
            targetUtcLike -
            wallClockUtcLike

        candidate +=
            difference

        if (
            Math.abs(
                difference,
            ) < 1000
        ) {
            break
        }
    }

    return new Date(
        candidate,
    ).toISOString()
}

function getZonedParts(
    date: Date,
    timeZone: string,
    includeSeconds: boolean,
): Record<string, string> {
    const parts =
        new Intl.DateTimeFormat(
            'en-CA',
            {
                timeZone,
                year: 'numeric',
                month: '2-digit',
                day: '2-digit',
                hour: '2-digit',
                minute: '2-digit',
                ...(includeSeconds
                    ? {
                        second:
                            '2-digit',
                    }
                    : {}),
                hourCycle: 'h23',
            },
        ).formatToParts(
            date,
        )

    return Object.fromEntries(
        parts.map(
            (part) => [
                part.type,
                part.value,
            ],
        ),
    )
}

const inputClasses = [
    'h-10 w-full rounded-lg',
    'border border-gray-300',
    'bg-white px-3',
    'text-sm text-gray-900',
    'shadow-xs outline-none',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
].join(' ')
