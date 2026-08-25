import {
    Building07,
    Plus,
} from '@untitledui/icons'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useBranches } from '../hooks/useBranches'

export function BranchesPage() {
    const { hasPermission } =
        useAuth()

    const branchesQuery =
        useBranches()

    const canCreate =
        hasPermission(
            'branch.create',
        )

    const canUpdate =
        hasPermission(
            'branch.update',
        )

    return (
        <section className="mx-auto max-w-6xl">
            <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Branches
                    </h1>

                    <p className="mt-1 text-sm text-gray-600">
                        Manage company branches
                        used to organize clients,
                        sites and employee access.
                    </p>
                </div>

                {canCreate && (
                    <Link
                        to="/branches/new"
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                    >
                        <Plus className="size-4" />

                        Add branch
                    </Link>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Company branches
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Branches configured for
                        this company.
                    </p>
                </div>

                {branchesQuery.isLoading && (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">
                        Loading branches...
                    </div>
                )}

                {branchesQuery.isError && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load branches
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {branchesQuery.error instanceof
                                ApiError
                                ? branchesQuery
                                    .error
                                    .message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!branchesQuery.isLoading &&
                    !branchesQuery.isError &&
                    (branchesQuery.data
                        ?.length ?? 0) === 0 && (
                        <EmptyState
                            canCreate={
                                canCreate
                            }
                        />
                    )}

                {!branchesQuery.isLoading &&
                    !branchesQuery.isError &&
                    (branchesQuery.data
                        ?.length ?? 0) > 0 && (
                        <div className="divide-y divide-gray-200">
                            {branchesQuery.data?.map(
                                (branch) => (
                                    <div
                                        key={
                                            branch.id
                                        }
                                        className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-center sm:justify-between"
                                    >
                                        <div className="flex min-w-0 items-center gap-4">
                                            <div className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-gray-100">
                                                <Building07 className="size-5 text-gray-500" />
                                            </div>

                                            <div className="min-w-0">
                                                <div className="flex flex-wrap items-center gap-2">
                                                    <p className="truncate text-sm font-semibold text-gray-900">
                                                        {
                                                            branch.name
                                                        }
                                                    </p>

                                                    <span className="rounded-full bg-gray-100 px-2 py-1 text-xs font-medium text-gray-600">
                                                        {
                                                            branch.code
                                                        }
                                                    </span>
                                                </div>

                                                <p className="mt-1 text-sm text-gray-500">
                                                    Branch code:{' '}
                                                    {
                                                        branch.code
                                                    }
                                                </p>
                                            </div>
                                        </div>

                                        {canUpdate && (
                                            <Link
                                                to={`/branches/${branch.id}/edit`}
                                                className="shrink-0 text-sm font-semibold text-gray-600 hover:text-gray-900"
                                            >
                                                Edit
                                            </Link>
                                        )}
                                    </div>
                                ),
                            )}
                        </div>
                    )}
            </div>
        </section>
    )
}

function EmptyState({
    canCreate,
}: {
    canCreate: boolean
}) {
    return (
        <div className="px-6 py-16 text-center">
            <div className="mx-auto flex size-12 items-center justify-center rounded-full bg-gray-100">
                <Building07 className="size-6 text-gray-500" />
            </div>

            <p className="mt-4 text-sm font-semibold text-gray-900">
                No branches
            </p>

            <p className="mt-1 text-sm text-gray-500">
                No company branches have
                been configured yet.
            </p>

            {canCreate && (
                <Link
                    to="/branches/new"
                    className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                >
                    <Plus className="size-4" />

                    Add branch
                </Link>
            )}
        </div>
    )
}