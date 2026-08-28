import {
    Plus,
    Trash01,
} from '@untitledui/icons'
import {
    useState,
    type FormEvent,
} from 'react'
import {
    useFeedback,
} from '../../components/ui/FeedbackProvider'


import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useCompanyAdministrators } from '../hooks/useCompanyAdministrators'
import { useCreateCompanyAdministrator } from '../hooks/useCreateCompanyAdministrator'
import { useRemoveCompanyAdministrator } from '../hooks/useRemoveCompanyAdministrator'

type Props = {
    companyId: string
}

export function CompanyAdministratorsSection({
    companyId,
}: Props) {

    const {
        confirm,
    } = useFeedback()

    const { hasPermission } = useAuth()

    const {
        data: administrators,
        isLoading,
        isError,
        error,
    } = useCompanyAdministrators(
        companyId,
    )

    const createAdministrator =
        useCreateCompanyAdministrator()

    const removeAdministrator =
        useRemoveCompanyAdministrator()

    const [isAdding, setIsAdding] =
        useState(false)

    const [employeeNumber, setEmployeeNumber] =
        useState('')
    const [firstName, setFirstName] =
        useState('')
    const [lastName, setLastName] =
        useState('')
    const [email, setEmail] =
        useState('')
    const [password, setPassword] =
        useState('')

    const canManage =
        hasPermission(
            'platform.company.update',
        )

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        await createAdministrator.mutateAsync({
            companyId,
            request: {
                employeeNumber:
                    employeeNumber.trim(),
                firstName:
                    firstName.trim(),
                lastName:
                    lastName.trim(),
                email:
                    email.trim().toLowerCase(),
                password,
            },
        })

        setEmployeeNumber('')
        setFirstName('')
        setLastName('')
        setEmail('')
        setPassword('')
        setIsAdding(false)
    }

    async function handleRemove(
        employeeId: string,
    ) {
        const confirmed =
            await confirm({
                title:
                    'Remove administrator access?',
                description:
                    'This user will lose administrative access to the company.',
                confirmLabel:
                    'Remove access',
                tone:
                    'danger',
            })

        if (!confirmed) {
            return
        }

        try {
            await removeAdministrator.mutateAsync({
                companyId,
                employeeId,
            })
        } catch {
            // Error rendered below.
        }
    }

    return (
        <section className="mt-8 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-6 py-5">
                <div>
                    <h2 className="text-base font-semibold text-gray-900">
                        Administrators
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Users with full administrative
                        access to this company.
                    </p>
                </div>

                {canManage && !isAdding && (
                    <button
                        type="button"
                        onClick={() =>
                            setIsAdding(true)
                        }
                        className="inline-flex h-10 items-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                    >
                        <Plus className="size-5" />
                        Add administrator
                    </button>
                )}
            </div>

            {isAdding && (
                <form
                    onSubmit={handleSubmit}
                    className="border-b border-gray-200 bg-gray-50 px-6 py-5"
                >
                    <div className="grid gap-4 md:grid-cols-2">
                        <Input
                            label="Employee number"
                            value={employeeNumber}
                            onChange={setEmployeeNumber}
                            placeholder="ADMIN-002"
                        />

                        <Input
                            label="Email"
                            value={email}
                            onChange={setEmail}
                            type="email"
                            placeholder="admin@company.com"
                        />

                        <Input
                            label="First name"
                            value={firstName}
                            onChange={setFirstName}
                            placeholder="Jane"
                        />

                        <Input
                            label="Last name"
                            value={lastName}
                            onChange={setLastName}
                            placeholder="Doe"
                        />

                        <Input
                            label="Initial password"
                            value={password}
                            onChange={setPassword}
                            type="password"
                            placeholder="••••••••••••"
                        />
                    </div>

                    {createAdministrator.isError && (
                        <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                            {createAdministrator.error
                                instanceof ApiError
                                ? createAdministrator.error.message
                                : 'Unable to create administrator.'}
                        </div>
                    )}

                    <div className="mt-5 flex justify-end gap-3">
                        <button
                            type="button"
                            onClick={() => {
                                setIsAdding(false)
                                createAdministrator.reset()
                            }}
                            className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                createAdministrator.isPending ||
                                password.length < 12
                            }
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {createAdministrator.isPending
                                ? 'Adding...'
                                : 'Add administrator'}
                        </button>
                    </div>
                </form>
            )}

            {removeAdministrator.isError && (
                <div className="border-b border-red-200 bg-red-50 px-6 py-3 text-sm text-red-700">
                    {removeAdministrator.error
                        instanceof ApiError
                        ? removeAdministrator.error.message
                        : 'Unable to remove administrator.'}
                </div>
            )}

            {isLoading && (
                <div className="px-6 py-10 text-center text-sm text-gray-500">
                    Loading administrators...
                </div>
            )}

            {isError && (
                <div className="px-6 py-10 text-center text-sm text-red-700">
                    {error instanceof ApiError
                        ? error.message
                        : 'Unable to load administrators.'}
                </div>
            )}

            {!isLoading &&
                !isError &&
                administrators && (
                    <div className="divide-y divide-gray-200">
                        {administrators.map(
                            (administrator) => (
                                <div
                                    key={
                                        administrator.employeeId
                                    }
                                    className="flex items-center gap-4 px-6 py-4"
                                >
                                    <div className="flex size-10 shrink-0 items-center justify-center rounded-full bg-gray-100 text-sm font-semibold text-gray-700">
                                        {initials(
                                            administrator.firstName,
                                            administrator.lastName,
                                        )}
                                    </div>

                                    <div className="min-w-0 flex-1">
                                        <p className="truncate text-sm font-semibold text-gray-900">
                                            {
                                                administrator.firstName
                                            }{' '}
                                            {
                                                administrator.lastName
                                            }
                                        </p>

                                        <p className="truncate text-sm text-gray-500">
                                            {administrator.email}
                                        </p>
                                    </div>

                                    <div className="hidden text-right sm:block">
                                        <p className="text-sm text-gray-700">
                                            {
                                                administrator.employeeNumber
                                            }
                                        </p>

                                        <p className="text-xs text-gray-500">
                                            {
                                                administrator.accessStatus
                                            }
                                        </p>
                                    </div>

                                    {canManage && (
                                        <button
                                            type="button"
                                            onClick={() =>
                                                void handleRemove(
                                                    administrator.employeeId,
                                                )
                                            }
                                            disabled={
                                                removeAdministrator.isPending
                                            }
                                            className="flex size-9 items-center justify-center rounded-lg text-gray-500 hover:bg-gray-100 hover:text-red-600"
                                            title="Remove administrator"
                                        >
                                            <Trash01 className="size-5" />
                                        </button>
                                    )}
                                </div>
                            ),
                        )}
                    </div>
                )}
        </section>
    )
}

type InputProps = {
    label: string
    value: string
    onChange: (value: string) => void
    type?: string
    placeholder?: string
}

function Input({
    label,
    value,
    onChange,
    type = 'text',
    placeholder,
}: InputProps) {
    return (
        <label>
            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                {label}
            </span>

            <input
                type={type}
                value={value}
                onChange={(event) =>
                    onChange(event.target.value)
                }
                placeholder={placeholder}
                required
                minLength={
                    type === 'password'
                        ? 12
                        : undefined
                }
                className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none placeholder:text-gray-400 focus:border-gray-400 focus:ring-2 focus:ring-gray-100"
            />
        </label>
    )
}

function initials(
    firstName: string,
    lastName: string,
) {
    return (
        firstName.charAt(0) +
        lastName.charAt(0)
    ).toUpperCase()
}