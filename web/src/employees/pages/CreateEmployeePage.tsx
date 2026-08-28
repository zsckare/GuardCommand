import {
    ArrowLeft,
    Check,
    UserPlus01,
} from '@untitledui/icons'
import {
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import {
    Link,
    useNavigate,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useBranches } from '../../branches/hooks/useBranches'
import { useCreateEmployee } from '../hooks/useCreateEmployee'
import { useUpdateEmployeeBranchAccess } from '../hooks/useUpdateEmployeeBranchAccess'
import { useSetEmployeePassword } from '../hooks/useSetEmployeePassword'
import { useUpdateEmployeeLoginAccess } from '../hooks/useUpdateEmployeeLoginAccess'
import type {
    EmployeePayFrequency,
    EmployeePayType,
} from '../types'

export function CreateEmployeePage() {
    const navigate = useNavigate()

    const createEmployee =
        useCreateEmployee()

    const branchesQuery =
        useBranches()

    const updateBranchAccess =
        useUpdateEmployeeBranchAccess()

    const setEmployeePassword =
        useSetEmployeePassword()

    const updateEmployeeLoginAccess =
        useUpdateEmployeeLoginAccess()

    const [
        selectedBranches,
        setSelectedBranches,
    ] = useState<Set<string>>(
        new Set(),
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
        mobileLoginEnabled,
        setMobileLoginEnabled,
    ] = useState(false)

    const [
        mobilePassword,
        setMobilePassword,
    ] = useState('')

    const [
        confirmMobilePassword,
        setConfirmMobilePassword,
    ] = useState('')

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        if (selectedBranches.size === 0) {
            setValidationError(
                'At least one branch is required.',
            )
            return
        }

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

        const normalizedPassword =
            mobilePassword.trim()

        if (
            mobileLoginEnabled &&
            !normalizedPassword
        ) {
            setValidationError(
                'A password is required when mobile login access is enabled.',
            )
            return
        }

        if (
            normalizedPassword &&
            normalizedPassword.length < 12
        ) {
            setValidationError(
                'Mobile login password must be at least 12 characters.',
            )
            return
        }

        if (
            normalizedPassword &&
            normalizedPassword !==
                confirmMobilePassword
        ) {
            setValidationError(
                'Mobile login passwords do not match.',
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
            const employee =
                await createEmployee.mutateAsync({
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
                })

            await updateBranchAccess.mutateAsync({
                employeeId: employee.id,
                request: {
                    branchIds: [
                        ...selectedBranches,
                    ],
                },
            })

            if (normalizedPassword) {
                await setEmployeePassword.mutateAsync({
                    employeeId:
                        employee.id,

                    password:
                        normalizedPassword,
                })
            }

            if (mobileLoginEnabled) {
                await updateEmployeeLoginAccess
                    .mutateAsync({
                        employeeId:
                            employee.id,

                        enabled:
                            true,
                    })
            }

            navigate(
                `/employees/${employee.id}`,
                {
                    replace: true,
                },
            )
        } catch {
            // Error rendered below.
        }
    }

    function toggleBranch(
        branchId: string,
    ) {
        setSelectedBranches(
            (current) => {
                const next =
                    new Set(current)

                if (next.has(branchId)) {
                    next.delete(branchId)
                } else {
                    next.add(branchId)
                }

                setValidationError(null)

                return next
            },
        )
    }

    const createApiError =
        createEmployee.error instanceof ApiError
            ? createEmployee.error
            : null

    const branchAccessApiError =
        updateBranchAccess.error instanceof ApiError
            ? updateBranchAccess.error
            : null

    const passwordApiError =
        setEmployeePassword.error instanceof ApiError
            ? setEmployeePassword.error
            : null

    const loginAccessApiError =
        updateEmployeeLoginAccess.error instanceof ApiError
            ? updateEmployeeLoginAccess.error
            : null

    const apiError =
        createApiError ??
        branchAccessApiError ??
        passwordApiError ??
        loginAccessApiError

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to="/employees"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Employees
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <UserPlus01 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Add employee
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Add a new employee to your company.
                </p>
            </div>

            {(validationError ||
                createEmployee.isError ||
                updateBranchAccess.isError ||
                setEmployeePassword.isError ||
                updateEmployeeLoginAccess.isError) && (
                    <div
                        role="alert"
                        className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                    >
                        <p className="text-sm font-semibold text-red-800">
                            Unable to create employee
                        </p>

                        <p className="mt-1 text-sm text-red-700">
                            {validationError ??
                                apiError?.message ??
                                'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

            <form
                onSubmit={handleSubmit}
                className="space-y-6"
            >
                <FormCard
                    title="Employee information"
                    description="Basic employee details."
                >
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
                            placeholder="EMP-001"
                            required
                            autoFocus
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
                </FormCard>

                <FormCard
                    title="Branch access"
                    description="Select one or more branches this employee can access."
                >
                    {branchesQuery.isLoading && (
                        <div className="py-6 text-center text-sm text-gray-500">
                            Loading branches...
                        </div>
                    )}

                    {branchesQuery.isError && (
                        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                            Unable to load branches.
                        </div>
                    )}

                    {!branchesQuery.isLoading &&
                        !branchesQuery.isError &&
                        (branchesQuery.data?.length ?? 0) === 0 && (
                            <div className="py-6">
                                <p className="text-sm font-medium text-gray-900">
                                    No branches available
                                </p>

                                <p className="mt-1 text-sm text-gray-500">
                                    Create a branch before adding employees.
                                </p>
                            </div>
                        )}

                    {!branchesQuery.isLoading &&
                        !branchesQuery.isError &&
                        (branchesQuery.data?.length ?? 0) > 0 && (
                            <div className="grid gap-3 md:grid-cols-2">
                                {branchesQuery.data?.map(
                                    (branch) => {
                                        const selected =
                                            selectedBranches.has(
                                                branch.id,
                                            )

                                        return (
                                            <button
                                                key={branch.id}
                                                type="button"
                                                onClick={() =>
                                                    toggleBranch(
                                                        branch.id,
                                                    )
                                                }
                                                className={[
                                                    'flex items-start gap-3 rounded-lg border p-4 text-left transition',
                                                    selected
                                                        ? 'border-gray-400 bg-gray-50'
                                                        : 'border-gray-200 bg-white hover:bg-gray-50',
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
                </FormCard>

                <FormCard
                    title="Compensation"
                    description="Configure how this employee is paid."
                >
                    <FormField
                        label="Pay type"
                        description="Choose salary or hourly compensation."
                    >
                        <select
                            value={payType}
                            onChange={(event) => {
                                const value =
                                    event.target.value as
                                    | EmployeePayType
                                    | ''

                                setPayType(value)

                                if (value === 'SALARY') {
                                    setHourlyRate('')
                                }

                                if (value === 'HOURLY') {
                                    setSalaryAmount('')
                                    setPayFrequency('')
                                }
                            }}
                            className={inputClasses}
                        >
                            <option value="">
                                Not configured
                            </option>

                            <option value="SALARY">
                                Salary
                            </option>

                            <option value="HOURLY">
                                Hourly
                            </option>
                        </select>
                    </FormField>

                    {payType === 'SALARY' && (
                        <>
                            <FormField
                                label="Salary amount"
                                description="Annual or configured salary amount."
                            >
                                <input
                                    type="number"
                                    min="0"
                                    step="0.01"
                                    value={salaryAmount}
                                    onChange={(event) =>
                                        setSalaryAmount(
                                            event.target.value,
                                        )
                                    }
                                    placeholder="65000.00"
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField
                                label="Pay frequency"
                                description="How often this employee is paid."
                            >
                                <select
                                    value={payFrequency}
                                    onChange={(event) =>
                                        setPayFrequency(
                                            event.target
                                                .value as
                                            EmployeePayFrequency,
                                        )
                                    }
                                    required
                                    className={inputClasses}
                                >
                                    <option value="">
                                        Select frequency
                                    </option>

                                    <option value="DAILY">
                                        Daily
                                    </option>

                                    <option value="WEEKLY">
                                        Weekly
                                    </option>

                                    <option value="BIWEEKLY">
                                        Every two weeks
                                    </option>

                                    <option value="MONTHLY">
                                        Monthly
                                    </option>
                                </select>
                            </FormField>
                        </>
                    )}

                    {payType === 'HOURLY' && (
                        <FormField
                            label="Hourly rate"
                            description="Amount paid per hour."
                        >
                            <input
                                type="number"
                                min="0"
                                step="0.01"
                                value={hourlyRate}
                                onChange={(event) =>
                                    setHourlyRate(
                                        event.target.value,
                                    )
                                }
                                placeholder="25.50"
                                required
                                className={inputClasses}
                            />
                        </FormField>
                    )}
                </FormCard>

                <FormCard
                    title="Login access"
                    description="Configure the employee's GuardCommand mobile login."
                >
                    <FormField
                        label="Mobile login access"
                        description="Allow this employee to sign in with tenant code, employee number, and password."
                    >
                        <label className="inline-flex cursor-pointer items-center gap-3">
                            <input
                                type="checkbox"
                                checked={mobileLoginEnabled}
                                onChange={(event) => {
                                    setMobileLoginEnabled(
                                        event.target.checked,
                                    )
                                    setValidationError(null)
                                }}
                                className="size-4 rounded border-gray-300"
                            />

                            <span className="text-sm font-medium text-gray-700">
                                Enable mobile login access
                            </span>
                        </label>
                    </FormField>

                    <FormField
                        label="Employee number"
                        description="This will be used as the employee's login identifier."
                    >
                        <div className="flex h-10 items-center rounded-lg border border-gray-200 bg-gray-50 px-3 text-sm text-gray-700">
                            {employeeNumber.trim() ||
                                'Enter an employee number above'}
                        </div>
                    </FormField>

                    <FormField
                        label="Password"
                        description={
                            mobileLoginEnabled
                                ? 'Required. Minimum 12 characters.'
                                : 'Optional. Set it now to prepare mobile access for later.'
                        }
                    >
                        <input
                            type="password"
                            value={mobilePassword}
                            onChange={(event) => {
                                setMobilePassword(
                                    event.target.value,
                                )
                                setValidationError(null)
                            }}
                            placeholder="Minimum 12 characters"
                            autoComplete="new-password"
                            required={mobileLoginEnabled}
                            className={inputClasses}
                        />
                    </FormField>

                    <FormField
                        label="Confirm password"
                    >
                        <input
                            type="password"
                            value={confirmMobilePassword}
                            onChange={(event) => {
                                setConfirmMobilePassword(
                                    event.target.value,
                                )
                                setValidationError(null)
                            }}
                            placeholder="Enter password again"
                            autoComplete="new-password"
                            required={
                                mobileLoginEnabled ||
                                Boolean(
                                    mobilePassword,
                                )
                            }
                            className={inputClasses}
                        />
                    </FormField>

                    <div className="rounded-lg border border-gray-200 bg-gray-50 px-4 py-3">
                        <p className="text-sm text-gray-600">
                            The employee will sign in using the company tenant code,
                            employee number, and this password. The current password
                            cannot be viewed after the employee is created.
                        </p>
                    </div>
                </FormCard>

                <FormCard
                    title="Sensitive information"
                    description="Sensitive employee information is encrypted before storage."
                >
                    <FormField
                        label="Social Security Number"
                        description="The full SSN will not be shown again after saving."
                    >
                        <input
                            type="password"
                            inputMode="numeric"
                            value={socialSecurityNumber}
                            onChange={(event) =>
                                setSocialSecurityNumber(
                                    event.target.value,
                                )
                            }
                            placeholder="123-45-6789"
                            autoComplete="off"
                            className={inputClasses}
                        />

                        <p className="mt-2 text-xs text-gray-500">
                            GuardCommand stores this value
                            encrypted and only exposes the
                            last four digits afterward.
                        </p>
                    </FormField>
                </FormCard>

                <div className="flex items-center justify-end gap-3">
                    <Link
                        to="/employees"
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            createEmployee.isPending ||
                            updateBranchAccess.isPending ||
                            setEmployeePassword.isPending ||
                            updateEmployeeLoginAccess.isPending ||
                            branchesQuery.isLoading ||
                            branchesQuery.isError ||
                            selectedBranches.size === 0
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createEmployee.isPending ||
                        updateBranchAccess.isPending ||
                        setEmployeePassword.isPending ||
                        updateEmployeeLoginAccess.isPending
                            ? 'Creating...'
                            : 'Create employee'}
                    </button>
                </div>
            </form>
        </section>
    )
}

type FormCardProps = {
    title: string
    description: string
    children: ReactNode
}

function FormCard({
    title,
    description,
    children,
}: FormCardProps) {
    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-5">
                <h2 className="text-base font-semibold text-gray-900">
                    {title}
                </h2>

                <p className="mt-1 text-sm text-gray-500">
                    {description}
                </p>
            </div>

            <div className="space-y-6 px-6 py-6">
                {children}
            </div>
        </div>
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