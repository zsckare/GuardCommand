import {
    ArrowLeft,
    Building07,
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
import { useCreateClient } from '../hooks/useCreateClient'

export function CreateClientPage() {
    const navigate =
        useNavigate()

    const createClient =
        useCreateClient()

    const branchesQuery =
        useBranches()

    const [
        branchId,
        setBranchId,
    ] = useState('')

    const [code, setCode] =
        useState('')

    const [name, setName] =
        useState('')

    const [contactName, setContactName] =
        useState('')

    const [contactEmail, setContactEmail] =
        useState('')

    const [contactPhone, setContactPhone] =
        useState('')

    const [billingEmail, setBillingEmail] =
        useState('')

    const [address, setAddress] =
        useState('')

    const [aptSuite, setAptSuite] =
        useState('')

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        if (!branchId) {
            setValidationError(
                'Branch is required.',
            )

            return
        }

        if (!code.trim()) {
            setValidationError(
                'Client code is required.',
            )

            return
        }

        if (!name.trim()) {
            setValidationError(
                'Client name is required.',
            )

            return
        }

        try {
            const client =
                await createClient.mutateAsync({
                    branchId,

                    code:
                        code.trim(),

                    name:
                        name.trim(),

                    contactName:
                        contactName.trim() ||
                        null,

                    contactEmail:
                        contactEmail.trim() ||
                        null,

                    contactPhone:
                        contactPhone.trim() ||
                        null,

                    billingEmail:
                        billingEmail.trim() ||
                        null,

                    address:
                        address.trim() ||
                        null,

                    aptSuite:
                        aptSuite.trim() ||
                        null,
                })

            navigate(
                `/clients/${client.id}`,
                {
                    replace: true,
                },
            )
        } catch {
            // Error rendered below.
        }
    }

    const apiError =
        createClient.error instanceof
        ApiError
            ? createClient.error
            : null

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to="/clients"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Clients
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <Building07 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Add client
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Add a new client to your
                    company.
                </p>
            </div>

            {(validationError ||
                createClient.isError) && (
                <div
                    role="alert"
                    className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                >
                    <p className="text-sm font-semibold text-red-800">
                        Unable to create client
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
                    title="Client information"
                    description="Basic client details."
                >
                    <FormField
                        label="Branch"
                        description="Branch responsible for this client."
                    >
                        {branchesQuery.isLoading ? (
                            <div className="flex h-10 items-center text-sm text-gray-500">
                                Loading branches...
                            </div>
                        ) : branchesQuery.isError ? (
                            <div className="text-sm text-red-600">
                                Unable to load branches.
                            </div>
                        ) : (
                            <select
                                value={
                                    branchId
                                }
                                onChange={(
                                    event,
                                ) => {
                                    setBranchId(
                                        event
                                            .target
                                            .value,
                                    )

                                    setValidationError(
                                        null,
                                    )
                                }}
                                required
                                autoFocus
                                className={
                                    inputClasses
                                }
                            >
                                <option value="">
                                    Select a branch
                                </option>

                                {branchesQuery.data?.map(
                                    (
                                        branch,
                                    ) => (
                                        <option
                                            key={
                                                branch.id
                                            }
                                            value={
                                                branch.id
                                            }
                                        >
                                            {
                                                branch.code
                                            }{' '}
                                            —{' '}
                                            {
                                                branch.name
                                            }
                                        </option>
                                    ),
                                )}
                            </select>
                        )}
                    </FormField>

                    <FormField
                        label="Client code"
                        description="Unique client identifier within your company."
                    >
                        <input
                            value={code}
                            onChange={(
                                event,
                            ) => {
                                setCode(
                                    event.target
                                        .value,
                                )

                                setValidationError(
                                    null,
                                )
                            }}
                            placeholder="ACME"
                            required
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Client name"
                    >
                        <input
                            value={name}
                            onChange={(
                                event,
                            ) => {
                                setName(
                                    event.target
                                        .value,
                                )

                                setValidationError(
                                    null,
                                )
                            }}
                            placeholder="Acme Corporation"
                            required
                            className={
                                inputClasses
                            }
                        />
                    </FormField>
                </FormCard>

                <FormCard
                    title="Contact information"
                    description="Primary contact and billing details."
                >
                    <FormField
                        label="Contact name"
                    >
                        <input
                            value={
                                contactName
                            }
                            onChange={(
                                event,
                            ) =>
                                setContactName(
                                    event.target
                                        .value,
                                )
                            }
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Contact email"
                    >
                        <input
                            type="email"
                            value={
                                contactEmail
                            }
                            onChange={(
                                event,
                            ) =>
                                setContactEmail(
                                    event.target
                                        .value,
                                )
                            }
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Contact phone"
                    >
                        <input
                            type="tel"
                            value={
                                contactPhone
                            }
                            onChange={(
                                event,
                            ) =>
                                setContactPhone(
                                    event.target
                                        .value,
                                )
                            }
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Billing email"
                        description="Email used for billing communication."
                    >
                        <input
                            type="email"
                            value={
                                billingEmail
                            }
                            onChange={(
                                event,
                            ) =>
                                setBillingEmail(
                                    event.target
                                        .value,
                                )
                            }
                            className={
                                inputClasses
                            }
                        />
                    </FormField>
                </FormCard>

                <FormCard
                    title="Address"
                    description="Client billing or corporate address."
                >
                    <FormField
                        label="Address"
                    >
                        <input
                            value={address}
                            onChange={(
                                event,
                            ) =>
                                setAddress(
                                    event.target
                                        .value,
                                )
                            }
                            placeholder="123 Main Street"
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Apt / Suite"
                    >
                        <input
                            value={
                                aptSuite
                            }
                            onChange={(
                                event,
                            ) =>
                                setAptSuite(
                                    event.target
                                        .value,
                                )
                            }
                            placeholder="Suite 200"
                            className={
                                inputClasses
                            }
                        />
                    </FormField>
                </FormCard>

                <div className="flex items-center justify-end gap-3">
                    <Link
                        to="/clients"
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            createClient
                                .isPending ||
                            branchesQuery
                                .isLoading ||
                            !branchId ||
                            !code.trim() ||
                            !name.trim()
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createClient
                            .isPending
                            ? 'Creating...'
                            : 'Create client'}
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

            <div>
                {children}
            </div>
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