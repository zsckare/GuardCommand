import {
    ArrowLeft,
    Check,
    UserEdit,
} from '@untitledui/icons'
import {
    useEffect,
    useState,
    type FormEvent,
} from 'react'
import {
    Link,
    Navigate,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useRoles } from '../../roles/hooks/useRoles'
import { useEmployee } from '../hooks/useEmployee'
import { useEmployeeRoles } from '../hooks/useEmployeeRoles' 
import { useUpdateEmployeeRoles } from '../hooks/useUpdateEmployeeRoles'
import type {
    EmployeeStatus,
} from '../types'
import { useUpdateEmployee } from '../hooks/useUpdateEmployee'

export function EditEmployeePage() {
    const { employeeId = '' } = useParams()
    const { hasPermission } = useAuth()

    const employeeQuery =
        useEmployee(employeeId)

    const employeeRolesQuery =
        useEmployeeRoles(employeeId)

    const rolesQuery =
        useRoles()

    const updateEmployee =
        useUpdateEmployee()

    const updateRoles =
        useUpdateEmployeeRoles()

    const canUpdate =
        hasPermission('employee.update')

    const canManageRoles =
        hasPermission(
            'employee.roles.manage',
        )

    const [employeeNumber, setEmployeeNumber] =
        useState('')

    const [firstName, setFirstName] =
        useState('')

    const [lastName, setLastName] =
        useState('')

    const [email, setEmail] =
        useState('')

    const [phone, setPhone] =
        useState('')

    const [status, setStatus] =
        useState<EmployeeStatus>('ACTIVE')

    const [
        selectedRoles,
        setSelectedRoles,
    ] = useState<Set<string>>(
        new Set(),
    )

    useEffect(() => {
        const employee =
            employeeQuery.data

        if (!employee) {
            return
        }

        setEmployeeNumber(
            employee.employeeNumber,
        )
        setFirstName(employee.firstName)
        setLastName(employee.lastName)
        setEmail(employee.email ?? '')
        setPhone(employee.phone ?? '')
        setStatus(
            employee.status as EmployeeStatus,
        )
    }, [employeeQuery.data])

    useEffect(() => {
        const roles =
            employeeRolesQuery.data?.roles

        if (!roles) {
            return
        }

        setSelectedRoles(
            new Set(
                roles.map((role) => role.id),
            ),
        )
    }, [employeeRolesQuery.data])

    if (!canUpdate && !canManageRoles) {
        return (
            <Navigate
                to="/forbidden"
                replace
            />
        )
    }

    if (
        employeeQuery.isLoading ||
        employeeRolesQuery.isLoading ||
        rolesQuery.isLoading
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
                </div>
            </section>
        )
    }

    const employee =
        employeeQuery.data

    const tenantRoles =
        (rolesQuery.data ?? [])
            .filter(
                (role) =>
                    role.scope === 'TENANT',
            )

    const originalRoleIds =
        new Set(
            employeeRolesQuery.data?.roles.map(
                (role) => role.id,
            ) ?? [],
        )

    const employeeHasChanges =
        employeeNumber.trim() !==
        employee.employeeNumber ||
        firstName.trim() !==
        employee.firstName ||
        lastName.trim() !==
        employee.lastName ||
        email.trim() !==
        (employee.email ?? '') ||
        phone.trim() !==
        (employee.phone ?? '') ||
        status !== employee.status

    const rolesChanged =
        selectedRoles.size !==
        originalRoleIds.size ||
        [...selectedRoles].some(
            (roleId) =>
                !originalRoleIds.has(roleId),
        )

    async function handleSaveEmployee(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        if (!canUpdate) {
            return
        }

        await updateEmployee.mutateAsync({
            employeeId,
            request: {
                employeeNumber:
                    employeeNumber.trim(),
                firstName:
                    firstName.trim(),
                lastName:
                    lastName.trim(),
                email:
                    email.trim() || null,
                phone:
                    phone.trim() || null,
                status,
            },
        })
    }

    async function handleSaveRoles() {
        if (!canManageRoles) {
            return
        }

        await updateRoles.mutateAsync({
            employeeId,
            roleIds: [
                ...selectedRoles,
            ],
        })
    }

    function toggleRole(
        roleId: string,
    ) {
        if (!canManageRoles) {
            return
        }

        setSelectedRoles(
            (current) => {
                const next =
                    new Set(current)

                if (next.has(roleId)) {
                    next.delete(roleId)
                } else {
                    next.add(roleId)
                }

                return next
            },
        )
    }

    function resetEmployeeFields() {
        setEmployeeNumber(
            employee.employeeNumber,
        )
        setFirstName(employee.firstName)
        setLastName(employee.lastName)
        setEmail(employee.email ?? '')
        setPhone(employee.phone ?? '')
        setStatus(
            employee.status as EmployeeStatus,
        )
        updateEmployee.reset()
    }

    function resetRoles() {
        setSelectedRoles(
            new Set(originalRoleIds),
        )
        updateRoles.reset()
    }

    const employeeError =
        updateEmployee.error instanceof ApiError
            ? updateEmployee.error
            : null

    const rolesError =
        updateRoles.error instanceof ApiError
            ? updateRoles.error
            : null

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to={`/employees/${employee.id}`}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Employee details
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <UserEdit className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Edit employee
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Update employee information and
                    assigned roles.
                </p>
            </div>

            {canUpdate && (
                <form
                    onSubmit={handleSaveEmployee}
                >
                    <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                        <div className="border-b border-gray-200 px-6 py-5">
                            <h2 className="text-base font-semibold text-gray-900">
                                Employee information
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Update the employee's basic
                                details and status.
                            </p>
                        </div>

                        <div className="space-y-6 px-6 py-6">
                            {updateEmployee.isError && (
                                <ErrorAlert
                                    message={
                                        employeeError?.message ??
                                        'Unable to update employee.'
                                    }
                                />
                            )}

                            {updateEmployee.isSuccess && (
                                <SuccessAlert
                                    message="Employee updated successfully."
                                />
                            )}

                            <FormField
                                label="Employee number"
                                description="Internal employee identifier."
                            >
                                <input
                                    value={employeeNumber}
                                    onChange={(event) =>
                                        setEmployeeNumber(
                                            event.target.value,
                                        )
                                    }
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField label="First name">
                                <input
                                    value={firstName}
                                    onChange={(event) =>
                                        setFirstName(
                                            event.target.value,
                                        )
                                    }
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField label="Last name">
                                <input
                                    value={lastName}
                                    onChange={(event) =>
                                        setLastName(
                                            event.target.value,
                                        )
                                    }
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField label="Email">
                                <input
                                    type="email"
                                    value={email}
                                    onChange={(event) =>
                                        setEmail(
                                            event.target.value,
                                        )
                                    }
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField label="Phone">
                                <input
                                    type="tel"
                                    value={phone}
                                    onChange={(event) =>
                                        setPhone(
                                            event.target.value,
                                        )
                                    }
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField
                                label="Status"
                                description="Controls whether the employee is active."
                            >
                                <select
                                    value={status}
                                    onChange={(event) =>
                                        setStatus(
                                            event.target
                                                .value as EmployeeStatus,
                                        )
                                    }
                                    className={inputClasses}
                                >
                                    <option value="ACTIVE">
                                        Active
                                    </option>

                                    <option value="INACTIVE">
                                        Inactive
                                    </option>
                                </select>
                            </FormField>
                        </div>

                        <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                            <button
                                type="button"
                                onClick={resetEmployeeFields}
                                disabled={
                                    !employeeHasChanges
                                }
                                className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                            >
                                Cancel
                            </button>

                            <button
                                type="submit"
                                disabled={
                                    updateEmployee.isPending ||
                                    !employeeHasChanges ||
                                    !employeeNumber.trim() ||
                                    !firstName.trim() ||
                                    !lastName.trim()
                                }
                                className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                            >
                                {updateEmployee.isPending
                                    ? 'Saving...'
                                    : 'Save changes'}
                            </button>
                        </div>
                    </div>
                </form>
            )}

            <div className={`${canUpdate ? 'mt-6' : ''} overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs`}>
                <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-6 py-5">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Roles
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Select the roles assigned to
                            this employee.
                        </p>
                    </div>

                    <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                        {selectedRoles.size}{' '}
                        selected
                    </span>
                </div>

                {updateRoles.isError && (
                    <div className="px-6 pt-5">
                        <ErrorAlert
                            message={
                                rolesError?.message ??
                                'Unable to update employee roles.'
                            }
                        />
                    </div>
                )}

                {updateRoles.isSuccess && (
                    <div className="px-6 pt-5">
                        <SuccessAlert
                            message="Employee roles updated successfully."
                        />
                    </div>
                )}

                {tenantRoles.length === 0 ? (
                    <div className="px-6 py-10">
                        <p className="text-sm font-medium text-gray-900">
                            No roles available
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            Create a tenant role before
                            assigning roles to employees.
                        </p>
                    </div>
                ) : (
                    <div className="grid gap-3 p-6 md:grid-cols-2">
                        {tenantRoles.map((role) => {
                            const selected =
                                selectedRoles.has(
                                    role.id,
                                )

                            return (
                                <button
                                    key={role.id}
                                    type="button"
                                    disabled={
                                        !canManageRoles
                                    }
                                    onClick={() =>
                                        toggleRole(role.id)
                                    }
                                    className={[
                                        'flex items-start gap-3 rounded-lg border p-4 text-left transition',
                                        selected
                                            ? 'border-gray-400 bg-gray-50'
                                            : 'border-gray-200 bg-white',
                                        canManageRoles
                                            ? 'hover:bg-gray-50'
                                            : 'cursor-default',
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
                                        <div className="flex items-center gap-2">
                                            <p className="text-sm font-semibold text-gray-900">
                                                {role.name}
                                            </p>

                                            {role.status !==
                                                'ACTIVE' && (
                                                    <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs text-gray-500">
                                                        Inactive
                                                    </span>
                                                )}
                                        </div>

                                        <p className="mt-1 text-sm text-gray-500">
                                            {role.description ??
                                                'No description'}
                                        </p>
                                    </div>
                                </button>
                            )
                        })}
                    </div>
                )}

                {canManageRoles &&
                    tenantRoles.length > 0 && (
                        <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                            <button
                                type="button"
                                onClick={resetRoles}
                                disabled={!rolesChanged}
                                className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                            >
                                Cancel
                            </button>

                            <button
                                type="button"
                                onClick={() =>
                                    void handleSaveRoles()
                                }
                                disabled={
                                    updateRoles.isPending ||
                                    !rolesChanged
                                }
                                className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                            >
                                {updateRoles.isPending
                                    ? 'Saving...'
                                    : 'Save roles'}
                            </button>
                        </div>
                    )}
            </div>
        </section>
    )
}

type FormFieldProps = {
    label: string
    description?: string
    children: React.ReactNode
}

function FormField({
    label,
    description,
    children,
}: FormFieldProps) {
    return (
        <div className="grid gap-2 sm:grid-cols-[200px_1fr] sm:gap-6">
            <div>
                <label className="text-sm font-semibold text-gray-700">
                    {label}
                </label>

                {description && (
                    <p className="mt-1 text-sm text-gray-500">
                        {description}
                    </p>
                )}
            </div>

            <div>{children}</div>
        </div>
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

function SuccessAlert({
    message,
}: {
    message: string
}) {
    return (
        <div className="rounded-lg border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700">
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
].join(' ')