// src/schedule/components/ReassignShiftModal.tsx

import {
    useEffect,
    useMemo,
    useState,
} from 'react'

import type {
    Employee,
} from '../../employees/types'

import {
    employeesApi,
} from '../../employees/api/employeesApi'

import {
    checkShiftConflict,
} from '../api/shifts'

import type {
    Shift,
} from '../types'


type ValidationState =
    | {
        status: 'IDLE'
    }
    | {
        status: 'CHECKING'
    }
    | {
        status: 'READY'
        available: boolean
        conflict: boolean
    }
    | {
        status: 'ERROR'
    }


type ReassignShiftModalProps = {
    shift: Shift
    employees: Employee[]
    isSubmitting: boolean
    errorMessage: string | null
    useMilitaryTime?: boolean
    onClose: () => void
    onSubmit: (
        employeeId: string,
    ) => Promise<void>
}

/**
 * Small operational modal used to change only the Employee assigned to a Shift.
 *
 * Availability and schedule conflicts are checked before the reassignment is
 * submitted. The Shift's client, location, times, breaks and other settings are
 * intentionally left untouched.
 */
export function ReassignShiftModal({
    shift,
    employees,
    isSubmitting,
    errorMessage,
    useMilitaryTime = false,
    onClose,
    onSubmit,
}: ReassignShiftModalProps) {
    const [
        selectedEmployeeId,
        setSelectedEmployeeId,
    ] = useState<string>('')

    const [
        validation,
        setValidation,
    ] = useState<ValidationState>({
        status: 'IDLE',
    })

    const candidates =
        useMemo(
            () =>
                employees
                    .filter(
                        (employee) =>
                            employee.id !==
                            shift.employeeId,
                    )
                    .sort((left, right) =>
                        `${left.firstName} ${left.lastName}`
                            .localeCompare(
                                `${right.firstName} ${right.lastName}`,
                            ),
                    ),
            [
                employees,
                shift.employeeId,
            ],
        )

    const currentEmployee =
        employees.find(
            (employee) =>
                employee.id ===
                shift.employeeId,
        )

    const selectedEmployee =
        candidates.find(
            (employee) =>
                employee.id ===
                selectedEmployeeId,
        )

    /*
     * Validate the selected Employee every time the selection changes.
     *
     * `excludeShiftId` is critical because the Shift being reassigned must not
     * be reported as a conflict with itself.
     */
    useEffect(
        () => {
            if (!selectedEmployeeId) {
                setValidation({
                    status: 'IDLE',
                })
                return
            }

            let cancelled = false

            async function validateEmployee() {
                setValidation({
                    status: 'CHECKING',
                })

                try {
                    const [
                        availability,
                        conflict,
                    ] =
                        await Promise.all([
                            employeesApi
                                .checkAvailability(
                                    selectedEmployeeId,
                                    shift.startLocalDateTime,
                                    shift.endLocalDateTime,
                                ),

                            checkShiftConflict({
                                employeeId:
                                    selectedEmployeeId,
                                locationId:
                                    shift.locationId,
                                startLocalDateTime:
                                    shift.startLocalDateTime,
                                endLocalDateTime:
                                    shift.endLocalDateTime,
                                excludeShiftId:
                                    shift.id,
                            }),
                        ])

                    if (cancelled) {
                        return
                    }

                    setValidation({
                        status: 'READY',
                        available:
                            availability.available,
                        conflict:
                            conflict.conflict,
                    })
                } catch {
                    if (cancelled) {
                        return
                    }

                    setValidation({
                        status: 'ERROR',
                    })
                }
            }

            void validateEmployee()

            return () => {
                cancelled = true
            }
        },
        [
            selectedEmployeeId,
            shift.id,
            shift.startLocalDateTime,
            shift.endLocalDateTime,
        ],
    )

    useEffect(
        () => {
            function handleKeyDown(
                event: KeyboardEvent,
            ) {
                if (
                    event.key === 'Escape' &&
                    !isSubmitting
                ) {
                    onClose()
                }
            }

            window.addEventListener(
                'keydown',
                handleKeyDown,
            )

            return () => {
                window.removeEventListener(
                    'keydown',
                    handleKeyDown,
                )
            }
        },
        [
            isSubmitting,
            onClose,
        ],
    )

    const hasWarning =
        validation.status === 'READY' &&
        (
            !validation.available ||
            validation.conflict
        )

    const canSubmit =
        selectedEmployeeId !== '' &&
        validation.status === 'READY' &&
        !isSubmitting

    async function handleSubmit() {
        if (!canSubmit) {
            return
        }

        await onSubmit(
            selectedEmployeeId,
        )
    }

    return (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-gray-950/40 p-4">
            <div
                role="dialog"
                aria-modal="true"
                aria-labelledby="reassign-shift-title"
                className="w-full max-w-lg overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-2xl"
            >
                <div className="border-b border-gray-200 px-5 py-4">
                    <h2
                        id="reassign-shift-title"
                        className="text-lg font-semibold text-gray-900"
                    >
                        {shift.employeeId
                            ? 'Reassign Employee'
                            : 'Assign Employee'}
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Change only the Employee assigned to this Shift.
                    </p>
                </div>

                <div className="space-y-5 p-5">
                    <div className="grid grid-cols-2 gap-4 rounded-xl bg-gray-50 p-4 text-sm">
                        <div>
                            <p className="text-xs font-medium uppercase tracking-wide text-gray-400">
                                Current Employee
                            </p>

                            <p className="mt-1 font-medium text-gray-900">
                                {currentEmployee
                                    ? `${currentEmployee.firstName} ${currentEmployee.lastName}`
                                    : shift.employeeId
                                        ? 'Assigned employee'
                                        : 'Unassigned'}
                            </p>
                        </div>

                        <div>
                            <p className="text-xs font-medium uppercase tracking-wide text-gray-400">
                                Shift
                            </p>

                            <p className="mt-1 font-medium text-gray-900">
                                {formatShiftRange(
                                    shift,
                                    useMilitaryTime,
                                )}
                            </p>
                        </div>
                    </div>

                    <div>
                        <label
                            htmlFor="reassign-employee"
                            className="text-sm font-medium text-gray-700"
                        >
                            New Employee
                        </label>

                        <select
                            id="reassign-employee"
                            value={
                                selectedEmployeeId
                            }
                            disabled={
                                isSubmitting
                            }
                            onChange={(event) => {
                                setSelectedEmployeeId(
                                    event.target.value,
                                )
                            }}
                            className="mt-2 w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 outline-none focus:border-gray-500 focus:ring-2 focus:ring-gray-200 disabled:cursor-not-allowed disabled:bg-gray-100"
                        >
                            <option value="">
                                Select an employee
                            </option>

                            {candidates.map(
                                (employee) => (
                                    <option
                                        key={
                                            employee.id
                                        }
                                        value={
                                            employee.id
                                        }
                                    >
                                        {employee.firstName}{' '}
                                        {employee.lastName}
                                        {employee.employeeNumber
                                            ? ` · ${employee.employeeNumber}`
                                            : ''}
                                    </option>
                                ),
                            )}
                        </select>

                        {candidates.length === 0 && (
                            <p className="mt-2 text-xs text-gray-500">
                                No other Employees are available for this Branch.
                            </p>
                        )}
                    </div>

                    {selectedEmployee && (
                        <div className="rounded-xl border border-gray-200 p-4">
                            <div className="flex items-center justify-between gap-3">
                                <div>
                                    <p className="text-sm font-semibold text-gray-900">
                                        {selectedEmployee.firstName}{' '}
                                        {selectedEmployee.lastName}
                                    </p>

                                    {selectedEmployee.employeeNumber && (
                                        <p className="mt-0.5 text-xs text-gray-500">
                                            {selectedEmployee.employeeNumber}
                                        </p>
                                    )}
                                </div>

                                <ValidationBadge
                                    validation={
                                        validation
                                    }
                                />
                            </div>

                            <ValidationDetails
                                validation={
                                    validation
                                }
                            />
                        </div>
                    )}

                    {errorMessage && (
                        <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
                            {errorMessage}
                        </div>
                    )}
                </div>

                <div className="flex justify-end gap-3 border-t border-gray-200 p-5">
                    <button
                        type="button"
                        onClick={
                            onClose
                        }
                        disabled={
                            isSubmitting
                        }
                        className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        Cancel
                    </button>

                    <button
                        type="button"
                        disabled={
                            !canSubmit
                        }
                        onClick={() => {
                            void handleSubmit()
                        }}
                        className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-medium text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {isSubmitting
                            ? 'Reassigning...'
                            : hasWarning
                                ? 'Reassign Anyway'
                                : shift.employeeId
                                    ? 'Reassign'
                                    : 'Assign'}
                    </button>
                </div>
            </div>
        </div>
    )
}


function ValidationBadge({
    validation,
}: {
    validation: ValidationState
}) {
    if (
        validation.status === 'IDLE' ||
        validation.status === 'CHECKING'
    ) {
        return (
            <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-600">
                {validation.status === 'CHECKING'
                    ? 'Checking...'
                    : 'Not checked'}
            </span>
        )
    }

    if (validation.status === 'ERROR') {
        return (
            <span className="rounded-full bg-red-50 px-2.5 py-1 text-xs font-medium text-red-700">
                Check failed
            </span>
        )
    }

    if (
        validation.available &&
        !validation.conflict
    ) {
        return (
            <span className="rounded-full bg-green-50 px-2.5 py-1 text-xs font-medium text-green-700">
                Available
            </span>
        )
    }

    return (
        <span className="rounded-full bg-amber-50 px-2.5 py-1 text-xs font-medium text-amber-700">
            Warning
        </span>
    )
}


function ValidationDetails({
    validation,
}: {
    validation: ValidationState
}) {
    if (validation.status === 'CHECKING') {
        return (
            <p className="mt-3 text-xs text-gray-500">
                Checking availability and schedule conflicts...
            </p>
        )
    }

    if (validation.status === 'ERROR') {
        return (
            <p className="mt-3 text-xs text-red-600">
                Availability could not be checked. Select the Employee again or try later.
            </p>
        )
    }

    if (validation.status !== 'READY') {
        return null
    }

    return (
        <div className="mt-3 space-y-1.5 text-xs">
            <p
                className={
                    validation.available
                        ? 'text-green-700'
                        : 'text-amber-700'
                }
            >
                {validation.available
                    ? '✓ Employee is available for this Shift.'
                    : '⚠ Employee is unavailable during part or all of this Shift.'}
            </p>

            <p
                className={
                    validation.conflict
                        ? 'text-amber-700'
                        : 'text-green-700'
                }
            >
                {validation.conflict
                    ? '⚠ Employee has another Shift during part or all of this time.'
                    : '✓ No Schedule conflict found.'}
            </p>
        </div>
    )
}


function formatShiftRange(
    shift: Shift,
    useMilitaryTime: boolean,
): string {
    const dateValue =
        shift.startLocalDateTime
            .substring(
                0,
                10,
            )

    const date =
        new Date(
            `${dateValue}T12:00:00`,
        )

    const dateLabel =
        Number.isNaN(date.getTime())
            ? dateValue
            : new Intl.DateTimeFormat(
                'en-US',
                {
                    month: 'short',
                    day: 'numeric',
                },
            ).format(date)

    return `${dateLabel} · ${formatLocalScheduleTime(
        shift.startLocalDateTime,
        useMilitaryTime,
    )} – ${formatLocalScheduleTime(
        shift.endLocalDateTime,
        useMilitaryTime,
    )}`
}

/**
 * Scheduled Shift timestamps are Location-local wall-clock values.
 *
 * Los timestamps Scheduled son valores de reloj local de la Location.
 *
 * Do not construct a Date for the time portion because that would make browser
 * timezone rules part of Schedule presentation.
 *
 * No construimos Date para la hora porque eso haría que las reglas de timezone
 * del navegador formen parte de la presentación de Schedule.
 */
function formatLocalScheduleTime(
    value: string,
    useMilitaryTime: boolean,
): string {
    const time =
        value.includes('T')
            ? value.split('T')[1]
            : value

    const match =
        /^(\d{2}):(\d{2})/
            .exec(time)

    if (!match) {
        return value
    }

    const hour = Number(match[1])
    const minute = match[2]

    if (useMilitaryTime) {
        return `${String(hour).padStart(2, '0')}${minute}`
    }

    const period = hour >= 12 ? 'PM' : 'AM'
    const displayHour = hour % 12 || 12

    return `${String(displayHour).padStart(2, '0')}:${minute} ${period}`
}
