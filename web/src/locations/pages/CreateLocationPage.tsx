import {
    ArrowLeft,
    MarkerPin01,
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
import { useBranches } from '../../branches/hooks/useBranches'
import { useEmployees } from '../../employees/hooks/useEmployees'
import { useClient } from '../../clients/hooks/useClient'
import { useCreateLocation } from '../hooks/useCreateLocation'
import { US_STATES } from '../../common/usStates'
import { US_TIMEZONES } from '../../common/usTimezones'

export function CreateLocationPage() {
    const { clientId = '' } = useParams()

    const navigate = useNavigate()

    const clientQuery =
        useClient(clientId)

    const employeesQuery =
        useEmployees()

    const branchesQuery =
        useBranches()

    const createLocation =
        useCreateLocation()

    const [branchId, setBranchId] =
        useState('')

    const [name, setName] =
        useState('')

    const [addressLine1, setAddressLine1] =
        useState('')

    const [addressLine2, setAddressLine2] =
        useState('')

    const [city, setCity] =
        useState('')

    const [state, setState] =
        useState('')

    const [postalCode, setPostalCode] =
        useState('')

    const [country, setCountry] =
        useState('US')

    const [timezone, setTimezone] =
        useState('')

    const [payRate, setPayRate] =
        useState('')

    const [billRate, setBillRate] =
        useState('')

    const [
        purchaseOrderNumber,
        setPurchaseOrderNumber,
    ] = useState('')

    const [salesTaxRate, setSalesTaxRate] =
        useState('0')

    const [
        supervisorEmployeeId,
        setSupervisorEmployeeId,
    ] = useState('')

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

        if (!branchId) {
            setValidationError(
                'Branch is required.',
            )
            return
        }

        if (!name.trim()) {
            setValidationError(
                'Location name is required.',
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

        const salesTax =
            Number(salesTaxRate)

        if (
            !salesTaxRate.trim() ||
            Number.isNaN(salesTax) ||
            salesTax < 0 ||
            salesTax > 100
        ) {
            setValidationError(
                'Sales tax rate must be between 0 and 100.',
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
            const location =
                await createLocation.mutateAsync({
                    clientId,

                    request: {
                        clientId,
                        branchId,

                        name:
                            name.trim(),

                        addressLine1:
                            addressLine1.trim() ||
                            null,

                        addressLine2:
                            addressLine2.trim() ||
                            null,

                        city:
                            city.trim() ||
                            null,

                        state:
                            state.trim() ||
                            null,

                        postalCode:
                            postalCode.trim() ||
                            null,

                        country:
                            country.trim() ||
                            null,

                        timezone:
                            timezone.trim() ||
                            null,

                        payRate:
                            payRate.trim() ||
                            null,

                        billRate:
                            billRate.trim() ||
                            null,

                        purchaseOrderNumber:
                            purchaseOrderNumber.trim() ||
                            null,

                        salesTaxRate:
                            salesTaxRate.trim(),

                        supervisorEmployeeId:
                            supervisorEmployeeId ||
                            null,

                        geofenceActive,

                        geofenceRadius:
                            geofenceActive
                                ? geofenceRadius.trim()
                                : null,
                    },
                })

            navigate(
                `/locations/${location.id}`,
                {
                    replace: true,
                },
            )
        } catch {
            // Error rendered below.
        }
    }

    const apiError =
        createLocation.error instanceof ApiError
            ? createLocation.error
            : null

    const employees =
        employeesQuery.data ?? []

    const activeEmployees =
        employees.filter(
            (employee) =>
                employee.status === 'ACTIVE',
        )

    if (clientQuery.isLoading) {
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
                        Unable to load client
                    </p>
                </div>
            </section>
        )
    }

    const client =
        clientQuery.data

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to={`/clients/${client.id}`}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                {client.name}
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <MarkerPin01 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Add location
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Add a new location for {client.name}.
                </p>
            </div>

            {(validationError ||
                createLocation.isError) && (
                    <div
                        role="alert"
                        className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                    >
                        <p className="text-sm font-semibold text-red-800">
                            Unable to create location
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
                    title="Location information"
                    description="Basic operational information for this location."
                >
                    <FormField
                        label="Branch"
                        description="Branch responsible for this location."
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
                                value={branchId}
                                onChange={(event) => {
                                    setBranchId(
                                        event.target.value,
                                    )

                                    setValidationError(
                                        null,
                                    )
                                }}
                                required
                                autoFocus
                                className={inputClasses}
                            >
                                <option value="">
                                    Select a branch
                                </option>

                                {branchesQuery.data?.map(
                                    (branch) => (
                                        <option
                                            key={branch.id}
                                            value={branch.id}
                                        >
                                            {branch.code} —{' '}
                                            {branch.name}
                                        </option>
                                    ),
                                )}
                            </select>
                        )}
                    </FormField>

                    <FormField label="Location name">
                        <input
                            value={name}
                            onChange={(event) =>
                                setName(
                                    event.target.value,
                                )
                            }
                            placeholder="Dallas Distribution Center"
                            required
                            className={inputClasses}
                        />
                    </FormField>

                    <FormField
                        label="Supervisor"
                        description="Employee responsible for this location."
                    >
                        <select
                            value={
                                supervisorEmployeeId
                            }
                            onChange={(event) =>
                                setSupervisorEmployeeId(
                                    event.target.value,
                                )
                            }
                            disabled={
                                employeesQuery.isLoading
                            }
                            className={inputClasses}
                        >
                            <option value="">
                                No supervisor
                            </option>

                            {activeEmployees.map(
                                (employee) => (
                                    <option
                                        key={
                                            employee.id
                                        }
                                        value={
                                            employee.id
                                        }
                                    >
                                        {employee.firstName}{' '}
                                        {employee.lastName}
                                        {' · '}
                                        {
                                            employee.employeeNumber
                                        }
                                    </option>
                                ),
                            )}
                        </select>
                    </FormField>
                </FormCard>

                <FormCard
                    title="Address"
                    description="Physical address and timezone for this location."
                >
                    <FormField label="Address line 1">
                        <input
                            value={addressLine1}
                            onChange={(event) =>
                                setAddressLine1(
                                    event.target.value,
                                )
                            }
                            placeholder="123 Main Street"
                            className={inputClasses}
                        />
                    </FormField>

                    <FormField label="Address line 2">
                        <input
                            value={addressLine2}
                            onChange={(event) =>
                                setAddressLine2(
                                    event.target.value,
                                )
                            }
                            placeholder="Suite 200"
                            className={inputClasses}
                        />
                    </FormField>

                    <FormField label="City">
                        <input
                            value={city}
                            onChange={(event) =>
                                setCity(
                                    event.target.value,
                                )
                            }
                            className={inputClasses}
                        />
                    </FormField>

                    <FormField label="State">
                        <select
                            value={state}
                            onChange={(event) =>
                                setState(event.target.value)
                            }
                            className={inputClasses}
                        >
                            <option value="">
                                Select state
                            </option>

                            {US_STATES.map((stateOption) => (
                                <option
                                    key={stateOption.value}
                                    value={stateOption.value}
                                >
                                    {stateOption.label}
                                </option>
                            ))}
                        </select>
                    </FormField>

                    <FormField label="Postal code">
                        <input
                            value={postalCode}
                            onChange={(event) =>
                                setPostalCode(
                                    event.target.value,
                                )
                            }
                            className={inputClasses}
                        />
                    </FormField>

                    <FormField label="Country">
                        <select
                            value={country}
                            onChange={(event) =>
                                setCountry(event.target.value)
                            }
                            className={inputClasses}
                        >
                            <option value="US">
                                United States
                            </option>
                        </select>
                    </FormField>

                    <FormField
                        label="Timezone"
                        description="Timezone used for scheduling at this location."
                    >
                        <select
                            value={timezone}
                            onChange={(event) =>
                                setTimezone(event.target.value)
                            }
                            className={inputClasses}
                        >
                            <option value="">
                                Select timezone
                            </option>

                            {US_TIMEZONES.map((timezoneOption) => (
                                <option
                                    key={timezoneOption.value}
                                    value={timezoneOption.value}
                                >
                                    {timezoneOption.label}
                                </option>
                            ))}
                        </select>
                    </FormField>
                </FormCard>

                <FormCard
                    title="Rates"
                    description="Default pay and billing rates for this location."
                >
                    <FormField
                        label="Pay rate"
                        description="Default employee pay rate."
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
                        description="Default client billing rate."
                    >
                        <MoneyInput
                            value={billRate}
                            onChange={
                                setBillRate
                            }
                            placeholder="35.00"
                        />
                    </FormField>
                </FormCard>

                <FormCard
                    title="Billing"
                    description="Invoice settings that apply to this location."
                >
                    <FormField
                        label="PO number"
                        description="Purchase order number shown for this location on invoices."
                    >
                        <input
                            value={purchaseOrderNumber}
                            onChange={(event) =>
                                setPurchaseOrderNumber(
                                    event.target.value,
                                )
                            }
                            placeholder="Optional"
                            maxLength={100}
                            className={inputClasses}
                        />
                    </FormField>

                    <FormField
                        label="Sales tax rate"
                        description="Percentage applied to taxable invoice charges for this location."
                    >
                        <PercentInput
                            value={salesTaxRate}
                            onChange={setSalesTaxRate}
                        />
                    </FormField>
                </FormCard>

                <FormCard
                    title="Geofence"
                    description="Configure the allowed geographic radius for this location."
                >
                    <FormField
                        label="Enable geofence"
                        description="Require the employee to be within the configured radius."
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
                            description="Maximum allowed distance from this location."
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
                        to={`/clients/${client.id}`}
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            createLocation.isPending
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createLocation.isPending
                            ? 'Creating...'
                            : 'Create location'}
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

function PercentInput({
    value,
    onChange,
}: {
    value: string
    onChange: (value: string) => void
}) {
    return (
        <div className="relative">
            <input
                type="number"
                min="0"
                max="100"
                step="0.0001"
                value={value}
                onChange={(event) =>
                    onChange(event.target.value)
                }
                className={`${inputClasses} pr-9`}
            />

            <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-gray-500">
                %
            </span>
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