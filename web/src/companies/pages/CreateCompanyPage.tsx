import {
    ArrowLeft,
    Building07,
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
import { useCreateCompany } from '../hooks/useCreateCompany'

const TENANT_CODE_PATTERN =
    /^[A-Z][A-Z0-9]{3,11}$/

const SLUG_PATTERN =
    /^[a-z0-9]+(?:-[a-z0-9]+)*$/

export function CreateCompanyPage() {
    const navigate = useNavigate()
    const createCompany = useCreateCompany()

    const [name, setName] = useState('')
    const [slug, setSlug] = useState('')
    const [tenantCode, setTenantCode] =
        useState('')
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
    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        if (password.length < 12) {
            setValidationError(
                'Administrator password must contain at least 12 characters.',
            )
            return
        }
        if (
            !employeeNumber.trim() ||
            !firstName.trim() ||
            !lastName.trim() ||
            !email.trim()
        ) {
            setValidationError(
                'All administrator fields are required.',
            )
            return
        }
        setValidationError(null)

        const normalizedName = name.trim()
        const normalizedSlug =
            slug.trim().toLowerCase()
        const normalizedTenantCode =
            tenantCode.trim().toUpperCase()

        if (!normalizedName) {
            setValidationError(
                'Company name is required.',
            )
            return
        }

        if (!SLUG_PATTERN.test(normalizedSlug)) {
            setValidationError(
                'Slug may contain lowercase letters, numbers, and hyphens.',
            )
            return
        }

        if (
            !TENANT_CODE_PATTERN.test(
                normalizedTenantCode,
            )
        ) {
            setValidationError(
                'Tenant code must be 4–12 characters, start with a letter, and contain only uppercase letters and numbers.',
            )
            return
        }

        try {
            const company =
                await createCompany.mutateAsync({
                    name: normalizedName,
                    slug: normalizedSlug,
                    tenantCode: normalizedTenantCode,

                    administrator: {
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
            navigate(
                `/companies/${company.id}`,
                { replace: true },
            )
        } catch {
            // Error is rendered below.
        }
    }

    const apiError =
        createCompany.error instanceof ApiError
            ? createCompany.error
            : null

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to="/companies"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Companies
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <Building07 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Create company
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Add a new company to the
                    GuardCommand platform.
                </p>
            </div>

            <form onSubmit={handleSubmit}>
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            Company information
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Configure the identity of
                            the new tenant.
                        </p>
                    </div>

                    <div className="space-y-6 px-6 py-6">
                        {(validationError ||
                            createCompany.isError) && (
                                <div
                                    role="alert"
                                    className="rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                                >
                                    <p className="text-sm font-semibold text-red-800">
                                        Unable to create company
                                    </p>

                                    <p className="mt-1 text-sm text-red-700">
                                        {validationError ??
                                            apiError?.message ??
                                            'An unexpected error occurred.'}
                                    </p>

                                    {apiError?.requestId && (
                                        <p className="mt-2 text-xs text-red-600">
                                            Request ID:{' '}
                                            {apiError.requestId}
                                        </p>
                                    )}
                                </div>
                            )}

                        <FormField
                            label="Company name"
                            description="The name displayed throughout GuardCommand."
                        >
                            <input
                                id="name"
                                value={name}
                                onChange={(event) =>
                                    setName(event.target.value)
                                }
                                placeholder="Sentinel Security"
                                required
                                autoFocus
                                className={inputClasses}
                            />
                        </FormField>

                        <FormField
                            label="Tenant code"
                            description="Users will enter this code when signing in."
                        >
                            <input
                                id="tenantCode"
                                value={tenantCode}
                                onChange={(event) =>
                                    setTenantCode(
                                        event.target.value
                                            .toUpperCase()
                                            .replace(
                                                /[^A-Z0-9]/g,
                                                '',
                                            ),
                                    )
                                }
                                placeholder="SENT"
                                minLength={4}
                                maxLength={12}
                                required
                                className={`${inputClasses} font-mono`}
                            />
                        </FormField>

                        <FormField
                            label="Slug"
                            description="A stable identifier for this company."
                        >
                            <input
                                id="slug"
                                value={slug}
                                onChange={(event) =>
                                    setSlug(
                                        event.target.value
                                            .toLowerCase()
                                            .replace(
                                                /[^a-z0-9-]/g,
                                                '',
                                            ),
                                    )
                                }
                                placeholder="sentinel-security"
                                required
                                className={inputClasses}
                            />
                        </FormField>
                    </div>
                    <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                        <div className="border-b border-gray-200 px-6 py-5">
                            <h2 className="text-base font-semibold text-gray-900">
                                Initial administrator
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                This administrator will have immediate access to the company.
                            </p>
                        </div>

                        <div className="space-y-6 px-6 py-6">
                            <FormField
                                label="Employee number"
                                description="Internal identifier for the administrator."
                            >
                                <input
                                    value={employeeNumber}
                                    onChange={(event) =>
                                        setEmployeeNumber(event.target.value)
                                    }
                                    placeholder="ADMIN-001"
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField
                                label="First name"
                                description="Administrator's first name."
                            >
                                <input
                                    value={firstName}
                                    onChange={(event) =>
                                        setFirstName(event.target.value)
                                    }
                                    placeholder="John"
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField
                                label="Last name"
                                description="Administrator's last name."
                            >
                                <input
                                    value={lastName}
                                    onChange={(event) =>
                                        setLastName(event.target.value)
                                    }
                                    placeholder="Smith"
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField
                                label="Email"
                                description="Used together with the tenant code to sign in."
                            >
                                <input
                                    type="email"
                                    value={email}
                                    onChange={(event) =>
                                        setEmail(event.target.value)
                                    }
                                    placeholder="john@company.com"
                                    required
                                    className={inputClasses}
                                />
                            </FormField>

                            <FormField
                                label="Initial password"
                                description="Minimum 12 characters. The administrator can sign in immediately."
                            >
                                <input
                                    type="password"
                                    value={password}
                                    onChange={(event) =>
                                        setPassword(event.target.value)
                                    }
                                    placeholder="••••••••••••"
                                    minLength={12}
                                    maxLength={128}
                                    required
                                    autoComplete="new-password"
                                    className={inputClasses}
                                />
                            </FormField>
                        </div>
                    </div>

                    <div className="flex items-center justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                        <Link
                            to="/companies"
                            className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                        >
                            Cancel
                        </Link>

                        <button
                            type="submit"
                            disabled={
                                createCompany.isPending
                            }
                            className="inline-flex h-10 items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {createCompany.isPending
                                ? 'Creating...'
                                : 'Create company'}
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
    'placeholder:text-gray-400',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
].join(' ')