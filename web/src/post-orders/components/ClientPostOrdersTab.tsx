import {
    useMemo,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'

import type {
    Location,
} from '../../locations/types'

import {
    openPostOrderVersion,
} from '../api/postOrdersApi'

import {
    useAddPostOrderVersion,
    useClientPostOrders,
    useCreatePostOrder,
} from '../hooks/usePostOrders'

import type {
    PostOrder,
} from '../types'

type Props = {
    clientId: string
    locations: Location[]
    canManage: boolean
}

export function ClientPostOrdersTab({
    clientId,
    locations,
    canManage,
}: Props) {
    const postOrdersQuery =
        useClientPostOrders(
            clientId,
        )

    const createPostOrder =
        useCreatePostOrder()

    const addVersion =
        useAddPostOrderVersion(
            clientId,
        )

    const [
        selectedLocationId,
        setSelectedLocationId,
    ] =
        useState<string>(
            locations[0]?.id ??
                '',
        )

    const [
        showCreate,
        setShowCreate,
    ] =
        useState(false)

    const filtered =
        useMemo(
            () =>
                (
                    postOrdersQuery.data ??
                    []
                ).filter(
                    (postOrder) =>
                        !selectedLocationId ||
                        postOrder.locationId ===
                            selectedLocationId,
                ),
            [
                postOrdersQuery.data,
                selectedLocationId,
            ],
        )

    return (
        <div className="space-y-6">
            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-end sm:justify-between">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Post Orders
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Manage versioned PDF Post Orders for each client location.
                        </p>
                    </div>

                    {canManage &&
                        locations.length >
                            0 && (
                            <button
                                type="button"
                                onClick={() =>
                                    setShowCreate(
                                        true,
                                    )
                                }
                                className="inline-flex h-10 items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                            >
                                Upload Post Order
                            </button>
                        )}
                </div>

                <div className="border-b border-gray-200 px-6 py-5">
                    <label className="block text-sm font-medium text-gray-700">
                        Location
                    </label>

                    <select
                        value={
                            selectedLocationId
                        }
                        onChange={(
                            event,
                        ) =>
                            setSelectedLocationId(
                                event.target.value,
                            )
                        }
                        className="mt-2 h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 outline-none focus:border-gray-500 sm:max-w-md"
                    >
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
                </div>

                {locations.length ===
                    0 && (
                    <EmptyState
                        title="No locations yet"
                        message="Create a location before adding Post Orders."
                    />
                )}

                {locations.length >
                    0 &&
                    postOrdersQuery
                        .isLoading && (
                        <div className="px-6 py-12 text-center text-sm text-gray-500">
                            Loading Post Orders...
                        </div>
                    )}

                {postOrdersQuery
                    .isError && (
                    <EmptyState
                        title="Unable to load Post Orders"
                        message={
                            postOrdersQuery
                                .error instanceof
                            Error
                                ? postOrdersQuery
                                    .error
                                    .message
                                : 'An unexpected error occurred.'
                        }
                    />
                )}

                {!postOrdersQuery
                    .isLoading &&
                    !postOrdersQuery
                        .isError &&
                    locations.length >
                        0 &&
                    filtered.length ===
                        0 && (
                        <EmptyState
                            title="No Post Orders"
                            message="This location does not have any Post Orders yet."
                        />
                    )}

                {filtered.length >
                    0 && (
                    <div className="divide-y divide-gray-200">
                        {filtered.map(
                            (
                                postOrder,
                            ) => (
                                <PostOrderRow
                                    key={
                                        postOrder.id
                                    }
                                    postOrder={
                                        postOrder
                                    }
                                    canManage={
                                        canManage
                                    }
                                    isUploading={
                                        addVersion.isPending
                                    }
                                    onAddVersion={async (
                                        file,
                                        notes,
                                    ) => {
                                        await addVersion
                                            .mutateAsync({
                                                postOrderId:
                                                    postOrder.id,
                                                file,
                                                notes,
                                            })
                                    }}
                                />
                            ),
                        )}
                    </div>
                )}
            </div>

            {showCreate && (
                <CreatePostOrderModal
                    clientId={
                        clientId
                    }
                    locations={
                        locations
                    }
                    defaultLocationId={
                        selectedLocationId
                    }
                    isSubmitting={
                        createPostOrder
                            .isPending
                    }
                    error={
                        createPostOrder
                            .error
                    }
                    onClose={() => {
                        createPostOrder
                            .reset()

                        setShowCreate(
                            false,
                        )
                    }}
                    onSubmit={async (
                        value,
                    ) => {
                        const created =
                            await createPostOrder
                                .mutateAsync(
                                    value,
                                )

                        setSelectedLocationId(
                            created.locationId,
                        )

                        setShowCreate(
                            false,
                        )
                    }}
                />
            )}
        </div>
    )
}

function PostOrderRow({
    postOrder,
    canManage,
    isUploading,
    onAddVersion,
}: {
    postOrder: PostOrder
    canManage: boolean
    isUploading: boolean
    onAddVersion: (
        file: File,
        notes: string,
    ) => Promise<void>
}) {
    const [
        showVersions,
        setShowVersions,
    ] =
        useState(false)

    const [
        showUpload,
        setShowUpload,
    ] =
        useState(false)

    const current =
        postOrder.versions
            .find(
                (version) =>
                    version.id ===
                    postOrder.currentVersionId,
            ) ??
        postOrder.versions[0]

    return (
        <div className="px-6 py-5">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                        <p className="text-sm font-semibold text-gray-900">
                            {postOrder.title}
                        </p>

                        {current && (
                            <span className="rounded-full bg-green-50 px-2 py-0.5 text-xs font-medium text-green-700">
                                Current v
                                {
                                    current.versionNumber
                                }
                            </span>
                        )}
                    </div>

                    {current && (
                        <p className="mt-1 text-sm text-gray-500">
                            {
                                current.originalFileName
                            }
                            {' · '}
                            {formatBytes(
                                current.fileSizeBytes,
                            )}
                            {' · '}
                            Published{' '}
                            {formatDateTime(
                                current.publishedAt,
                            )}
                        </p>
                    )}
                </div>

                <div className="flex flex-wrap gap-2">
                    {current && (
                        <button
                            type="button"
                            onClick={() =>
                                void openPostOrderVersion(
                                    postOrder.id,
                                    current.id,
                                )
                            }
                            className="inline-flex h-9 items-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                        >
                            View PDF
                        </button>
                    )}

                    <button
                        type="button"
                        onClick={() =>
                            setShowVersions(
                                (
                                    currentValue,
                                ) =>
                                    !currentValue,
                            )
                        }
                        className="inline-flex h-9 items-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                    >
                        Version history
                    </button>

                    {canManage && (
                        <button
                            type="button"
                            onClick={() =>
                                setShowUpload(
                                    true,
                                )
                            }
                            className="inline-flex h-9 items-center rounded-lg bg-gray-900 px-3 text-sm font-semibold text-white hover:bg-gray-800"
                        >
                            New version
                        </button>
                    )}
                </div>
            </div>

            {showVersions && (
                <div className="mt-4 overflow-hidden rounded-lg border border-gray-200">
                    {postOrder.versions.map(
                        (
                            version,
                        ) => (
                            <div
                                key={
                                    version.id
                                }
                                className="flex flex-col gap-3 border-b border-gray-200 px-4 py-3 last:border-b-0 sm:flex-row sm:items-center sm:justify-between"
                            >
                                <div>
                                    <div className="flex items-center gap-2">
                                        <p className="text-sm font-medium text-gray-900">
                                            Version{' '}
                                            {
                                                version.versionNumber
                                            }
                                        </p>

                                        {version.id ===
                                            postOrder.currentVersionId && (
                                            <span className="text-xs font-semibold text-green-700">
                                                Current
                                            </span>
                                        )}
                                    </div>

                                    <p className="mt-1 text-xs text-gray-500">
                                        {
                                            version.originalFileName
                                        }
                                        {' · '}
                                        {formatBytes(
                                            version.fileSizeBytes,
                                        )}
                                        {' · '}
                                        {formatDateTime(
                                            version.publishedAt,
                                        )}
                                    </p>

                                    {version.notes && (
                                        <p className="mt-1 text-xs text-gray-600">
                                            {
                                                version.notes
                                            }
                                        </p>
                                    )}
                                </div>

                                <button
                                    type="button"
                                    onClick={() =>
                                        void openPostOrderVersion(
                                            postOrder.id,
                                            version.id,
                                        )
                                    }
                                    className="text-left text-sm font-semibold text-gray-600 hover:text-gray-900"
                                >
                                    View PDF
                                </button>
                            </div>
                        ),
                    )}
                </div>
            )}

            {showUpload && (
                <NewVersionModal
                    title={
                        postOrder.title
                    }
                    isSubmitting={
                        isUploading
                    }
                    onClose={() =>
                        setShowUpload(
                            false,
                        )
                    }
                    onSubmit={async (
                        file,
                        notes,
                    ) => {
                        await onAddVersion(
                            file,
                            notes,
                        )

                        setShowUpload(
                            false,
                        )
                    }}
                />
            )}
        </div>
    )
}

function CreatePostOrderModal({
    clientId,
    locations,
    defaultLocationId,
    isSubmitting,
    error,
    onClose,
    onSubmit,
}: {
    clientId: string
    locations: Location[]
    defaultLocationId: string
    isSubmitting: boolean
    error: unknown
    onClose: () => void
    onSubmit: (
        value: {
            clientId: string
            locationId: string
            title: string
            notes: string
            file: File
        },
    ) => Promise<void>
}) {
    const [
        locationId,
        setLocationId,
    ] =
        useState(
            defaultLocationId ||
                locations[0]?.id ||
                '',
        )

    const [
        title,
        setTitle,
    ] =
        useState('')

    const [
        notes,
        setNotes,
    ] =
        useState('')

    const [
        file,
        setFile,
    ] =
        useState<File | null>(
            null,
        )

    const [
        validationError,
        setValidationError,
    ] =
        useState<string | null>(
            null,
        )

    async function submit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()
        setValidationError(null)

        if (!locationId) {
            setValidationError(
                'Select a location.',
            )
            return
        }

        if (!title.trim()) {
            setValidationError(
                'Enter a Post Order title.',
            )
            return
        }

        if (!file) {
            setValidationError(
                'Select a PDF file.',
            )
            return
        }

        const fileError =
            validatePdfFile(
                file,
            )

        if (fileError) {
            setValidationError(
                fileError,
            )
            return
        }

        await onSubmit({
            clientId,
            locationId,
            title:
                title.trim(),
            notes:
                notes.trim(),
            file,
        })
    }

    return (
        <ModalShell
            title="Upload Post Order"
            description="Create a new Post Order and publish its first PDF version."
            onClose={
                onClose
            }
            disabled={
                isSubmitting
            }
        >
            <form
                onSubmit={
                    submit
                }
                className="space-y-5"
            >
                <Field
                    label="Location"
                >
                    <select
                        value={
                            locationId
                        }
                        onChange={(
                            event,
                        ) =>
                            setLocationId(
                                event.target.value,
                            )
                        }
                        className={
                            inputClasses
                        }
                    >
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
                </Field>

                <Field
                    label="Title"
                >
                    <input
                        value={
                            title
                        }
                        onChange={(
                            event,
                        ) =>
                            setTitle(
                                event.target.value,
                            )
                        }
                        maxLength={
                            200
                        }
                        className={
                            inputClasses
                        }
                        placeholder="General Security Procedures"
                    />
                </Field>

                <PdfField
                    file={
                        file
                    }
                    onChange={
                        setFile
                    }
                />

                <Field
                    label="Version notes"
                    optional
                >
                    <textarea
                        value={
                            notes
                        }
                        onChange={(
                            event,
                        ) =>
                            setNotes(
                                event.target.value,
                            )
                        }
                        maxLength={
                            1000
                        }
                        rows={
                            3
                        }
                        className={
                            inputClasses
                        }
                        placeholder="Initial Post Orders."
                    />
                </Field>

                <FormError
                    validationError={
                        validationError
                    }
                    error={
                        error
                    }
                />

                <ModalActions
                    onCancel={
                        onClose
                    }
                    isSubmitting={
                        isSubmitting
                    }
                    submitLabel="Upload Post Order"
                />
            </form>
        </ModalShell>
    )
}

function NewVersionModal({
    title,
    isSubmitting,
    onClose,
    onSubmit,
}: {
    title: string
    isSubmitting: boolean
    onClose: () => void
    onSubmit: (
        file: File,
        notes: string,
    ) => Promise<void>
}) {
    const [
        file,
        setFile,
    ] =
        useState<File | null>(
            null,
        )

    const [
        notes,
        setNotes,
    ] =
        useState('')

    const [
        validationError,
        setValidationError,
    ] =
        useState<string | null>(
            null,
        )

    async function submit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        if (!file) {
            setValidationError(
                'Select a PDF file.',
            )
            return
        }

        const fileError =
            validatePdfFile(
                file,
            )

        if (fileError) {
            setValidationError(
                fileError,
            )
            return
        }

        await onSubmit(
            file,
            notes.trim(),
        )
    }

    return (
        <ModalShell
            title="Upload New Version"
            description={
                `Publish a new current PDF for ${title}. Previous versions remain available in history.`
            }
            onClose={
                onClose
            }
            disabled={
                isSubmitting
            }
        >
            <form
                onSubmit={
                    submit
                }
                className="space-y-5"
            >
                <PdfField
                    file={
                        file
                    }
                    onChange={
                        setFile
                    }
                />

                <Field
                    label="Version notes"
                    optional
                >
                    <textarea
                        value={
                            notes
                        }
                        onChange={(
                            event,
                        ) =>
                            setNotes(
                                event.target.value,
                            )
                        }
                        maxLength={
                            1000
                        }
                        rows={
                            3
                        }
                        className={
                            inputClasses
                        }
                    />
                </Field>

                {validationError && (
                    <ErrorAlert
                        message={
                            validationError
                        }
                    />
                )}

                <ModalActions
                    onCancel={
                        onClose
                    }
                    isSubmitting={
                        isSubmitting
                    }
                    submitLabel="Upload Version"
                />
            </form>
        </ModalShell>
    )
}

function PdfField({
    file,
    onChange,
}: {
    file: File | null
    onChange: (
        file: File | null,
    ) => void
}) {
    return (
        <Field
            label="PDF"
            description="PDF only. Maximum 25 MB."
        >
            <input
                type="file"
                accept="application/pdf,.pdf"
                onChange={(
                    event,
                ) =>
                    onChange(
                        event.target
                            .files?.[0] ??
                            null,
                    )
                }
                className="block w-full text-sm text-gray-600 file:mr-4 file:rounded-lg file:border-0 file:bg-gray-100 file:px-4 file:py-2.5 file:text-sm file:font-semibold file:text-gray-700 hover:file:bg-gray-200"
            />

            {file && (
                <p className="mt-2 text-xs text-gray-500">
                    {file.name}
                    {' · '}
                    {formatBytes(
                        file.size,
                    )}
                </p>
            )}
        </Field>
    )
}

function ModalShell({
    title,
    description,
    onClose,
    disabled,
    children,
}: {
    title: string
    description: string
    onClose: () => void
    disabled: boolean
    children: ReactNode
}) {
    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 px-4 py-8"
            onMouseDown={(
                event,
            ) => {
                if (
                    event.target ===
                    event.currentTarget &&
                    !disabled
                ) {
                    onClose()
                }
            }}
        >
            <div className="w-full max-w-lg overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xl">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h3 className="text-lg font-semibold text-gray-900">
                        {title}
                    </h3>

                    <p className="mt-1 text-sm text-gray-500">
                        {description}
                    </p>
                </div>

                <div className="px-6 py-6">
                    {children}
                </div>
            </div>
        </div>
    )
}

function Field({
    label,
    description,
    optional = false,
    children,
}: {
    label: string
    description?: string
    optional?: boolean
    children: ReactNode
}) {
    return (
        <label className="block">
            <span className="text-sm font-medium text-gray-700">
                {label}
                {optional && (
                    <span className="ml-1 font-normal text-gray-400">
                        (optional)
                    </span>
                )}
            </span>

            {description && (
                <span className="mt-1 block text-xs text-gray-500">
                    {description}
                </span>
            )}

            <div className="mt-2">
                {children}
            </div>
        </label>
    )
}

function ModalActions({
    onCancel,
    isSubmitting,
    submitLabel,
}: {
    onCancel: () => void
    isSubmitting: boolean
    submitLabel: string
}) {
    return (
        <div className="flex justify-end gap-3 border-t border-gray-200 pt-5">
            <button
                type="button"
                onClick={
                    onCancel
                }
                disabled={
                    isSubmitting
                }
                className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50"
            >
                Cancel
            </button>

            <button
                type="submit"
                disabled={
                    isSubmitting
                }
                className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white hover:bg-gray-800 disabled:opacity-50"
            >
                {isSubmitting
                    ? 'Uploading...'
                    : submitLabel}
            </button>
        </div>
    )
}

function FormError({
    validationError,
    error,
}: {
    validationError:
        string | null
    error: unknown
}) {
    const message =
        validationError ??
        (
            error instanceof
            Error
                ? error.message
                : null
        )

    if (!message) {
        return null
    }

    return (
        <ErrorAlert
            message={
                message
            }
        />
    )
}

function ErrorAlert({
    message,
}: {
    message: string
}) {
    return (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {message}
        </div>
    )
}

function EmptyState({
    title,
    message,
}: {
    title: string
    message: string
}) {
    return (
        <div className="px-6 py-12 text-center">
            <p className="text-sm font-semibold text-gray-900">
                {title}
            </p>

            <p className="mt-1 text-sm text-gray-500">
                {message}
            </p>
        </div>
    )
}

function validatePdfFile(
    file: File,
): string | null {
    if (
        file.type &&
        file.type !==
            'application/pdf'
    ) {
        return 'Only PDF files are supported.'
    }

    if (
        !file.name
            .toLowerCase()
            .endsWith(
                '.pdf',
            )
    ) {
        return 'Select a PDF file.'
    }

    if (
        file.size >
        25 * 1024 * 1024
    ) {
        return 'PDF files cannot exceed 25 MB.'
    }

    return null
}

function formatBytes(
    value: number,
) {
    if (value < 1024) {
        return `${value} B`
    }

    if (
        value <
        1024 * 1024
    ) {
        return `${(
            value /
            1024
        ).toFixed(1)} KB`
    }

    return `${(
        value /
        (
            1024 *
            1024
        )
    ).toFixed(1)} MB`
}

function formatDateTime(
    value: string,
) {
    return new Intl.DateTimeFormat(
        'en-US',
        {
            month:
                'short',
            day:
                'numeric',
            year:
                'numeric',
            hour:
                'numeric',
            minute:
                '2-digit',
        },
    ).format(
        new Date(value),
    )
}

const inputClasses =
    'h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 outline-none focus:border-gray-500'
