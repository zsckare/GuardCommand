import {
    ArrowLeft,
    Building02,
} from '@untitledui/icons'
import {
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import {
    Link,
    useNavigate,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useLocation } from '../../locations/hooks/useLocation'
import { useCreateSite } from '../hooks/useCreateSite'

export function CreateSitePage() {
    const { locationId = '' } = useParams()

    const navigate = useNavigate()

    const locationQuery =
        useLocation(locationId)

    const createSite =
        useCreateSite()

    const [name, setName] =
        useState('')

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
            const site =
                await createSite.mutateAsync({
                    locationId,

                    request: {
                        locationId,

                        name:
                            name.trim(),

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

            navigate(
                `/sites/${site.id}`,
                {
                    replace: true,
                },
            )
        } catch {
            // Error rendered below.
        }
    }

    const apiError =
        createSite.error instanceof ApiError
            ? createSite.error
            : null

    if (locationQuery.isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading location...
            </div>
        )
    }

    if (
        locationQuery.isError ||
        !locationQuery.data
    ) {
        return (
            <section className="mx-auto max-w-3xl">
                <Link
                    to="/clients"
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Clients
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load location
                    </p>
                </div>
            </section>
        )
    }

    const location =
        locationQuery.data

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to={`/locations/${location.id}`}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                {location.name}
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <Building02 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Add site
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Add a new site for {location.name}.
                </p>
            </div>

            {(validationError ||
                createSite.isError) && (
                <div
                    role="alert"
                    className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                >
                    <p className="text-sm font-semibold text-red-800">
                        Unable to create site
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
                    title="Site information"
                    description="Basic information for this site."
                >
                    <FormField
                        label="Site name"
                        description="Name used to identify this site."
                    >
                        <input
                            value={name}
                            onChange={(event) =>
                                setName(
                                    event.target.value,
                                )
                            }
                            placeholder="Main Entrance"
                            required
                            autoFocus
                            className={inputClasses}
                        />
                    </FormField>
                </FormCard>

                <FormCard
                    title="Rates"
                    description="Override the location rates for this site, or leave blank to inherit them."
                >
                    <FormField
                        label="Pay rate"
                        description={
                            location.payRate
                                ? `Leave blank to use location default (${formatCurrency(
                                      location.payRate,
                                  )}).`
                                : 'Leave blank if no site-specific pay rate is required.'
                        }
                    >
                        <MoneyInput
                            value={payRate}
                            onChange={setPayRate}
                            placeholder={
                                location.payRate ??
                                '20.00'
                            }
                        />
                    </FormField>

                    <FormField
                        label="Bill rate"
                        description={
                            location.billRate
                                ? `Leave blank to use location default (${formatCurrency(
                                      location.billRate,
                                  )}).`
                                : 'Leave blank if no site-specific bill rate is required.'
                        }
                    >
                        <MoneyInput
                            value={billRate}
                            onChange={setBillRate}
                            placeholder={
                                location.billRate ??
                                '35.00'
                            }
                        />
                    </FormField>
                </FormCard>

                <FormCard
                    title="Geofence"
                    description="Configure geographic restrictions for this site."
                >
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

                            <p className="mt-2 text-xs text-gray-500">
                                Examples: 0.25, 0.50,
                                1.00 or 2.50 miles.
                            </p>
                        </FormField>
                    )}
                </FormCard>

                <div className="flex items-center justify-end gap-3">
                    <Link
                        to={`/locations/${location.id}`}
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            createSite.isPending
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createSite.isPending
                            ? 'Creating...'
                            : 'Create site'}
                    </button>
                </div>
            </form>
        </section>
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

function formatCurrency(
    value: string,
): string {
    const amount =
        Number.parseFloat(value)

    if (Number.isNaN(amount)) {
        return value
    }

    return new Intl.NumberFormat(
        'en-US',
        {
            style: 'currency',
            currency: 'USD',
            minimumFractionDigits: 2,
            maximumFractionDigits: 2,
        },
    ).format(amount)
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