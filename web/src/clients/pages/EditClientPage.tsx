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
import {
    Link,
    Navigate,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import { useBranches } from '../../branches/hooks/useBranches'
import { useClient } from '../hooks/useClient'
import { useUpdateClient } from '../hooks/useUpdateClient'
import type {
    ClientStatus,
} from '../types'

export function EditClientPage() {
    const { clientId = '' } =
        useParams()

    const { hasPermission } =
        useAuth()

    const clientQuery =
        useClient(clientId)

    const updateClient =
        useUpdateClient()

    const branchesQuery =
        useBranches()

    const canUpdate =
        hasPermission(
            'client.update',
        )

    const [
        branchId,
        setBranchId,
    ] = useState('')

    const [code, setCode] =
        useState('')

    const [name, setName] =
        useState('')

    const [status, setStatus] =
        useState<ClientStatus>(
            'ACTIVE',
        )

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
    ] = useState<string | null>(
        null,
    )

    useEffect(() => {
        const client =
            clientQuery.data

        if (!client) {
            return
        }

        setBranchId(
            client.branchId ?? '',
        )

        setCode(client.code)
        setName(client.name)
        setStatus(client.status)

        setContactName(
            client.contactName ?? '',
        )

        setContactEmail(
            client.contactEmail ?? '',
        )

        setContactPhone(
            client.contactPhone ?? '',
        )

        setBillingEmail(
            client.billingEmail ?? '',
        )

        setAddress(
            client.address ?? '',
        )

        setAptSuite(
            client.aptSuite ?? '',
        )
    }, [clientQuery.data])

    if (!canUpdate) {
        return (
            <Navigate
                to="/forbidden"
                replace
            />
        )
    }

    if (
        clientQuery.isLoading
    ) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading client...
            </div>
        )
    }

    if (
        clientQuery.isError ||
        !clientQuery.data
    ) {
        return (
            <section className="mx-auto max-w-4xl">
                <Link
                    to="/clients"
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Clients
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load client
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {clientQuery.error instanceof
                        ApiError
                            ? clientQuery
                                  .error
                                  .message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const client =
        clientQuery.data

    const hasChanges =
        branchId !==
            (client.branchId ?? '') ||
        code.trim() !==
            client.code ||
        name.trim() !==
            client.name ||
        status !==
            client.status ||
        contactName.trim() !==
            (client.contactName ?? '') ||
        contactEmail.trim() !==
            (client.contactEmail ?? '') ||
        contactPhone.trim() !==
            (client.contactPhone ?? '') ||
        billingEmail.trim() !==
            (client.billingEmail ?? '') ||
        address.trim() !==
            (client.address ?? '') ||
        aptSuite.trim() !==
            (client.aptSuite ?? '')

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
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
            await updateClient.mutateAsync({
                clientId,

                request: {
                    branchId,

                    code:
                        code.trim(),

                    name:
                        name.trim(),

                    status,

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
                },
            })
        } catch {
            // Mutation error rendered below.
        }
    }

    function resetFields() {
        setBranchId(
            client.branchId ?? '',
        )

        setCode(client.code)
        setName(client.name)
        setStatus(client.status)

        setContactName(
            client.contactName ?? '',
        )

        setContactEmail(
            client.contactEmail ?? '',
        )

        setContactPhone(
            client.contactPhone ?? '',
        )

        setBillingEmail(
            client.billingEmail ?? '',
        )

        setAddress(
            client.address ?? '',
        )

        setAptSuite(
            client.aptSuite ?? '',
        )

        setValidationError(null)

        updateClient.reset()
    }

    const apiError =
        updateClient.error instanceof
        ApiError
            ? updateClient.error
            : null

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to={`/clients/${client.id}`}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Client details
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <Building07 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Edit client
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Update client information
                    and status.
                </p>
            </div>

            <form
                onSubmit={handleSubmit}
            >
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            Client information
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Update the client's
                            basic details.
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

                        {updateClient.isError && (
                            <ErrorAlert
                                message={
                                    apiError?.message ??
                                    'Unable to update client.'
                                }
                            />
                        )}

                        {updateClient.isSuccess &&
                            !validationError && (
                                <SuccessAlert
                                    message="Client updated successfully."
                                />
                            )}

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
                            label="Client name"
                        >
                            <input
                                value={name}
                                onChange={(
                                    event,
                                ) => {
                                    setName(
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
                            label="Status"
                            description="Controls whether the client is active."
                        >
                            <select
                                value={
                                    status
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setStatus(
                                        event
                                            .target
                                            .value as ClientStatus,
                                    )
                                }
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

                    <div className="border-t border-gray-200">
                        <div className="border-b border-gray-200 px-6 py-5">
                            <h2 className="text-base font-semibold text-gray-900">
                                Contact information
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Update primary
                                contact and billing
                                details.
                            </p>
                        </div>

                        <div className="space-y-6 px-6 py-6">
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
                                            event
                                                .target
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
                                            event
                                                .target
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
                                            event
                                                .target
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
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>
                        </div>
                    </div>

                    <div className="border-t border-gray-200">
                        <div className="border-b border-gray-200 px-6 py-5">
                            <h2 className="text-base font-semibold text-gray-900">
                                Address
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Update client
                                billing or corporate
                                address.
                            </p>
                        </div>

                        <div className="space-y-6 px-6 py-6">
                            <FormField
                                label="Address"
                            >
                                <input
                                    value={
                                        address
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setAddress(
                                            event
                                                .target
                                                .value,
                                        )
                                    }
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
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    className={
                                        inputClasses
                                    }
                                />
                            </FormField>
                        </div>
                    </div>

                    <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                        <button
                            type="button"
                            onClick={
                                resetFields
                            }
                            disabled={
                                !hasChanges
                            }
                            className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                updateClient
                                    .isPending ||
                                branchesQuery
                                    .isLoading ||
                                !hasChanges ||
                                !branchId ||
                                !code.trim() ||
                                !name.trim()
                            }
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                        >
                            {updateClient
                                .isPending
                                ? 'Saving...'
                                : 'Save changes'}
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