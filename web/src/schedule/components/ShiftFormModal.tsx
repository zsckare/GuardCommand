// src/schedule/components/ShiftFormModal.tsx

import {
    useEffect,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'

import type {
    Employee,
} from '../../employees/types'

import type {
    ShiftBreak,
} from '../types'

import {
    useEmployeeAvailabilityCheck,
} from '../../employees/hooks/useEmployeeAvailabilityCheck'

import {
    useClients,
} from '../../clients/hooks/useClients'

import {
    useLocations,
} from '../../locations/hooks/useLocations'

import {
    useSites,
} from '../../sites/hooks/useSites'

import {
    useBreakTypes,
} from '../settings/hooks/useBreakTypes'

import {
    useShiftConflictCheck,
} from '../hooks/useShiftConflictCheck'

import {
    DatePicker,
} from '../../components/ui/DatePicker'

import {
    TimePicker,
} from '../../components/ui/TimePicker'

export type ShiftBreakFormValue = {
    id: string
    breakTypeId: string
    startTime: string
    durationMinutes: number
}

export type ShiftRecurrenceFormValue = {
    enabled: boolean
    endDate: string
    daysOfWeek: string[]
}

export type ShiftFormValue = {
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

    billableOt: boolean
    billableOnly: boolean

    notes:
        string | null

    breaks:
        ShiftBreakFormValue[]

    recurrence:
        ShiftRecurrenceFormValue | null
}

export type ShiftFormInitialValues = {
    employeeId:
        string | null

    date: string

    startTime: string

    endTime: string

    clientId: string

    locationId: string

    siteId:
        string | null

    billableOt: boolean
    billableOnly: boolean

    notes:
        string | null

    breaks:
        ShiftBreakFormValue[]

    recurrence?:
        ShiftRecurrenceFormValue | null
}


export type ShiftFormContextValue = {
    clientId: string
    locationId: string
    siteId: string | null
    repeatEnabled: boolean
}

export type ShiftFormOverview = {
    publicationStatus:
        'DRAFT' |
        'PUBLISHED'

    lifecycleStatus:
        'ACTIVE' |
        'IN_PROGRESS' |
        'COMPLETED' |
        'CANCELLED'
}

type ShiftFormModalProps = {
    title: string

    description: string

    submitLabel: string

    submittingLabel: string

    branchId: string

    employees: Employee[]

    initialValues:
        ShiftFormInitialValues

    onClose: () => void

    onSubmit: (
        value:
            ShiftFormValue,
    ) =>
        void |
        Promise<void>

    isSubmitting?: boolean

    errorMessage?:
        string | null

    secondaryAction?:
        ReactNode

    notice?:
        ReactNode

    /*
     * Optional read-only Attendance audit rendered as its own visible section.
     * It intentionally lives outside the collapsed Tasks / Checklists area.
     */
    attendanceContent?:
        ReactNode

    /*
     * Optional operational modules rendered outside the Shift form state.
     * Tasks use this slot so their CRUD lifecycle remains independent from
     * Shift optimistic-concurrency/version updates.
     */
    operationalContent?:
        ReactNode

    /*
     * Lets wrapper modals react to the current Client / Location / Site
     * selection without moving the whole Shift form state upward.
     * CreateShiftModal uses this to preview applicable Task Groups.
     */
    onFormContextChange?: (
        value: ShiftFormContextValue,
    ) => void

    submitDisabled?:
        boolean

    excludeShiftId?:
        string

    overview?:
        ShiftFormOverview

    /*
     * Server-backed break execution data.
     *
     * The normal `breaks` form state represents editable scheduled values.
     * `operationalBreaks` represents actual Clock In / Clock Out activity.
     */
    operationalBreaks?:
        ShiftBreak[]

    allowRepeat?: boolean

    useMilitaryTime?: boolean
}

export function ShiftFormModal({
    title,
    description,
    submitLabel,
    submittingLabel,
    branchId,
    employees,
    initialValues,
    onClose,
    onSubmit,
    isSubmitting = false,
    errorMessage = null,
    secondaryAction,
    notice,
    attendanceContent,
    operationalContent,
    onFormContextChange,
    submitDisabled = false,
    excludeShiftId,
    overview,
    operationalBreaks = [],
    allowRepeat = false,
    useMilitaryTime = false,
}: ShiftFormModalProps) {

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
        initialValues.employeeId ??
        '',
    )

    const [
        date,
        setDate,
    ] = useState(
        initialValues.date,
    )

    const [
        startTime,
        setStartTime,
    ] = useState(
        initialValues.startTime,
    )

    const [
        endTime,
        setEndTime,
    ] = useState(
        initialValues.endTime,
    )

    const [
        clientId,
        setClientId,
    ] = useState(
        initialValues.clientId,
    )

    const [
        locationId,
        setLocationId,
    ] = useState(
        initialValues.locationId,
    )

    const [
        siteId,
        setSiteId,
    ] = useState(
        initialValues.siteId ??
        '',
    )

    const [
        billableOt,
        setBillableOt,
    ] = useState(
        initialValues.billableOt,
    )

    const [
        billableOnly,
        setBillableOnly,
    ] = useState(
        initialValues.billableOnly,
    )

    const [
        notes,
        setNotes,
    ] = useState(
        initialValues.notes ??
        '',
    )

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
        ShiftBreakFormValue[]
    >(
        initialValues.breaks,
    )

    const [
        repeatEnabled,
        setRepeatEnabled,
    ] = useState(
        initialValues.recurrence
            ?.enabled ??
        false,
    )

    const [
        repeatEndDate,
        setRepeatEndDate,
    ] = useState(
        initialValues.recurrence
            ?.endDate ??
        initialValues.date,
    )

    const [
        repeatDaysOfWeek,
        setRepeatDaysOfWeek,
    ] = useState<string[]>(
        initialValues.recurrence
            ?.daysOfWeek ??
        [
            dayOfWeekForDate(
                initialValues.date,
            ),
        ].filter(
            Boolean,
        ),
    )

    /*
     * ------------------------------------------------
     * Employee Availability
     * ------------------------------------------------
     */

    const availabilityRange =
        buildAvailabilityRange(
            date,
            startTime,
            endTime,
        )

    const employeeAvailabilityQuery =
        useEmployeeAvailabilityCheck({
            employeeId,
            startLocalDateTime:
                availabilityRange
                    ?.startLocalDateTime ??
                '',
            endLocalDateTime:
                availabilityRange
                    ?.endLocalDateTime ??
                '',
            enabled:
                Boolean(employeeId) &&
                availabilityRange != null,
        })

    /*
     * ------------------------------------------------
     * Employee Schedule Conflict
     * ------------------------------------------------
     */

    const shiftConflictQuery =
        useShiftConflictCheck({
            employeeId,
            locationId,
            startLocalDateTime:
                availabilityRange
                    ?.startLocalDateTime ??
                '',
            endLocalDateTime:
                availabilityRange
                    ?.endLocalDateTime ??
                '',
            excludeShiftId,
            enabled:
                Boolean(employeeId) &&
                availabilityRange != null,
        })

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
     * Parent Form Context
     * ------------------------------------------------
     *
     * CreateShiftModal needs the current scope before a Shift exists so it
     * can show Task Groups that apply to the selected Location / Site.
     */
    useEffect(
        () => {
            onFormContextChange?.({
                clientId,
                locationId,
                siteId:
                    siteId ||
                    null,
                repeatEnabled:
                    allowRepeat &&
                    repeatEnabled,
            })
        },
        [
            clientId,
            locationId,
            siteId,
            repeatEnabled,
            allowRepeat,
            onFormContextChange,
        ],
    )

    /*
     * ------------------------------------------------
     * Reset
     * ------------------------------------------------
     */

    useEffect(
        () => {

            setEmployeeId(
                initialValues.employeeId ??
                '',
            )

            setDate(
                initialValues.date,
            )

            setStartTime(
                initialValues.startTime,
            )

            setEndTime(
                initialValues.endTime,
            )

            setClientId(
                initialValues.clientId,
            )

            setLocationId(
                initialValues.locationId,
            )

            setSiteId(
                initialValues.siteId ??
                '',
            )

            setBillableOt(
                initialValues.billableOt,
            )

            setBillableOnly(
                initialValues.billableOnly,
            )

            setNotes(
                initialValues.notes ??
                '',
            )

            setBreaks(
                initialValues.breaks,
            )

            setRepeatEnabled(
                initialValues.recurrence
                    ?.enabled ??
                false,
            )

            setRepeatEndDate(
                initialValues.recurrence
                    ?.endDate ??
                initialValues.date,
            )

            setRepeatDaysOfWeek(
                initialValues.recurrence
                    ?.daysOfWeek ??
                [
                    dayOfWeekForDate(
                        initialValues.date,
                    ),
                ].filter(
                    Boolean,
                ),
            )

            setValidationError(
                null,
            )
        },
        [
            initialValues,
        ],
    )

    /*
     * ------------------------------------------------
     * Escape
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
     * Client
     * ------------------------------------------------
     */

    function handleClientChange(
        value: string,
    ) {

        setClientId(
            value,
        )

        setLocationId(
            '',
        )

        setSiteId(
            '',
        )
    }

    /*
     * ------------------------------------------------
     * Location
     * ------------------------------------------------
     */

    function handleLocationChange(
        value: string,
    ) {

        setLocationId(
            value,
        )

        setSiteId(
            '',
        )
    }

    /*
     * ------------------------------------------------
     * Breaks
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
     * Repeat Shift
     * ------------------------------------------------
     */

    function handleRepeatToggle(
        checked: boolean,
    ) {
        setRepeatEnabled(
            checked,
        )

        if (
            checked &&
            repeatDaysOfWeek.length ===
                0
        ) {
            const day =
                dayOfWeekForDate(
                    date,
                )

            if (day) {
                setRepeatDaysOfWeek(
                    [
                        day,
                    ],
                )
            }
        }

        if (
            checked &&
            !repeatEndDate
        ) {
            setRepeatEndDate(
                date,
            )
        }
    }

    function handleRepeatDayToggle(
        day: string,
    ) {
        setRepeatDaysOfWeek(
            (current) =>
                current.includes(
                    day,
                )
                    ? current.filter(
                        (item) =>
                            item !== day,
                    )
                    : [
                        ...current,
                        day,
                    ],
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
         * End time earlier than start
         * means an overnight Shift.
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

        if (
            allowRepeat &&
            repeatEnabled
        ) {
            if (
                !repeatEndDate
            ) {
                setValidationError(
                    'Repeat end date is required.',
                )

                return
            }

            if (
                repeatEndDate <
                date
            ) {
                setValidationError(
                    'Repeat end date must be on or after the shift date.',
                )

                return
            }

            if (
                repeatDaysOfWeek.length ===
                0
            ) {
                setValidationError(
                    'Select at least one repeat day.',
                )

                return
            }
        }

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

            billableOt,

            billableOnly,

            notes:
                notes.trim() ||
                null,

            breaks,

            recurrence:
                allowRepeat &&
                repeatEnabled
                    ? {
                        enabled:
                            true,

                        endDate:
                            repeatEndDate,

                        daysOfWeek:
                            repeatDaysOfWeek,
                    }
                    : null,
        })
    }

    /*
     * ------------------------------------------------
     * Shift Overview
     * ------------------------------------------------
     */

    const selectedEmployee =
        availableEmployees.find(
            (employee) =>
                employee.id ===
                employeeId,
        )

    const selectedClient =
        availableClients.find(
            (client) =>
                client.id ===
                clientId,
        )

    const selectedLocation =
        availableLocations.find(
            (location) =>
                location.id ===
                locationId,
        )

    const selectedSite =
        availableSites.find(
            (site) =>
                site.id ===
                siteId,
        )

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

            <div className="flex max-h-[90vh] w-full max-w-3xl flex-col overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xl">

                {/* Header */}

                <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-6 py-5">

                    <div>

                        <h2 className="text-lg font-semibold text-gray-900">
                            {title}
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            {description}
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

                {notice && (
                    <div className="border-b border-gray-200 px-6 py-4">
                        {notice}
                    </div>
                )}

                {overview && (
                    <div className="border-b border-gray-200 bg-gray-50/70 px-6 py-3">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                            <div>
                                <p className="text-sm font-semibold text-gray-900">
                                    Shift overview
                                </p>

                            </div>

                            <div className="flex flex-wrap gap-2">
                                <StatusBadge
                                    label={
                                        overview.publicationStatus ===
                                        'PUBLISHED'
                                            ? 'Published'
                                            : 'Draft'
                                    }
                                    tone={
                                        overview.publicationStatus ===
                                        'PUBLISHED'
                                            ? 'success'
                                            : 'neutral'
                                    }
                                />

                                <StatusBadge
                                    label={
                                        lifecycleStatusLabel(
                                            overview.lifecycleStatus,
                                        )
                                    }
                                    tone={
                                        lifecycleStatusTone(
                                            overview.lifecycleStatus,
                                        )
                                    }
                                />
                            </div>
                        </div>

                        <div className="mt-2 grid gap-x-5 gap-y-2 sm:grid-cols-3 lg:grid-cols-6">
                            <OverviewItem
                                label="Employee"
                                value={
                                    selectedEmployee
                                        ? employeeName(
                                            selectedEmployee,
                                        )
                                        : 'Open Shift'
                                }
                            />

                            <OverviewItem
                                label="Client"
                                value={
                                    selectedClient
                                        ?.name ??
                                    'Not selected'
                                }
                            />

                            <OverviewItem
                                label="Location"
                                value={
                                    selectedLocation
                                        ?.name ??
                                    'Not selected'
                                }
                            />

                            <OverviewItem
                                label="Site"
                                value={
                                    selectedSite
                                        ?.name ??
                                    'No site'
                                }
                            />

                            <OverviewItem
                                label="Schedule"
                                value={
                                    date &&
                                    startTime &&
                                    endTime
                                        ? `${formatOverviewDate(
                                            date,
                                        )} · ${formatOverviewTime(
                                            startTime,
                                            useMilitaryTime,
                                        )}–${formatOverviewTime(
                                            endTime,
                                            useMilitaryTime,
                                        )}`
                                        : 'Incomplete'
                                }
                            />

                            <OverviewItem
                                label="Breaks"
                                value={
                                    breaks.length ===
                                    1
                                        ? '1 break'
                                        : `${breaks.length} breaks`
                                }
                            />
                        </div>

                        <div className="mt-2 flex flex-wrap gap-2">
                            {billableOt && (
                                <StatusBadge
                                    label="Billable OT"
                                    tone="brand"
                                />
                            )}

                            {billableOnly && (
                                <StatusBadge
                                    label="Billable Only"
                                    tone="brand"
                                />
                            )}

                            {!billableOt &&
                                !billableOnly && (
                                    <span className="text-xs text-gray-500">
                                        No billing flags enabled.
                                    </span>
                                )}
                        </div>

                        {operationalBreaks.length > 0 && (
                            <div className="mt-5 border-t border-gray-200 pt-4">
                                <div className="flex items-center justify-between gap-3">
                                    <div>
                                        <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                                            Break activity
                                        </p>

                                        <p className="mt-1 text-xs text-gray-500">
                                            Actual break activity reported by the employee.
                                        </p>
                                    </div>
                                </div>

                                <div className="mt-3 space-y-2">
                                    {operationalBreaks.map(
                                        (
                                            breakItem,
                                            index,
                                        ) => {
                                            const breakType =
                                                breakTypes.find(
                                                    (
                                                        item,
                                                    ) =>
                                                        item.id ===
                                                        breakItem.breakTypeId,
                                                )

                                            const breakStatus =
                                                getBreakOperationalStatus(
                                                    breakItem,
                                                )

                                            return (
                                                <div
                                                    key={
                                                        breakItem.id
                                                    }
                                                    className="flex flex-col gap-2 rounded-lg border border-gray-200 bg-white px-3 py-3 sm:flex-row sm:items-center sm:justify-between"
                                                >
                                                    <div>
                                                        <div className="flex flex-wrap items-center gap-2">
                                                            <p className="text-sm font-medium text-gray-900">
                                                                {breakType?.name ??
                                                                    `Break ${index + 1}`}
                                                            </p>

                                                            <StatusBadge
                                                                label={
                                                                    breakStatus.label
                                                                }
                                                                tone={
                                                                    breakStatus.tone
                                                                }
                                                            />
                                                        </div>

                                                        <p className="mt-1 text-xs text-gray-500">
                                                            {formatScheduledBreak(
                                                                breakItem,
                                                                useMilitaryTime,
                                                            )}
                                                            {' · '}
                                                            {breakItem.durationMinutes}
                                                            {' min'}
                                                        </p>
                                                    </div>

                                                    <div className="text-left sm:text-right">
                                                        <p className="text-xs font-medium text-gray-700">
                                                            {formatActualBreakActivity(
                                                                breakItem,
                                                                selectedLocation?.timezone ??
                                                                    null,
                                                                useMilitaryTime,
                                                            )}
                                                        </p>

                                                        <p className="mt-1 text-[11px] text-gray-500">
                                                            Actual time
                                                        </p>
                                                    </div>
                                                </div>
                                            )
                                        },
                                    )}
                                </div>
                            </div>
                        )}
                    </div>
                )}

                {/*
                 * Shift fields and operational modules share one scroll area.
                 *
                 * Tasks stay outside the Shift form because ShiftTasksPanel
                 * owns its own forms. Rendering it after the Shift form also
                 * keeps it from blocking the normal editing workflow.
                 */}
                <div className="min-h-0 flex-1 overflow-y-auto">

                    <form
                        id="shift-form-modal-form"

                        onSubmit={
                            handleSubmit
                        }

                        className="space-y-6 px-6 py-5"
                    >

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

                                disabled={
                                    isSubmitting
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

                            {employeeId &&
                                availabilityRange &&
                                employeeAvailabilityQuery.isLoading && (
                                    <p className="mt-2 text-xs text-gray-500">
                                        Checking employee availability...
                                    </p>
                                )}

                            {employeeId &&
                                availabilityRange &&
                                employeeAvailabilityQuery.data &&
                                !employeeAvailabilityQuery.data.available && (
                                    <div className="mt-3 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2.5">
                                        <p className="text-sm font-semibold text-amber-800">
                                            Employee unavailable
                                        </p>
                                        <p className="mt-1 text-xs text-amber-700">
                                            This employee is unavailable during part or all of this shift. You can still save the assignment.
                                        </p>
                                    </div>
                                )}

                            {employeeId &&
                                availabilityRange &&
                                employeeAvailabilityQuery.isError && (
                                    <p className="mt-2 text-xs text-amber-700">
                                        Unable to verify employee availability. You can still save the shift.
                                    </p>
                                )}

                            {employeeId &&
                                availabilityRange &&
                                shiftConflictQuery.isLoading && (
                                    <p className="mt-2 text-xs text-gray-500">
                                        Checking schedule conflicts...
                                    </p>
                                )}

                            {employeeId &&
                                availabilityRange &&
                                shiftConflictQuery.data?.conflict && (
                                    <div className="mt-3 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2.5">
                                        <p className="text-sm font-semibold text-amber-800">
                                            Schedule conflict
                                        </p>
                                        <p className="mt-1 text-xs text-amber-700">
                                            This employee already has another shift during part or all of this time. You can still save the assignment.
                                        </p>
                                    </div>
                                )}

                            {employeeId &&
                                availabilityRange &&
                                shiftConflictQuery.isError && (
                                    <p className="mt-2 text-xs text-amber-700">
                                        Unable to verify schedule conflicts. You can still save the shift.
                                    </p>
                                )}

                        </Field>

                        {/* Date + Time */}

                        <div className="grid gap-4 sm:grid-cols-3">

                            <Field
                                label="Date"
                                required
                            >

                                <DatePicker
                                    value={
                                        date
                                    }
                                    onChange={
                                        setDate
                                    }
                                    disabled={
                                        isSubmitting
                                    }
                                />

                            </Field>

                            <Field
                                label="Start Time"
                                required
                            >

                                <TimePicker
                                    value={
                                        startTime
                                    }
                                    useMilitaryTime={
                                        useMilitaryTime
                                    }
                                    onChange={
                                        setStartTime
                                    }
                                    disabled={
                                        isSubmitting
                                    }
                                />

                            </Field>

                            <Field
                                label="End Time"
                                required
                            >

                                <TimePicker
                                    value={
                                        endTime
                                    }
                                    useMilitaryTime={
                                        useMilitaryTime
                                    }
                                    onChange={
                                        setEndTime
                                    }
                                    disabled={
                                        isSubmitting
                                    }
                                />

                            </Field>

                        </div>

                        {allowRepeat && (
                            <div className="rounded-xl border border-gray-200 bg-gray-50/70 p-4">

                                <label className="flex cursor-pointer items-start gap-3">

                                    <input
                                        type="checkbox"
                                        checked={
                                            repeatEnabled
                                        }
                                        onChange={(
                                            event,
                                        ) =>
                                            handleRepeatToggle(
                                                event.target.checked,
                                            )
                                        }
                                        disabled={
                                            isSubmitting
                                        }
                                        className="mt-0.5 size-4 rounded border-gray-300"
                                    />

                                    <span>
                                        <span className="block text-sm font-semibold text-gray-900">
                                            Repeat shift
                                        </span>

                                        <span className="mt-1 block text-xs text-gray-500">
                                            Create this shift on selected weekdays through an end date.
                                        </span>
                                    </span>

                                </label>

                                {repeatEnabled && (
                                    <div className="mt-4 border-t border-gray-200 pt-4">

                                        <div>
                                            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                                                Repeat on
                                            </p>

                                            <div className="mt-2 flex flex-wrap gap-2">
                                                {repeatDayOptions.map(
                                                    (
                                                        option,
                                                    ) => {

                                                        const selected =
                                                            repeatDaysOfWeek
                                                                .includes(
                                                                    option.value,
                                                                )

                                                        return (
                                                            <button
                                                                key={
                                                                    option.value
                                                                }
                                                                type="button"
                                                                onClick={() =>
                                                                    handleRepeatDayToggle(
                                                                        option.value,
                                                                    )
                                                                }
                                                                disabled={
                                                                    isSubmitting
                                                                }
                                                                className={[
                                                                    'rounded-lg border px-3 py-2 text-xs font-semibold transition',
                                                                    selected
                                                                        ? 'border-gray-900 bg-gray-900 text-white'
                                                                        : 'border-gray-200 bg-white text-gray-700 hover:bg-gray-50',
                                                                    isSubmitting
                                                                        ? 'cursor-not-allowed opacity-50'
                                                                        : '',
                                                                ].join(
                                                                    ' ',
                                                                )}
                                                            >
                                                                {option.label}
                                                            </button>
                                                        )
                                                    },
                                                )}
                                            </div>
                                        </div>

                                        <div className="mt-4 max-w-xs">
                                            <Field
                                                label="Repeat Until"
                                                required
                                            >
                                                <DatePicker
                                                    value={
                                                        repeatEndDate
                                                    }
                                                    onChange={
                                                        setRepeatEndDate
                                                    }
                                                    disabled={
                                                        isSubmitting
                                                    }
                                                />
                                            </Field>
                                        </div>

                                        <p className="mt-3 text-xs text-gray-500">
                                            Each occurrence keeps the same employee, client, location, site, times, breaks, notes, and billing options.
                                        </p>

                                    </div>
                                )}

                            </div>
                        )}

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
                                    isSubmitting ||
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
                                    isSubmitting ||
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
                                    isSubmitting ||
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

                        {/* Billing */}

                        <div className="border-t border-gray-200 pt-6">

                            <div>
                                <h3 className="text-sm font-semibold text-gray-900">
                                    Billing
                                </h3>

                                <p className="mt-1 text-xs text-gray-500">
                                    Configure how this shift should be handled for client billing.
                                </p>
                            </div>

                            <div className="mt-4 grid gap-3 sm:grid-cols-2">

                                <label className="flex cursor-pointer items-start gap-3 rounded-xl border border-gray-200 bg-white p-4 shadow-xs transition hover:bg-gray-50">

                                    <input
                                        type="checkbox"
                                        checked={
                                            billableOt
                                        }
                                        onChange={(
                                            event,
                                        ) =>
                                            setBillableOt(
                                                event.target.checked,
                                            )
                                        }
                                        disabled={
                                            isSubmitting
                                        }
                                        className="mt-0.5 size-4 rounded border-gray-300"
                                    />

                                    <span>
                                        <span className="block text-sm font-semibold text-gray-900">
                                            Billable OT
                                        </span>

                                        <span className="mt-1 block text-xs text-gray-500">
                                            Allow overtime associated with this shift to be billed to the client.
                                        </span>
                                    </span>

                                </label>

                                <label className="flex cursor-pointer items-start gap-3 rounded-xl border border-gray-200 bg-white p-4 shadow-xs transition hover:bg-gray-50">

                                    <input
                                        type="checkbox"
                                        checked={
                                            billableOnly
                                        }
                                        onChange={(
                                            event,
                                        ) =>
                                            setBillableOnly(
                                                event.target.checked,
                                            )
                                        }
                                        disabled={
                                            isSubmitting
                                        }
                                        className="mt-0.5 size-4 rounded border-gray-300"
                                    />

                                    <span>
                                        <span className="block text-sm font-semibold text-gray-900">
                                            Billable Only
                                        </span>

                                        <span className="mt-1 block text-xs text-gray-500">
                                            Mark this shift for billing-only handling.
                                        </span>
                                    </span>

                                </label>

                            </div>

                        </div>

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
                                        isSubmitting ||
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
                                        No breaks added.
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

                                                        <TimePicker
                                                            useMilitaryTime={
                                                                useMilitaryTime
                                                            }
                                                            value={
                                                                breakItem.startTime
                                                            }
                                                            onChange={(
                                                                value,
                                                            ) =>
                                                                handleBreakStartTimeChange(
                                                                    breakItem.id,
                                                                    value,
                                                                )
                                                            }
                                                            disabled={
                                                                isSubmitting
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
                                    Types are available.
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

                                disabled={
                                    isSubmitting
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

                    </form>

                    {attendanceContent && (
                        <div className="border-t border-gray-200 px-6 py-4">
                            {attendanceContent}
                        </div>
                    )}

                    {operationalContent && (
                        <div className="border-t border-gray-200 px-6 py-4">

                            {/*
                             * Tasks are deliberately the last section and
                             * collapsed by default. A large task list therefore
                             * never consumes the modal's editing viewport.
                             */}
                            <details className="group rounded-lg border border-gray-200 bg-white">

                                <summary className="flex cursor-pointer list-none items-center justify-between gap-3 px-4 py-3">

                                    <div>
                                        <p className="text-sm font-semibold text-gray-900">
                                            Tasks / Checklists
                                        </p>

                                        <p className="mt-0.5 text-xs text-gray-500">
                                            Manage Task Groups and individual Shift tasks.
                                        </p>
                                    </div>

                                    <span
                                        aria-hidden="true"
                                        className="text-sm text-gray-400 transition-transform group-open:rotate-180"
                                    >
                                        ▾
                                    </span>

                                </summary>

                                <div className="border-t border-gray-200">
                                    {operationalContent}
                                </div>

                            </details>

                        </div>
                    )}

                </div>

                {/* Footer */}

                <div className="flex items-center justify-between gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">

                        {/* Secondary Action */}

                        <div>
                            {secondaryAction}
                        </div>

                        {/* Main Actions */}

                        <div className="flex items-center gap-3">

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

                                form="shift-form-modal-form"

                                disabled={
                                isSubmitting ||
                                submitDisabled
                            }

                                className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                {isSubmitting
                                    ? submittingLabel
                                    : submitLabel}
                            </button>

                        </div>

                </div>

            </div>

        </div>
    )
}


const repeatDayOptions = [
    {
        value:
            'MONDAY',
        label:
            'Mon',
    },
    {
        value:
            'TUESDAY',
        label:
            'Tue',
    },
    {
        value:
            'WEDNESDAY',
        label:
            'Wed',
    },
    {
        value:
            'THURSDAY',
        label:
            'Thu',
    },
    {
        value:
            'FRIDAY',
        label:
            'Fri',
    },
    {
        value:
            'SATURDAY',
        label:
            'Sat',
    },
    {
        value:
            'SUNDAY',
        label:
            'Sun',
    },
] as const

function dayOfWeekForDate(
    value: string,
): string {

    if (!value) {
        return ''
    }

    const date =
        new Date(
            `${value}T12:00:00`,
        )

    if (
        Number.isNaN(
            date.getTime(),
        )
    ) {
        return ''
    }

    const days = [
        'SUNDAY',
        'MONDAY',
        'TUESDAY',
        'WEDNESDAY',
        'THURSDAY',
        'FRIDAY',
        'SATURDAY',
    ]

    return days[
        date.getDay()
    ] ?? ''
}

type OverviewItemProps = {
    label: string
    value: string
}

function OverviewItem({
    label,
    value,
}: OverviewItemProps) {
    return (
        <div className="min-w-0">
            <p className="text-[10px] font-medium uppercase tracking-wide text-gray-400">
                {label}
            </p>

            <p className="truncate text-xs font-semibold text-gray-900">
                {value}
            </p>
        </div>
    )
}

type StatusBadgeProps = {
    label: string
    tone:
        | 'neutral'
        | 'success'
        | 'warning'
        | 'danger'
        | 'brand'
}


type LifecycleTone =
    | 'neutral'
    | 'success'
    | 'warning'
    | 'danger'
    | 'brand'

function lifecycleStatusLabel(
    status:
        ShiftFormOverview['lifecycleStatus'],
) {
    switch (status) {
        case 'IN_PROGRESS':
            return 'In progress'

        case 'COMPLETED':
            return 'Completed'

        case 'CANCELLED':
            return 'Cancelled'

        case 'ACTIVE':
        default:
            return 'Active'
    }
}

function lifecycleStatusTone(
    status:
        ShiftFormOverview['lifecycleStatus'],
): LifecycleTone {
    switch (status) {
        case 'IN_PROGRESS':
            return 'warning'

        case 'COMPLETED':
            return 'success'

        case 'CANCELLED':
            return 'danger'

        case 'ACTIVE':
        default:
            return 'neutral'
    }
}

function getBreakOperationalStatus(
    breakItem: ShiftBreak,
): {
    label: string
    tone: LifecycleTone
} {
    if (
        breakItem.employeeClockInUtc &&
        breakItem.employeeClockOutUtc
    ) {
        return {
            label: 'Completed',
            tone: 'success',
        }
    }

    if (
        breakItem.employeeClockInUtc &&
        !breakItem.employeeClockOutUtc
    ) {
        return {
            label: 'On break',
            tone: 'warning',
        }
    }

    return {
        label: 'Scheduled',
        tone: 'neutral',
    }
}

function formatScheduledBreak(
    breakItem: ShiftBreak,
    useMilitaryTime: boolean,
) {
    if (!breakItem.startLocalDateTime) {
        return 'Flexible time'
    }

    const startLabel =
        formatLocalScheduleTime(
            breakItem.startLocalDateTime,
            useMilitaryTime,
        )

    if (!breakItem.endLocalDateTime) {
        return startLabel
    }

    const endLabel =
        formatLocalScheduleTime(
            breakItem.endLocalDateTime,
            useMilitaryTime,
        )

    return `${startLabel}–${endLabel}`
}

function formatActualBreakActivity(
    breakItem: ShiftBreak,
    timeZone: string | null,
    useMilitaryTime: boolean,
) {
    if (!breakItem.employeeClockInUtc) {
        return 'Not started'
    }

    const start =
        formatUtcScheduleTime(
            breakItem.employeeClockInUtc,
            timeZone,
            useMilitaryTime,
        )

    if (!breakItem.employeeClockOutUtc) {
        return `Started ${start}`
    }

    const end =
        formatUtcScheduleTime(
            breakItem.employeeClockOutUtc,
            timeZone,
            useMilitaryTime,
        )

    return `${start}–${end}`
}

function formatLocalScheduleTime(
    value: string,
    useMilitaryTime: boolean,
): string {
    const time =
        value.includes('T')
            ? value.split('T')[1]
            : value

    const match =
        /^(\d{2}):(\d{2})/
            .exec(time)

    if (!match) {
        return value
    }

    const hour = Number(match[1])
    const minute = match[2]

    if (useMilitaryTime) {
        return `${String(hour).padStart(2, '0')}${minute}`
    }

    const period = hour >= 12 ? 'PM' : 'AM'
    const displayHour = hour % 12 || 12

    return `${String(displayHour).padStart(2, '0')}:${minute} ${period}`
}

function formatUtcScheduleTime(
    value: string,
    timeZone: string | null,
    useMilitaryTime: boolean,
): string {
    const date = new Date(value)

    if (Number.isNaN(date.getTime())) {
        return value
    }

    const formatter =
        new Intl.DateTimeFormat(
            'en-US',
            {
                hour: '2-digit',
                minute: '2-digit',
                hour12:
                    !useMilitaryTime,
                ...(timeZone
                    ? { timeZone }
                    : {}),
            },
        )

    const parts = formatter.formatToParts(date)
    const hour = parts.find((part) => part.type === 'hour')?.value
    const minute = parts.find((part) => part.type === 'minute')?.value

    if (!hour || !minute) {
        return formatter.format(date)
    }

    if (useMilitaryTime) {
        return `${hour}${minute}`
    }

    const dayPeriod =
        parts.find((part) => part.type === 'dayPeriod')?.value ?? ''

    return `${hour}:${minute} ${dayPeriod}`.trim()
}

function StatusBadge({
    label,
    tone,
}: StatusBadgeProps) {
    const toneClass =
        tone === 'success'
            ? 'border-green-200 bg-green-50 text-green-700'
            : tone === 'warning'
                ? 'border-amber-200 bg-amber-50 text-amber-700'
                : tone === 'danger'
                    ? 'border-red-200 bg-red-50 text-red-700'
                    : tone === 'brand'
                        ? 'border-blue-200 bg-blue-50 text-blue-700'
                        : 'border-gray-200 bg-white text-gray-700'

    return (
        <span
            className={[
                'inline-flex items-center rounded-full border px-2.5 py-1 text-xs font-semibold',
                toneClass,
            ].join(
                ' ',
            )}
        >
            {label}
        </span>
    )
}

function formatOverviewDate(
    value: string,
) {
    const [
        year,
        month,
        day,
    ] =
        value.split(
            '-',
        )

    if (
        !year ||
        !month ||
        !day
    ) {
        return value
    }

    return `${month}/${day}/${year}`
}

function formatOverviewTime(
    value: string,
    useMilitaryTime: boolean,
) {
    const [
        hourValue,
        minuteValue,
    ] =
        value.split(
            ':',
        )

    const hour =
        Number(
            hourValue,
        )

    const minute =
        minuteValue ??
        '00'

    if (
        !Number.isFinite(
            hour,
        )
    ) {
        return value
    }

    if (useMilitaryTime) {
        return `${String(hour).padStart(2, '0')}${minute}`
    }

    const period =
        hour >= 12
            ? 'PM'
            : 'AM'

    const displayHour =
        hour % 12 ||
        12

    return `${String(displayHour).padStart(2, '0')}:${minute} ${period}`
}

function Field({
    label,
    required = false,
    children,
}: {
    label: string

    required?: boolean

    children:
        ReactNode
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

const inputClass =
    'block w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-xs outline-none transition focus:border-gray-400 focus:ring-2 focus:ring-gray-100 disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500'

function buildAvailabilityRange(
    date: string,
    startTime: string,
    endTime: string,
): {
    startLocalDateTime: string
    endLocalDateTime: string
} | null {
    if (
        !date ||
        !startTime ||
        !endTime
    ) {
        return null
    }

    const start = new Date(
        `${date}T${startTime}:00`,
    )

    const end = new Date(
        `${date}T${endTime}:00`,
    )

    if (
        Number.isNaN(start.getTime()) ||
        Number.isNaN(end.getTime())
    ) {
        return null
    }

    if (end <= start) {
        end.setDate(
            end.getDate() + 1,
        )
    }

    return {
        startLocalDateTime:
            `${date}T${startTime}:00`,
        endLocalDateTime:
            toLocalDateTimeString(end),
    }
}

function toLocalDateTimeString(
    date: Date,
): string {
    const year = date.getFullYear()
    const month = String(
        date.getMonth() + 1,
    ).padStart(2, '0')
    const day = String(
        date.getDate(),
    ).padStart(2, '0')
    const hours = String(
        date.getHours(),
    ).padStart(2, '0')
    const minutes = String(
        date.getMinutes(),
    ).padStart(2, '0')

    return `${year}-${month}-${day}T${hours}:${minutes}:00`
}
