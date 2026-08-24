import {
    ArrowLeft,
    Check,
} from '@untitledui/icons'
import {
    useEffect,
    useMemo,
    useState,
    type FormEvent,
} from 'react'
import {
    Link,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { usePermissions } from '../hooks/usePermissions'
import { useRole } from '../hooks/useRole'
import { useRolePermissions } from '../hooks/useRolePermissions'
import { useUpdateRole } from '../hooks/useUpdateRole'
import { useUpdateRolePermissions } from '../hooks/useUpdateRolePermissions'
import type {
    RoleStatus,
} from '../types'

export function RoleDetailPage() {
    const { roleId = '' } =
        useParams()

    const { hasPermission } =
        useAuth()

    const roleQuery =
        useRole(roleId)

    const permissionsQuery =
        usePermissions()

    const rolePermissionsQuery =
        useRolePermissions(roleId)

    const updateRole =
        useUpdateRole()

    const updatePermissions =
        useUpdateRolePermissions()

    const [name, setName] =
        useState('')

    const [description, setDescription] =
        useState('')

    const [status, setStatus] =
        useState<RoleStatus>('ACTIVE')

    const [
        selectedPermissions,
        setSelectedPermissions,
    ] = useState<Set<string>>(
        new Set(),
    )

    useEffect(() => {
        if (!roleQuery.data) {
            return
        }

        setName(roleQuery.data.name)
        setDescription(
            roleQuery.data.description ?? '',
        )
        setStatus(roleQuery.data.status)
    }, [roleQuery.data])

    useEffect(() => {
        if (
            !rolePermissionsQuery.data
        ) {
            return
        }

        setSelectedPermissions(
            new Set(
                rolePermissionsQuery.data.permissions.map(
                    (permission) =>
                        permission.id,
                ),
            ),
        )
    }, [
        rolePermissionsQuery.data,
    ])

    const canUpdateRole =
        hasPermission('role.update')

    const canManagePermissions =
        hasPermission(
            'role.permissions.manage',
        )

    const groupedPermissions =
        useMemo(() => {
            const permissions =
                permissionsQuery.data ?? []

            return permissions.reduce<
                Record<
                    string,
                    typeof permissions
                >
            >((groups, permission) => {
                const module =
                    permission.module

                if (!groups[module]) {
                    groups[module] = []
                }

                groups[module].push(
                    permission,
                )

                return groups
            }, {})
        }, [permissionsQuery.data])

    if (
        roleQuery.isLoading ||
        permissionsQuery.isLoading ||
        rolePermissionsQuery.isLoading
    ) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading role...
            </div>
        )
    }

    if (
        roleQuery.isError ||
        !roleQuery.data
    ) {
        return (
            <div className="py-16 text-center">
                <p className="text-sm font-semibold text-gray-900">
                    Unable to load role
                </p>
            </div>
        )
    }

    const role =
        roleQuery.data

    const roleHasChanges =
        name.trim() !== role.name ||
        description.trim() !==
        (role.description ?? '') ||
        status !== role.status

    const originalPermissionIds =
        new Set(
            rolePermissionsQuery.data
                ?.permissions.map(
                    (permission) =>
                        permission.id,
                ) ?? [],
        )

    const permissionsChanged =
        selectedPermissions.size !==
        originalPermissionIds.size ||
        [...selectedPermissions].some(
            (id) =>
                !originalPermissionIds.has(id),
        )

    async function handleSaveRole(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        await updateRole.mutateAsync({
            roleId,
            request: {
                name: name.trim(),
                description:
                    description.trim() || null,
                status,
            },
        })
    }

    async function handleSavePermissions() {
        await updatePermissions.mutateAsync({
            roleId,
            permissionIds: [
                ...selectedPermissions,
            ],
        })
    }

    function togglePermission(
        permissionId: string,
    ) {
        setSelectedPermissions(
            (current) => {
                const next =
                    new Set(current)

                if (
                    next.has(permissionId)
                ) {
                    next.delete(permissionId)
                } else {
                    next.add(permissionId)
                }

                return next
            },
        )
    }

    const roleError =
        updateRole.error instanceof ApiError
            ? updateRole.error
            : null

    const permissionError =
        updatePermissions.error instanceof ApiError
            ? updatePermissions.error
            : null

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to="/roles"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Roles
            </Link>

            <div className="mb-8">
                <div className="flex flex-wrap items-center gap-3">
                    <h1 className="text-2xl font-semibold text-gray-900">
                        {role.name}
                    </h1>

                    <span className="rounded-full bg-gray-100 px-2 py-1 text-xs font-medium text-gray-600">
                        {role.scope}
                    </span>
                </div>

                <p className="mt-1 text-sm text-gray-600">
                    Manage role details and permissions.
                </p>
            </div>

            <form
                onSubmit={handleSaveRole}
            >
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            General
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Configure the role name,
                            description and status.
                        </p>
                    </div>

                    <div className="space-y-6 px-6 py-6">
                        {updateRole.isError && (
                            <ErrorAlert
                                message={
                                    roleError?.message ??
                                    'Unable to update role.'
                                }
                            />
                        )}

                        <div>
                            <label className="mb-1.5 block text-sm font-semibold text-gray-700">
                                Name
                            </label>

                            <input
                                value={name}
                                onChange={(event) =>
                                    setName(
                                        event.target.value,
                                    )
                                }
                                disabled={!canUpdateRole}
                                className={inputClasses}
                            />
                        </div>

                        <div>
                            <label className="mb-1.5 block text-sm font-semibold text-gray-700">
                                Description
                            </label>

                            <textarea
                                value={description}
                                onChange={(event) =>
                                    setDescription(
                                        event.target.value,
                                    )
                                }
                                disabled={!canUpdateRole}
                                rows={3}
                                className={`${inputClasses} h-auto py-3`}
                            />
                        </div>

                        <div>
                            <label className="mb-1.5 block text-sm font-semibold text-gray-700">
                                Status
                            </label>

                            <select
                                value={status}
                                onChange={(event) =>
                                    setStatus(
                                        event.target
                                            .value as RoleStatus,
                                    )
                                }
                                disabled={!canUpdateRole}
                                className={inputClasses}
                            >
                                <option value="ACTIVE">
                                    Active
                                </option>

                                <option value="INACTIVE">
                                    Inactive
                                </option>
                            </select>
                        </div>
                    </div>

                    {canUpdateRole && (
                        <div className="flex justify-end border-t border-gray-200 bg-gray-50 px-6 py-4">
                            <button
                                type="submit"
                                disabled={
                                    updateRole.isPending ||
                                    !roleHasChanges ||
                                    !name.trim()
                                }
                                className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white disabled:opacity-50"
                            >
                                {updateRole.isPending
                                    ? 'Saving...'
                                    : 'Save changes'}
                            </button>
                        </div>
                    )}
                </div>
            </form>

            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-6 py-5">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Permissions
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Select what users with this
                            role can access.
                        </p>
                    </div>

                    <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                        {selectedPermissions.size}{' '}
                        selected
                    </span>
                </div>

                {updatePermissions.isError && (
                    <div className="px-6 pt-5">
                        <ErrorAlert
                            message={
                                permissionError?.message ??
                                'Unable to update permissions.'
                            }
                        />
                    </div>
                )}

                <div className="divide-y divide-gray-200">
                    {Object.entries(
                        groupedPermissions,
                    ).map(
                        ([
                            module,
                            permissions,
                        ]) => (
                            <div
                                key={module}
                                className="px-6 py-5"
                            >
                                <h3 className="mb-4 text-sm font-semibold capitalize text-gray-900">
                                    {module}
                                </h3>

                                <div className="grid gap-3 md:grid-cols-2">
                                    {permissions.map(
                                        (permission) => {
                                            const selected =
                                                selectedPermissions.has(
                                                    permission.id,
                                                )

                                            return (
                                                <button
                                                    key={
                                                        permission.id
                                                    }
                                                    type="button"
                                                    disabled={
                                                        !canManagePermissions
                                                    }
                                                    onClick={() =>
                                                        togglePermission(
                                                            permission.id,
                                                        )
                                                    }
                                                    className={[
                                                        'flex items-start gap-3 rounded-lg border p-4 text-left transition',
                                                        selected
                                                            ? 'border-gray-400 bg-gray-50'
                                                            : 'border-gray-200 bg-white hover:bg-gray-50',
                                                        !canManagePermissions
                                                            ? 'cursor-default'
                                                            : '',
                                                    ].join(' ')}
                                                >
                                                    <div
                                                        className={[
                                                            'mt-0.5 flex size-5 shrink-0 items-center justify-center rounded border',
                                                            selected
                                                                ? 'border-gray-900 bg-gray-900 text-white'
                                                                : 'border-gray-300 bg-white',
                                                        ].join(' ')}
                                                    >
                                                        {selected && (
                                                            <Check className="size-3.5" />
                                                        )}
                                                    </div>

                                                    <div>
                                                        <p className="text-sm font-semibold text-gray-900">
                                                            {
                                                                permission.name
                                                            }
                                                        </p>

                                                        <p className="mt-1 text-xs text-gray-500">
                                                            {
                                                                permission.description
                                                            }
                                                        </p>

                                                        <code className="mt-2 block text-xs text-gray-400">
                                                            {
                                                                permission.code
                                                            }
                                                        </code>
                                                    </div>
                                                </button>
                                            )
                                        },
                                    )}
                                </div>
                            </div>
                        ),
                    )}
                </div>

                {canManagePermissions && (
                    <div className="flex justify-end border-t border-gray-200 bg-gray-50 px-6 py-4">
                        <button
                            type="button"
                            onClick={() =>
                                void handleSavePermissions()
                            }
                            disabled={
                                updatePermissions.isPending ||
                                !permissionsChanged
                            }
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white disabled:opacity-50"
                        >
                            {updatePermissions.isPending
                                ? 'Saving...'
                                : 'Save permissions'}
                        </button>
                    </div>
                )}
            </div>
        </section>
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

const inputClasses = [
    'h-10 w-full rounded-lg',
    'border border-gray-300',
    'bg-white px-3',
    'text-sm text-gray-900',
    'shadow-xs outline-none',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
    'disabled:cursor-not-allowed',
    'disabled:bg-gray-50',
    'disabled:text-gray-500',
].join(' ')