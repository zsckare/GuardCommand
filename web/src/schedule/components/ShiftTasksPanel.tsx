import {
    useState,
    type Dispatch,
    type FormEvent,
    type SetStateAction,
} from 'react'

import {
    getApiErrorMessage,
} from '../api/getApiErrorMessage'

import type {
    ShiftTask,
    ShiftTaskInput,
} from '../api/shiftTasks'

import {
    useAssignShiftTaskGroup,
    useShiftTaskGroups,
    useUnassignShiftTaskGroup,
} from '../hooks/useShiftTaskGroups'

import {
    useCreateShiftTask,
    useDeleteShiftTask,
    useShiftTasks,
    useUpdateShiftTask,
} from '../hooks/useShiftTasks'

import {
    useFeedback,
} from '../../components/ui/FeedbackProvider'

type Props = {
    shiftId: string
    readOnly?: boolean
}

type TaskFormState = {
    title: string
    instructions: string
    dueAt: string
    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
}

const EMPTY_FORM:
    TaskFormState = {
        title: '',
        instructions: '',
        dueAt: '',
        required: true,
        requireNote: false,
        requirePhoto: false,
        requireGps: false,
    }

/**
 * Administrative Shift Tasks panel.
 *
 * Task Groups are the primary assignment mechanism. Once assigned, their
 * catalog definitions are materialized into ShiftTask snapshots. Individual
 * tasks remain available for one-off exceptions.
 */
export function ShiftTasksPanel({
    shiftId,
    readOnly = false,
}: Props) {
    const {
        notify,
        confirm,
    } = useFeedback()

    const tasksQuery =
        useShiftTasks(
            shiftId,
        )

    const groupsQuery =
        useShiftTaskGroups(
            shiftId,
        )

    const assignGroup =
        useAssignShiftTaskGroup(
            shiftId,
        )

    const unassignGroup =
        useUnassignShiftTaskGroup(
            shiftId,
        )

    const createTask =
        useCreateShiftTask(
            shiftId,
        )

    const updateTask =
        useUpdateShiftTask(
            shiftId,
        )

    const deleteTask =
        useDeleteShiftTask(
            shiftId,
        )

    const [
        showIndividualForm,
        setShowIndividualForm,
    ] =
        useState(false)

    const [
        editingTask,
        setEditingTask,
    ] =
        useState<
            ShiftTask |
            null
        >(
            null,
        )

    const [
        form,
        setForm,
    ] =
        useState<TaskFormState>(
            EMPTY_FORM,
        )

    const [
        localError,
        setLocalError,
    ] =
        useState<
            string | null
        >(
            null,
        )

    const tasks =
        [
            ...(
                tasksQuery.data ??
                []
            ),
        ].sort(
            (
                left,
                right,
            ) =>
                left.sortOrder -
                right.sortOrder,
        )

    const assignedGroups =
        (
            groupsQuery.data ??
            []
        ).filter(
            (group) =>
                group.assigned,
        )

    const recommendedGroups =
        (
            groupsQuery.data ??
            []
        ).filter(
            (group) =>
                !group.assigned &&
                group.recommended &&
                group.status ===
                    'ACTIVE',
        )

    const otherGroups =
        (
            groupsQuery.data ??
            []
        ).filter(
            (group) =>
                !group.assigned &&
                !group.recommended &&
                group.status ===
                    'ACTIVE',
        )

    const completedCount =
        tasks.filter(
            (task) =>
                task.status ===
                'COMPLETED',
        ).length

    async function handleAssign(
        groupId: string,
        groupName: string,
    ) {
        try {
            await assignGroup
                .mutateAsync(
                    groupId,
                )

            notify({
                title:
                    'Task Group assigned',
                message:
                    `${groupName} was added to this Shift.`,
                tone:
                    'success',
            })
        } catch (error) {
            notify({
                title:
                    'Unable to assign Task Group',
                message:
                    getApiErrorMessage(
                        error,
                        'Please try again.',
                    ),
                tone:
                    'error',
            })
        }
    }

    async function handleUnassign(
        groupId: string,
        groupName: string,
    ) {
        const accepted =
            await confirm({
                title:
                    'Remove Task Group?',
                description:
                    'Pending task snapshots from this group will be removed from the Shift.',
                confirmLabel:
                    'Remove Group',
                tone:
                    'danger',
                details: [
                    groupName,
                ],
            })

        if (!accepted) {
            return
        }

        try {
            await unassignGroup
                .mutateAsync(
                    groupId,
                )

            notify({
                title:
                    'Task Group removed',
                tone:
                    'success',
            })
        } catch (error) {
            notify({
                title:
                    'Unable to remove Task Group',
                message:
                    getApiErrorMessage(
                        error,
                        'A completed task may already exist in this group.',
                    ),
                tone:
                    'error',
            })
        }
    }

    function openIndividualTask(
        task?: ShiftTask,
    ) {
        setEditingTask(
            task ??
            null,
        )

        setForm(
            task
                ? {
                    title:
                        task.title,
                    instructions:
                        task.instructions ??
                        '',
                    dueAt:
                        toLocalDateTimeInput(
                            task.dueAt,
                        ),
                    required:
                        task.required ??
                        true,
                    requireNote:
                        task.requireNote ??
                        false,
                    requirePhoto:
                        task.requirePhoto ??
                        false,
                    requireGps:
                        task.requireGps ??
                        false,
                }
                : EMPTY_FORM,
        )

        setLocalError(
            null,
        )

        setShowIndividualForm(
            true,
        )
    }

    function closeIndividualTask() {
        setEditingTask(
            null,
        )
        setForm(
            EMPTY_FORM,
        )
        setLocalError(
            null,
        )
        setShowIndividualForm(
            false,
        )
    }

    async function saveIndividualTask(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        const title =
            form.title.trim()

        if (!title) {
            setLocalError(
                'Task title is required.',
            )
            return
        }

        const input:
            ShiftTaskInput = {
                title,
                instructions:
                    form.instructions
                        .trim() ||
                    null,
                sortOrder:
                    editingTask
                        ?.sortOrder ??
                    nextSortOrder(
                        tasks,
                    ),
                dueAt:
                    form.dueAt
                        ? new Date(
                            form.dueAt,
                        ).toISOString()
                        : null,
                required:
                    form.required,
                requireNote:
                    form.requireNote,
                requirePhoto:
                    form.requirePhoto,
                requireGps:
                    form.requireGps,
            }

        try {
            if (editingTask) {
                await updateTask
                    .mutateAsync({
                        taskId:
                            editingTask.id,
                        input,
                    })
            } else {
                await createTask
                    .mutateAsync(
                        input,
                    )
            }

            notify({
                title:
                    editingTask
                        ? 'Task updated'
                        : 'Individual task added',
                tone:
                    'success',
            })

            closeIndividualTask()
        } catch (error) {
            setLocalError(
                getApiErrorMessage(
                    error,
                    'Unable to save this task.',
                ),
            )
        }
    }

    async function removeIndividualTask(
        task: ShiftTask,
    ) {
        const accepted =
            await confirm({
                title:
                    'Delete individual task?',
                description:
                    'This only removes this one-off Shift task.',
                confirmLabel:
                    'Delete Task',
                tone:
                    'danger',
                details: [
                    task.title,
                ],
            })

        if (!accepted) {
            return
        }

        try {
            await deleteTask
                .mutateAsync(
                    task.id,
                )
        } catch (error) {
            notify({
                title:
                    'Unable to delete task',
                message:
                    getApiErrorMessage(
                        error,
                        'Please try again.',
                    ),
                tone:
                    'error',
            })
        }
    }

    return (
        <section className="border-b border-gray-200 bg-white px-6 py-5">
            <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                    <p className="text-sm font-semibold text-gray-900">
                        Tasks / Checklists
                    </p>

                    <p className="mt-1 text-xs text-gray-500">
                        Assign reusable Client Task Groups or add a one-off task for this Shift.
                    </p>
                </div>

                {tasks.length >
                    0 && (
                    <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-700">
                        {completedCount}/
                        {tasks.length}{' '}
                        completed
                    </span>
                )}
            </div>

            <div className="mt-5 space-y-4">
                <GroupSection
                    title="Assigned Groups"
                    emptyMessage="No Task Groups assigned yet."
                    groups={
                        assignedGroups
                    }
                    readOnly={
                        readOnly
                    }
                    busy={
                        assignGroup.isPending ||
                        unassignGroup.isPending
                    }
                    actionLabel="Remove"
                    onAction={(
                        id,
                        name,
                    ) =>
                        void handleUnassign(
                            id,
                            name,
                        )
                    }
                />

                {recommendedGroups.length >
                    0 && (
                    <GroupSection
                        title="Recommended for this Location / Site"
                        groups={
                            recommendedGroups
                        }
                        readOnly={
                            readOnly
                        }
                        busy={
                            assignGroup.isPending
                        }
                        actionLabel="Assign"
                        recommended
                        onAction={(
                            id,
                            name,
                        ) =>
                            void handleAssign(
                                id,
                                name,
                            )
                        }
                    />
                )}

                {otherGroups.length >
                    0 &&
                    !readOnly && (
                    <details className="rounded-lg border border-gray-200">
                        <summary className="cursor-pointer px-4 py-3 text-sm font-semibold text-gray-700">
                            Other Client Task Groups
                        </summary>

                        <div className="border-t border-gray-200 p-3">
                            <GroupSection
                                groups={
                                    otherGroups
                                }
                                readOnly={
                                    false
                                }
                                busy={
                                    assignGroup.isPending
                                }
                                actionLabel="Assign"
                                onAction={(
                                    id,
                                    name,
                                ) =>
                                    void handleAssign(
                                        id,
                                        name,
                                    )
                                }
                            />
                        </div>
                    </details>
                )}
            </div>

            <div className="mt-6 border-t border-gray-200 pt-5">
                <div className="flex items-center justify-between gap-3">
                    <div>
                        <p className="text-sm font-semibold text-gray-900">
                            Assigned Tasks
                        </p>
                        <p className="mt-1 text-xs text-gray-500">
                            Snapshot shown to the guard on Mobile.
                        </p>
                    </div>

                    {!readOnly && (
                        <button
                            type="button"
                            onClick={() =>
                                openIndividualTask()
                            }
                            className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-xs font-semibold text-gray-700 hover:bg-gray-50"
                        >
                            + Individual Task
                        </button>
                    )}
                </div>

                {tasksQuery.isLoading && (
                    <p className="mt-4 text-sm text-gray-500">
                        Loading assigned tasks...
                    </p>
                )}

                {!tasksQuery.isLoading &&
                    tasks.length ===
                        0 && (
                    <p className="mt-4 rounded-lg border border-dashed border-gray-300 px-4 py-5 text-center text-sm text-gray-500">
                        No tasks assigned to this Shift.
                    </p>
                )}

                <div className="mt-4 space-y-2">
                    {tasks.map(
                        (
                            task,
                        ) => (
                            <ShiftTaskRow
                                key={
                                    task.id
                                }
                                task={
                                    task
                                }
                                readOnly={
                                    readOnly
                                }
                                onEdit={() =>
                                    openIndividualTask(
                                        task,
                                    )
                                }
                                onDelete={() =>
                                    void removeIndividualTask(
                                        task,
                                    )
                                }
                            />
                        ),
                    )}
                </div>
            </div>

            {showIndividualForm &&
                !readOnly && (
                <IndividualTaskForm
                    form={
                        form
                    }
                    setForm={
                        setForm
                    }
                    editing={
                        Boolean(
                            editingTask,
                        )
                    }
                    error={
                        localError
                    }
                    saving={
                        createTask.isPending ||
                        updateTask.isPending
                    }
                    onSubmit={
                        saveIndividualTask
                    }
                    onCancel={
                        closeIndividualTask
                    }
                />
            )}
        </section>
    )
}

function GroupSection({
    title,
    emptyMessage,
    groups,
    readOnly,
    busy,
    actionLabel,
    recommended = false,
    onAction,
}: {
    title?: string
    emptyMessage?: string
    groups: {
        id: string
        name: string
        description:
            string | null
        taskCount: number
    }[]
    readOnly: boolean
    busy: boolean
    actionLabel: string
    recommended?: boolean
    onAction: (
        id: string,
        name: string,
    ) => void
}) {
    return (
        <div>
            {title && (
                <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-gray-500">
                    {title}
                </p>
            )}

            {groups.length ===
                0 &&
                emptyMessage && (
                <p className="rounded-lg border border-dashed border-gray-300 px-4 py-4 text-sm text-gray-500">
                    {emptyMessage}
                </p>
            )}

            <div className="space-y-2">
                {groups.map(
                    (group) => (
                        <div
                            key={
                                group.id
                            }
                            className="flex items-start justify-between gap-4 rounded-lg border border-gray-200 px-4 py-3"
                        >
                            <div className="min-w-0">
                                <div className="flex flex-wrap items-center gap-2">
                                    <p className="text-sm font-semibold text-gray-900">
                                        {
                                            group.name
                                        }
                                    </p>

                                    {recommended && (
                                        <span className="rounded-full bg-blue-50 px-2 py-0.5 text-[11px] font-semibold text-blue-700">
                                            Recommended
                                        </span>
                                    )}
                                </div>

                                <p className="mt-1 text-xs text-gray-500">
                                    {group.taskCount}{' '}
                                    {group.taskCount ===
                                    1
                                        ? 'task'
                                        : 'tasks'}
                                    {group.description
                                        ? ` · ${group.description}`
                                        : ''}
                                </p>
                            </div>

                            {!readOnly && (
                                <button
                                    type="button"
                                    disabled={
                                        busy
                                    }
                                    onClick={() =>
                                        onAction(
                                            group.id,
                                            group.name,
                                        )
                                    }
                                    className={[
                                        'shrink-0 rounded-lg px-3 py-1.5 text-xs font-semibold disabled:opacity-40',
                                        actionLabel ===
                                        'Remove'
                                            ? 'text-red-600 hover:bg-red-50'
                                            : 'border border-gray-300 bg-white text-gray-700 hover:bg-gray-50',
                                    ].join(
                                        ' ',
                                    )}
                                >
                                    {
                                        actionLabel
                                    }
                                </button>
                            )}
                        </div>
                    ),
                )}
            </div>
        </div>
    )
}

function ShiftTaskRow({
    task,
    readOnly,
    onEdit,
    onDelete,
}: {
    task: ShiftTask
    readOnly: boolean
    onEdit: () => void
    onDelete: () => void
}) {
    const completed =
        task.status ===
        'COMPLETED'

    const fromGroup =
        Boolean(
            task.sourceTaskGroupId,
        )

    return (
        <div className="flex items-start gap-3 rounded-lg border border-gray-200 px-4 py-3">
            <span
                className={[
                    'mt-0.5 flex size-5 shrink-0 items-center justify-center rounded-full border text-xs font-bold',
                    completed
                        ? 'border-emerald-500 bg-emerald-500 text-white'
                        : 'border-gray-300 text-transparent',
                ].join(
                    ' ',
                )}
            >
                ✓
            </span>

            <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                    <p className="text-sm font-semibold text-gray-900">
                        {
                            task.title
                        }
                    </p>

                    {fromGroup && (
                        <span className="rounded-full bg-purple-50 px-2 py-0.5 text-[11px] font-semibold text-purple-700">
                            Group
                        </span>
                    )}

                    {!task.required && (
                        <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-semibold text-gray-600">
                            Optional
                        </span>
                    )}

                    {task.requireNote && (
                        <RequirementBadge label="Note" />
                    )}

                    {task.requirePhoto && (
                        <RequirementBadge label="Photo" />
                    )}

                    {task.requireGps && (
                        <RequirementBadge label="GPS" />
                    )}
                </div>

                {task.instructions && (
                    <p className="mt-1 text-xs text-gray-500">
                        {
                            task.instructions
                        }
                    </p>
                )}

                {task.dueAt && (
                    <p className="mt-1 text-[11px] text-gray-400">
                        Due{' '}
                        {formatDateTime(
                            task.dueAt,
                        )}
                    </p>
                )}

                {task.completedAt && (
                    <p className="mt-1 text-[11px] text-emerald-700">
                        Completed{' '}
                        {formatDateTime(
                            task.completedAt,
                        )}
                    </p>
                )}

                {task.completionNote && (
                    <p className="mt-2 whitespace-pre-wrap rounded-md bg-gray-50 px-2.5 py-2 text-xs text-gray-600">
                        {task.completionNote}
                    </p>
                )}

                {task.completionLatitude != null &&
                    task.completionLongitude != null && (
                    <p className="mt-1 text-[11px] text-gray-500">
                        GPS{' '}
                        {formatCoordinates(
                            task.completionLatitude,
                            task.completionLongitude,
                        )}
                    </p>
                )}
            </div>

            {!readOnly &&
                !fromGroup &&
                !completed && (
                <div className="flex gap-1">
                    <button
                        type="button"
                        onClick={
                            onEdit
                        }
                        className="rounded px-2 py-1 text-xs font-semibold text-gray-600 hover:bg-gray-100"
                    >
                        Edit
                    </button>
                    <button
                        type="button"
                        onClick={
                            onDelete
                        }
                        className="rounded px-2 py-1 text-xs font-semibold text-red-600 hover:bg-red-50"
                    >
                        Delete
                    </button>
                </div>
            )}
        </div>
    )
}

function IndividualTaskForm({
    form,
    setForm,
    editing,
    error,
    saving,
    onSubmit,
    onCancel,
}: {
    form: TaskFormState
    setForm:
        Dispatch<
            SetStateAction<
                TaskFormState
            >
        >
    editing: boolean
    error:
        string | null
    saving: boolean
    onSubmit: (
        event:
            FormEvent<HTMLFormElement>,
    ) => void
    onCancel: () => void
}) {
    return (
        <form
            onSubmit={
                onSubmit
            }
            className="mt-4 rounded-xl border border-gray-200 bg-gray-50 p-4"
        >
            <p className="text-sm font-semibold text-gray-900">
                {editing
                    ? 'Edit Individual Task'
                    : 'Add Individual Task'}
            </p>

            <div className="mt-4 grid gap-3 sm:grid-cols-2">
                <input
                    value={
                        form.title
                    }
                    onChange={(
                        event,
                    ) =>
                        setForm(
                            (
                                current,
                            ) => ({
                                ...current,
                                title:
                                    event
                                        .target
                                        .value,
                            }),
                        )
                    }
                    placeholder="Task title"
                    className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm sm:col-span-2"
                />

                <textarea
                    value={
                        form.instructions
                    }
                    onChange={(
                        event,
                    ) =>
                        setForm(
                            (
                                current,
                            ) => ({
                                ...current,
                                instructions:
                                    event
                                        .target
                                        .value,
                            }),
                        )
                    }
                    placeholder="Instructions"
                    rows={
                        3
                    }
                    className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm sm:col-span-2"
                />

                <input
                    type="datetime-local"
                    value={
                        form.dueAt
                    }
                    onChange={(
                        event,
                    ) =>
                        setForm(
                            (
                                current,
                            ) => ({
                                ...current,
                                dueAt:
                                    event
                                        .target
                                        .value,
                            }),
                        )
                    }
                    className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm"
                />

                <label className="flex items-center gap-2 text-sm text-gray-700">
                    <input
                        type="checkbox"
                        checked={
                            form.required
                        }
                        onChange={(
                            event,
                        ) =>
                            setForm(
                                (
                                    current,
                                ) => ({
                                    ...current,
                                    required:
                                        event
                                            .target
                                            .checked,
                                }),
                            )
                        }
                    />
                    Required
                </label>

                <div className="sm:col-span-2 rounded-lg border border-gray-200 bg-white p-3">
                    <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                        Execution requirements
                    </p>

                    <div className="mt-3 flex flex-wrap gap-x-5 gap-y-3">
                        <RequirementCheckbox
                            label="Require note"
                            checked={form.requireNote}
                            onChange={(checked) =>
                                setForm((current) => ({
                                    ...current,
                                    requireNote: checked,
                                }))
                            }
                        />

                        <RequirementCheckbox
                            label="Require photo"
                            checked={form.requirePhoto}
                            onChange={(checked) =>
                                setForm((current) => ({
                                    ...current,
                                    requirePhoto: checked,
                                }))
                            }
                        />

                        <RequirementCheckbox
                            label="Require GPS"
                            checked={form.requireGps}
                            onChange={(checked) =>
                                setForm((current) => ({
                                    ...current,
                                    requireGps: checked,
                                }))
                            }
                        />
                    </div>
                </div>
            </div>

            {error && (
                <p className="mt-3 text-sm text-red-600">
                    {error}
                </p>
            )}

            <div className="mt-4 flex justify-end gap-2">
                <button
                    type="button"
                    onClick={
                        onCancel
                    }
                    disabled={
                        saving
                    }
                    className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700"
                >
                    Cancel
                </button>

                <button
                    type="submit"
                    disabled={
                        saving
                    }
                    className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
                >
                    {saving
                        ? 'Saving...'
                        : 'Save Task'}
                </button>
            </div>
        </form>
    )
}

function RequirementBadge({
    label,
}: {
    label: string
}) {
    return (
        <span className="rounded-full bg-blue-50 px-2 py-0.5 text-[11px] font-semibold text-blue-700">
            {label}
        </span>
    )
}

function RequirementCheckbox({
    label,
    checked,
    onChange,
}: {
    label: string
    checked: boolean
    onChange: (checked: boolean) => void
}) {
    return (
        <label className="flex items-center gap-2 text-sm text-gray-700">
            <input
                type="checkbox"
                checked={checked}
                onChange={(event) =>
                    onChange(event.target.checked)
                }
            />
            {label}
        </label>
    )
}

function formatCoordinates(
    latitude: number,
    longitude: number,
) {
    return `${latitude.toFixed(6)}, ${longitude.toFixed(6)}`
}

function nextSortOrder(
    tasks: ShiftTask[],
) {
    return (
        tasks
            .map(
                (task) =>
                    task.sortOrder,
            )
            .reduce(
                (
                    current,
                    value,
                ) =>
                    Math.max(
                        current,
                        value,
                    ),
                -1,
            ) + 1
    )
}

function toLocalDateTimeInput(
    value:
        string |
        null,
) {
    if (!value) {
        return ''
    }

    const date =
        new Date(
            value,
        )

    const local =
        new Date(
            date.getTime() -
            date.getTimezoneOffset() *
                60_000,
        )

    return local
        .toISOString()
        .slice(
            0,
            16,
        )
}

function formatDateTime(
    value: string,
) {
    return new Intl.DateTimeFormat(
        undefined,
        {
            dateStyle:
                'medium',
            timeStyle:
                'short',
        },
    ).format(
        new Date(
            value,
        ),
    )
}
