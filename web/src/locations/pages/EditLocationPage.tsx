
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
import { useBranches } from '../../branches/hooks/useBranches'
import { useAuth } from '../../auth/hooks/useAuth'
import { useEmployees } from '../../employees/hooks/useEmployees'
import { useLocation } from '../hooks/useLocation'
import { useUpdateLocation } from '../hooks/useUpdateLocation'
import type {
    LocationStatus,
} from '../types'
import { US_STATES } from '../../common/usStates'
import { US_TIMEZONES } from '../../common/usTimezones'
import { ArrowLeft, MarkerPin01 } from '@untitledui/icons'

export function EditLocationPage() {
    const { locationId = '' } = useParams()
    const { hasPermission } = useAuth()

    const locationQuery =
        useLocation(locationId)

    const employeesQuery =
        useEmployees()

    const branchesQuery =
        useBranches()

    const updateLocation =
        useUpdateLocation()

    const canUpdate =
        hasPermission('location.update')

    const [branchId, setBranchId] =
        useState('')

    const [name, setName] =
        useState('')

    const [status, setStatus] =
        useState<LocationStatus>('ACTIVE')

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
        useState('')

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

    useEffect(() => {
        const location =
            locationQuery.data

        if (!location) {
            return
        }

        setBranchId(
            location.branchId ?? '',
        )

        setName(location.name)
        setStatus(location.status)

        setAddressLine1(
            location.addressLine1 ?? '',
        )

        setAddressLine2(
            location.addressLine2 ?? '',
        )

        setCity(
            location.city ?? '',
        )

        setState(
            location.state ?? '',
        )

        setPostalCode(
            location.postalCode ?? '',
        )

        setCountry(
            location.country ?? '',
        )

        setTimezone(
            location.timezone ?? '',
        )

        setPayRate(
            location.payRate ?? '',
        )

        setBillRate(
            location.billRate ?? '',
        )

        setPurchaseOrderNumber(
            location.purchaseOrderNumber ?? '',
        )

        setSalesTaxRate(
            location.salesTaxRate || '0',
        )

        setSupervisorEmployeeId(
            location.supervisorEmployeeId ??
            '',
        )

        setGeofenceActive(
            location.geofenceActive,
        )

        setGeofenceRadius(
            location.geofenceRadius ??
            '',
        )
    }, [locationQuery.data])

    if (!canUpdate) {
        return (
            <Navigate
                to="/forbidden"
                replace
            />
        )
    }

    if (
        locationQuery.isLoading ||
        employeesQuery.isLoading ||
        branchesQuery.isLoading
    ) {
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
                        Unable to load location
                    </p>
                </div>
            </section>
        )
    }

    const location =
        locationQuery.data

    const employees =
        employeesQuery.data ?? []

    const activeEmployees =
        employees.filter(
            (employee) =>
                employee.status === 'ACTIVE' ||
                employee.id ===
                location.supervisorEmployeeId,
        )

    const hasChanges =
        branchId !==
            (location.branchId ?? '') ||
        name.trim() !==
        location.name ||
        status !==
        location.status ||
        addressLine1.trim() !==
        (location.addressLine1 ?? '') ||
        addressLine2.trim() !==
        (location.addressLine2 ?? '') ||
        city.trim() !==
        (location.city ?? '') ||
        state.trim() !==
        (location.state ?? '') ||
        postalCode.trim() !==
        (location.postalCode ?? '') ||
        country !==
        (location.country ?? 'US') ||
        timezone.trim() !==
        (location.timezone ?? '') ||
        payRate.trim() !==
        (location.payRate ?? '') ||
        billRate.trim() !==
        (location.billRate ?? '') ||
        purchaseOrderNumber.trim() !==
        (location.purchaseOrderNumber ?? '') ||
        salesTaxRate.trim() !==
        location.salesTaxRate ||
        supervisorEmployeeId !==
        (location.supervisorEmployeeId ??
            '') ||
        geofenceActive !==
        location.geofenceActive ||
        geofenceRadius.trim() !==
        (location.geofenceRadius ?? '')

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
            await updateLocation.mutateAsync({
                locationId,

                request: {
                    branchId,

                    name:
                        name.trim(),

                    status,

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

                    // Send an empty string when clearing the PO number so the
                    // backend can distinguish it from an omitted PATCH field.
                    purchaseOrderNumber:
                        purchaseOrderNumber.trim(),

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
        } catch {
            // Mutation error rendered below.
        }
    }

    function resetFields() {
        setBranchId(
            location.branchId ?? '',
        )

        setName(location.name)
        setStatus(location.status)

        setAddressLine1(
            location.addressLine1 ?? '',
        )

        setAddressLine2(
            location.addressLine2 ?? '',
        )

        setCity(
            location.city ?? '',
        )

        setState(
            location.state ?? '',
        )

        setPostalCode(
            location.postalCode ?? '',
        )

        setCountry(
            location.country ?? '',
        )

        setTimezone(
            location.timezone ?? '',
        )

        setPayRate(
            location.payRate ?? '',
        )

        setBillRate(
            location.billRate ?? '',
        )

        setPurchaseOrderNumber(
            location.purchaseOrderNumber ?? '',
        )

        setSalesTaxRate(
            location.salesTaxRate || '0',
        )

        setSupervisorEmployeeId(
            location.supervisorEmployeeId ??
            '',
        )

        setGeofenceActive(
            location.geofenceActive,
        )

        setGeofenceRadius(
            location.geofenceRadius ??
            '',
        )

        setValidationError(null)
        updateLocation.reset()
    }

    const apiError =
        updateLocation.error instanceof ApiError
            ? updateLocation.error
            : null

    return (
        <section className="mx-auto max-w-4xl">
            <Link
                to={`/locations/${location.id}`}
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Location details
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <MarkerPin01 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Edit location
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Update operational, rate and
                    geofence information.
                </p>
            </div>

            <form
                onSubmit={handleSubmit}
            >
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <SectionHeader
                        title="Location information"
                        description="Update the location's basic details."
                    />

                    <div className="space-y-6 px-6 py-6">
                        {validationError && (
                            <ErrorAlert
                                message={
                                    validationError
                                }
                            />
                        )}

                        {updateLocation.isError && (
                            <ErrorAlert
                                message={
                                    apiError?.message ??
                                    'Unable to update location.'
                                }
                            />
                        )}

                        {updateLocation.isSuccess &&
                            !validationError && (
                                <SuccessAlert
                                    message="Location updated successfully."
                                />
                            )}

                        <FormField
                            label="Branch"
                            description="Branch responsible for this location."
                        >
                            {branchesQuery.isError ? (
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
                                required
                                className={
                                    inputClasses
                                }
                            />
                        </FormField>

                        <FormField
                            label="Status"
                            description="Controls whether the location is active."
                        >
                            <select
                                value={status}
                                onChange={(event) =>
                                    setStatus(
                                        event.target
                                            .value as LocationStatus,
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
                                className={
                                    inputClasses
                                }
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
                    </div>

                    <SectionHeader
                        title="Address"
                        description="Physical address and timezone."
                    />

                    <div className="space-y-6 px-6 py-6">
                        <FormField label="Address line 1">
                            <input
                                value={addressLine1}
                                onChange={(event) =>
                                    setAddressLine1(
                                        event.target.value,
                                    )
                                }
                                className={
                                    inputClasses
                                }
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
                                className={
                                    inputClasses
                                }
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
                                className={
                                    inputClasses
                                }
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
                                className={
                                    inputClasses
                                }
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
                    </div>

                    <SectionHeader
                        title="Rates"
                        description="Default pay and client billing rates."
                    />

                    <div className="space-y-6 px-6 py-6">
                        <FormField label="Pay rate">
                            <MoneyInput
                                value={payRate}
                                onChange={setPayRate}
                            />
                        </FormField>

                        <FormField label="Bill rate">
                            <MoneyInput
                                value={billRate}
                                onChange={setBillRate}
                            />
                        </FormField>
                    </div>

                    <SectionHeader
                        title="Billing"
                        description="Invoice settings that apply to this location."
                    />

                    <div className="space-y-6 px-6 py-6">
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
                                maxLength={100}
                                placeholder="Optional"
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
                    </div>

                    <SectionHeader
                        title="Geofence"
                        description="Configure location geographic restrictions."
                    />

                    <div className="space-y-6 px-6 py-6">
                        <FormField label="Enable geofence">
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
                            onClick={resetFields}
                            disabled={!hasChanges}
                            className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                updateLocation.isPending ||
                                branchesQuery.isLoading ||
                                !hasChanges ||
                                !branchId ||
                                !name.trim()
                            }
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:opacity-50"
                        >
                            {updateLocation.isPending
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
}: {
    value: string
    onChange: (value: string) => void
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