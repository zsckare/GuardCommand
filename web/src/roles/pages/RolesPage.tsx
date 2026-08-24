import {
    Plus,
    SearchLg,
    Users01,
} from '@untitledui/icons'
import {
    useMemo,
    useState,
} from 'react'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useRoles } from '../hooks/useRoles'

export function RolesPage() {
    const { hasPermission } = useAuth()

    const {
        data: roles = [],
        isLoading,
        isError,
        error,
        refetch,
    } = useRoles()

    const [search, setSearch] = useState('')

    const canCreate =
        hasPermission('role.create')

    const filteredRoles =
        useMemo(() => {
            const query =
                search.trim().toLowerCase()

            if (!query) {
                return roles
            }

            return roles.filter((role) => {
                return (
                    role.name
                        .toLowerCase()
                        .includes(query) ||
                    role.description
                        ?.toLowerCase()
                        .includes(query)
                )
            })
        }, [roles, search])

    return (
        <section>
            <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Roles
                    </h1>

                    <p className="mt-1 text-sm text-gray-600">
                        Manage roles and access within your company.
                    </p>
                </div>

                {canCreate && (
                    <Link
                        to="/roles/new"
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs transition hover:bg-gray-800"
                    >
                        <Plus className="size-5" />
                        New role
                    </Link>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <div className="flex items-center gap-2">
                            <h2 className="text-base font-semibold text-gray-900">
                                All roles
                            </h2>

                            {!isLoading && (
                                <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                                    {roles.length}
                                </span>
                            )}
                        </div>

                        <p className="mt-1 text-sm text-gray-500">
                            Roles determine what employees can access.
                        </p>
                    </div>

                    <div className="relative w-full sm:w-80">
                        <SearchLg className="pointer-events-none absolute left-3 top-1/2 size-5 -translate-y-1/2 text-gray-400" />

                        <input
                            type="search"
                            value={search}
                            onChange={(event) =>
                                setSearch(
                                    event.target.value,
                                )
                            }
                            placeholder="Search roles"
                            className="h-10 w-full rounded-lg border border-gray-300 bg-white py-2 pl-10 pr-3 text-sm text-gray-900 shadow-xs outline-none placeholder:text-gray-500 focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                        />
                    </div>
                </div>

                {isLoading && (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">
                        Loading roles...
                    </div>
                )}

                {isError && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load roles
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {error instanceof ApiError
                                ? error.message
                                : 'An unexpected error occurred.'}
                        </p>

                        <button
                            type="button"
                            onClick={() =>
                                void refetch()
                            }
                            className="mt-5 inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                        >
                            Try again
                        </button>
                    </div>
                )}

                {!isLoading &&
                    !isError &&
                    roles.length === 0 && (
                        <div className="px-6 py-16 text-center">
                            <div className="mx-auto flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                                <Users01 className="size-6 text-gray-500" />
                            </div>

                            <h3 className="mt-4 text-sm font-semibold text-gray-900">
                                No roles yet
                            </h3>

                            <p className="mx-auto mt-1 max-w-sm text-sm text-gray-500">
                                Create a role to start assigning permissions to employees.
                            </p>
                        </div>
                    )}

                {!isLoading &&
                    !isError &&
                    roles.length > 0 &&
                    filteredRoles.length === 0 && (
                        <div className="px-6 py-16 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                No roles found
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Try another search.
                            </p>
                        </div>
                    )}

                {!isLoading &&
                    !isError &&
                    filteredRoles.length > 0 && (
                        <div className="divide-y divide-gray-200">
                            {filteredRoles.map(
                                (role) => (
                                    <Link
                                        key={role.id}
                                        to={`/roles/${role.id}`}
                                        className="flex items-center gap-4 px-6 py-5 transition hover:bg-gray-50"
                                    >
                                        <div className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-gray-100">
                                            <Users01 className="size-5 text-gray-600" />
                                        </div>

                                        <div className="min-w-0 flex-1">
                                            <div className="flex items-center gap-2">
                                                <p className="truncate text-sm font-semibold text-gray-900">
                                                    {role.name}
                                                </p>

                                                <RoleStatusBadge
                                                    status={
                                                        role.status
                                                    }
                                                />
                                            </div>

                                            <p className="mt-1 truncate text-sm text-gray-500">
                                                {role.description ??
                                                    'No description'}
                                            </p>
                                        </div>

                                        <div className="hidden text-right sm:block">
                                            <p className="text-xs font-medium text-gray-500">
                                                {role.scope}
                                            </p>
                                        </div>
                                    </Link>
                                ),
                            )}
                        </div>
                    )}
            </div>
        </section>
    )
}

function RoleStatusBadge({
    status,
}: {
    status: string
}) {
    const active =
        status === 'ACTIVE'

    return (
        <span
            className={[
                'inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium',
                active
                    ? 'bg-green-50 text-green-700'
                    : 'bg-gray-100 text-gray-600',
            ].join(' ')}
        >
            {active ? 'Active' : 'Inactive'}
        </span>
    )
}