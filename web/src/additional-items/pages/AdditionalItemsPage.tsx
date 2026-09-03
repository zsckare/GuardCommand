import { File06, Plus } from '@untitledui/icons'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth' 
import { useAdditionalItems } from '../api/useAdditionalItems'

export function AdditionalItemsPage() {
    const { hasPermission } = useAuth()
    const itemsQuery = useAdditionalItems()

    const canCreate = hasPermission('additionalitem.create')
    const canUpdate = hasPermission('additionalitem.update')

    return (
        <section className="mx-auto max-w-6xl">
            <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Additional Items
                    </h1>
                    <p className="mt-1 text-sm text-gray-600">
                        Manage reusable billable items that can be added to contract versions.
                    </p>
                </div>

                {canCreate && (
                    <Link
                        to="/additional-items/new"
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                    >
                        <Plus className="size-4" />
                        Add item
                    </Link>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Catalog
                    </h2>
                    <p className="mt-1 text-sm text-gray-500">
                        Item names and descriptions are copied into each contract version as a snapshot.
                    </p>
                </div>

                {itemsQuery.isLoading && (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">
                        Loading Additional Items...
                    </div>
                )}

                {itemsQuery.isError && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load Additional Items
                        </p>
                        <p className="mt-1 text-sm text-gray-500">
                            {itemsQuery.error instanceof ApiError
                                ? itemsQuery.error.message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!itemsQuery.isLoading &&
                    !itemsQuery.isError &&
                    (itemsQuery.data?.length ?? 0) === 0 && (
                        <div className="px-6 py-16 text-center">
                            <div className="mx-auto flex size-12 items-center justify-center rounded-full bg-gray-100">
                                <File06 className="size-6 text-gray-500" />
                            </div>
                            <p className="mt-4 text-sm font-semibold text-gray-900">
                                No Additional Items
                            </p>
                            <p className="mt-1 text-sm text-gray-500">
                                Create the first catalog item to make it available in contracts.
                            </p>
                            {canCreate && (
                                <Link
                                    to="/additional-items/new"
                                    className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                                >
                                    <Plus className="size-4" />
                                    Add item
                                </Link>
                            )}
                        </div>
                    )}

                {!itemsQuery.isLoading &&
                    !itemsQuery.isError &&
                    (itemsQuery.data?.length ?? 0) > 0 && (
                        <div className="divide-y divide-gray-200">
                            {itemsQuery.data?.map((item) => (
                                <div
                                    key={item.id}
                                    className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-center sm:justify-between"
                                >
                                    <div className="min-w-0">
                                        <p className="truncate text-sm font-semibold text-gray-900">
                                            {item.name}
                                        </p>
                                        <p className="mt-1 text-sm text-gray-500">
                                            {item.description || 'No description'}
                                        </p>
                                    </div>

                                    {canUpdate && (
                                        <Link
                                            to={`/additional-items/${item.id}/edit`}
                                            className="shrink-0 text-sm font-semibold text-gray-600 hover:text-gray-900"
                                        >
                                            Edit
                                        </Link>
                                    )}
                                </div>
                            ))}
                        </div>
                    )}
            </div>
        </section>
    )
}
