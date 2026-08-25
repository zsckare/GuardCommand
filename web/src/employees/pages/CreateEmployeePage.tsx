import {
    ArrowLeft,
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
import { useCreateEmployee } from '../hooks/useCreateEmployee'
import type {
    EmployeePayFrequency,
    EmployeePayType,
} from '../types'

export function CreateEmployeePage() {
    const navigate = useNavigate()
    const createEmployee = useCreateEmployee()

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
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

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

    const apiError =
        createEmployee.error instanceof ApiError
            ? createEmployee.error
            : null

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
                createEmployee.isError) && (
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
                            createEmployee.isPending
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createEmployee.isPending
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