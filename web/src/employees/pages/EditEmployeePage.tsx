import {
    ArrowLeft,
    Check,
    UserEdit,
} from '@untitledui/icons'
import {
    useEffect,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import {
    Link,
    Navigate,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { EmployeeAvailabilityEditor } from '../components/EmployeeAvailabilityEditor'
import { EmployeeLoginAccessEditor } from '../components/EmployeeLoginAccessEditor'
import { useAuth } from '../../auth/hooks/useAuth'
import { useBranches } from '../../branches/hooks/useBranches'
import { useRoles } from '../../roles/hooks/useRoles'
import { useEmployee } from '../hooks/useEmployee'
import { useEmployeeBranchAccess } from '../hooks/useEmployeeBranchAccess'
import { useEmployeeRoles } from '../hooks/useEmployeeRoles'
import { useUpdateEmployee } from '../hooks/useUpdateEmployee'
import { useUpdateEmployeeBranchAccess } from '../hooks/useUpdateEmployeeBranchAccess'
import { useUpdateEmployeeRoles } from '../hooks/useUpdateEmployeeRoles'
import type {
    EmployeePayFrequency,
    EmployeePayType,
    EmployeeStatus,
} from '../types'

export function EditEmployeePage() {
    const { employeeId = '' } = useParams()
    const { hasPermission } = useAuth()

    const employeeQuery =
        useEmployee(employeeId)

    const employeeRolesQuery =
        useEmployeeRoles(employeeId)

    const rolesQuery =
        useRoles()

    const branchesQuery =
        useBranches()

    const branchAccessQuery =
        useEmployeeBranchAccess(employeeId)

    const updateEmployee =
        useUpdateEmployee()

    const updateRoles =
        useUpdateEmployeeRoles()

    const updateBranchAccess =
        useUpdateEmployeeBranchAccess()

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

    const [payType, setPayType] =
        useState<EmployeePayType | ''>('')

    const [salaryAmount, setSalaryAmount] =
        useState('')

    const [payFrequency, setPayFrequency] =
        useState<EmployeePayFrequency | ''>('')

    const [hourlyRate, setHourlyRate] =
        useState('')

    const [
        socialSecurityNumber,
        setSocialSecurityNumber,
    ] = useState('')

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    const [
        selectedRoles,
        setSelectedRoles,
    ] = useState<Set<string>>(
        new Set(),
    )

    const [
        selectedBranches,
        setSelectedBranches,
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

        setFirstName(
            employee.firstName,
        )

        setLastName(
            employee.lastName,
        )

        setEmail(
            employee.email ?? '',
        )

        setPhone(
            employee.phone ?? '',
        )

        setStatus(
            employee.status as EmployeeStatus,
        )

        setPayType(
            employee.payType ?? '',
        )

        setSalaryAmount(
            employee.salaryAmount ?? '',
        )

        setPayFrequency(
            employee.payFrequency ?? '',
        )

        setHourlyRate(
            employee.hourlyRate ?? '',
        )

        /*
         * Never load the full SSN into
         * the edit form.
         *
         * This field is only used when
         * replacing the stored SSN.
         */
        setSocialSecurityNumber('')
    }, [employeeQuery.data])

    useEffect(() => {
        const roles =
            employeeRolesQuery.data?.roles

        if (!roles) {
            return
        }

        setSelectedRoles(
            new Set(
                roles.map(
                    (role) => role.id,
                ),
            ),
        )
    }, [employeeRolesQuery.data])

    useEffect(() => {
        const branchIds =
            branchAccessQuery.data?.branchIds

        if (!branchIds) {
            return
        }

        setSelectedBranches(
            new Set(branchIds),
        )
    }, [branchAccessQuery.data])

    if (
        !canUpdate &&
        !canManageRoles
    ) {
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
        rolesQuery.isLoading ||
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
            employeeRolesQuery.data
                ?.roles.map(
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
        status !==
            employee.status ||
        payType !==
            (employee.payType ?? '') ||
        salaryAmount.trim() !==
            (employee.salaryAmount ?? '') ||
        payFrequency !==
            (employee.payFrequency ?? '') ||
        hourlyRate.trim() !==
            (employee.hourlyRate ?? '') ||
        socialSecurityNumber.trim() !== ''

    const rolesChanged =
        selectedRoles.size !==
            originalRoleIds.size ||
        [...selectedRoles].some(
            (roleId) =>
                !originalRoleIds.has(
                    roleId,
                ),
        )

    const originalBranchIds =
        new Set(
            branchAccessQuery.data
                ?.branchIds ?? [],
        )

    const branchesChanged =
        selectedBranches.size !==
            originalBranchIds.size ||
        [...selectedBranches].some(
            (branchId) =>
                !originalBranchIds.has(
                    branchId,
                ),
        )

    async function handleSaveEmployee(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        if (!canUpdate) {
            return
        }

        setValidationError(null)

        if (!employeeNumber.trim()) {
            setValidationError(
                'Employee number is required.',
            )
            return
        }

        if (
            !firstName.trim() ||
            !lastName.trim()
        ) {
            setValidationError(
                'First name and last name are required.',
            )
            return
        }

        if (payType === 'SALARY') {
            if (!salaryAmount.trim()) {
                setValidationError(
                    'Salary amount is required.',
                )
                return
            }

            if (!payFrequency) {
                setValidationError(
                    'Pay frequency is required for salaried employees.',
                )
                return
            }
        }

        if (
            payType === 'HOURLY' &&
            !hourlyRate.trim()
        ) {
            setValidationError(
                'Hourly rate is required.',
            )
            return
        }

        const normalizedSsn =
            socialSecurityNumber.replace(
                /\D/g,
                '',
            )

        if (
            socialSecurityNumber.trim() &&
            normalizedSsn.length !== 9
        ) {
            setValidationError(
                'Social Security Number must contain exactly 9 digits.',
            )
            return
        }

        try {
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

                    payType:
                        payType || null,

                    salaryAmount:
                        payType === 'SALARY'
                            ? salaryAmount.trim()
                            : null,

                    payFrequency:
                        payType === 'SALARY'
                            ? payFrequency || null
                            : null,

                    hourlyRate:
                        payType === 'HOURLY'
                            ? hourlyRate.trim()
                            : null,

                    socialSecurityNumber:
                        normalizedSsn || null,
                },
            })

            /*
             * Do not keep the submitted
             * SSN in component state.
             */
            setSocialSecurityNumber('')
        } catch {
            // Mutation error is rendered below.
        }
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

    async function handleSaveBranchAccess() {
        if (!canUpdate) {
            return
        }

        await updateBranchAccess.mutateAsync({
            employeeId,
            request: {
                branchIds: [
                    ...selectedBranches,
                ],
            },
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

    function toggleBranch(
        branchId: string,
    ) {
        if (!canUpdate) {
            return
        }

        setSelectedBranches(
            (current) => {
                const next =
                    new Set(current)

                if (next.has(branchId)) {
                    next.delete(branchId)
                } else {
                    next.add(branchId)
                }

                return next
            },
        )
    }

    function resetEmployeeFields() {
        setEmployeeNumber(
            employee.employeeNumber,
        )

        setFirstName(
            employee.firstName,
        )

        setLastName(
            employee.lastName,
        )

        setEmail(
            employee.email ?? '',
        )

        setPhone(
            employee.phone ?? '',
        )

        setStatus(
            employee.status as EmployeeStatus,
        )

        setPayType(
            employee.payType ?? '',
        )

        setSalaryAmount(
            employee.salaryAmount ?? '',
        )

        setPayFrequency(
            employee.payFrequency ?? '',
        )

        setHourlyRate(
            employee.hourlyRate ?? '',
        )

        setSocialSecurityNumber('')
        setValidationError(null)

        updateEmployee.reset()
    }

    function resetRoles() {
        setSelectedRoles(
            new Set(originalRoleIds),
        )

        updateRoles.reset()
    }

    function resetBranches() {
        setSelectedBranches(
            new Set(
                branchAccessQuery.data
                    ?.branchIds ?? [],
            ),
        )

        updateBranchAccess.reset()
    }

    const employeeError =
        updateEmployee.error instanceof ApiError
            ? updateEmployee.error
            : null

    const rolesError =
        updateRoles.error instanceof ApiError
            ? updateRoles.error
            : null

    const branchAccessError =
        updateBranchAccess.error instanceof
        ApiError
            ? updateBranchAccess.error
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
                    Update employee information,
                    compensation, sensitive data
                    and assigned roles.
                </p>
            </div>

            {canUpdate && (
                <form
                    onSubmit={
                        handleSaveEmployee
                    }
                >
                    <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">

                        {/* Employee information */}
                        <div className="border-b border-gray-200 px-6 py-5">
                            <h2 className="text-base font-semibold text-gray-900">
                                Employee information
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Update the employee's
                                basic details and status.
                            </p>
                        </div>

                        <div className="space-y-6 px-6 py-6">
                            {validationError && (
                                <ErrorAlert
                                    message={
                                        validationError
                                    }
                                />
                            )}

                            {updateEmployee.isError && (
                                <ErrorAlert
                                    message={
                                        employeeError
                                            ?.message ??
                                        'Unable to update employee.'
                                    }
                                />
                            )}

                            {updateEmployee.isSuccess &&
                                !validationError && (
                                    <SuccessAlert
                                        message="Employee updated successfully."
                                    />
                                )}

                            <FormField
                                label="Employee number"
                                description="Internal employee identifier."
                            >
                                <input
                                    value={
                                        employeeNumber
                                    }
                                    onChange={(
                                        event,
                                    ) => {
                                        setEmployeeNumber(
                                            event
                                                .target
                                                .value,
                                        )

                                        setValidationError(
                                            null,
                                        )
                                    }}
                                    required
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>

                            <FormField
                                label="First name"
                            >
                                <input
                                    value={
                                        firstName
                                    }
                                    onChange={(
                                        event,
                                    ) => {
                                        setFirstName(
                                            event
                                                .target
                                                .value,
                                        )

                                        setValidationError(
                                            null,
                                        )
                                    }}
                                    required
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>

                            <FormField
                                label="Last name"
                            >
                                <input
                                    value={
                                        lastName
                                    }
                                    onChange={(
                                        event,
                                    ) => {
                                        setLastName(
                                            event
                                                .target
                                                .value,
                                        )

                                        setValidationError(
                                            null,
                                        )
                                    }}
                                    required
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>

                            <FormField label="Email">
                                <input
                                    type="email"
                                    value={email}
                                    onChange={(
                                        event,
                                    ) => {
                                        setEmail(
                                            event
                                                .target
                                                .value,
                                        )

                                        setValidationError(
                                            null,
                                        )
                                    }}
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>

                            <FormField label="Phone">
                                <input
                                    type="tel"
                                    value={phone}
                                    onChange={(
                                        event,
                                    ) => {
                                        setPhone(
                                            event
                                                .target
                                                .value,
                                        )

                                        setValidationError(
                                            null,
                                        )
                                    }}
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>

                            <FormField
                                label="Status"
                                description="Controls whether the employee is active."
                            >
                                <select
                                    value={status}
                                    onChange={(
                                        event,
                                    ) => {
                                        setStatus(
                                            event.target
                                                .value as EmployeeStatus,
                                        )

                                        setValidationError(
                                            null,
                                        )
                                    }}
                                    className={
                                        inputClasses
                                    }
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

                        {/* Compensation */}
                        <div className="border-t border-gray-200">
                            <div className="border-b border-gray-200 px-6 py-5">
                                <h2 className="text-base font-semibold text-gray-900">
                                    Compensation
                                </h2>

                                <p className="mt-1 text-sm text-gray-500">
                                    Configure how this
                                    employee is paid.
                                </p>
                            </div>

                            <div className="space-y-6 px-6 py-6">
                                <FormField
                                    label="Pay type"
                                    description="Choose salary or hourly compensation."
                                >
                                    <select
                                        value={
                                            payType
                                        }
                                        onChange={(
                                            event,
                                        ) => {
                                            const value =
                                                event
                                                    .target
                                                    .value as
                                                    | EmployeePayType
                                                    | ''

                                            setPayType(
                                                value,
                                            )

                                            setValidationError(
                                                null,
                                            )

                                            if (
                                                value ===
                                                'SALARY'
                                            ) {
                                                setHourlyRate(
                                                    '',
                                                )
                                            }

                                            if (
                                                value ===
                                                'HOURLY'
                                            ) {
                                                setSalaryAmount(
                                                    '',
                                                )

                                                setPayFrequency(
                                                    '',
                                                )
                                            }
                                        }}
                                        className={
                                            inputClasses
                                        }
                                    >
                                        <option
                                            value=""
                                            disabled
                                        >
                                            Select pay
                                            type
                                        </option>

                                        <option value="SALARY">
                                            Salary
                                        </option>

                                        <option value="HOURLY">
                                            Hourly
                                        </option>
                                    </select>
                                </FormField>

                                {payType ===
                                    'SALARY' && (
                                    <>
                                        <FormField
                                            label="Salary amount"
                                            description="Employee salary amount."
                                        >
                                            <input
                                                type="number"
                                                min="0"
                                                step="0.01"
                                                value={
                                                    salaryAmount
                                                }
                                                onChange={(
                                                    event,
                                                ) => {
                                                    setSalaryAmount(
                                                        event
                                                            .target
                                                            .value,
                                                    )

                                                    setValidationError(
                                                        null,
                                                    )
                                                }}
                                                placeholder="65000.00"
                                                required
                                                className={
                                                    inputClasses
                                                }
                                            />
                                        </FormField>

                                        <FormField
                                            label="Pay frequency"
                                            description="How often this employee is paid."
                                        >
                                            <select
                                                value={
                                                    payFrequency
                                                }
                                                onChange={(
                                                    event,
                                                ) => {
                                                    setPayFrequency(
                                                        event
                                                            .target
                                                            .value as EmployeePayFrequency,
                                                    )

                                                    setValidationError(
                                                        null,
                                                    )
                                                }}
                                                required
                                                className={
                                                    inputClasses
                                                }
                                            >
                                                <option value="">
                                                    Select
                                                    frequency
                                                </option>

                                                <option value="DAILY">
                                                    Daily
                                                </option>

                                                <option value="WEEKLY">
                                                    Weekly
                                                </option>

                                                <option value="BIWEEKLY">
                                                    Every
                                                    two weeks
                                                </option>

                                                <option value="MONTHLY">
                                                    Monthly
                                                </option>
                                            </select>
                                        </FormField>
                                    </>
                                )}

                                {payType ===
                                    'HOURLY' && (
                                    <FormField
                                        label="Hourly rate"
                                        description="Amount paid per hour."
                                    >
                                        <input
                                            type="number"
                                            min="0"
                                            step="0.01"
                                            value={
                                                hourlyRate
                                            }
                                            onChange={(
                                                event,
                                            ) => {
                                                setHourlyRate(
                                                    event
                                                        .target
                                                        .value,
                                                )

                                                setValidationError(
                                                    null,
                                                )
                                            }}
                                            placeholder="25.50"
                                            required
                                            className={
                                                inputClasses
                                            }
                                        />
                                    </FormField>
                                )}
                            </div>
                        </div>

                        {/* Sensitive information */}
                        <div className="border-t border-gray-200">
                            <div className="border-b border-gray-200 px-6 py-5">
                                <h2 className="text-base font-semibold text-gray-900">
                                    Sensitive
                                    information
                                </h2>

                                <p className="mt-1 text-sm text-gray-500">
                                    Protected employee
                                    information.
                                </p>
                            </div>

                            <div className="space-y-6 px-6 py-6">
                                <FormField
                                    label="Social Security Number"
                                    description={
                                        employee.socialSecurityLast4
                                            ? `Current SSN: •••-••-${employee.socialSecurityLast4}`
                                            : 'No Social Security Number is currently stored.'
                                    }
                                >
                                    <input
                                        type="password"
                                        inputMode="numeric"
                                        value={
                                            socialSecurityNumber
                                        }
                                        onChange={(
                                            event,
                                        ) => {
                                            setSocialSecurityNumber(
                                                event
                                                    .target
                                                    .value,
                                            )

                                            setValidationError(
                                                null,
                                            )
                                        }}
                                        placeholder={
                                            employee.socialSecurityLast4
                                                ? 'Enter a new SSN to replace it'
                                                : '123-45-6789'
                                        }
                                        autoComplete="off"
                                        className={
                                            inputClasses
                                        }
                                    />

                                    <div className="mt-2 space-y-1">
                                        <p className="text-xs text-gray-500">
                                            Leave this
                                            field blank
                                            to keep the
                                            existing Social
                                            Security Number.
                                        </p>

                                        <p className="text-xs text-gray-500">
                                            The full SSN is
                                            encrypted and
                                            will not be
                                            shown again
                                            after saving.
                                        </p>
                                    </div>
                                </FormField>
                            </div>
                        </div>

                        {/* Employee save actions */}
                        <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                            <button
                                type="button"
                                onClick={
                                    resetEmployeeFields
                                }
                                disabled={
                                    !employeeHasChanges
                                }
                                className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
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
                                    !lastName.trim() ||
                                    !payType
                                }
                                className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                {updateEmployee.isPending
                                    ? 'Saving...'
                                    : 'Save changes'}
                            </button>
                        </div>
                    </div>
                </form>
            )}

            {canUpdate && (
                <EmployeeLoginAccessEditor
                    employeeId={employee.id}
                />
            )}

            {canUpdate && (
                <EmployeeAvailabilityEditor
                    employeeId={employee.id}
                />
            )}

            {/* Roles */}
            <div
                className={[
                    canUpdate
                        ? 'mt-6'
                        : '',
                    'overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs',
                ].join(' ')}
            >
                <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-6 py-5">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Roles
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Select the roles
                            assigned to this
                            employee.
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
                                rolesError
                                    ?.message ??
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
                            Create a tenant
                            role before assigning
                            roles to employees.
                        </p>
                    </div>
                ) : (
                    <div className="grid gap-3 p-6 md:grid-cols-2">
                        {tenantRoles.map(
                            (role) => {
                                const selected =
                                    selectedRoles.has(
                                        role.id,
                                    )

                                return (
                                    <button
                                        key={
                                            role.id
                                        }
                                        type="button"
                                        disabled={
                                            !canManageRoles
                                        }
                                        onClick={() =>
                                            toggleRole(
                                                role.id,
                                            )
                                        }
                                        className={[
                                            'flex items-start gap-3 rounded-lg border p-4 text-left transition',
                                            selected
                                                ? 'border-gray-400 bg-gray-50'
                                                : 'border-gray-200 bg-white',
                                            canManageRoles
                                                ? 'hover:bg-gray-50'
                                                : 'cursor-default',
                                        ].join(
                                            ' ',
                                        )}
                                    >
                                        <div
                                            className={[
                                                'mt-0.5 flex size-5 shrink-0 items-center justify-center rounded border',
                                                selected
                                                    ? 'border-gray-900 bg-gray-900 text-white'
                                                    : 'border-gray-300 bg-white',
                                            ].join(
                                                ' ',
                                            )}
                                        >
                                            {selected && (
                                                <Check className="size-3.5" />
                                            )}
                                        </div>

                                        <div>
                                            <div className="flex items-center gap-2">
                                                <p className="text-sm font-semibold text-gray-900">
                                                    {
                                                        role.name
                                                    }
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
                            },
                        )}
                    </div>
                )}

                {canManageRoles &&
                    tenantRoles.length > 0 && (
                        <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                            <button
                                type="button"
                                onClick={
                                    resetRoles
                                }
                                disabled={
                                    !rolesChanged
                                }
                                className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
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
                                className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                {updateRoles.isPending
                                    ? 'Saving...'
                                    : 'Save roles'}
                            </button>
                        </div>
                    )}
            </div>


            {/* Branch access */}
            <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-6 py-5">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Branch access
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Select the branches this
                            employee can access.
                        </p>
                    </div>

                    <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                        {selectedBranches.size}{' '}
                        selected
                    </span>
                </div>

                {branchAccessQuery.isError && (
                    <div className="px-6 pt-5">
                        <ErrorAlert
                            message="Unable to load employee branch access."
                        />
                    </div>
                )}

                {updateBranchAccess.isError && (
                    <div className="px-6 pt-5">
                        <ErrorAlert
                            message={
                                branchAccessError
                                    ?.message ??
                                'Unable to update employee branch access.'
                            }
                        />
                    </div>
                )}

                {updateBranchAccess.isSuccess && (
                    <div className="px-6 pt-5">
                        <SuccessAlert
                            message="Employee branch access updated successfully."
                        />
                    </div>
                )}

                {(branchesQuery.data ?? [])
                    .length === 0 ? (
                    <div className="px-6 py-10">
                        <p className="text-sm font-medium text-gray-900">
                            No branches available
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            Create a branch before
                            assigning branch access to
                            employees.
                        </p>
                    </div>
                ) : (
                    <div className="grid gap-3 p-6 md:grid-cols-2">
                        {(branchesQuery.data ?? []).map(
                            (branch) => {
                                const selected =
                                    selectedBranches.has(
                                        branch.id,
                                    )

                                return (
                                    <button
                                        key={branch.id}
                                        type="button"
                                        disabled={!canUpdate}
                                        onClick={() =>
                                            toggleBranch(
                                                branch.id,
                                            )
                                        }
                                        className={[
                                            'flex items-start gap-3 rounded-lg border p-4 text-left transition',
                                            selected
                                                ? 'border-gray-400 bg-gray-50'
                                                : 'border-gray-200 bg-white',
                                            canUpdate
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
                                            <p className="text-sm font-semibold text-gray-900">
                                                {branch.code}
                                            </p>

                                            <p className="mt-1 text-sm text-gray-500">
                                                {branch.name}
                                            </p>
                                        </div>
                                    </button>
                                )
                            },
                        )}
                    </div>
                )}

                {canUpdate &&
                    (branchesQuery.data ?? [])
                        .length > 0 && (
                        <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                            <button
                                type="button"
                                onClick={resetBranches}
                                disabled={
                                    !branchesChanged
                                }
                                className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                Cancel
                            </button>

                            <button
                                type="button"
                                onClick={() =>
                                    void handleSaveBranchAccess()
                                }
                                disabled={
                                    updateBranchAccess.isPending ||
                                    !branchesChanged
                                }
                                className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                {updateBranchAccess.isPending
                                    ? 'Saving...'
                                    : 'Save branch access'}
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
    children: ReactNode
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
    'placeholder:text-gray-400',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
].join(' ')