import { useMemo, useState } from 'react'
import {
  Building07,
  Plus,
  SearchLg,
} from '@untitledui/icons'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useCompanies } from '../hooks/useCompanies'

export function CompaniesPage() {
  const { hasPermission } = useAuth()
  const [search, setSearch] = useState('')

  const {
    data: companies,
    isLoading,
    isError,
    error,
    refetch,
  } = useCompanies()

  const filteredCompanies = useMemo(() => {
    if (!companies) {
      return []
    }

    const query = search
      .trim()
      .toLowerCase()

    if (!query) {
      return companies
    }

    return companies.filter((company) => {
      return (
        company.name
          .toLowerCase()
          .includes(query) ||
        company.tenantCode
          .toLowerCase()
          .includes(query) ||
        company.slug
          .toLowerCase()
          .includes(query)
      )
    })
  }, [companies, search])

  const canCreate =
    hasPermission(
      'platform.company.create',
    )

  return (
    <section>
      <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-gray-900">
            Companies
          </h1>

          <p className="mt-1 text-sm text-gray-600">
            Manage companies across the
            GuardCommand platform.
          </p>
        </div>

        {canCreate && (
          <Link
            to="/companies/new"
            className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs transition hover:bg-gray-800"
          >
            <Plus className="size-5" />
            New company
          </Link>
        )}
      </div>

      <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
        <div className="flex flex-col gap-4 border-b border-gray-200 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-base font-semibold text-gray-900">
                All companies
              </h2>

              {!isLoading && (
                <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                  {companies?.length ?? 0}
                </span>
              )}
            </div>

            <p className="mt-1 text-sm text-gray-500">
              View and manage platform
              tenants.
            </p>
          </div>

          <div className="relative w-full sm:w-72">
            <SearchLg className="pointer-events-none absolute left-3 top-1/2 size-5 -translate-y-1/2 text-gray-400" />

            <input
              type="search"
              value={search}
              onChange={(event) =>
                setSearch(
                  event.target.value,
                )
              }
              placeholder="Search companies"
              className="h-10 w-full rounded-lg border border-gray-300 bg-white py-2 pl-10 pr-3 text-sm text-gray-900 shadow-xs outline-none transition placeholder:text-gray-500 focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
            />
          </div>
        </div>

        {isLoading && (
          <div className="px-6 py-16 text-center">
            <p className="text-sm text-gray-500">
              Loading companies...
            </p>
          </div>
        )}

        {isError && (
          <div className="px-6 py-16 text-center">
            <p className="text-sm font-medium text-gray-900">
              Unable to load companies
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
              className="mt-4 rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
            >
              Try again
            </button>
          </div>
        )}

        {!isLoading &&
          !isError &&
          companies?.length === 0 && (
            <EmptyState
              canCreate={canCreate}
            />
          )}

        {!isLoading &&
          !isError &&
          companies &&
          companies.length > 0 &&
          filteredCompanies.length ===
            0 && (
            <div className="px-6 py-16 text-center">
              <p className="text-sm font-medium text-gray-900">
                No companies found
              </p>

              <p className="mt-1 text-sm text-gray-500">
                Try another search.
              </p>
            </div>
          )}

        {!isLoading &&
          !isError &&
          filteredCompanies.length >
            0 && (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead>
                  <tr className="border-b border-gray-200 bg-gray-50">
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-600">
                      Company
                    </th>

                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-600">
                      Tenant code
                    </th>

                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-600">
                      Slug
                    </th>

                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-600">
                      Status
                    </th>

                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-600">
                      Created
                    </th>

                    <th className="w-16 px-6 py-3">
                      <span className="sr-only">
                        Actions
                      </span>
                    </th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-gray-200">
                  {filteredCompanies.map(
                    (company) => (
                      <tr
                        key={company.id}
                        className="transition hover:bg-gray-50"
                      >
                        <td className="px-6 py-4">
                          <Link
                            to={`/companies/${company.id}`}
                            className="flex items-center gap-3"
                          >
                            <div className="flex size-10 shrink-0 items-center justify-center rounded-lg border border-gray-200 bg-white shadow-xs">
                              <Building07 className="size-5 text-gray-500" />
                            </div>

                            <div>
                              <div className="text-sm font-medium text-gray-900">
                                {
                                  company.name
                                }
                              </div>

                              <div className="mt-0.5 text-xs text-gray-500">
                                {
                                  company.id
                                }
                              </div>
                            </div>
                          </Link>
                        </td>

                        <td className="px-6 py-4">
                          <span className="font-mono text-sm text-gray-700">
                            {
                              company.tenantCode
                            }
                          </span>
                        </td>

                        <td className="px-6 py-4 text-sm text-gray-600">
                          {company.slug}
                        </td>

                        <td className="px-6 py-4">
                          <StatusBadge
                            status={
                              company.status
                            }
                          />
                        </td>

                        <td className="whitespace-nowrap px-6 py-4 text-sm text-gray-600">
                          {formatDate(
                            company.createdAt,
                          )}
                        </td>

                        <td className="px-6 py-4 text-right">
                          <Link
                            to={`/companies/${company.id}`}
                            className="text-sm font-semibold text-gray-600 hover:text-gray-900"
                          >
                            View
                          </Link>
                        </td>
                      </tr>
                    ),
                  )}
                </tbody>
              </table>
            </div>
          )}
      </div>
    </section>
  )
}

function StatusBadge({
  status,
}: {
  status: string
}) {
  const active = status === 'ACTIVE'

  return (
    <span
      className={[
        'inline-flex items-center gap-1.5 rounded-full px-2 py-1 text-xs font-medium',
        active
          ? 'bg-green-50 text-green-700'
          : 'bg-gray-100 text-gray-600',
      ].join(' ')}
    >
      <span
        className={[
          'size-1.5 rounded-full',
          active
            ? 'bg-green-500'
            : 'bg-gray-400',
        ].join(' ')}
      />

      {active ? 'Active' : 'Inactive'}
    </span>
  )
}

function EmptyState({
  canCreate,
}: {
  canCreate: boolean
}) {
  return (
    <div className="px-6 py-16 text-center">
      <div className="mx-auto flex size-12 items-center justify-center rounded-lg border border-gray-200 bg-white shadow-xs">
        <Building07 className="size-6 text-gray-500" />
      </div>

      <h3 className="mt-4 text-sm font-semibold text-gray-900">
        No companies yet
      </h3>

      <p className="mx-auto mt-1 max-w-sm text-sm text-gray-500">
        Create your first company to start
        managing a tenant in GuardCommand.
      </p>

      {canCreate && (
        <Link
          to="/companies/new"
          className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
        >
          <Plus className="size-5" />
          New company
        </Link>
      )}
    </div>
  )
}

function formatDate(
  value: string,
): string {
  return new Intl.DateTimeFormat(
    undefined,
    {
      dateStyle: 'medium',
    },
  ).format(new Date(value))
}