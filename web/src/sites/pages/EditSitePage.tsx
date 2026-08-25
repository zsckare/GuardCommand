import {
    ArrowLeft,
    Building02,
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
import { useSite } from '../hooks/useSite'
import { useUpdateSite } from '../hooks/useUpdateSite'
import type {
    SiteStatus,
} from '../types'

export function EditSitePage() {
    const { siteId = '' } = useParams()
    const { hasPermission } = useAuth()

    const siteQuery =
        useSite(siteId)

    const updateSite =
        useUpdateSite()

    const canUpdate =
        hasPermission('site.update')

    const [name, setName] =
        useState('')

    const [status, setStatus] =
        useState<SiteStatus>('ACTIVE')

    const [payRate, setPayRate] =
        useState('')

    const [billRate, setBillRate] =
        useState('')

    const [
        geofenceActive,
        setGeofenceActive,
    ] = useState(false)

    const [
        geofenceRadius,
        setGeofenceRadius,
    ] = useState('')

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    useEffect(() => {
        const site =
            siteQuery.data

        if (!site) {
            return
        }

        setName(site.name)
        setStatus(site.status)

        setPayRate(
            site.payRate ?? '',
        )

        setBillRate(
            site.billRate ?? '',
        )

        setGeofenceActive(
            site.geofenceActive,
        )

        setGeofenceRadius(
            site.geofenceRadius ?? '',
        )
    }, [siteQuery.data])

    if (!canUpdate) {
        return (
            <Navigate
                to="/forbidden"
                replace
            />
        )
    }

    if (siteQuery.isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading site...
            </div>
        )
    }

    if (
        siteQuery.isError ||
        !siteQuery.data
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
                        Unable to load site
                    </p>
                </div>
            </section>
        )
    }

    const site =
        siteQuery.data

    const hasChanges =
        name.trim() !==
            site.name ||
        status !==
            site.status ||
        payRate.trim() !==
            (site.payRate ?? '') ||
        billRate.trim() !==
            (site.billRate ?? '') ||
        geofenceActive !==
            site.geofenceActive ||
        geofenceRadius.trim() !==
            (site.geofenceRadius ?? '')

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        if (!name.trim()) {
            setValidationError(
                'Site name is required.',
            )
            return
        }

        if (
            payRate.trim() &&
            Number(payRate) < 0
        ) {
            setValidationError(
                'Pay rate cannot be negative.',
            )
            return
        }

        if (
            billRate.trim() &&
            Number(billRate) < 0
        ) {
            setValidationError(
                'Bill rate cannot be negative.',
            )
            return
        }

        if (geofenceActive) {
            const radius =
                Number(geofenceRadius)

            if (
                !geofenceRadius.trim() ||
                Number.isNaN(radius) ||
                radius <= 0
            ) {
                setValidationError(
                    'Geofence radius must be greater than zero.',
                )
                return
            }
        }

        try {
            await updateSite.mutateAsync({
                siteId,

                request: {
                    name:
                        name.trim(),

                    status,

                    payRate:
                        payRate.trim() ||
                        null,

                    billRate:
                        billRate.trim() ||
                        null,

                    geofenceActive,

                    geofenceRadius:
                        geofenceActive
                            ? geofenceRadius.trim()
                            : null,
                },
            })
        } catch {
            // Mutation error rendered below.
        }
    }

    function resetFields() {
        setName(site.name)
        setStatus(site.status)

        setPayRate(
            site.payRate ?? '',
        )

        setBillRate(
            site.billRate ?? '',
        )

        setGeofenceActive(
            site.geofenceActive,
        )

        setGeofenceRadius(
            site.geofenceRadius ?? '',
        )

        setValidationError(null)

        updateSite.reset()
    }

    const apiError =
        updateSite.error instanceof ApiError
            ? updateSite.error
            : null

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to={`/sites/${site.id}`}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Site details
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <Building02 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Edit site
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Update site information, rates and geofence settings.
                </p>
            </div>

            <form
                onSubmit={handleSubmit}
            >
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <SectionHeader
                        title="Site information"
                        description="Update the site's basic details."
                    />

                    <div className="space-y-6 px-6 py-6">
                        {validationError && (
                            <ErrorAlert
                                message={
                                    validationError
                                }
                            />
                        )}

                        {updateSite.isError && (
                            <ErrorAlert
                                message={
                                    apiError?.message ??
                                    'Unable to update site.'
                                }
                            />
                        )}

                        {updateSite.isSuccess &&
                            !validationError && (
                                <SuccessAlert
                                    message="Site updated successfully."
                                />
                            )}

                        <FormField
                            label="Site name"
                        >
                            <input
                                value={name}
                                onChange={(event) =>
                                    setName(
                                        event.target.value,
                                    )
                                }
                                required
                                className={
                                    inputClasses
                                }
                            />
                        </FormField>

                        <FormField
                            label="Status"
                            description="Controls whether the site is active."
                        >
                            <select
                                value={status}
                                onChange={(event) =>
                                    setStatus(
                                        event.target
                                            .value as SiteStatus,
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

                    <SectionHeader
                        title="Rates"
                        description="Configure pay and billing rates for this site."
                    />

                    <div className="space-y-6 px-6 py-6">
                        <FormField
                            label="Pay rate"
                            description="Leave blank if no pay rate is configured."
                        >
                            <MoneyInput
                                value={payRate}
                                onChange={
                                    setPayRate
                                }
                                placeholder="20.00"
                            />
                        </FormField>

                        <FormField
                            label="Bill rate"
                            description="Leave blank if no bill rate is configured."
                        >
                            <MoneyInput
                                value={billRate}
                                onChange={
                                    setBillRate
                                }
                                placeholder="35.00"
                            />
                        </FormField>
                    </div>

                    <SectionHeader
                        title="Geofence"
                        description="Configure geographic restrictions for this site."
                    />

                    <div className="space-y-6 px-6 py-6">
                        <FormField
                            label="Enable geofence"
                            description="Require employees to be within the configured radius."
                        >
                            <label className="inline-flex cursor-pointer items-center gap-3">
                                <input
                                    type="checkbox"
                                    checked={
                                        geofenceActive
                                    }
                                    onChange={(event) => {
                                        const checked =
                                            event.target.checked

                                        setGeofenceActive(
                                            checked,
                                        )

                                        if (!checked) {
                                            setGeofenceRadius(
                                                '',
                                            )
                                        }
                                    }}
                                    className="size-4 rounded border-gray-300"
                                />

                                <span className="text-sm font-medium text-gray-700">
                                    Geofence enabled
                                </span>
                            </label>
                        </FormField>

                        {geofenceActive && (
                            <FormField
                                label="Geofence radius"
                                description="Maximum allowed distance from this site."
                            >
                                <div className="relative">
                                    <input
                                        type="number"
                                        min="0.01"
                                        step="0.01"
                                        value={
                                            geofenceRadius
                                        }
                                        onChange={(event) =>
                                            setGeofenceRadius(
                                                event.target.value,
                                            )
                                        }
                                        placeholder="0.50"
                                        required
                                        className={`${inputClasses} pr-16`}
                                    />

                                    <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-gray-500">
                                        miles
                                    </span>
                                </div>
                            </FormField>
                        )}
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
                            className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                updateSite.isPending ||
                                !hasChanges ||
                                !name.trim()
                            }
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {updateSite.isPending
                                ? 'Saving...'
                                : 'Save changes'}
                        </button>
                    </div>
                </div>
            </form>
        </section>
    )
}

function SectionHeader({
    title,
    description,
}: {
    title: string
    description: string
}) {
    return (
        <div className="border-y border-gray-200 px-6 py-5 first:border-t-0">
            <h2 className="text-base font-semibold text-gray-900">
                {title}
            </h2>

            <p className="mt-1 text-sm text-gray-500">
                {description}
            </p>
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

function MoneyInput({
    value,
    onChange,
    placeholder,
}: {
    value: string
    onChange: (value: string) => void
    placeholder: string
}) {
    return (
        <div className="relative">
            <span className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-sm text-gray-500">
                $
            </span>

            <input
                type="number"
                min="0"
                step="0.01"
                value={value}
                onChange={(event) =>
                    onChange(
                        event.target.value,
                    )
                }
                placeholder={placeholder}
                className={`${inputClasses} pl-7`}
            />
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