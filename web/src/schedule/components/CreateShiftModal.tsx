import {
    useMemo,
} from 'react'

import type {
    Employee,
} from '../../employees/types'

import type {
    ScheduleCreateShiftContext,
} from './ScheduleGrid'

import {
    ShiftFormModal,
    type ShiftBreakFormValue,
    type ShiftFormValue,
} from './ShiftFormModal'

export type CreateShiftBreakFormValue =
    ShiftBreakFormValue

export type CreateShiftFormValue =
    ShiftFormValue

type CreateShiftModalProps = {
    branchId: string

    context:
        ScheduleCreateShiftContext

    employees: Employee[]

    onClose: () => void

    onSubmit: (
        value:
            CreateShiftFormValue,
    ) =>
        void |
        Promise<void>

    isSubmitting?: boolean

    errorMessage?:
        string | null
}

export function CreateShiftModal({
    branchId,
    context,
    employees,
    onClose,
    onSubmit,
    isSubmitting = false,
    errorMessage = null,
}: CreateShiftModalProps) {

    /*
     * Memoizing the initial values prevents
     * ShiftFormModal from resetting every time
     * this wrapper renders.
     */

    const initialValues =
        useMemo(
            () => ({
                employeeId:
                    context.employeeId,

                date:
                    toDateKey(
                        context.date,
                    ),

                startTime:
                    '08:00',

                endTime:
                    '16:00',

                clientId:
                    '',

                locationId:
                    '',

                siteId:
                    null,

                billableOt:
                    false,

                billableOnly:
                    false,

                notes:
                    null,

                breaks:
                    [],
            }),
            [
                context.employeeId,
                context.date,
            ],
        )

    return (
        <ShiftFormModal
            title="Create Shift"

            description="Add a new shift to the schedule."

            submitLabel="Create Shift"

            submittingLabel="Creating..."

            branchId={
                branchId
            }

            employees={
                employees
            }

            initialValues={
                initialValues
            }

            onClose={
                onClose
            }

            onSubmit={
                onSubmit
            }

            isSubmitting={
                isSubmitting
            }

            errorMessage={
                errorMessage
            }

            allowRepeat
        />
    )
}

function toDateKey(
    date: Date,
): string {

    const year =
        date.getFullYear()

    const month =
        String(
            date.getMonth() +
            1,
        ).padStart(
            2,
            '0',
        )

    const day =
        String(
            date.getDate(),
        ).padStart(
            2,
            '0',
        )

    return `${year}-${month}-${day}`
}