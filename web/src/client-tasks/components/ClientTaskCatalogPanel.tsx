import {
    Edit03,
    Plus,
} from '@untitledui/icons'

import {
    useMemo,
    useState,
    type Dispatch,
    type FormEvent,
    type SetStateAction,
} from 'react'

import {
    ApiError,
} from '../../api/apiError'

import {
    useFeedback,
} from '../../components/ui/FeedbackProvider'

import {
    type ClientTaskCatalogItem,
    type ClientTaskCatalogStatus,
} from '../api/clientTaskCatalogApi'

import {
    useClientTaskCatalog,
    useCreateClientTaskCatalogItem,
    useUpdateClientTaskCatalogItem,
} from '../hooks/useClientTaskCatalog'

type Props = {
    clientId: string
    canManage: boolean
}

type CatalogFilter =
    | 'ACTIVE'
    | 'ARCHIVED'
    | 'ALL'

type TaskFormState = {
    name: string
    instructions: string
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
}

const EMPTY_FORM:
    TaskFormState = {
        name: '',
        instructions: '',
        requireNote: false,
        requirePhoto: false,
        requireGps: false,
    }

export function ClientTaskCatalogPanel({
    clientId,
    canManage,
}: Props) {
    const {
        notify,
        confirm,
    } = useFeedback()

    const catalogQuery =
        useClientTaskCatalog(
            clientId,
        )

    const createTask =
        useCreateClientTaskCatalogItem(
            clientId,
        )

    const updateTask =
        useUpdateClientTaskCatalogItem(
            clientId,
        )

    const [
        filter,
        setFilter,
    ] =
        useState<CatalogFilter>(
            'ACTIVE',
        )

    const [
        search,
        setSearch,
    ] =
        useState('')

    const [
        showEditor,
        setShowEditor,
    ] =
        useState(false)

    const [
        editingTask,
        setEditingTask,
    ] =
        useState<
            ClientTaskCatalogItem |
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
        formError,
        setFormError,
    ] =
        useState<
            string | null
        >(
            null,
        )

    const tasks =
        useMemo(
            () => {
                const normalizedSearch =
                    search
                        .trim()
                        .toLowerCase()

                return (
                    catalogQuery.data ??
                    []
                ).filter(
                    (task) => {
                        if (
                            filter !==
                                'ALL' &&
                            task.status !==
                                filter
                        ) {
                            return false
                        }

                        if (
                            !normalizedSearch
                        ) {
                            return true
                        }

                        return (
                            task.name
                                .toLowerCase()
                                .includes(
                                    normalizedSearch,
                                ) ||
                            task.instructions
                                ?.toLowerCase()
                                .includes(
                                    normalizedSearch,
                                ) ===
                                true
                        )
                    },
                )
            },
            [
                catalogQuery.data,
                filter,
                search,
            ],
        )

    const activeCount =
        (
            catalogQuery.data ??
            []
        ).filter(
            (task) =>
                task.status ===
                'ACTIVE',
        ).length

    const archivedCount =
        (
            catalogQuery.data ??
            []
        ).filter(
            (task) =>
                task.status ===
                'ARCHIVED',
        ).length

    function openCreate() {
        setEditingTask(
            null,
        )

        setForm(
            EMPTY_FORM,
        )

        setFormError(
            null,
        )

        setShowEditor(
            true,
        )
    }

    function openEdit(
        task:
            ClientTaskCatalogItem,
    ) {
        setEditingTask(
            task,
        )

        setForm({
            name:
                task.name,
            instructions:
                task.instructions ??
                '',
            requireNote:
                task.requireNote,
            requirePhoto:
                task.requirePhoto,
            requireGps:
                task.requireGps,
        })

        setFormError(
            null,
        )

        setShowEditor(
            true,
        )
    }

    function closeEditor() {
        if (
            createTask.isPending ||
            updateTask.isPending
        ) {
            return
        }

        setShowEditor(
            false,
        )

        setEditingTask(
            null,
        )

        setForm(
            EMPTY_FORM,
        )

        setFormError(
            null,
        )
    }

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        const name =
            form.name.trim()

        if (!name) {
            setFormError(
                'Task name is required.',
            )
            return
        }

        setFormError(
            null,
        )

        try {
            if (
                editingTask
            ) {
                await updateTask
                    .mutateAsync({
                        taskId:
                            editingTask.id,
                        input: {
                            name,
                            instructions:
                                form.instructions
                                    .trim() ||
                                null,
                            requireNote:
                                form.requireNote,
                            requirePhoto:
                                form.requirePhoto,
                            requireGps:
                                form.requireGps,
                            status:
                                editingTask.status,
                        },
                    })

                notify({
                    title:
                        'Task updated',
                    message:
                        'The catalog definition was updated.',
                    tone:
                        'success',
                })
            } else {
                await createTask
                    .mutateAsync({
                        name,
                        instructions:
                            form.instructions
                                .trim() ||
                            null,
                        requireNote:
                            form.requireNote,
                        requirePhoto:
                            form.requirePhoto,
                        requireGps:
                            form.requireGps,
                    })

                notify({
                    title:
                        'Task created',
                    message:
                        'The task is now available in this client catalog.',
                    tone:
                        'success',
                })
            }

            closeEditor()
        } catch (error) {
            setFormError(
                error instanceof
                    ApiError
                    ? error.message
                    : 'Unable to save this task.',
            )
        }
    }

    async function changeStatus(
        task:
            ClientTaskCatalogItem,
        status:
            ClientTaskCatalogStatus,
    ) {
        const archiving =
            status ===
            'ARCHIVED'

        if (archiving) {
            const accepted =
                await confirm({
                    title:
                        'Archive task?',
                    description:
                        'Archived tasks remain available for historical references but should not be added to new Task Groups.',
                    confirmLabel:
                        'Archive Task',
                    tone:
                        'danger',
                    details: [
                        task.name,
                    ],
                })

            if (!accepted) {
                return
            }
        }

        try {
            await updateTask
                .mutateAsync({
                    taskId:
                        task.id,
                    input: {
                        name:
                            task.name,
                        instructions:
                            task.instructions,
                        requireNote:
                            task.requireNote,
                        requirePhoto:
                            task.requirePhoto,
                        requireGps:
                            task.requireGps,
                        status,
                    },
                })

            notify({
                title:
                    archiving
                        ? 'Task archived'
                        : 'Task restored',
                tone:
                    'success',
            })
        } catch (error) {
            notify({
                title:
                    'Unable to update task',
                message:
                    error instanceof
                        ApiError
                        ? error.message
                        : 'Please try again.',
                tone:
                    'error',
            })
        }
    }

    return (
        <div className="space-y-6">
            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Tasks
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Build reusable task definitions for this client. Task Groups will use this catalog instead of duplicating instructions.
                        </p>
                    </div>

                    {canManage && (
                        <button
                            type="button"
                            onClick={
                                openCreate
                            }
                            className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                        >
                            <Plus className="size-4" />
                            New Task
                        </button>
                    )}
                </div>

                <div className="border-b border-gray-200 px-6 py-4">
                    <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                        <div className="flex flex-wrap gap-2">
                            <FilterButton
                                active={
                                    filter ===
                                    'ACTIVE'
                                }
                                label={`Active (${activeCount})`}
                                onClick={() =>
                                    setFilter(
                                        'ACTIVE',
                                    )
                                }
                            />

                            <FilterButton
                                active={
                                    filter ===
                                    'ARCHIVED'
                                }
                                label={`Archived (${archivedCount})`}
                                onClick={() =>
                                    setFilter(
                                        'ARCHIVED',
                                    )
                                }
                            />

                            <FilterButton
                                active={
                                    filter ===
                                    'ALL'
                                }
                                label="All"
                                onClick={() =>
                                    setFilter(
                                        'ALL',
                                    )
                                }
                            />
                        </div>

                        <input
                            type="search"
                            value={
                                search
                            }
                            onChange={(
                                event,
                            ) =>
                                setSearch(
                                    event
                                        .target
                                        .value,
                                )
                            }
                            placeholder="Search tasks..."
                            className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 outline-none focus:border-gray-500 sm:max-w-xs"
                        />
                    </div>
                </div>

                {catalogQuery.isLoading && (
                    <div className="px-6 py-12 text-center text-sm text-gray-500">
                        Loading task catalog...
                    </div>
                )}

                {catalogQuery.isError && (
                    <div className="px-6 py-12 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load task catalog
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {catalogQuery.error instanceof
                            ApiError
                                ? catalogQuery
                                      .error
                                      .message
                                : 'An unexpected error occurred.'}
                        </p>

                        <button
                            type="button"
                            onClick={() =>
                                void catalogQuery
                                    .refetch()
                            }
                            className="mt-4 text-sm font-semibold text-gray-700 hover:text-gray-900"
                        >
                            Try again
                        </button>
                    </div>
                )}

                {!catalogQuery.isLoading &&
                    !catalogQuery.isError &&
                    tasks.length ===
                        0 && (
                        <div className="px-6 py-14 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                {search
                                    ? 'No matching tasks'
                                    : filter ===
                                          'ACTIVE'
                                      ? 'No active tasks yet'
                                      : filter ===
                                            'ARCHIVED'
                                        ? 'No archived tasks'
                                        : 'No tasks yet'}
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                {filter ===
                                    'ACTIVE'
                                    ? 'Create reusable tasks that can later be added to Task Groups.'
                                    : 'Change the filter or search to see other catalog items.'}
                            </p>

                            {canManage &&
                                filter ===
                                    'ACTIVE' &&
                                !search && (
                                    <button
                                        type="button"
                                        onClick={
                                            openCreate
                                        }
                                        className="mt-5 inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white hover:bg-gray-800"
                                    >
                                        <Plus className="size-4" />
                                        Create Task
                                    </button>
                                )}
                        </div>
                    )}

                {!catalogQuery.isLoading &&
                    !catalogQuery.isError &&
                    tasks.length >
                        0 && (
                        <div className="divide-y divide-gray-200">
                            {tasks.map(
                                (
                                    task,
                                ) => (
                                    <CatalogTaskRow
                                        key={
                                            task.id
                                        }
                                        task={
                                            task
                                        }
                                        canManage={
                                            canManage
                                        }
                                        busy={
                                            updateTask
                                                .isPending
                                        }
                                        onEdit={() =>
                                            openEdit(
                                                task,
                                            )
                                        }
                                        onArchive={() =>
                                            void changeStatus(
                                                task,
                                                'ARCHIVED',
                                            )
                                        }
                                        onRestore={() =>
                                            void changeStatus(
                                                task,
                                                'ACTIVE',
                                            )
                                        }
                                    />
                                ),
                            )}
                        </div>
                    )}
            </div>

            {showEditor && (
                <TaskEditorModal
                    editingTask={
                        editingTask
                    }
                    form={
                        form
                    }
                    setForm={
                        setForm
                    }
                    error={
                        formError
                    }
                    isSaving={
                        createTask
                            .isPending ||
                        updateTask
                            .isPending
                    }
                    onClose={
                        closeEditor
                    }
                    onSubmit={
                        handleSubmit
                    }
                />
            )}
        </div>
    )
}

function CatalogTaskRow({
    task,
    canManage,
    busy,
    onEdit,
    onArchive,
    onRestore,
}: {
    task:
        ClientTaskCatalogItem
    canManage: boolean
    busy: boolean
    onEdit: () => void
    onArchive: () => void
    onRestore: () => void
}) {
    const archived =
        task.status ===
        'ARCHIVED'

    return (
        <div className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
            <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                    <p className="text-sm font-semibold text-gray-900">
                        {
                            task.name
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

                <p className="mt-1 max-w-2xl whitespace-pre-wrap text-sm leading-5 text-gray-500">
                    {task.instructions ??
                        'No instructions.'}
                </p>

                {(task.requireNote || task.requirePhoto || task.requireGps) && (
                    <div className="mt-3 flex flex-wrap gap-2">
                        {task.requireNote && <RequirementBadge label="Note required" />}
                        {task.requirePhoto && <RequirementBadge label="Photo required" />}
                        {task.requireGps && <RequirementBadge label="GPS required" />}
                    </div>
                )}
            </div>

            {canManage && (
                <div className="flex shrink-0 items-center gap-2">
                    <button
                        type="button"
                        onClick={
                            onEdit
                        }
                        disabled={
                            busy
                        }
                        className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-gray-300 bg-white px-3 text-xs font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50"
                    >
                        <Edit03 className="size-3.5" />
                        Edit
                    </button>

                    <button
                        type="button"
                        onClick={
                            archived
                                ? onRestore
                                : onArchive
                        }
                        disabled={
                            busy
                        }
                        className={[
                            'h-9 rounded-lg px-3 text-xs font-semibold disabled:opacity-50',
                            archived
                                ? 'border border-gray-300 bg-white text-gray-700 hover:bg-gray-50'
                                : 'text-red-600 hover:bg-red-50',
                        ].join(
                            ' ',
                        )}
                    >
                        {archived
                            ? 'Restore'
                            : 'Archive'}
                    </button>
                </div>
            )}
        </div>
    )
}

function FilterButton({
    active,
    label,
    onClick,
}: {
    active: boolean
    label: string
    onClick: () => void
}) {
    return (
        <button
            type="button"
            onClick={
                onClick
            }
            className={[
                'rounded-lg px-3 py-2 text-xs font-semibold transition',
                active
                    ? 'bg-gray-900 text-white'
                    : 'bg-gray-100 text-gray-600 hover:bg-gray-200 hover:text-gray-900',
            ].join(
                ' ',
            )}
        >
            {label}
        </button>
    )
}

function TaskEditorModal({
    editingTask,
    form,
    setForm,
    error,
    isSaving,
    onClose,
    onSubmit,
}: {
    editingTask:
        ClientTaskCatalogItem |
        null
    form:
        TaskFormState
    setForm:
        Dispatch<
            SetStateAction<
                TaskFormState
            >
        >
    error:
        string | null
    isSaving: boolean
    onClose: () => void
    onSubmit: (
        event:
            FormEvent<HTMLFormElement>,
    ) => void
}) {
    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 px-4 py-8"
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
                    onSubmit
                }
                className="w-full max-w-xl overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xl"
            >
                <div className="border-b border-gray-200 px-6 py-5">
                    <h3 className="text-base font-semibold text-gray-900">
                        {editingTask
                            ? 'Edit Task'
                            : 'New Task'}
                    </h3>

                    <p className="mt-1 text-sm text-gray-500">
                        Define reusable instructions for this client.
                    </p>
                </div>

                <div className="space-y-5 px-6 py-6">
                    <label className="block">
                        <span className="text-sm font-medium text-gray-700">
                            Task name
                        </span>

                        <input
                            autoFocus
                            type="text"
                            value={
                                form.name
                            }
                            onChange={(
                                event,
                            ) =>
                                setForm(
                                    (
                                        current,
                                    ) => ({
                                        ...current,
                                        name:
                                            event
                                                .target
                                                .value,
                                    }),
                                )
                            }
                            maxLength={
                                200
                            }
                            disabled={
                                isSaving
                            }
                            placeholder="Inspect parking lot"
                            className="mt-2 h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 outline-none focus:border-gray-500"
                        />
                    </label>

                    <label className="block">
                        <span className="text-sm font-medium text-gray-700">
                            Instructions
                        </span>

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
                            rows={
                                5
                            }
                            maxLength={
                                5000
                            }
                            disabled={
                                isSaving
                            }
                            placeholder="Walk all parking sections and report suspicious activity or hazards."
                            className="mt-2 w-full resize-y rounded-lg border border-gray-300 bg-white px-3 py-2.5 text-sm text-gray-900 outline-none focus:border-gray-500"
                        />
                    </label>

                    <div className="rounded-lg border border-gray-200 bg-gray-50 p-4">
                        <p className="text-sm font-semibold text-gray-900">Execution requirements</p>
                        <p className="mt-1 text-xs text-gray-500">Choose what the guard must provide before this Task can be completed.</p>
                        <div className="mt-3 space-y-3">
                            <RequirementToggle label="Require note" description="The guard must enter a completion note." checked={form.requireNote} disabled={isSaving} onChange={(checked) => setForm((current) => ({ ...current, requireNote: checked }))} />
                            <RequirementToggle label="Require photo" description="At least one photo must be uploaded before completion." checked={form.requirePhoto} disabled={isSaving} onChange={(checked) => setForm((current) => ({ ...current, requirePhoto: checked }))} />
                            <RequirementToggle label="Require GPS" description="The guard must provide their location when completing the Task." checked={form.requireGps} disabled={isSaving} onChange={(checked) => setForm((current) => ({ ...current, requireGps: checked }))} />
                        </div>
                    </div>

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
                        className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50"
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
                            : editingTask
                              ? 'Save Changes'
                              : 'Create Task'}
                    </button>
                </div>
            </form>
        </div>
    )
}

function RequirementBadge({ label }: { label: string }) {
    return <span className="rounded-full bg-blue-50 px-2.5 py-1 text-[11px] font-medium text-blue-700">{label}</span>
}

function RequirementToggle({ label, description, checked, disabled, onChange }: { label: string; description: string; checked: boolean; disabled: boolean; onChange: (checked: boolean) => void }) {
    return (
        <label className="flex items-start gap-3">
            <input type="checkbox" checked={checked} disabled={disabled} onChange={(event) => onChange(event.target.checked)} className="mt-0.5" />
            <span>
                <span className="block text-sm font-medium text-gray-700">{label}</span>
                <span className="mt-0.5 block text-xs text-gray-500">{description}</span>
            </span>
        </label>
    )
}
