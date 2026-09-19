import {
    ArrowLeft,
    Edit03,
    User01,
} from '@untitledui/icons'
import {
    Link,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { EmployeeAvailabilitySummary } from '../components/EmployeeAvailabilitySummary'
import { useAuth } from '../../auth/hooks/useAuth'
import { useBranches } from '../../branches/hooks/useBranches'
import { useEmployee } from '../hooks/useEmployee'
import { useEmployeeBranchAccess } from '../hooks/useEmployeeBranchAccess'
import { useEmployeeRoles } from '../hooks/useEmployeeRoles' 
import { EmployeePayrollHistoryPanel } from '@/payroll/core/components/EmployeePayrollHistoryPanel'

export function EmployeeDetailPage() {
    const { employeeId = '' } = useParams()
    const { hasPermission } = useAuth()

    const employeeQuery =
        useEmployee(employeeId)

    const employeeRolesQuery =
        useEmployeeRoles(employeeId)

    const branchesQuery =
        useBranches()

    const branchAccessQuery =
        useEmployeeBranchAccess(employeeId)

    const canUpdate =
        hasPermission('employee.update')

    const canManageRoles =
        hasPermission(
            'employee.roles.manage',
        )

    const canEdit =
        canUpdate || canManageRoles

    if (
        employeeQuery.isLoading ||
        employeeRolesQuery.isLoading ||
        branchesQuery.isLoading ||
        branchAccessQuery.isLoading
    ) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading employee...
            </div>
        )
    }

    if (
        employeeQuery.isError ||
        !employeeQuery.data
    ) {
        const error =
            employeeQuery.error

        return (
            <section className="mx-auto max-w-4xl">
                <Link
                    to="/employees"
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Employees
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load employee
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {error instanceof ApiError
                            ? error.message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const employee =
        employeeQuery.data

    const roles =
        employeeRolesQuery.data?.roles ?? []

    const branchIds =
        new Set(
            branchAccessQuery.data?.branchIds ?? [],
        )

    const branches =
        (branchesQuery.data ?? [])
            .filter((branch) =>
                branchIds.has(branch.id),
            )

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to="/employees"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Employees
            </Link>

            <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex items-start gap-4">
                    <div className="flex size-12 shrink-0 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                        <User01 className="size-6 text-gray-600" />
                    </div>

                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <h1 className="text-2xl font-semibold text-gray-900">
                                {employee.firstName}{' '}
                                {employee.lastName}
                            </h1>

                            <StatusBadge
                                status={employee.status}
                            />
                        </div>

                        <p className="mt-1 font-mono text-sm text-gray-500">
                            {employee.employeeNumber}
                        </p>
                    </div>
                </div>

                {canEdit && (
                    <Link
                        to={`/employees/${employee.id}/edit`}
                        className="inline-flex h-10 items-center justify-center gap-2 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        <Edit03 className="size-4" />
                        Edit employee
                    </Link>
                )}
            </div>

            {/* Employee information */}
            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Employee information
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Basic employee details.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Employee number"
                        value={
                            employee.employeeNumber
                        }
                    />

                    <InfoItem
                        label="Status"
                        value={formatStatus(
                            employee.status,
                        )}
                    />

                    <InfoItem
                        label="First name"
                        value={employee.firstName}
                    />

                    <InfoItem
                        label="Last name"
                        value={employee.lastName}
                    />

                    <InfoItem
                        label="Email"
                        value={
                            employee.email ?? '—'
                        }
                    />

                    <InfoItem
                        label="Phone"
                        value={
                            employee.phone ?? '—'
                        }
                    />

                    <InfoItem
                        label="Login access"
                        value={formatStatus(
                            employee.accessStatus,
                        )}
                    />
                </div>
            </div>

            {/* Compensation */}
            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Compensation
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Pay type and compensation
                        details.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Pay type"
                        value={
                            employee.payType
                                ? formatStatus(
                                      employee.payType,
                                  )
                                : 'Not configured'
                        }
                    />

                    {employee.payType ===
                        'HOURLY' && (
                        <InfoItem
                            label="Hourly rate"
                            value={
                                employee.hourlyRate
                                    ? formatCurrency(
                                          employee.hourlyRate,
                                      )
                                    : '—'
                            }
                        />
                    )}

                    {employee.payType ===
                        'SALARY' && (
                        <>
                            <InfoItem
                                label="Salary amount"
                                value={
                                    employee.salaryAmount
                                        ? formatCurrency(
                                              employee.salaryAmount,
                                          )
                                        : '—'
                                }
                            />

                            <InfoItem
                                label="Pay frequency"
                                value={
                                    employee.payFrequency
                                        ? formatPayFrequency(
                                              employee.payFrequency,
                                          )
                                        : '—'
                                }
                            />
                        </>
                    )}
                </div>

                {(hasPermission('payroll.rate.view') || hasPermission('compliance.credential.view') || hasPermission('training.view')) && (
                    <div className="flex flex-wrap gap-2 border-t border-gray-200 px-6 py-4">
                        {hasPermission('payroll.rate.view') && (
                            <Link
                                to={`/employees/${employee.id}/pay-rates`}
                                className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                            >
                                Pay Rate History
                            </Link>
                        )}
                        {hasPermission('compliance.credential.view') && (
                            <Link
                                to={`/employees/${employee.id}/credentials`}
                                className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                            >
                                Credentials
                            </Link>
                        )}
                        {hasPermission('training.view') && (
                            <Link
                                to={`/employees/${employee.id}/training`}
                                className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                            >
                                Training
                            </Link>
                        )}
                    </div>
                )}
            </div>

            {(hasPermission('hr.dashboard.view') || hasPermission('hr.documents.view') || hasPermission('hr.emergency_contacts.view') || hasPermission('hr.employment_history.view') || hasPermission('hr.notes.view') || hasPermission('hr.corrective_actions.view')) && (
                <div className="mt-6 rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                    <h2 className="text-base font-semibold text-gray-900">HR Workspace</h2>
                    <p className="mt-1 text-sm text-gray-500">Documents, emergency contacts, employment history, corrective actions, internal notes and employee timeline.</p>
                    <Link to={`/employees/${employee.id}/hr`} className="mt-4 inline-flex rounded-lg border border-gray-300 px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50">Open HR Workspace</Link>
                </div>
            )}

            {hasPermission('payroll.run.view') && (
                <EmployeePayrollHistoryPanel employeeId={employee.id} />
            )}

            {/* Sensitive information */}
            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-base font-semibold text-gray-900">
                        Sensitive information
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Protected employee
                        information.
                    </p>
                </div>

                <div className="grid gap-x-8 gap-y-6 px-6 py-6 sm:grid-cols-2">
                    <InfoItem
                        label="Social Security Number"
                        value={
                            employee.socialSecurityLast4
                                ? `•••-••-${employee.socialSecurityLast4}`
                                : 'Not provided'
                        }
                    />
                </div>
            </div>

            <EmployeeAvailabilitySummary
                employeeId={employee.id}
            />

            {/* Roles */}
            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <div className="flex items-center gap-2">
                        <h2 className="text-base font-semibold text-gray-900">
                            Roles
                        </h2>

                        <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                            {roles.length}
                        </span>
                    </div>

                    <p className="mt-1 text-sm text-gray-500">
                        Roles currently assigned to
                        this employee.
                    </p>
                </div>

                {employeeRolesQuery.isError && (
                    <div className="px-6 py-10">
                        <p className="text-sm font-medium text-red-700">
                            Unable to load employee roles.
                        </p>
                    </div>
                )}

                {!employeeRolesQuery.isError &&
                    roles.length === 0 && (
                        <div className="px-6 py-10">
                            <p className="text-sm font-medium text-gray-900">
                                No roles assigned
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                This employee currently
                                has no assigned roles.
                            </p>
                        </div>
                    )}

                {!employeeRolesQuery.isError &&
                    roles.length > 0 && (
                        <div className="divide-y divide-gray-200">
                            {roles.map((role) => (
                                <div
                                    key={role.id}
                                    className="flex items-center justify-between gap-4 px-6 py-4"
                                >
                                    <div className="min-w-0">
                                        <p className="truncate text-sm font-semibold text-gray-900">
                                            {role.name}
                                        </p>

                                        <p className="mt-1 text-sm text-gray-500">
                                            {role.description ??
                                                'No description'}
                                        </p>
                                    </div>

                                    <StatusBadge
                                        status={role.status}
                                    />
                                </div>
                            ))}
                        </div>
                    )}
            </div>

            {/* Branch access */}
            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="border-b border-gray-200 px-6 py-5">
                    <div className="flex items-center gap-2">
                        <h2 className="text-base font-semibold text-gray-900">
                            Branch access
                        </h2>

                        <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                            {branches.length}
                        </span>
                    </div>

                    <p className="mt-1 text-sm text-gray-500">
                        Branches this employee can access.
                    </p>
                </div>

                {(branchAccessQuery.isError ||
                    branchesQuery.isError) && (
                    <div className="px-6 py-10">
                        <p className="text-sm font-medium text-red-700">
                            Unable to load employee branch access.
                        </p>
                    </div>
                )}

                {!branchAccessQuery.isError &&
                    !branchesQuery.isError &&
                    branches.length === 0 && (
                        <div className="px-6 py-10">
                            <p className="text-sm font-medium text-gray-900">
                                No branch access assigned
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                This employee currently has no assigned branch access.
                            </p>
                        </div>
                    )}

                {!branchAccessQuery.isError &&
                    !branchesQuery.isError &&
                    branches.length > 0 && (
                        <div className="divide-y divide-gray-200">
                            {branches.map((branch) => (
                                <div
                                    key={branch.id}
                                    className="px-6 py-4"
                                >
                                    <p className="text-sm font-semibold text-gray-900">
                                        {branch.code}
                                    </p>

                                    <p className="mt-1 text-sm text-gray-500">
                                        {branch.name}
                                    </p>
                                </div>
                            ))}
                        </div>
                    )}
            </div>
        </section>
    )
}

function InfoItem({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div>
            <p className="text-xs font-medium text-gray-500">
                {label}
            </p>

            <p className="mt-1 text-sm font-medium text-gray-900">
                {value}
            </p>
        </div>
    )
}

function StatusBadge({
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

function formatStatus(
    value: string,
): string {
    return value
        .toLowerCase()
        .replaceAll('_', ' ')
        .replace(/\b\w/g, (letter) =>
            letter.toUpperCase(),
        )
}

function formatPayFrequency(
    value: string,
): string {
    switch (value) {
        case 'DAILY':
            return 'Daily'

        case 'WEEKLY':
            return 'Weekly'

        case 'BIWEEKLY':
            return 'Every two weeks'

        case 'MONTHLY':
            return 'Monthly'

        default:
            return formatStatus(value)
    }
}

function formatCurrency(
    value: string,
): string {
    const amount =
        Number.parseFloat(value)

    if (Number.isNaN(amount)) {
        return value
    }

    return new Intl.NumberFormat(
        'en-US',
        {
            style: 'currency',
            currency: 'USD',
            minimumFractionDigits: 2,
            maximumFractionDigits: 2,
        },
    ).format(amount)
}