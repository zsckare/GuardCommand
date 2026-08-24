import {
    ArrowLeft,
    UserPlus01,
} from '@untitledui/icons'
import {
    useState,
    type FormEvent,
} from 'react'
import {
    Link,
    useNavigate,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useCreateEmployee } from '../hooks/useCreateEmployee'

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

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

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

            <form onSubmit={handleSubmit}>
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            Employee information
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Basic employee details.
                        </p>
                    </div>

                    <div className="space-y-6 px-6 py-6">
                        {createEmployee.isError && (
                            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                                <p className="text-sm font-semibold text-red-800">
                                    Unable to create employee
                                </p>

                                <p className="mt-1 text-sm text-red-700">
                                    {apiError?.message ??
                                        'An unexpected error occurred.'}
                                </p>
                            </div>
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
                                    setEmail(event.target.value)
                                }
                                className={inputClasses}
                            />
                        </FormField>

                        <FormField label="Phone">
                            <input
                                type="tel"
                                value={phone}
                                onChange={(event) =>
                                    setPhone(event.target.value)
                                }
                                className={inputClasses}
                            />
                        </FormField>
                    </div>

                    <div className="flex items-center justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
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
                            className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                        >
                            {createEmployee.isPending
                                ? 'Creating...'
                                : 'Create employee'}
                        </button>
                    </div>
                </div>
            </form>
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

const inputClasses = [
    'h-10 w-full rounded-lg',
    'border border-gray-300',
    'bg-white px-3',
    'text-sm text-gray-900',
    'shadow-xs outline-none',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
].join(' ')