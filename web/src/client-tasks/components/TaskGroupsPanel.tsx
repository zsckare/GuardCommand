import {
    Edit03,
    Plus,
} from '@untitledui/icons'

import {
    useMemo,
    useState,
    type FormEvent,
} from 'react'

import {
    ApiError,
} from '../../api/apiError'

import {
    useFeedback,
} from '../../components/ui/FeedbackProvider'

import type {
    Location,
} from '../../locations/types'

import {
    useSites,
} from '../../sites/hooks/useSites'

import type {
    ClientTaskCatalogItem,
} from '../api/clientTaskCatalogApi'

import type {
    ClientTaskGroup,
    ClientTaskGroupStatus,
} from '../api/clientTaskGroupsApi'

import {
    useClientTaskCatalog,
} from '../hooks/useClientTaskCatalog'

import {
    useClientTaskGroups,
    useCreateClientTaskGroup,
    useUpdateClientTaskGroup,
} from '../hooks/useClientTaskGroups'

type Props = {
    clientId: string
    locations: Location[]
    canManage: boolean
}

type GroupItemDraft = {
    taskId: string
    taskName: string
    dueOffsetMinutes: string
    required: boolean
}

type AssignmentDraft = {
    locationId: string
    locationName: string
    siteId: string | null
    siteName: string | null
}

export function TaskGroupsPanel({
    clientId,
    locations,
    canManage,
}: Props) {
    const groupsQuery =
        useClientTaskGroups(
            clientId,
        )

    const catalogQuery =
        useClientTaskCatalog(
            clientId,
        )

    const [
        editingGroup,
        setEditingGroup,
    ] =
        useState<
            ClientTaskGroup |
            null
        >(
            null,
        )

    const [
        creating,
        setCreating,
    ] =
        useState(false)

    const activeGroups =
        (
            groupsQuery.data ??
            []
        ).filter(
            (group) =>
                group.status ===
                'ACTIVE',
        )

    const archivedGroups =
        (
            groupsQuery.data ??
            []
        ).filter(
            (group) =>
                group.status ===
                'ARCHIVED',
        )

    const [
        showArchived,
        setShowArchived,
    ] =
        useState(false)

    const groups =
        showArchived
            ? [
                ...activeGroups,
                ...archivedGroups,
            ]
            : activeGroups

    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h2 className="text-base font-semibold text-gray-900">
                        Task Groups
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Combine catalog tasks into reusable checklists and scope them to Locations or Sites.
                    </p>
                </div>

                {canManage && (
                    <button
                        type="button"
                        onClick={() =>
                            setCreating(
                                true,
                            )
                        }
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                    >
                        <Plus className="size-4" />
                        New Group
                    </button>
                )}
            </div>

            <div className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
                <p className="text-xs font-medium text-gray-500">
                    {activeGroups.length}{' '}
                    active ·{' '}
                    {archivedGroups.length}{' '}
                    archived
                </p>

                {archivedGroups.length >
                    0 && (
                    <button
                        type="button"
                        onClick={() =>
                            setShowArchived(
                                (
                                    current,
                                ) =>
                                    !current,
                            )
                        }
                        className="text-xs font-semibold text-gray-600 hover:text-gray-900"
                    >
                        {showArchived
                            ? 'Hide archived'
                            : 'Show archived'}
                    </button>
                )}
            </div>

            {groupsQuery.isLoading && (
                <div className="px-6 py-12 text-center text-sm text-gray-500">
                    Loading Task Groups...
                </div>
            )}

            {groupsQuery.isError && (
                <div className="px-6 py-12 text-center">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load Task Groups
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {groupsQuery.error instanceof
                        ApiError
                            ? groupsQuery
                                  .error
                                  .message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            )}

            {!groupsQuery.isLoading &&
                !groupsQuery.isError &&
                groups.length ===
                    0 && (
                    <div className="px-6 py-14 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            No Task Groups yet
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            Create a reusable checklist from the Task Catalog.
                        </p>
                    </div>
                )}

            {!groupsQuery.isLoading &&
                !groupsQuery.isError &&
                groups.length >
                    0 && (
                    <div className="divide-y divide-gray-200">
                        {groups.map(
                            (
                                group,
                            ) => (
                                <GroupRow
                                    key={
                                        group.id
                                    }
                                    group={
                                        group
                                    }
                                    canManage={
                                        canManage
                                    }
                                    onEdit={() =>
                                        setEditingGroup(
                                            group,
                                        )
                                    }
                                />
                            ),
                        )}
                    </div>
                )}

            {(creating ||
                editingGroup) && (
                <TaskGroupEditor
                    clientId={
                        clientId
                    }
                    group={
                        editingGroup
                    }
                    catalog={
                        catalogQuery.data ??
                        []
                    }
                    locations={
                        locations
                    }
                    onClose={() => {
                        setCreating(
                            false,
                        )
                        setEditingGroup(
                            null,
                        )
                    }}
                />
            )}
        </div>
    )
}

function GroupRow({
    group,
    canManage,
    onEdit,
}: {
    group: ClientTaskGroup
    canManage: boolean
    onEdit: () => void
}) {
    const archived =
        group.status ===
        'ARCHIVED'

    return (
        <div className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
            <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                    <p className="text-sm font-semibold text-gray-900">
                        {
                            group.name
                        }
                    </p>

                    <span
                        className={[
                            'rounded-full px-2 py-0.5 text-[11px] font-semibold',
                            archived
                                ? 'bg-gray-100 text-gray-600'
                                : 'bg-green-50 text-green-700',
                        ].join(
                            ' ',
                        )}
                    >
                        {archived
                            ? 'Archived'
                            : 'Active'}
                    </span>
                </div>

                {group.description && (
                    <p className="mt-1 text-sm text-gray-500">
                        {
                            group.description
                        }
                    </p>
                )}

                <div className="mt-2 flex flex-wrap gap-3 text-xs text-gray-500">
                    <span>
                        {group.items.length}{' '}
                        {group.items.length ===
                        1
                            ? 'task'
                            : 'tasks'}
                    </span>

                    <span>
                        {group.assignments.length}{' '}
                        {group.assignments.length ===
                        1
                            ? 'assignment'
                            : 'assignments'}
                    </span>
                </div>

                {group.assignments.length >
                    0 && (
                    <div className="mt-3 flex flex-wrap gap-2">
                        {group.assignments.map(
                            (
                                assignment,
                            ) => (
                                <span
                                    key={`${assignment.locationId}:${assignment.siteId ?? 'all'}`}
                                    className="rounded-full bg-gray-100 px-2.5 py-1 text-[11px] font-medium text-gray-600"
                                >
                                    {
                                        assignment.locationName
                                    }
                                    {assignment.siteName
                                        ? ` · ${assignment.siteName}`
                                        : ' · All Sites'}
                                </span>
                            ),
                        )}
                    </div>
                )}
            </div>

            {canManage && (
                <button
                    type="button"
                    onClick={
                        onEdit
                    }
                    className="inline-flex h-9 shrink-0 items-center gap-1.5 rounded-lg border border-gray-300 bg-white px-3 text-xs font-semibold text-gray-700 hover:bg-gray-50"
                >
                    <Edit03 className="size-3.5" />
                    Edit
                </button>
            )}
        </div>
    )
}

function TaskGroupEditor({
    clientId,
    group,
    catalog,
    locations,
    onClose,
}: {
    clientId: string
    group:
        ClientTaskGroup |
        null
    catalog:
        ClientTaskCatalogItem[]
    locations: Location[]
    onClose: () => void
}) {
    const {
        notify,
    } = useFeedback()

    const createGroup =
        useCreateClientTaskGroup(
            clientId,
        )

    const updateGroup =
        useUpdateClientTaskGroup(
            clientId,
        )

    const [
        name,
        setName,
    ] =
        useState(
            group?.name ??
            '',
        )

    const [
        description,
        setDescription,
    ] =
        useState(
            group?.description ??
            '',
        )

    const [
        status,
        setStatus,
    ] =
        useState<ClientTaskGroupStatus>(
            group?.status ??
            'ACTIVE',
        )

    const [
        items,
        setItems,
    ] =
        useState<GroupItemDraft[]>(
            () =>
                [
                    ...(
                        group?.items ??
                        []
                    ),
                ]
                    .sort(
                        (
                            a,
                            b,
                        ) =>
                            a.sortOrder -
                            b.sortOrder,
                    )
                    .map(
                        (item) => ({
                            taskId:
                                item.taskId,
                            taskName:
                                item.taskName,
                            dueOffsetMinutes:
                                item.dueOffsetMinutes ==
                                null
                                    ? ''
                                    : String(
                                        item.dueOffsetMinutes,
                                    ),
                            required:
                                item.required,
                        }),
                    ),
        )

    const [
        assignments,
        setAssignments,
    ] =
        useState<
            AssignmentDraft[]
        >(
            () =>
                (
                    group?.assignments ??
                    []
                ).map(
                    (
                        assignment,
                    ) => ({
                        ...assignment,
                    }),
                ),
        )

    const [
        selectedTaskId,
        setSelectedTaskId,
    ] =
        useState('')

    const [
        assignmentLocationId,
        setAssignmentLocationId,
    ] =
        useState('')

    const [
        assignmentSiteId,
        setAssignmentSiteId,
    ] =
        useState('')

    const sitesQuery =
        useSites(
            assignmentLocationId,
        )

    const [
        error,
        setError,
    ] =
        useState<
            string | null
        >(
            null,
        )

    const availableTasks =
        useMemo(
            () =>
                catalog.filter(
                    (task) =>
                        task.status ===
                            'ACTIVE' &&
                        !items.some(
                            (
                                item,
                            ) =>
                                item.taskId ===
                                task.id,
                        ),
                ),
            [
                catalog,
                items,
            ],
        )

    const isSaving =
        createGroup.isPending ||
        updateGroup.isPending

    function addTask() {
        const task =
            catalog.find(
                (candidate) =>
                    candidate.id ===
                    selectedTaskId,
            )

        if (!task) {
            return
        }

        setItems(
            (current) => [
                ...current,
                {
                    taskId:
                        task.id,
                    taskName:
                        task.name,
                    dueOffsetMinutes:
                        '',
                    required:
                        true,
                },
            ],
        )

        setSelectedTaskId(
            '',
        )
    }

    function moveTask(
        index: number,
        direction:
            -1 |
            1,
    ) {
        const next =
            [
                ...items,
            ]

        const target =
            index +
            direction

        if (
            target <
                0 ||
            target >=
                next.length
        ) {
            return
        }

        const currentItem =
            next[index]

        const targetItem =
            next[target]

        if (
            !currentItem ||
            !targetItem
        ) {
            return
        }

        next[index] =
            targetItem

        next[target] =
            currentItem

        setItems(
            next,
        )
    }

    function addAssignment() {
        const location =
            locations.find(
                (candidate) =>
                    candidate.id ===
                    assignmentLocationId,
            )

        if (!location) {
            return
        }

        const site =
            (
                sitesQuery.data ??
                []
            ).find(
                (candidate) =>
                    candidate.id ===
                    assignmentSiteId,
            )

        const siteId =
            assignmentSiteId ||
            null

        const exists =
            assignments.some(
                (
                    assignment,
                ) =>
                    assignment.locationId ===
                        location.id &&
                    assignment.siteId ===
                        siteId,
            )

        if (exists) {
            setError(
                'That Location/Site assignment already exists.',
            )
            return
        }

        setAssignments(
            (current) => [
                ...current,
                {
                    locationId:
                        location.id,
                    locationName:
                        location.name,
                    siteId,
                    siteName:
                        site?.name ??
                        null,
                },
            ],
        )

        setAssignmentLocationId(
            '',
        )
        setAssignmentSiteId(
            '',
        )
        setError(
            null,
        )
    }

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        if (!name.trim()) {
            setError(
                'Task Group name is required.',
            )
            return
        }

        const input = {
            name:
                name.trim(),

            description:
                description
                    .trim() ||
                null,

            items:
                items.map(
                    (
                        item,
                        index,
                    ) => ({
                        taskId:
                            item.taskId,
                        sortOrder:
                            index,
                        dueOffsetMinutes:
                            item.dueOffsetMinutes
                                .trim()
                                ? Number(
                                    item.dueOffsetMinutes,
                                )
                                : null,
                        required:
                            item.required,
                    }),
                ),

            assignments:
                assignments.map(
                    (
                        assignment,
                    ) => ({
                        locationId:
                            assignment.locationId,
                        siteId:
                            assignment.siteId,
                    }),
                ),
        }

        if (
            input.items.some(
                (item) =>
                    item.dueOffsetMinutes !=
                        null &&
                    (
                        !Number.isFinite(
                            item.dueOffsetMinutes,
                        ) ||
                        item.dueOffsetMinutes <
                            0
                    ),
            )
        ) {
            setError(
                'Due offset must be a positive number of minutes.',
            )
            return
        }

        setError(
            null,
        )

        try {
            if (group) {
                await updateGroup
                    .mutateAsync({
                        groupId:
                            group.id,
                        input: {
                            ...input,
                            status,
                        },
                    })
            } else {
                await createGroup
                    .mutateAsync(
                        input,
                    )
            }

            notify({
                title:
                    group
                        ? 'Task Group updated'
                        : 'Task Group created',
                tone:
                    'success',
            })

            onClose()
        } catch (caught) {
            setError(
                caught instanceof
                    ApiError
                    ? caught.message
                    : 'Unable to save this Task Group.',
            )
        }
    }

    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 px-4 py-6"
            onMouseDown={(
                event,
            ) => {
                if (
                    event.target ===
                    event.currentTarget
                ) {
                    onClose()
                }
            }}
        >
            <form
                onSubmit={
                    handleSubmit
                }
                className="flex max-h-[92vh] w-full max-w-3xl flex-col overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xl"
            >
                <div className="border-b border-gray-200 px-6 py-5">
                    <h3 className="text-base font-semibold text-gray-900">
                        {group
                            ? 'Edit Task Group'
                            : 'New Task Group'}
                    </h3>

                    <p className="mt-1 text-sm text-gray-500">
                        Build an ordered checklist and define where it applies.
                    </p>
                </div>

                <div className="space-y-6 overflow-y-auto px-6 py-6">
                    <div className="grid gap-4 sm:grid-cols-2">
                        <label className="sm:col-span-2">
                            <span className="text-sm font-medium text-gray-700">
                                Name
                            </span>

                            <input
                                value={
                                    name
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setName(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                maxLength={
                                    200
                                }
                                className="mt-2 h-11 w-full rounded-lg border border-gray-300 px-3 text-sm outline-none focus:border-gray-500"
                                placeholder="Night Patrol"
                            />
                        </label>

                        <label className="sm:col-span-2">
                            <span className="text-sm font-medium text-gray-700">
                                Description
                            </span>

                            <textarea
                                value={
                                    description
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setDescription(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                rows={
                                    3
                                }
                                className="mt-2 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:border-gray-500"
                                placeholder="Standard nighttime security duties."
                            />
                        </label>

                        {group && (
                            <label>
                                <span className="text-sm font-medium text-gray-700">
                                    Status
                                </span>

                                <select
                                    value={
                                        status
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setStatus(
                                            event
                                                .target
                                                .value as ClientTaskGroupStatus,
                                        )
                                    }
                                    className="mt-2 h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm"
                                >
                                    <option value="ACTIVE">
                                        Active
                                    </option>
                                    <option value="ARCHIVED">
                                        Archived
                                    </option>
                                </select>
                            </label>
                        )}
                    </div>

                    <section>
                        <div>
                            <p className="text-sm font-semibold text-gray-900">
                                Tasks
                            </p>
                            <p className="mt-1 text-xs text-gray-500">
                                Tasks are copied in this order when the group is assigned to a Shift.
                            </p>
                        </div>

                        <div className="mt-3 flex gap-2">
                            <select
                                value={
                                    selectedTaskId
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setSelectedTaskId(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                className="h-10 min-w-0 flex-1 rounded-lg border border-gray-300 bg-white px-3 text-sm"
                            >
                                <option value="">
                                    Select catalog task...
                                </option>

                                {availableTasks.map(
                                    (
                                        task,
                                    ) => (
                                        <option
                                            key={
                                                task.id
                                            }
                                            value={
                                                task.id
                                            }
                                        >
                                            {
                                                task.name
                                            }
                                        </option>
                                    ),
                                )}
                            </select>

                            <button
                                type="button"
                                onClick={
                                    addTask
                                }
                                disabled={
                                    !selectedTaskId
                                }
                                className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-40"
                            >
                                Add
                            </button>
                        </div>

                        <div className="mt-3 space-y-2">
                            {items.map(
                                (
                                    item,
                                    index,
                                ) => (
                                    <div
                                        key={
                                            item.taskId
                                        }
                                        className="rounded-lg border border-gray-200 bg-gray-50 p-3"
                                    >
                                        <div className="flex items-start gap-3">
                                            <div className="flex flex-col gap-1">
                                                <button
                                                    type="button"
                                                    onClick={() =>
                                                        moveTask(
                                                            index,
                                                            -1,
                                                        )
                                                    }
                                                    disabled={
                                                        index ===
                                                        0
                                                    }
                                                    className="text-xs text-gray-500 disabled:opacity-25"
                                                >
                                                    ↑
                                                </button>
                                                <button
                                                    type="button"
                                                    onClick={() =>
                                                        moveTask(
                                                            index,
                                                            1,
                                                        )
                                                    }
                                                    disabled={
                                                        index ===
                                                        items.length -
                                                            1
                                                    }
                                                    className="text-xs text-gray-500 disabled:opacity-25"
                                                >
                                                    ↓
                                                </button>
                                            </div>

                                            <div className="min-w-0 flex-1">
                                                <p className="text-sm font-semibold text-gray-900">
                                                    {
                                                        item.taskName
                                                    }
                                                </p>

                                                <div className="mt-2 flex flex-wrap items-center gap-3">
                                                    <label className="flex items-center gap-2 text-xs text-gray-600">
                                                        <input
                                                            type="checkbox"
                                                            checked={
                                                                item.required
                                                            }
                                                            onChange={(
                                                                event,
                                                            ) =>
                                                                setItems(
                                                                    (
                                                                        current,
                                                                    ) =>
                                                                        current.map(
                                                                            (
                                                                                candidate,
                                                                            ) =>
                                                                                candidate.taskId ===
                                                                                item.taskId
                                                                                    ? {
                                                                                        ...candidate,
                                                                                        required:
                                                                                            event
                                                                                                .target
                                                                                                .checked,
                                                                                    }
                                                                                    : candidate,
                                                                        ),
                                                                )
                                                            }
                                                        />
                                                        Required
                                                    </label>

                                                    <label className="flex items-center gap-2 text-xs text-gray-600">
                                                        Due after
                                                        <input
                                                            type="number"
                                                            min={
                                                                0
                                                            }
                                                            value={
                                                                item.dueOffsetMinutes
                                                            }
                                                            onChange={(
                                                                event,
                                                            ) =>
                                                                setItems(
                                                                    (
                                                                        current,
                                                                    ) =>
                                                                        current.map(
                                                                            (
                                                                                candidate,
                                                                            ) =>
                                                                                candidate.taskId ===
                                                                                item.taskId
                                                                                    ? {
                                                                                        ...candidate,
                                                                                        dueOffsetMinutes:
                                                                                            event
                                                                                                .target
                                                                                                .value,
                                                                                    }
                                                                                    : candidate,
                                                                        ),
                                                                )
                                                            }
                                                            className="h-8 w-20 rounded-md border border-gray-300 px-2"
                                                        />
                                                        min
                                                    </label>

                                                    <button
                                                        type="button"
                                                        onClick={() =>
                                                            setItems(
                                                                (
                                                                    current,
                                                                ) =>
                                                                    current.filter(
                                                                        (
                                                                            candidate,
                                                                        ) =>
                                                                            candidate.taskId !==
                                                                            item.taskId,
                                                                    ),
                                                            )
                                                        }
                                                        className="text-xs font-semibold text-red-600"
                                                    >
                                                        Remove
                                                    </button>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                ),
                            )}
                        </div>
                    </section>

                    <section>
                        <p className="text-sm font-semibold text-gray-900">
                            Location / Site Assignments
                        </p>

                        <p className="mt-1 text-xs text-gray-500">
                            Leave Site blank to make the group available to the whole Location.
                        </p>

                        <div className="mt-3 grid gap-2 sm:grid-cols-[1fr_1fr_auto]">
                            <select
                                value={
                                    assignmentLocationId
                                }
                                onChange={(
                                    event,
                                ) => {
                                    setAssignmentLocationId(
                                        event
                                            .target
                                            .value,
                                    )
                                    setAssignmentSiteId(
                                        '',
                                    )
                                }}
                                className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm"
                            >
                                <option value="">
                                    Select Location...
                                </option>

                                {locations.map(
                                    (
                                        location,
                                    ) => (
                                        <option
                                            key={
                                                location.id
                                            }
                                            value={
                                                location.id
                                            }
                                        >
                                            {
                                                location.name
                                            }
                                        </option>
                                    ),
                                )}
                            </select>

                            <select
                                value={
                                    assignmentSiteId
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setAssignmentSiteId(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                disabled={
                                    !assignmentLocationId
                                }
                                className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm disabled:bg-gray-100"
                            >
                                <option value="">
                                    All Sites
                                </option>

                                {(
                                    sitesQuery.data ??
                                    []
                                ).map(
                                    (
                                        site,
                                    ) => (
                                        <option
                                            key={
                                                site.id
                                            }
                                            value={
                                                site.id
                                            }
                                        >
                                            {
                                                site.name
                                            }
                                        </option>
                                    ),
                                )}
                            </select>

                            <button
                                type="button"
                                onClick={
                                    addAssignment
                                }
                                disabled={
                                    !assignmentLocationId
                                }
                                className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-40"
                            >
                                Add
                            </button>
                        </div>

                        <div className="mt-3 space-y-2">
                            {assignments.map(
                                (
                                    assignment,
                                ) => (
                                    <div
                                        key={`${assignment.locationId}:${assignment.siteId ?? 'all'}`}
                                        className="flex items-center justify-between gap-3 rounded-lg border border-gray-200 px-3 py-2.5"
                                    >
                                        <p className="text-sm text-gray-700">
                                            <span className="font-semibold">
                                                {
                                                    assignment.locationName
                                                }
                                            </span>
                                            {' · '}
                                            {assignment.siteName ??
                                                'All Sites'}
                                        </p>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                setAssignments(
                                                    (
                                                        current,
                                                    ) =>
                                                        current.filter(
                                                            (
                                                                candidate,
                                                            ) =>
                                                                !(
                                                                    candidate.locationId ===
                                                                        assignment.locationId &&
                                                                    candidate.siteId ===
                                                                        assignment.siteId
                                                                ),
                                                        ),
                                                )
                                            }
                                            className="text-xs font-semibold text-red-600"
                                        >
                                            Remove
                                        </button>
                                    </div>
                                ),
                            )}
                        </div>
                    </section>

                    {error && (
                        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                            {
                                error
                            }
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
                            isSaving
                        }
                        className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 disabled:opacity-50"
                    >
                        Cancel
                    </button>

                    <button
                        type="submit"
                        disabled={
                            isSaving
                        }
                        className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white hover:bg-gray-800 disabled:opacity-50"
                    >
                        {isSaving
                            ? 'Saving...'
                            : group
                              ? 'Save Group'
                              : 'Create Group'}
                    </button>
                </div>
            </form>
        </div>
    )
}
