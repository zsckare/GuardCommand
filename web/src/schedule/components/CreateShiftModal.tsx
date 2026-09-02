import {
    useCallback,
    useMemo,
    useState,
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
    type ShiftFormContextValue,
    type ShiftFormValue,
} from './ShiftFormModal'
import { CreateShiftTasksPanel, type CreateShiftIndividualTaskDraft } from './CreateShiftTasksPanel'

 

export type CreateShiftBreakFormValue =
    ShiftBreakFormValue

export type CreateShiftFormValue =
    ShiftFormValue & {
        taskGroupIds: string[]
        individualTasks:
            CreateShiftIndividualTaskDraft[]
    }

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

    useMilitaryTime?: boolean
}

export function CreateShiftModal({
    branchId,
    context,
    employees,
    onClose,
    onSubmit,
    isSubmitting = false,
    errorMessage = null,
    useMilitaryTime = false,
}: CreateShiftModalProps) {

    const [
        formContext,
        setFormContext,
    ] = useState<
        ShiftFormContextValue
    >({
        clientId: '',
        locationId: '',
        siteId: null,
        repeatEnabled: false,
    })

    const [
        selectedTaskGroupIds,
        setSelectedTaskGroupIds,
    ] = useState<string[]>([])

    const [
        individualTasks,
        setIndividualTasks,
    ] = useState<
        CreateShiftIndividualTaskDraft[]
    >([])

    /*
     * Keep this callback stable. ShiftFormModal publishes its current scope
     * through an effect, so a stable callback avoids unnecessary effect runs.
     */
    const handleFormContextChange =
        useCallback(
            (
                value:
                    ShiftFormContextValue,
            ) => {
                setFormContext(
                    value,
                )
            },
            [],
        )

    async function handleSubmit(
        value: ShiftFormValue,
    ) {
        await onSubmit({
            ...value,
            taskGroupIds:
                value.recurrence
                    ?.enabled
                    ? []
                    : selectedTaskGroupIds,
            individualTasks:
                value.recurrence
                    ?.enabled
                    ? []
                    : individualTasks
                        .filter(
                            (task) =>
                                task.title
                                    .trim()
                                    .length >
                                0,
                        ),
        })
    }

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

            useMilitaryTime={
                useMilitaryTime
            }

            onClose={
                onClose
            }

            onSubmit={
                handleSubmit
            }

            onFormContextChange={
                handleFormContextChange
            }

            operationalContent={
                <CreateShiftTasksPanel
                    clientId={
                        formContext.clientId
                    }
                    locationId={
                        formContext.locationId
                    }
                    siteId={
                        formContext.siteId
                    }
                    repeatEnabled={
                        formContext.repeatEnabled
                    }
                    selectedGroupIds={
                        selectedTaskGroupIds
                    }
                    individualTasks={
                        individualTasks
                    }
                    onSelectedGroupIdsChange={
                        setSelectedTaskGroupIds
                    }
                    onIndividualTasksChange={
                        setIndividualTasks
                    }
                />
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