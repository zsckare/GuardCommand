import {
    useMemo,
    useState,
} from 'react'

import {
    useClientTaskGroups,
} from '../../client-tasks/hooks/useClientTaskGroups'

export type CreateShiftIndividualTaskDraft = {
    id: string
    title: string
    instructions: string
    required: boolean
}

type Props = {
    clientId: string
    locationId: string
    siteId: string | null
    repeatEnabled: boolean
    selectedGroupIds: string[]
    individualTasks:
        CreateShiftIndividualTaskDraft[]
    onSelectedGroupIdsChange: (
        value: string[],
    ) => void
    onIndividualTasksChange: (
        value:
            CreateShiftIndividualTaskDraft[],
    ) => void
}

export function CreateShiftTasksPanel({
    clientId,
    locationId,
    siteId,
    repeatEnabled,
    selectedGroupIds,
    individualTasks,
    onSelectedGroupIdsChange,
    onIndividualTasksChange,
}: Props) {
    const groupsQuery =
        useClientTaskGroups(
            clientId,
        )

    const activeGroups =
        useMemo(
            () =>
                (
                    groupsQuery.data ??
                    []
                ).filter(
                    (group) =>
                        group.status ===
                        'ACTIVE',
                ),
            [
                groupsQuery.data,
            ],
        )

    const recommendedGroups =
        activeGroups.filter(
            (group) =>
                isRecommendedForScope(
                    group.assignments,
                    locationId,
                    siteId,
                ),
        )

    const otherGroups =
        activeGroups.filter(
            (group) =>
                !recommendedGroups.some(
                    (recommended) =>
                        recommended.id ===
                        group.id,
                ),
        )

    function toggleGroup(
        groupId: string,
    ) {
        if (
            selectedGroupIds.includes(
                groupId,
            )
        ) {
            onSelectedGroupIdsChange(
                selectedGroupIds.filter(
                    (id) =>
                        id !== groupId,
                ),
            )
            return
        }

        onSelectedGroupIdsChange([
            ...selectedGroupIds,
            groupId,
        ])
    }

    function addIndividualTask() {
        onIndividualTasksChange([
            ...individualTasks,
            {
                id:
                    crypto.randomUUID(),
                title:
                    '',
                instructions:
                    '',
                required:
                    true,
            },
        ])
    }

    function updateIndividualTask(
        taskId: string,
        patch:
            Partial<
                CreateShiftIndividualTaskDraft
            >,
    ) {
        onIndividualTasksChange(
            individualTasks.map(
                (task) =>
                    task.id ===
                    taskId
                        ? {
                            ...task,
                            ...patch,
                        }
                        : task,
            ),
        )
    }

    function removeIndividualTask(
        taskId: string,
    ) {
        onIndividualTasksChange(
            individualTasks.filter(
                (task) =>
                    task.id !==
                    taskId,
            ),
        )
    }

    if (!clientId) {
        return (
            <TaskMessage>
                Select a Client to choose Task Groups.
            </TaskMessage>
        )
    }

    if (!locationId) {
        return (
            <TaskMessage>
                Select a Location to see recommended Task Groups.
            </TaskMessage>
        )
    }

    if (repeatEnabled) {
        return (
            <TaskMessage>
                Task assignment during creation is currently available for a single Shift. Create the recurring series first, then manage its Shift tasks individually.
            </TaskMessage>
        )
    }

    if (groupsQuery.isLoading) {
        return (
            <TaskMessage>
                Loading Task Groups...
            </TaskMessage>
        )
    }

    if (groupsQuery.isError) {
        return (
            <TaskMessage>
                Unable to load Task Groups for this Client.
            </TaskMessage>
        )
    }

    return (
        <div className="space-y-5 p-4">

            <TaskGroupSection
                title="Recommended for this Location / Site"
                groups={
                    recommendedGroups
                }
                selectedGroupIds={
                    selectedGroupIds
                }
                onToggle={
                    toggleGroup
                }
                recommended
                emptyMessage="No Task Groups are recommended for this Location / Site."
            />

            <TaskGroupSection
                title="Other Client Task Groups"
                groups={
                    otherGroups
                }
                selectedGroupIds={
                    selectedGroupIds
                }
                onToggle={
                    toggleGroup
                }
                emptyMessage="No other active Task Groups."
            />

            <div className="border-t border-gray-200 pt-4">

                <div className="flex items-center justify-between gap-3">

                    <div>
                        <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                            Individual Tasks
                        </p>

                        <p className="mt-1 text-xs text-gray-500">
                            Add one-off tasks that only belong to this Shift.
                        </p>
                    </div>

                    <button
                        type="button"
                        onClick={
                            addIndividualTask
                        }
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-xs font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Add Task
                    </button>

                </div>

                {individualTasks.length ===
                0 ? (
                    <p className="mt-3 text-xs text-gray-500">
                        No individual tasks added.
                    </p>
                ) : (
                    <div className="mt-3 space-y-3">
                        {individualTasks.map(
                            (
                                task,
                                index,
                            ) => (
                                <div
                                    key={
                                        task.id
                                    }
                                    className="rounded-lg border border-gray-200 bg-gray-50 p-3"
                                >
                                    <div className="flex items-center justify-between gap-3">
                                        <p className="text-xs font-semibold text-gray-700">
                                            Task {index + 1}
                                        </p>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                removeIndividualTask(
                                                    task.id,
                                                )
                                            }
                                            className="text-xs font-semibold text-red-600 hover:text-red-700"
                                        >
                                            Remove
                                        </button>
                                    </div>

                                    <input
                                        value={
                                            task.title
                                        }
                                        onChange={(
                                            event,
                                        ) =>
                                            updateIndividualTask(
                                                task.id,
                                                {
                                                    title:
                                                        event.target.value,
                                                },
                                            )
                                        }
                                        placeholder="Task title"
                                        className={`${inputClass} mt-3`}
                                    />

                                    <textarea
                                        value={
                                            task.instructions
                                        }
                                        onChange={(
                                            event,
                                        ) =>
                                            updateIndividualTask(
                                                task.id,
                                                {
                                                    instructions:
                                                        event.target.value,
                                                },
                                            )
                                        }
                                        rows={
                                            2
                                        }
                                        placeholder="Instructions (optional)"
                                        className={`${inputClass} mt-2`}
                                    />

                                    <label className="mt-2 flex items-center gap-2 text-xs text-gray-700">
                                        <input
                                            type="checkbox"
                                            checked={
                                                task.required
                                            }
                                            onChange={(
                                                event,
                                            ) =>
                                                updateIndividualTask(
                                                    task.id,
                                                    {
                                                        required:
                                                            event.target.checked,
                                                    },
                                                )
                                            }
                                            className="size-4 rounded border-gray-300"
                                        />
                                        Required
                                    </label>
                                </div>
                            ),
                        )}
                    </div>
                )}

            </div>

        </div>
    )
}

type GroupAssignment = {
    locationId: string
    siteId:
        string | null
}

function isRecommendedForScope(
    assignments:
        GroupAssignment[],
    locationId: string,
    siteId: string | null,
) {
    return assignments.some(
        (assignment) =>
            assignment.locationId ===
                locationId &&
            (
                assignment.siteId ==
                    null ||
                assignment.siteId ===
                    siteId
            ),
    )
}

type TaskGroupSectionProps = {
    title: string
    groups: {
        id: string
        name: string
        description:
            string | null
        items: unknown[]
    }[]
    selectedGroupIds: string[]
    onToggle: (
        groupId: string,
    ) => void
    recommended?: boolean
    emptyMessage: string
}

function TaskGroupSection({
    title,
    groups,
    selectedGroupIds,
    onToggle,
    recommended = false,
    emptyMessage,
}: TaskGroupSectionProps) {
    return (
        <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {title}
            </p>

            {groups.length ===
            0 ? (
                <p className="mt-2 text-xs text-gray-500">
                    {emptyMessage}
                </p>
            ) : (
                <div className="mt-2 space-y-2">
                    {groups.map(
                        (group) => {
                            const selected =
                                selectedGroupIds.includes(
                                    group.id,
                                )

                            return (
                                <label
                                    key={
                                        group.id
                                    }
                                    className="flex cursor-pointer items-start gap-3 rounded-lg border border-gray-200 bg-white p-3 hover:bg-gray-50"
                                >
                                    <input
                                        type="checkbox"
                                        checked={
                                            selected
                                        }
                                        onChange={() =>
                                            onToggle(
                                                group.id,
                                            )
                                        }
                                        className="mt-0.5 size-4 rounded border-gray-300"
                                    />

                                    <span className="min-w-0 flex-1">
                                        <span className="flex flex-wrap items-center gap-2">
                                            <span className="text-sm font-semibold text-gray-900">
                                                {group.name}
                                            </span>

                                            {recommended && (
                                                <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[10px] font-semibold text-gray-600">
                                                    Recommended
                                                </span>
                                            )}
                                        </span>

                                        <span className="mt-1 block text-xs text-gray-500">
                                            {group.items.length}{' '}
                                            {group.items.length ===
                                            1
                                                ? 'task'
                                                : 'tasks'}
                                            {group.description
                                                ? ` · ${group.description}`
                                                : ''}
                                        </span>
                                    </span>
                                </label>
                            )
                        },
                    )}
                </div>
            )}
        </div>
    )
}

function TaskMessage({
    children,
}: {
    children:
        string
}) {
    return (
        <div className="p-4">
            <div className="rounded-lg border border-dashed border-gray-300 bg-gray-50 px-4 py-5 text-center">
                <p className="text-xs text-gray-500">
                    {children}
                </p>
            </div>
        </div>
    )
}

const inputClass =
    'w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 outline-none transition placeholder:text-gray-400 focus:border-gray-400 focus:ring-2 focus:ring-gray-100'
