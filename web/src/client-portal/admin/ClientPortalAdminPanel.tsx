import {
    useState,
} from 'react'

import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    useFeedback,
} from '@/components/ui/FeedbackProvider'

import {
    clientPortalAdminApi,
} from '../api/clientPortalAdminApi'

import {
    clientPortalPermissions,
    type ClientPortalPermission,
    type ClientPortalUser,
} from '../types'

export function ClientPortalAdminPanel({
    clientId,
}: {
    clientId: string
}) {
    const queryClient =
        useQueryClient()

    const {
        notify,
    } =
        useFeedback()

    const users =
        useQuery({
            queryKey: [
                'client-portal-admin',
                clientId,
                'users',
            ],
            queryFn: () =>
                clientPortalAdminApi.users(
                    clientId,
                ),
        })

    const documents =
        useQuery({
            queryKey: [
                'client-portal-admin',
                clientId,
                'documents',
            ],
            queryFn: () =>
                clientPortalAdminApi.documents(
                    clientId,
                ),
        })

    const [
        showNewUser,
        setShowNewUser,
    ] = useState(false)

    const [
        showDocument,
        setShowDocument,
    ] = useState(false)

    async function refresh() {
        await Promise.all([
            queryClient.invalidateQueries({
                queryKey: [
                    'client-portal-admin',
                    clientId,
                    'users',
                ],
            }),
            queryClient.invalidateQueries({
                queryKey: [
                    'client-portal-admin',
                    clientId,
                    'documents',
                ],
            }),
        ])
    }

    return (
        <div className="space-y-6">
            <section className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-3 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <h2 className="font-semibold text-gray-950">
                            Portal Access
                        </h2>
                        <p className="mt-1 text-sm text-gray-500">
                            External identities are scoped only to this Client and use their own Portal permissions.
                        </p>
                    </div>

                    <button
                        type="button"
                        onClick={() =>
                            setShowNewUser(true)
                        }
                        className="rounded-lg bg-gray-950 px-3 py-2 text-sm font-semibold text-white"
                    >
                        Add Portal User
                    </button>
                </div>

                <div className="divide-y divide-gray-100">
                    {(users.data ?? []).map(
                        (user) => (
                            <PortalUserRow
                                key={user.id}
                                clientId={clientId}
                                user={user}
                                onChanged={refresh}
                            />
                        ),
                    )}

                    {!users.isLoading &&
                        (users.data?.length ?? 0) ===
                        0 && (
                            <p className="px-6 py-8 text-center text-sm text-gray-500">
                                No Client Portal users yet.
                            </p>
                        )}
                </div>
            </section>

            <section className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-3 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <h2 className="font-semibold text-gray-950">
                            Shared Documents
                        </h2>
                        <p className="mt-1 text-sm text-gray-500">
                            Contracts, certificates, reports and SOPs shared through the Client Portal.
                        </p>
                    </div>

                    <button
                        type="button"
                        onClick={() =>
                            setShowDocument(true)
                        }
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700"
                    >
                        Upload Document
                    </button>
                </div>

                <div className="divide-y divide-gray-100">
                    {(documents.data ?? []).map(
                        (document) => (
                            <div
                                key={document.id}
                                className="flex flex-col gap-3 px-6 py-4 sm:flex-row sm:items-center sm:justify-between"
                            >
                                <div>
                                    <p className="font-medium text-gray-900">
                                        {document.title}
                                    </p>
                                    <p className="mt-1 text-xs text-gray-500">
                                        {document.category}
                                        {' · '}
                                        {document.originalFileName}
                                    </p>
                                </div>

                                <button
                                    type="button"
                                    onClick={async () => {
                                        await clientPortalAdminApi
                                            .deleteDocument(
                                                clientId,
                                                document.id,
                                            )

                                        notify({
                                            tone: 'success',
                                            title:
                                                'Portal document removed',
                                        })

                                        await refresh()
                                    }}
                                    className="text-sm font-semibold text-red-600"
                                >
                                    Remove
                                </button>
                            </div>
                        ),
                    )}
                </div>
            </section>

            {showNewUser && (
                <NewPortalUserDialog
                    clientId={clientId}
                    onClose={() =>
                        setShowNewUser(false)
                    }
                    onCreated={async () => {
                        setShowNewUser(false)
                        await refresh()
                    }}
                />
            )}

            {showDocument && (
                <UploadDocumentDialog
                    clientId={clientId}
                    onClose={() =>
                        setShowDocument(false)
                    }
                    onUploaded={async () => {
                        setShowDocument(false)
                        await refresh()
                    }}
                />
            )}
        </div>
    )
}

function PortalUserRow({
    clientId,
    user,
    onChanged,
}: {
    clientId: string
    user: ClientPortalUser
    onChanged: () => Promise<void>
}) {
    const [
        permissions,
        setPermissions,
    ] =
        useState<
            ClientPortalPermission[]
        >(
            user.permissions,
        )

    const [
        password,
        setPassword,
    ] = useState('')

    const mutation =
        useMutation({
            mutationFn: () =>
                clientPortalAdminApi.updateUser(
                    clientId,
                    user.id,
                    {
                        permissions,
                        password:
                            password ||
                            undefined,
                    },
                ),
            onSuccess: async () => {
                setPassword('')
                await onChanged()
            },
        })

    return (
        <div className="px-6 py-5">
            <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <p className="font-semibold text-gray-950">
                        {user.name}
                    </p>
                    <p className="mt-1 text-sm text-gray-500">
                        {user.email}
                    </p>
                    <p className="mt-1 text-xs text-gray-400">
                        Last login:{' '}
                        {user.lastLoginAt
                            ? new Date(
                                user.lastLoginAt,
                            ).toLocaleString()
                            : 'Never'}
                    </p>
                </div>

                <button
                    type="button"
                    onClick={async () => {
                        await clientPortalAdminApi.updateUser(
                            clientId,
                            user.id,
                            {
                                status:
                                    user.status ===
                                        'ACTIVE'
                                        ? 'DISABLED'
                                        : 'ACTIVE',
                            },
                        )

                        await onChanged()
                    }}
                    className={
                        user.status ===
                            'ACTIVE'
                            ? 'rounded-lg border border-red-200 px-3 py-2 text-sm font-semibold text-red-700'
                            : 'rounded-lg border border-emerald-200 px-3 py-2 text-sm font-semibold text-emerald-700'
                    }
                >
                    {user.status === 'ACTIVE'
                        ? 'Disable'
                        : 'Enable'}
                </button>
            </div>

            <div className="mt-4 flex flex-wrap gap-2">
                {clientPortalPermissions.map(
                    (permission) => {
                        const checked =
                            permissions.includes(
                                permission.code,
                            )

                        return (
                            <label
                                key={permission.code}
                                className="flex cursor-pointer items-center gap-2 rounded-full border border-gray-200 bg-gray-50 px-3 py-1.5 text-xs font-medium text-gray-700"
                            >
                                <input
                                    type="checkbox"
                                    checked={checked}
                                    onChange={() =>
                                        setPermissions(
                                            checked
                                                ? permissions.filter(
                                                    (value) =>
                                                        value !==
                                                        permission.code,
                                                )
                                                : [
                                                    ...permissions,
                                                    permission.code,
                                                ],
                                        )
                                    }
                                />
                                {permission.label}
                            </label>
                        )
                    },
                )}
            </div>

            <div className="mt-4 flex flex-col gap-2 sm:flex-row">
                <input
                    type="password"
                    value={password}
                    onChange={(event) =>
                        setPassword(
                            event.target.value,
                        )
                    }
                    placeholder="New password (optional)"
                    className="h-10 flex-1 rounded-lg border border-gray-300 px-3 text-sm"
                />

                <button
                    type="button"
                    onClick={() =>
                        mutation.mutate()
                    }
                    disabled={
                        mutation.isPending ||
                        (
                            password.length >
                            0 &&
                            password.length <
                            10
                        )
                    }
                    className="rounded-lg bg-gray-900 px-3 py-2 text-sm font-semibold text-white disabled:opacity-50"
                >
                    Save Access
                </button>
            </div>
        </div>
    )
}

function NewPortalUserDialog({
    clientId,
    onClose,
    onCreated,
}: {
    clientId: string
    onClose: () => void
    onCreated: () => Promise<void>
}) {
    const [
        name,
        setName,
    ] = useState('')

    const [
        email,
        setEmail,
    ] = useState('')

    const [
        password,
        setPassword,
    ] = useState('')

    const [
        permissions,
        setPermissions,
    ] =
        useState<
            ClientPortalPermission[]
        >(
            clientPortalPermissions.map(
                (item) => item.code,
            ),
        )

    const create =
        useMutation({
            mutationFn: () =>
                clientPortalAdminApi.createUser(
                    clientId,
                    {
                        name,
                        email,
                        password,
                        permissions,
                    },
                ),
            onSuccess:
                onCreated,
        })

    return (
        <Dialog
            title="Add Client Portal User"
            onClose={onClose}
        >
            <div className="space-y-4">
                <Input
                    label="Name"
                    value={name}
                    onChange={setName}
                />
                <Input
                    label="Email"
                    value={email}
                    onChange={setEmail}
                    type="email"
                />
                <Input
                    label="Initial Password"
                    value={password}
                    onChange={setPassword}
                    type="password"
                />

                <PermissionPicker
                    value={permissions}
                    onChange={setPermissions}
                />

                <button
                    type="button"
                    onClick={() =>
                        create.mutate()
                    }
                    disabled={
                        !name ||
                        !email ||
                        password.length <
                        10 ||
                        create.isPending
                    }
                    className="w-full rounded-lg bg-gray-950 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50"
                >
                    Create Portal User
                </button>
            </div>
        </Dialog>
    )
}

function UploadDocumentDialog({
    clientId,
    onClose,
    onUploaded,
}: {
    clientId: string
    onClose: () => void
    onUploaded: () => Promise<void>
}) {
    const [
        title,
        setTitle,
    ] = useState('')

    const [
        description,
        setDescription,
    ] = useState('')

    const [
        category,
        setCategory,
    ] = useState('OTHER')

    const [
        file,
        setFile,
    ] = useState<File | null>(
        null,
    )

    const upload =
        useMutation({
            mutationFn: () =>
                clientPortalAdminApi.uploadDocument(
                    clientId,
                    {
                        title,
                        description,
                        category,
                        file: file!,
                    },
                ),
            onSuccess:
                onUploaded,
        })

    return (
        <Dialog
            title="Share Client Document"
            onClose={onClose}
        >
            <div className="space-y-4">
                <Input
                    label="Title"
                    value={title}
                    onChange={setTitle}
                />

                <Input
                    label="Description"
                    value={description}
                    onChange={setDescription}
                />

                <label className="block">
                    <span className="mb-1 block text-sm font-medium text-gray-700">
                        Category
                    </span>
                    <select
                        value={category}
                        onChange={(event) =>
                            setCategory(
                                event.target.value,
                            )
                        }
                        className="h-11 w-full rounded-lg border border-gray-300 px-3 text-sm"
                    >
                        <option value="CONTRACT">
                            Contract
                        </option>
                        <option value="CERTIFICATE">
                            Certificate
                        </option>
                        <option value="REPORT">
                            Report
                        </option>
                        <option value="SOP">
                            SOP
                        </option>
                        <option value="OTHER">
                            Other
                        </option>
                    </select>
                </label>

                <input
                    type="file"
                    onChange={(event) =>
                        setFile(
                            event.target
                                .files?.[0] ??
                            null,
                        )
                    }
                />

                <button
                    type="button"
                    onClick={() =>
                        upload.mutate()
                    }
                    disabled={
                        !title ||
                        !file ||
                        upload.isPending
                    }
                    className="w-full rounded-lg bg-gray-950 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50"
                >
                    Upload Document
                </button>
            </div>
        </Dialog>
    )
}

function PermissionPicker({
    value,
    onChange,
}: {
    value:
    ClientPortalPermission[]
    onChange:
    (
        value:
            ClientPortalPermission[],
    ) => void
}) {
    return (
        <div>
            <p className="text-sm font-medium text-gray-700">
                Portal permissions
            </p>
            <div className="mt-2 grid gap-2 sm:grid-cols-2">
                {clientPortalPermissions.map(
                    (permission) => (
                        <label
                            key={permission.code}
                            className="flex items-center gap-2 rounded-lg border border-gray-200 px-3 py-2 text-sm"
                        >
                            <input
                                type="checkbox"
                                checked={
                                    value.includes(
                                        permission.code,
                                    )
                                }
                                onChange={(
                                    event,
                                ) =>
                                    onChange(
                                        event.target
                                            .checked
                                            ? [
                                                ...value,
                                                permission.code,
                                            ]
                                            : value.filter(
                                                (item) =>
                                                    item !==
                                                    permission.code,
                                            ),
                                    )
                                }
                            />
                            {permission.label}
                        </label>
                    ),
                )}
            </div>
        </div>
    )
}

function Dialog({
    title,
    onClose,
    children,
}: {
    title: string
    onClose: () => void
    children: React.ReactNode
}) {
    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
            <div className="w-full max-w-xl rounded-2xl bg-white shadow-xl">
                <div className="flex items-center justify-between border-b border-gray-200 px-5 py-4">
                    <h2 className="font-semibold text-gray-950">
                        {title}
                    </h2>
                    <button
                        type="button"
                        onClick={onClose}
                        className="text-sm font-semibold text-gray-500"
                    >
                        Close
                    </button>
                </div>
                <div className="max-h-[75vh] overflow-y-auto p-5">
                    {children}
                </div>
            </div>
        </div>
    )
}

function Input({
    label,
    value,
    onChange,
    type = 'text',
}: {
    label: string
    value: string
    onChange: (value: string) => void
    type?: string
}) {
    return (
        <label className="block">
            <span className="mb-1 block text-sm font-medium text-gray-700">
                {label}
            </span>
            <input
                type={type}
                value={value}
                onChange={(event) =>
                    onChange(
                        event.target.value,
                    )
                }
                className="h-11 w-full rounded-lg border border-gray-300 px-3 text-sm"
            />
        </label>
    )
}
