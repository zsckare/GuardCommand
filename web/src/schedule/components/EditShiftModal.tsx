import {
    useMemo,
    useState,
} from 'react'

import type {
    Employee,
} from '../../employees/types'

import type {
    Shift,
} from '../types'

import {
    ShiftFormModal,
    type ShiftFormValue,
} from './ShiftFormModal'

import {
    ShiftTasksPanel,
} from './ShiftTasksPanel'

import {
    ShiftPatrolsPanel,
} from './ShiftPatrolsPanel'

import type {
    ShiftSeries,
} from '../api/shiftSeries'

export type EditShiftFormValue =
    ShiftFormValue

type EditShiftModalProps = {
    shift: Shift

    employees: Employee[]

    series?:
        ShiftSeries | null

    isSeriesLoading?: boolean

    onClose: () => void

    onSubmit: (
        value:
            EditShiftFormValue,

        scope:
            'THIS_SHIFT' |
            'THIS_AND_FUTURE',
    ) =>
        void |
        Promise<void>

    onCancelShift: () =>
        void |
        Promise<void>

    isSubmitting?: boolean

    isCancelling?: boolean

    errorMessage?:
        string | null

    concurrentChangeType?:
        'UPDATED' |
        'CANCELLED' |
        null

    onReloadLatest?:
        () => void
}

export function EditShiftModal({
    shift,
    employees,
    series = null,
    isSeriesLoading = false,
    onClose,
    onSubmit,
    onCancelShift,
    isSubmitting = false,
    isCancelling = false,
    errorMessage = null,
    concurrentChangeType = null,
    onReloadLatest,
}: EditShiftModalProps) {

    const [
        editScope,
        setEditScope,
    ] = useState<
        'THIS_SHIFT' |
        'THIS_AND_FUTURE'
    >(
        'THIS_SHIFT',
    )

    /*
     * ------------------------------------------------
     * Initial Values
     * ------------------------------------------------
     */

    const initialValues =
        useMemo(
            () => {

                const start =
                    parseLocalDateTime(
                        shift.startLocalDateTime,
                    )

                const end =
                    parseLocalDateTime(
                        shift.endLocalDateTime,
                    )

                return {
                    employeeId:
                        shift.employeeId,

                    date:
                        start.date,

                    startTime:
                        start.time,

                    endTime:
                        end.time,

                    clientId:
                        shift.clientId,

                    locationId:
                        shift.locationId,

                    siteId:
                        shift.siteId,

                    billableOt:
                        shift.billableOt,

                    billableOnly:
                        shift.billableOnly,

                    notes:
                        shift.notes,

                    breaks:
                        shift.breaks.map(
                            (
                                breakItem,
                            ) => {

                                const breakStart =
                                    breakItem
                                        .startLocalDateTime
                                        ? parseLocalDateTime(
                                            breakItem
                                                .startLocalDateTime,
                                        )
                                        : null

                                return {
                                    /*
                                     * This ID is only
                                     * used by React/form
                                     * state.
                                     *
                                     * The backend replaces
                                     * Shift Breaks when the
                                     * Shift is updated.
                                     */

                                    id:
                                        breakItem.id,

                                    breakTypeId:
                                        breakItem
                                            .breakTypeId,

                                    startTime:
                                        breakStart
                                            ?.time ??
                                        '',

                                    durationMinutes:
                                        breakItem
                                            .durationMinutes,
                                }
                            },
                        ),

                    recurrence:
                        editScope ===
                            'THIS_AND_FUTURE' &&
                        series
                            ? {
                                enabled:
                                    true,

                                endDate:
                                    series.endDate,

                                daysOfWeek:
                                    series.daysOfWeek,
                            }
                            : null,
                }
            },
            [
                shift,
                editScope,
                series,
            ],
        )

    /*
     * ------------------------------------------------
     * Render
     * ------------------------------------------------
     */

    return (
        <ShiftFormModal
            title="Edit Shift"

            description={shift.shiftSeriesId ? "Choose whether to update only this occurrence or this and future shifts." : "Update the shift details."}

            submitLabel="Save Changes"

            submittingLabel="Saving..."

            branchId={
                shift.branchId
            }

            employees={
                employees
            }

            initialValues={
                initialValues
            }

            overview={{
                publicationStatus:
                    shift.publicationStatus,
                lifecycleStatus:
                    shift.lifecycleStatus,
            }}

            operationalBreaks={
                shift.breaks
            }

            operationalContent={
                <div className="space-y-4">
                    <ShiftPatrolsPanel
                        shiftId={
                            shift.id
                        }
                        readOnly={
                            shift.lifecycleStatus ===
                                'COMPLETED' ||
                            shift.lifecycleStatus ===
                                'CANCELLED'
                        }
                    />

                    <ShiftTasksPanel
                        shiftId={
                            shift.id
                        }
                        readOnly={
                            shift.lifecycleStatus ===
                                'COMPLETED' ||
                            shift.lifecycleStatus ===
                                'CANCELLED'
                        }
                    />
                </div>
            }

            allowRepeat={
                editScope ===
                'THIS_AND_FUTURE'
            }

            excludeShiftId={
                shift.id
            }

            onClose={
                onClose
            }

            onSubmit={(
                value,
            ) =>
                onSubmit(
                    value,
                    editScope,
                )
            }

            isSubmitting={
                isSubmitting ||
                isCancelling
            }

            errorMessage={
                errorMessage
            }

            submitDisabled={
                concurrentChangeType !=
                null
            }

            notice={
                <>
                    {shift.shiftSeriesId && (
                        <div className="rounded-xl border border-gray-200 bg-gray-50 p-4">
                            <p className="text-sm font-semibold text-gray-900">
                                Recurring shift
                            </p>

                            <p className="mt-1 text-xs text-gray-500">
                                Choose how far these changes should apply.
                            </p>

                            <div className="mt-3 grid gap-2 sm:grid-cols-2">
                                <button
                                    type="button"
                                    onClick={() =>
                                        setEditScope(
                                            'THIS_SHIFT',
                                        )
                                    }
                                    disabled={
                                        isSubmitting ||
                                        isCancelling
                                    }
                                    className={[
                                        'rounded-lg border px-3 py-3 text-left transition',
                                        editScope ===
                                            'THIS_SHIFT'
                                            ? 'border-gray-900 bg-gray-900 text-white'
                                            : 'border-gray-200 bg-white text-gray-700 hover:bg-gray-50',
                                    ].join(
                                        ' ',
                                    )}
                                >
                                    <span className="block text-sm font-semibold">
                                        This shift only
                                    </span>
                                    <span className="mt-1 block text-xs opacity-75">
                                        Change only this occurrence.
                                    </span>
                                </button>

                                <button
                                    type="button"
                                    onClick={() =>
                                        setEditScope(
                                            'THIS_AND_FUTURE',
                                        )
                                    }
                                    disabled={
                                        isSubmitting ||
                                        isCancelling ||
                                        isSeriesLoading ||
                                        !series
                                    }
                                    className={[
                                        'rounded-lg border px-3 py-3 text-left transition disabled:cursor-not-allowed disabled:opacity-50',
                                        editScope ===
                                            'THIS_AND_FUTURE'
                                            ? 'border-gray-900 bg-gray-900 text-white'
                                            : 'border-gray-200 bg-white text-gray-700 hover:bg-gray-50',
                                    ].join(
                                        ' ',
                                    )}
                                >
                                    <span className="block text-sm font-semibold">
                                        This and future shifts
                                    </span>
                                    <span className="mt-1 block text-xs opacity-75">
                                        Split the series here and replace future occurrences.
                                    </span>
                                </button>
                            </div>

                            {isSeriesLoading && (
                                <p className="mt-2 text-xs text-gray-500">
                                    Loading recurrence settings...
                                </p>
                            )}
                        </div>
                    )}

                    {concurrentChangeType && (
                        <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3">
                            <p className="text-sm font-semibold text-amber-800">
                                {concurrentChangeType ===
                                'CANCELLED'
                                    ? 'This shift was cancelled in another session.'
                                    : 'This shift was modified in another session.'}
                            </p>

                            <p className="mt-1 text-sm text-amber-700">
                                Your open form is based on an older version. Reload the latest version before making more changes.
                            </p>

                            {onReloadLatest && (
                                <button
                                    type="button"
                                    onClick={
                                        onReloadLatest
                                    }
                                    className="mt-3 rounded-lg border border-amber-300 bg-white px-3 py-2 text-sm font-semibold text-amber-800 shadow-xs hover:bg-amber-100"
                                >
                                    Reload latest version
                                </button>
                            )}
                        </div>
                    )}
                </>
            }

            secondaryAction={

                <button
                    type="button"
                    onClick={
                        onCancelShift
                    }
                    disabled={
                        isSubmitting ||
                        isCancelling ||
                        concurrentChangeType !=
                            null
                    }
                    className="rounded-lg border border-red-200 bg-white px-4 py-2 text-sm font-semibold text-red-600 shadow-xs hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {isCancelling
                        ? 'Cancelling...'
                        : 'Cancel Shift'}
                </button>

            }
        />
    )
}

/*
 * ------------------------------------------------
 * Local DateTime Parser
 * ------------------------------------------------
 */

function parseLocalDateTime(
    value: string,
): {
    date: string
    time: string
} {

    /*
     * Backend LocalDateTime values look like:
     *
     * 2026-08-27T08:00
     * 2026-08-27T08:00:00
     *
     * We intentionally do not create a JS Date
     * here because these values represent local
     * schedule time, not UTC.
     */

    const [
        date = '',
        timeValue = '',
    ] =
        value.split(
            'T',
        )

    return {
        date,

        time:
            timeValue.substring(
                0,
                5,
            ),
    }
}