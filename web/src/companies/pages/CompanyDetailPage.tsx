import {
    ArrowLeft,
    Building07,
} from '@untitledui/icons'
import {
    useEffect,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import { Link, useParams } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useCompany } from '../hooks/useCompany'
import { useUpdateCompany } from '../hooks/useUpdateCompany'
import type { CompanyStatus } from '../types'
import { CompanyAdministratorsSection } from '../components/CompanyAdministratorsSection'


export function CompanyDetailPage() {
    const { companyId = '' } = useParams()
    const { hasPermission } = useAuth()

    const {
        data: company,
        isLoading,
        isError,
        error,
        refetch,
    } = useCompany(companyId)

    const updateCompany = useUpdateCompany()

    const [name, setName] = useState('')
    const [status, setStatus] =
        useState<CompanyStatus>('ACTIVE')

    const [
        successMessage,
        setSuccessMessage,
    ] = useState<string | null>(null)

    useEffect(() => {
        if (!company) {
            return
        }

        setName(company.name)
        setStatus(company.status)
    }, [company])

    if (isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading company...
            </div>
        )
    }

    if (isError || !company) {
        return (
            <section className="mx-auto max-w-3xl">
                <Link
                    to="/companies"
                    className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Companies
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <h2 className="text-base font-semibold text-gray-900">
                        Unable to load company
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        {error instanceof ApiError
                            ? error.message
                            : 'An unexpected error occurred.'}
                    </p>

                    <button
                        type="button"
                        onClick={() => void refetch()}
                        className="mt-5 inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Try again
                    </button>
                </div>
            </section>
        )
    }

    const canUpdate = hasPermission(
        'platform.company.update',
    )

    const hasChanges =
        name.trim() !== company.name ||
        status !== company.status

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        if (
            !company ||
            !canUpdate ||
            !name.trim()
        ) {
            return
        }

        setSuccessMessage(null)

        try {
            await updateCompany.mutateAsync({
                companyId: company.id,
                request: {
                    name: name.trim(),
                    status,
                },
            })

            setSuccessMessage(
                'Company updated successfully.',
            )
        } catch {
            // Mutation error rendered below.
        }
    }

    function handleCancelChanges() {
        if (!company) {
            return
        }

        setName(company.name)
        setStatus(company.status)
        setSuccessMessage(null)
        updateCompany.reset()
    }

    const updateError =
        updateCompany.error instanceof ApiError
            ? updateCompany.error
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

            <div className="mb-8 flex items-start justify-between gap-4">
                <div className="flex items-start gap-4">
                    <div className="flex size-12 shrink-0 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                        <Building07 className="size-6 text-gray-600" />
                    </div>

                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <h1 className="text-2xl font-semibold text-gray-900">
                                {company.name}
                            </h1>

                            <StatusBadge
                                status={company.status}
                            />
                        </div>

                        <p className="mt-1 text-sm text-gray-600">
                            Manage company information
                            and platform status.
                        </p>
                    </div>
                </div>
            </div>

            {successMessage && (
                <div
                    role="status"
                    className="mb-5 rounded-lg border border-green-200 bg-green-50 px-4 py-3 text-sm font-medium text-green-700"
                >
                    {successMessage}
                </div>
            )}

            {updateCompany.isError && (
                <div
                    role="alert"
                    className="mb-5 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                >
                    <p className="text-sm font-semibold text-red-800">
                        Unable to update company
                    </p>

                    <p className="mt-1 text-sm text-red-700">
                        {updateError?.message ??
                            'An unexpected error occurred.'}
                    </p>

                    {updateError?.requestId && (
                        <p className="mt-2 text-xs text-red-600">
                            Request ID:{' '}
                            {updateError.requestId}
                        </p>
                    )}
                </div>
            )}

            <form onSubmit={handleSubmit}>
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            Company information
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Update the company details
                            and account status.
                        </p>
                    </div>

                    <div className="space-y-6 px-6 py-6">
                        <FormField
                            label="Company name"
                            description="The name displayed throughout GuardCommand."
                        >
                            <input
                                id="name"
                                value={name}
                                onChange={(event) => {
                                    setName(event.target.value)
                                    setSuccessMessage(null)
                                }}
                                disabled={!canUpdate}
                                required
                                className={inputClasses}
                            />
                        </FormField>

                        <FormField
                            label="Tenant code"
                            description="Used by employees when signing in."
                        >
                            <div>
                                <input
                                    id="tenantCode"
                                    value={company.tenantCode}
                                    disabled
                                    className={`${inputClasses} font-mono`}
                                />

                                <p className="mt-1.5 text-xs text-gray-500">
                                    Tenant codes cannot be
                                    changed after creation.
                                </p>
                            </div>
                        </FormField>

                        <FormField
                            label="Slug"
                            description="Stable platform identifier."
                        >
                            <div>
                                <input
                                    id="slug"
                                    value={company.slug}
                                    disabled
                                    className={inputClasses}
                                />

                                <p className="mt-1.5 text-xs text-gray-500">
                                    Slugs cannot be changed
                                    after creation.
                                </p>
                            </div>
                        </FormField>

                        <FormField
                            label="Status"
                            description="Controls whether the company is active."
                        >
                            <select
                                id="status"
                                value={status}
                                onChange={(event) => {
                                    setStatus(
                                        event.target
                                            .value as CompanyStatus,
                                    )
                                    setSuccessMessage(null)
                                }}
                                disabled={!canUpdate}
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

                    {canUpdate && (
                        <div className="flex items-center justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                            <button
                                type="button"
                                onClick={handleCancelChanges}
                                disabled={!hasChanges}
                                className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                Cancel
                            </button>

                            <button
                                type="submit"
                                disabled={
                                    updateCompany.isPending ||
                                    !name.trim() ||
                                    !hasChanges
                                }
                                className="inline-flex h-10 items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                {updateCompany.isPending
                                    ? 'Saving...'
                                    : 'Save changes'}
                            </button>
                        </div>
                    )}
                </div>
            </form>

            <CompanyAdministratorsSection
                companyId={company.id}
            />
            <div className="mt-6 grid gap-4 sm:grid-cols-2">
                <MetadataItem
                    label="Created"
                    value={formatDateTime(
                        company.createdAt,
                    )}
                />

                <MetadataItem
                    label="Last updated"
                    value={formatDateTime(
                        company.updatedAt,
                    )}
                />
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

function StatusBadge({
    status,
}: {
    status: CompanyStatus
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

function MetadataItem({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white px-5 py-4 shadow-xs">
            <p className="text-xs font-medium text-gray-500">
                {label}
            </p>

            <p className="mt-1 text-sm font-medium text-gray-900">
                {value}
            </p>
        </div>
    )
}

function formatDateTime(
    value: string,
): string {
    return new Intl.DateTimeFormat(
        undefined,
        {
            dateStyle: 'medium',
            timeStyle: 'short',
        },
    ).format(new Date(value))
}

const inputClasses = [
    'h-10 w-full rounded-lg',
    'border border-gray-300',
    'bg-white px-3',
    'text-sm text-gray-900',
    'shadow-xs outline-none',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
    'disabled:cursor-not-allowed',
    'disabled:bg-gray-50',
    'disabled:text-gray-500',
].join(' ')