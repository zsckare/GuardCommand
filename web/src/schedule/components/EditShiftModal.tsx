import {
    useMemo,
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

export type EditShiftFormValue =
    ShiftFormValue

type EditShiftModalProps = {
    shift: Shift

    employees: Employee[]

    onClose: () => void

    onSubmit: (
        value:
            EditShiftFormValue,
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
    onClose,
    onSubmit,
    onCancelShift,
    isSubmitting = false,
    isCancelling = false,
    errorMessage = null,
    concurrentChangeType = null,
    onReloadLatest,
}: EditShiftModalProps) {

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
                }
            },
            [
                shift,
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

            description="Update the shift details."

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

            excludeShiftId={
                shift.id
            }

            onClose={
                onClose
            }

            onSubmit={
                onSubmit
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
                concurrentChangeType ? (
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
                ) : null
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