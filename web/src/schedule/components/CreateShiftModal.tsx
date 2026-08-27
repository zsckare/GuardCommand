import {
    useEffect,
    useState,
    type FormEvent,
} from 'react'

import type {
    Employee,
} from '../../employees/types'

import {
    useClients,
} from '../../clients/hooks/useClients'

import {
    useLocations,
} from '../../locations/hooks/useLocations'

import {
    useSites,
} from '../../sites/hooks/useSites'

import type {
    ScheduleCreateShiftContext,
} from './ScheduleGrid'

import {
    useBreakTypes,
} from '../settings/hooks/useBreakTypes'

export type CreateShiftBreakFormValue = {
    id: string
    breakTypeId: string
    startTime: string
    durationMinutes: number
}

export type CreateShiftFormValue = {
    branchId: string

    employeeId:
        string | null

    date: string

    startTime: string

    endTime: string

    clientId: string

    locationId: string

    siteId:
        string | null

    notes:
        string | null

    breaks:
        CreateShiftBreakFormValue[]
}

type CreateShiftModalProps = {
    branchId: string

    context:
        ScheduleCreateShiftContext

    employees: Employee[]

    onClose: () => void

    onSubmit: (
        value:
            CreateShiftFormValue,
    ) =>
        void |
        Promise<void>

    isSubmitting?: boolean

    errorMessage?:
        string | null
}

export function CreateShiftModal({
    branchId,
    context,
    employees,
    onClose,
    onSubmit,
    isSubmitting = false,
    errorMessage = null,
}: CreateShiftModalProps) {

    /*
     * ------------------------------------------------
     * Data
     * ------------------------------------------------
     */

    const clientsQuery =
        useClients()

    const clients =
        clientsQuery.data ??
        []

    const breakTypesQuery =
        useBreakTypes()

    const breakTypes =
        breakTypesQuery.data ??
        []

    /*
     * ------------------------------------------------
     * Form State
     * ------------------------------------------------
     */

    const [
        employeeId,
        setEmployeeId,
    ] = useState(
        context.employeeId ??
        '',
    )

    const [
        date,
        setDate,
    ] = useState(
        toDateKey(
            context.date,
        ),
    )

    const [
        startTime,
        setStartTime,
    ] = useState(
        '08:00',
    )

    const [
        endTime,
        setEndTime,
    ] = useState(
        '16:00',
    )

    const [
        clientId,
        setClientId,
    ] = useState('')

    const [
        locationId,
        setLocationId,
    ] = useState('')

    const [
        siteId,
        setSiteId,
    ] = useState('')

    const [
        notes,
        setNotes,
    ] = useState('')

    const [
        validationError,
        setValidationError,
    ] = useState<
        string | null
    >(null)

    const [
        breaks,
        setBreaks,
    ] = useState<
        CreateShiftBreakFormValue[]
    >([])

    /*
     * ------------------------------------------------
     * Dependent Data
     * ------------------------------------------------
     */

    const locationsQuery =
        useLocations(
            clientId,
        )

    const locations =
        locationsQuery.data ??
        []

    const sitesQuery =
        useSites(
            locationId,
        )

    const sites =
        sitesQuery.data ??
        []

    /*
     * ------------------------------------------------
     * Available Options
     * ------------------------------------------------
     */

    const availableEmployees =
        employees
            .filter(
                (employee) =>
                    employee.status ===
                    'ACTIVE',
            )
            .sort(
                (a, b) =>
                    employeeName(a)
                        .localeCompare(
                            employeeName(b),
                        ),
            )

    const availableClients =
        clients
            .filter(
                (client) =>
                    client.branchId ===
                        branchId &&
                    client.status ===
                        'ACTIVE',
            )
            .sort(
                (a, b) =>
                    a.name.localeCompare(
                        b.name,
                    ),
            )

    const availableLocations =
        locations
            .filter(
                (location) =>
                    location.branchId ===
                        branchId &&
                    location.status ===
                        'ACTIVE',
            )
            .sort(
                (a, b) =>
                    a.name.localeCompare(
                        b.name,
                    ),
            )

    const availableSites =
        sites
            .filter(
                (site) =>
                    site.status ===
                    'ACTIVE',
            )
            .sort(
                (a, b) =>
                    a.name.localeCompare(
                        b.name,
                    ),
            )

    const availableBreakTypes =
        breakTypes
            .filter(
                (breakType) =>
                    breakType.status ===
                    'ACTIVE',
            )
            .sort(
                (a, b) =>
                    a.name.localeCompare(
                        b.name,
                    ),
            )

    /*
     * ------------------------------------------------
     * Reset when context changes
     * ------------------------------------------------
     */

    useEffect(
        () => {

            setEmployeeId(
                context.employeeId ??
                '',
            )

            setDate(
                toDateKey(
                    context.date,
                ),
            )

            setStartTime(
                '08:00',
            )

            setEndTime(
                '16:00',
            )

            setClientId(
                '',
            )

            setLocationId(
                '',
            )

            setSiteId(
                '',
            )

            setNotes(
                '',
            )

            setBreaks(
                [],
            )

            setValidationError(
                null,
            )
        },
        [
            context,
        ],
    )

    /*
     * ------------------------------------------------
     * Escape closes modal
     * ------------------------------------------------
     */

    useEffect(
        () => {

            function handleKeyDown(
                event:
                    KeyboardEvent,
            ) {

                if (
                    event.key !==
                    'Escape'
                ) {
                    return
                }

                if (
                    isSubmitting
                ) {
                    return
                }

                onClose()
            }

            window.addEventListener(
                'keydown',
                handleKeyDown,
            )

            return () => {

                window.removeEventListener(
                    'keydown',
                    handleKeyDown,
                )
            }
        },
        [
            isSubmitting,
            onClose,
        ],
    )

    /*
     * ------------------------------------------------
     * Client Change
     * ------------------------------------------------
     */

    function handleClientChange(
        value: string,
    ) {

        setClientId(
            value,
        )

        /*
         * Location belongs to Client,
         * therefore dependent selections
         * must be cleared.
         */

        setLocationId(
            '',
        )

        setSiteId(
            '',
        )
    }

    /*
     * ------------------------------------------------
     * Location Change
     * ------------------------------------------------
     */

    function handleLocationChange(
        value: string,
    ) {

        setLocationId(
            value,
        )

        /*
         * Site belongs to Location.
         */

        setSiteId(
            '',
        )
    }

    /*
     * ------------------------------------------------
     * Add Break
     * ------------------------------------------------
     */

    function handleAddBreak() {

        const firstBreakType =
            availableBreakTypes[0]

        setBreaks(
            (current) => [
                ...current,
                {
                    id:
                        crypto.randomUUID(),

                    breakTypeId:
                        firstBreakType?.id ??
                        '',

                    startTime:
                        '',

                    durationMinutes:
                        firstBreakType
                            ?.defaultDurationMinutes ??
                        30,
                },
            ],
        )
    }

    /*
     * ------------------------------------------------
     * Break Type Change
     * ------------------------------------------------
     */

    function handleBreakTypeChange(
        breakId: string,
        breakTypeId: string,
    ) {

        const breakType =
            availableBreakTypes
                .find(
                    (item) =>
                        item.id ===
                        breakTypeId,
                )

        setBreaks(
            (current) =>
                current.map(
                    (item) =>
                        item.id ===
                        breakId
                            ? {
                                ...item,

                                breakTypeId,

                                durationMinutes:
                                    breakType
                                        ?.defaultDurationMinutes ??
                                    item.durationMinutes,
                            }
                            : item,
                ),
        )
    }

    /*
     * ------------------------------------------------
     * Break Start Time Change
     * ------------------------------------------------
     */

    function handleBreakStartTimeChange(
        breakId: string,
        value: string,
    ) {

        setBreaks(
            (current) =>
                current.map(
                    (item) =>
                        item.id ===
                        breakId
                            ? {
                                ...item,

                                startTime:
                                    value,
                            }
                            : item,
                ),
        )
    }

    /*
     * ------------------------------------------------
     * Break Duration Change
     * ------------------------------------------------
     */

    function handleBreakDurationChange(
        breakId: string,
        durationMinutes: number,
    ) {

        setBreaks(
            (current) =>
                current.map(
                    (item) =>
                        item.id ===
                        breakId
                            ? {
                                ...item,

                                durationMinutes,
                            }
                            : item,
                ),
        )
    }

    /*
     * ------------------------------------------------
     * Remove Break
     * ------------------------------------------------
     */

    function handleRemoveBreak(
        breakId: string,
    ) {

        setBreaks(
            (current) =>
                current.filter(
                    (item) =>
                        item.id !==
                        breakId,
                ),
        )
    }

    /*
     * ------------------------------------------------
     * Submit
     * ------------------------------------------------
     */

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {

        event.preventDefault()

        setValidationError(
            null,
        )

        if (!date) {

            setValidationError(
                'Date is required.',
            )

            return
        }

        if (!startTime) {

            setValidationError(
                'Start time is required.',
            )

            return
        }

        if (!endTime) {

            setValidationError(
                'End time is required.',
            )

            return
        }

        if (!clientId) {

            setValidationError(
                'Client is required.',
            )

            return
        }

        if (!locationId) {

            setValidationError(
                'Location is required.',
            )

            return
        }

        /*
         * Validate Shift date/time.
         *
         * End time earlier than start
         * time is valid because it means
         * an overnight Shift.
         */

        const start =
            new Date(
                `${date}T${startTime}:00`,
            )

        let end =
            new Date(
                `${date}T${endTime}:00`,
            )

        if (
            end <= start
        ) {

            end =
                new Date(
                    end,
                )

            end.setDate(
                end.getDate() +
                1,
            )
        }

        /*
         * Validate Breaks.
         */

        for (
            const breakItem of
            breaks
        ) {

            if (
                !breakItem.breakTypeId
            ) {

                setValidationError(
                    'Break Type is required.',
                )

                return
            }

            if (
                !breakItem.startTime
            ) {

                setValidationError(
                    'Break start time is required.',
                )

                return
            }

            if (
                !Number.isFinite(
                    breakItem.durationMinutes,
                ) ||
                breakItem.durationMinutes <=
                    0
            ) {

                setValidationError(
                    'Break duration must be greater than 0.',
                )

                return
            }
        }

        await onSubmit({
            branchId,

            employeeId:
                employeeId ||
                null,

            date,

            startTime,

            endTime,

            clientId,

            locationId,

            siteId:
                siteId ||
                null,

            notes:
                notes.trim() ||
                null,

            breaks,
        })
    }

    /*
     * ------------------------------------------------
     * Render
     * ------------------------------------------------
     */

    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-gray-950/40 p-4"
            onMouseDown={(
                event,
            ) => {

                if (
                    event.target !==
                    event.currentTarget
                ) {
                    return
                }

                if (
                    isSubmitting
                ) {
                    return
                }

                onClose()
            }}
        >

            <div className="flex max-h-[90vh] w-full max-w-2xl flex-col overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xl">

                {/* Header */}

                <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-6 py-5">

                    <div>

                        <h2 className="text-lg font-semibold text-gray-900">
                            Create Shift
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Add a new shift to
                            the schedule.
                        </p>

                    </div>

                    <button
                        type="button"
                        onClick={
                            onClose
                        }
                        disabled={
                            isSubmitting
                        }
                        className="rounded-lg px-2.5 py-1.5 text-sm font-medium text-gray-500 hover:bg-gray-100 hover:text-gray-900 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        Close
                    </button>

                </div>

                <form
                    onSubmit={
                        handleSubmit
                    }
                    className="flex min-h-0 flex-1 flex-col"
                >

                    <div className="min-h-0 flex-1 space-y-6 overflow-y-auto px-6 py-5">

                        {/* Employee */}

                        <Field
                            label="Employee"
                        >

                            <select
                                value={
                                    employeeId
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setEmployeeId(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                className={
                                    inputClass
                                }
                            >

                                <option value="">
                                    Open Shift
                                </option>

                                {availableEmployees.map(
                                    (
                                        employee,
                                    ) => (

                                        <option
                                            key={
                                                employee.id
                                            }
                                            value={
                                                employee.id
                                            }
                                        >
                                            {employeeName(
                                                employee,
                                            )}
                                        </option>

                                    ),
                                )}

                            </select>

                            <p className="mt-1.5 text-xs text-gray-500">
                                Leave as Open Shift
                                when no employee is
                                assigned yet.
                            </p>

                        </Field>

                        {/* Date + Time */}

                        <div className="grid gap-4 sm:grid-cols-3">

                            <Field
                                label="Date"
                                required
                            >

                                <input
                                    type="date"
                                    value={
                                        date
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setDate(
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    className={
                                        inputClass
                                    }
                                />

                            </Field>

                            <Field
                                label="Start Time"
                                required
                            >

                                <input
                                    type="time"
                                    value={
                                        startTime
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setStartTime(
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    className={
                                        inputClass
                                    }
                                />

                            </Field>

                            <Field
                                label="End Time"
                                required
                            >

                                <input
                                    type="time"
                                    value={
                                        endTime
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setEndTime(
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    className={
                                        inputClass
                                    }
                                />

                            </Field>

                        </div>

                        {/* Client */}

                        <Field
                            label="Client"
                            required
                        >

                            <select
                                value={
                                    clientId
                                }
                                onChange={(
                                    event,
                                ) =>
                                    handleClientChange(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                disabled={
                                    clientsQuery
                                        .isLoading
                                }
                                className={
                                    inputClass
                                }
                            >

                                <option value="">
                                    {clientsQuery
                                        .isLoading
                                        ? 'Loading clients...'
                                        : 'Select Client'}
                                </option>

                                {availableClients.map(
                                    (
                                        client,
                                    ) => (

                                        <option
                                            key={
                                                client.id
                                            }
                                            value={
                                                client.id
                                            }
                                        >
                                            {client.name}
                                        </option>

                                    ),
                                )}

                            </select>

                        </Field>

                        {/* Location */}

                        <Field
                            label="Location"
                            required
                        >

                            <select
                                value={
                                    locationId
                                }
                                onChange={(
                                    event,
                                ) =>
                                    handleLocationChange(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                disabled={
                                    !clientId ||
                                    locationsQuery
                                        .isLoading
                                }
                                className={
                                    inputClass
                                }
                            >

                                <option value="">
                                    {!clientId
                                        ? 'Select Client first'
                                        : locationsQuery
                                            .isLoading
                                            ? 'Loading locations...'
                                            : 'Select Location'}
                                </option>

                                {availableLocations.map(
                                    (
                                        location,
                                    ) => (

                                        <option
                                            key={
                                                location.id
                                            }
                                            value={
                                                location.id
                                            }
                                        >
                                            {location.name}
                                        </option>

                                    ),
                                )}

                            </select>

                        </Field>

                        {/* Site */}

                        <Field
                            label="Site"
                        >

                            <select
                                value={
                                    siteId
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setSiteId(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                disabled={
                                    !locationId ||
                                    sitesQuery
                                        .isLoading
                                }
                                className={
                                    inputClass
                                }
                            >

                                <option value="">
                                    {!locationId
                                        ? 'Select Location first'
                                        : sitesQuery
                                            .isLoading
                                            ? 'Loading sites...'
                                            : 'No Site'}
                                </option>

                                {availableSites.map(
                                    (
                                        site,
                                    ) => (

                                        <option
                                            key={
                                                site.id
                                            }
                                            value={
                                                site.id
                                            }
                                        >
                                            {site.name}
                                        </option>

                                    ),
                                )}

                            </select>

                            <p className="mt-1.5 text-xs text-gray-500">
                                Site is optional.
                            </p>

                        </Field>

                        {/* Breaks */}

                        <div className="border-t border-gray-200 pt-6">

                            <div className="flex items-center justify-between gap-4">

                                <div>

                                    <h3 className="text-sm font-semibold text-gray-900">
                                        Breaks
                                    </h3>

                                    <p className="mt-1 text-xs text-gray-500">
                                        Add meal or
                                        rest breaks
                                        for this shift.
                                    </p>

                                </div>

                                <button
                                    type="button"
                                    onClick={
                                        handleAddBreak
                                    }
                                    disabled={
                                        breakTypesQuery
                                            .isLoading ||
                                        availableBreakTypes
                                            .length ===
                                            0
                                    }
                                    className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                                >
                                    {breakTypesQuery
                                        .isLoading
                                        ? 'Loading...'
                                        : 'Add Break'}
                                </button>

                            </div>

                            {breaks.length ===
                            0 ? (

                                <div className="mt-4 rounded-lg border border-dashed border-gray-300 px-4 py-6 text-center">

                                    <p className="text-sm text-gray-500">
                                        No breaks
                                        added.
                                    </p>

                                </div>

                            ) : (

                                <div className="mt-4 space-y-3">

                                    {breaks.map(
                                        (
                                            breakItem,
                                            index,
                                        ) => (

                                            <div
                                                key={
                                                    breakItem.id
                                                }
                                                className="rounded-lg border border-gray-200 bg-gray-50 p-4"
                                            >

                                                <div className="mb-3 flex items-center justify-between">

                                                    <span className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                                                        Break{' '}
                                                        {index +
                                                            1}
                                                    </span>

                                                    <button
                                                        type="button"
                                                        onClick={() =>
                                                            handleRemoveBreak(
                                                                breakItem.id,
                                                            )
                                                        }
                                                        disabled={
                                                            isSubmitting
                                                        }
                                                        className="text-xs font-semibold text-red-600 hover:text-red-700 disabled:cursor-not-allowed disabled:opacity-50"
                                                    >
                                                        Remove
                                                    </button>

                                                </div>

                                                <div className="grid gap-3 sm:grid-cols-3">

                                                    <Field
                                                        label="Break Type"
                                                        required
                                                    >

                                                        <select
                                                            value={
                                                                breakItem.breakTypeId
                                                            }
                                                            onChange={(
                                                                event,
                                                            ) =>
                                                                handleBreakTypeChange(
                                                                    breakItem.id,
                                                                    event
                                                                        .target
                                                                        .value,
                                                                )
                                                            }
                                                            disabled={
                                                                isSubmitting
                                                            }
                                                            className={
                                                                inputClass
                                                            }
                                                        >

                                                            <option value="">
                                                                Select Break Type
                                                            </option>

                                                            {availableBreakTypes.map(
                                                                (
                                                                    breakType,
                                                                ) => (

                                                                    <option
                                                                        key={
                                                                            breakType.id
                                                                        }
                                                                        value={
                                                                            breakType.id
                                                                        }
                                                                    >
                                                                        {breakType.name}
                                                                    </option>

                                                                ),
                                                            )}

                                                        </select>

                                                    </Field>

                                                    <Field
                                                        label="Start Time"
                                                        required
                                                    >

                                                        <input
                                                            type="time"
                                                            value={
                                                                breakItem.startTime
                                                            }
                                                            onChange={(
                                                                event,
                                                            ) =>
                                                                handleBreakStartTimeChange(
                                                                    breakItem.id,
                                                                    event
                                                                        .target
                                                                        .value,
                                                                )
                                                            }
                                                            disabled={
                                                                isSubmitting
                                                            }
                                                            className={
                                                                inputClass
                                                            }
                                                        />

                                                    </Field>

                                                    <Field
                                                        label="Duration"
                                                        required
                                                    >

                                                        <div className="relative">

                                                            <input
                                                                type="number"
                                                                min={
                                                                    1
                                                                }
                                                                step={
                                                                    1
                                                                }
                                                                value={
                                                                    breakItem.durationMinutes
                                                                }
                                                                onChange={(
                                                                    event,
                                                                ) =>
                                                                    handleBreakDurationChange(
                                                                        breakItem.id,
                                                                        Number(
                                                                            event
                                                                                .target
                                                                                .value,
                                                                        ),
                                                                    )
                                                                }
                                                                disabled={
                                                                    isSubmitting
                                                                }
                                                                className={`${inputClass} pr-12`}
                                                            />

                                                            <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-xs text-gray-400">
                                                                min
                                                            </span>

                                                        </div>

                                                    </Field>

                                                </div>

                                            </div>

                                        ),
                                    )}

                                </div>

                            )}

                            {!breakTypesQuery
                                .isLoading &&
                                availableBreakTypes
                                    .length ===
                                    0 && (

                                <p className="mt-3 text-xs text-gray-500">
                                    No active Break
                                    Types are
                                    available.
                                </p>

                            )}

                        </div>

                        {/* Notes */}

                        <Field
                            label="Notes"
                        >

                            <textarea
                                value={
                                    notes
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setNotes(
                                        event
                                            .target
                                            .value,
                                    )
                                }
                                rows={
                                    3
                                }
                                placeholder="Optional shift notes"
                                className={
                                    inputClass
                                }
                            />

                        </Field>

                        {/* Validation */}

                        {validationError && (

                            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">

                                <p className="text-sm text-red-700">
                                    {validationError}
                                </p>

                            </div>

                        )}

                        {/* API Error */}

                        {errorMessage && (

                            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">

                                <p className="text-sm text-red-700">
                                    {errorMessage}
                                </p>

                            </div>

                        )}

                    </div>

                    {/* Footer */}

                    <div className="flex items-center justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">

                        <button
                            type="button"
                            onClick={
                                onClose
                            }
                            disabled={
                                isSubmitting
                            }
                            className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                isSubmitting
                            }
                            className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {isSubmitting
                                ? 'Creating...'
                                : 'Create Shift'}
                        </button>

                    </div>

                </form>

            </div>

        </div>
    )
}

/*
 * ------------------------------------------------
 * Field
 * ------------------------------------------------
 */

function Field({
    label,
    required = false,
    children,
}: {
    label: string
    required?: boolean
    children:
        React.ReactNode
}) {

    return (
        <label className="block">

            <span className="mb-1.5 block text-sm font-medium text-gray-700">

                {label}

                {required && (

                    <span className="text-red-500">
                        {' *'}
                    </span>

                )}

            </span>

            {children}

        </label>
    )
}

/*
 * ------------------------------------------------
 * Employee Name
 * ------------------------------------------------
 */

function employeeName(
    employee: Employee,
): string {

    return [
        employee.firstName,
        employee.lastName,
    ]
        .filter(
            Boolean,
        )
        .join(
            ' ',
        )
        .trim()
}

/*
 * ------------------------------------------------
 * Local Date
 * ------------------------------------------------
 */

function toDateKey(
    date: Date,
): string {

    const year =
        date.getFullYear()

    const month =
        String(
            date.getMonth() +
            1,
        ).padStart(
            2,
            '0',
        )

    const day =
        String(
            date.getDate(),
        ).padStart(
            2,
            '0',
        )

    return `${year}-${month}-${day}`
}

/*
 * ------------------------------------------------
 * Styles
 * ------------------------------------------------
 */

const inputClass =
    'block w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-xs outline-none transition focus:border-gray-400 focus:ring-2 focus:ring-gray-100 disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500'