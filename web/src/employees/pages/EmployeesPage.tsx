import { SearchLg, UserPlus01 } from '@untitledui/icons'
import {
    useMemo,
    useState,
    type ReactNode,
} from 'react'
import { Link } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useEmployees } from '../hooks/useEmployees'

export function EmployeesPage() {
    const { hasPermission } = useAuth()

    const {
        data: employees = [],
        isLoading,
        isError,
        error,
        refetch,
    } = useEmployees()

    const [search, setSearch] = useState('')

    const canCreate =
        hasPermission('employee.create')

    const filteredEmployees =
        useMemo(() => {
            const query =
                search.trim().toLowerCase()

            if (!query) {
                return employees
            }

            return employees.filter(
                (employee) => {
                    const fullName =
                        `${employee.firstName} ${employee.lastName}`
                            .toLowerCase()

                    return (
                        fullName.includes(query) ||
                        employee.employeeNumber
                            .toLowerCase()
                            .includes(query) ||
                        employee.email
                            ?.toLowerCase()
                            .includes(query) ||
                        employee.phone
                            ?.toLowerCase()
                            .includes(query)
                    )
                },
            )
        }, [employees, search])

    return (
        <section>
            <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Employees
                    </h1>

                    <p className="mt-1 text-sm text-gray-600">
                        Manage employees in your company.
                    </p>
                </div>

                {canCreate && (
                    <Link
                        to="/employees/new"
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs transition hover:bg-gray-800"
                    >
                        <UserPlus01 className="size-5" />
                        Add employee
                    </Link>
                )}
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <div className="flex items-center gap-2">
                            <h2 className="text-base font-semibold text-gray-900">
                                All employees
                            </h2>

                            {!isLoading && (
                                <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                                    {employees.length}
                                </span>
                            )}
                        </div>

                        <p className="mt-1 text-sm text-gray-500">
                            View and manage your company workforce.
                        </p>
                    </div>

                    <div className="relative w-full sm:w-80">
                        <SearchLg className="pointer-events-none absolute left-3 top-1/2 size-5 -translate-y-1/2 text-gray-400" />

                        <input
                            type="search"
                            value={search}
                            onChange={(event) =>
                                setSearch(event.target.value)
                            }
                            placeholder="Search employees"
                            className="h-10 w-full rounded-lg border border-gray-300 bg-white py-2 pl-10 pr-3 text-sm text-gray-900 shadow-xs outline-none transition placeholder:text-gray-500 focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
                        />
                    </div>
                </div>

                {isLoading && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm text-gray-500">
                            Loading employees...
                        </p>
                    </div>
                )}

                {isError && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load employees
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {error instanceof ApiError
                                ? error.message
                                : 'An unexpected error occurred.'}
                        </p>

                        {error instanceof ApiError &&
                            error.requestId && (
                                <p className="mt-2 text-xs text-gray-400">
                                    Request ID: {error.requestId}
                                </p>
                            )}

                        <button
                            type="button"
                            onClick={() =>
                                void refetch()
                            }
                            className="mt-5 inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                        >
                            Try again
                        </button>
                    </div>
                )}

                {!isLoading &&
                    !isError &&
                    employees.length === 0 && (
                        <EmptyState
                            canCreate={canCreate}
                        />
                    )}

                {!isLoading &&
                    !isError &&
                    employees.length > 0 &&
                    filteredEmployees.length === 0 && (
                        <div className="px-6 py-16 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                No employees found
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Try another search.
                            </p>
                        </div>
                    )}

                {!isLoading &&
                    !isError &&
                    filteredEmployees.length > 0 && (
                        <div className="overflow-x-auto">
                            <table className="w-full">
                                <thead>
                                    <tr className="border-b border-gray-200 bg-gray-50">
                                        <TableHeader>
                                            Employee
                                        </TableHeader>

                                        <TableHeader>
                                            Employee #
                                        </TableHeader>

                                        <TableHeader>
                                            Email
                                        </TableHeader>

                                        <TableHeader>
                                            Phone
                                        </TableHeader>

                                        <TableHeader>
                                            Status
                                        </TableHeader>

                                        <TableHeader>
                                            Access
                                        </TableHeader>

                                        <th className="w-20 px-6 py-3">
                                            <span className="sr-only">
                                                Actions
                                            </span>
                                        </th>
                                    </tr>
                                </thead>

                                <tbody className="divide-y divide-gray-200">
                                    {filteredEmployees.map(
                                        (employee) => (
                                            <tr
                                                key={employee.id}
                                                className="transition hover:bg-gray-50"
                                            >
                                                <TableCell>
                                                    <Link
                                                        to={`/employees/${employee.id}`}
                                                        className="flex items-center gap-3"
                                                    >
                                                        <EmployeeAvatar
                                                            firstName={
                                                                employee.firstName
                                                            }
                                                            lastName={
                                                                employee.lastName
                                                            }
                                                        />

                                                        <div className="min-w-0">
                                                            <p className="truncate text-sm font-semibold text-gray-900">
                                                                {
                                                                    employee.firstName
                                                                }{' '}
                                                                {
                                                                    employee.lastName
                                                                }
                                                            </p>

                                                            <p className="mt-0.5 truncate text-xs text-gray-500">
                                                                {employee.id}
                                                            </p>
                                                        </div>
                                                    </Link>
                                                </TableCell>

                                                <TableCell>
                                                    <span className="font-mono text-sm text-gray-700">
                                                        {
                                                            employee.employeeNumber
                                                        }
                                                    </span>
                                                </TableCell>

                                                <TableCell>
                                                    {employee.email ?? '—'}
                                                </TableCell>

                                                <TableCell>
                                                    {employee.phone ?? '—'}
                                                </TableCell>

                                                <TableCell>
                                                    <EmployeeStatusBadge
                                                        status={
                                                            employee.status
                                                        }
                                                    />
                                                </TableCell>

                                                <TableCell>
                                                    <AccessStatusBadge
                                                        status={
                                                            employee.accessStatus
                                                        }
                                                    />
                                                </TableCell>

                                                <TableCell>
                                                    <Link
                                                        to={`/employees/${employee.id}`}
                                                        className="text-sm font-semibold text-gray-600 hover:text-gray-900"
                                                    >
                                                        View
                                                    </Link>
                                                </TableCell>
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

function EmptyState({
    canCreate,
}: {
    canCreate: boolean
}) {
    return (
        <div className="px-6 py-16 text-center">
            <div className="mx-auto flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                <UserPlus01 className="size-6 text-gray-500" />
            </div>

            <h3 className="mt-4 text-sm font-semibold text-gray-900">
                No employees yet
            </h3>

            <p className="mx-auto mt-1 max-w-sm text-sm text-gray-500">
                Add your first employee to start building
                your company workforce.
            </p>

            {canCreate && (
                <Link
                    to="/employees/new"
                    className="mt-5 inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                >
                    <UserPlus01 className="size-5" />
                    Add employee
                </Link>
            )}
        </div>
    )
}

function EmployeeAvatar({
    firstName,
    lastName,
}: {
    firstName: string
    lastName: string
}) {
    const initials =
        `${firstName.charAt(0)}${lastName.charAt(0)}`
            .toUpperCase()

    return (
        <div className="flex size-10 shrink-0 items-center justify-center rounded-full bg-gray-100 text-sm font-semibold text-gray-700">
            {initials}
        </div>
    )
}

function EmployeeStatusBadge({
    status,
}: {
    status: string
}) {
    const active =
        status === 'ACTIVE'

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

            {formatStatus(status)}
        </span>
    )
}

function AccessStatusBadge({
    status,
}: {
    status: string
}) {
    const active =
        status === 'ACTIVE'

    return (
        <span
            className={[
                'inline-flex items-center rounded-full px-2 py-1 text-xs font-medium',
                active
                    ? 'bg-blue-50 text-blue-700'
                    : 'bg-gray-100 text-gray-600',
            ].join(' ')}
        >
            {formatStatus(status)}
        </span>
    )
}

function TableHeader({
    children,
}: {
    children: ReactNode
}) {
    return (
        <th className="px-6 py-3 text-left text-xs font-medium text-gray-600">
            {children}
        </th>
    )
}

function TableCell({
    children,
}: {
    children: ReactNode
}) {
    return (
        <td className="whitespace-nowrap px-6 py-4 text-sm text-gray-600">
            {children}
        </td>
    )
}

function formatStatus(
    status: string,
): string {
    return status
        .toLowerCase()
        .replaceAll('_', ' ')
        .replace(/\b\w/g, (letter) =>
            letter.toUpperCase(),
        )
}