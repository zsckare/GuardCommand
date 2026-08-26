import {
    useEffect,
    useState,
    type FormEvent,
} from 'react'

import {
    ApiError,
} from '../../../api/apiError'

import {
    useBreakTypes,
} from '../hooks/useBreakTypes'

import {
    useCreateBreakType,
} from '../hooks/useCreateBreakType'

import {
    useUpdateBreakType,
} from '../hooks/useUpdateBreakType'

import type {
    BreakTreatment,
    BreakType,
    BreakTypeStatus,
    CreateBreakTypeRequest,
    UpdateBreakTypeRequest,
} from '../types'

const TREATMENTS: Array<{
    value: BreakTreatment
    label: string
    description: string
}> = [
    {
        value: 'NONE',
        label: 'None',
        description:
            'The break does not contribute time.',
    },
    {
        value: 'BASE',
        label: 'Base',
        description:
            'The break contributes base time.',
    },
    {
        value: 'WORK',
        label: 'Work',
        description:
            'The break contributes work time.',
    },
]

export function BreakTypesTab() {
    const breakTypesQuery =
        useBreakTypes()

    const createBreakType =
        useCreateBreakType()

    const updateBreakType =
        useUpdateBreakType()

    const [
        editor,
        setEditor,
    ] = useState<
        | {
              mode: 'create'
              breakType: null
          }
        | {
              mode: 'edit'
              breakType: BreakType
          }
        | null
    >(null)

    if (breakTypesQuery.isLoading) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center text-sm text-gray-500 shadow-xs">
                Loading break types...
            </div>
        )
    }

    if (
        breakTypesQuery.isError ||
        !breakTypesQuery.data
    ) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                <p className="text-sm font-semibold text-gray-900">
                    Unable to load break types
                </p>

                <p className="mt-1 text-sm text-gray-500">
                    {breakTypesQuery.error instanceof
                    ApiError
                        ? breakTypesQuery.error
                              .message
                        : 'An unexpected error occurred.'}
                </p>
            </div>
        )
    }

    const breakTypes =
        breakTypesQuery.data

    return (
        <div className="space-y-6">
            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex items-start justify-between gap-6 border-b border-gray-200 px-6 py-5">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            Break Types
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Configure the break types
                            available when scheduling
                            employee shifts.
                        </p>
                    </div>

                    <button
                        type="button"
                        onClick={() =>
                            setEditor({
                                mode: 'create',
                                breakType: null,
                            })
                        }
                        className="inline-flex h-10 shrink-0 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800"
                    >
                        + Add Break Type
                    </button>
                </div>

                {breakTypes.length === 0 ? (
                    <EmptyState
                        onCreate={() =>
                            setEditor({
                                mode: 'create',
                                breakType: null,
                            })
                        }
                    />
                ) : (
                    <BreakTypesTable
                        breakTypes={
                            breakTypes
                        }
                        onEdit={(
                            breakType,
                        ) =>
                            setEditor({
                                mode: 'edit',
                                breakType,
                            })
                        }
                    />
                )}
            </div>

            {editor && (
                <BreakTypeEditor
                    mode={editor.mode}
                    breakType={
                        editor.breakType
                    }
                    createMutation={
                        createBreakType
                    }
                    updateMutation={
                        updateBreakType
                    }
                    onClose={() =>
                        setEditor(null)
                    }
                />
            )}
        </div>
    )
}

function BreakTypesTable({
    breakTypes,
    onEdit,
}: {
    breakTypes: BreakType[]
    onEdit: (
        breakType: BreakType,
    ) => void
}) {
    return (
        <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-gray-200">
                <thead className="bg-gray-50">
                    <tr>
                        <TableHeader>
                            Code
                        </TableHeader>

                        <TableHeader>
                            Name
                        </TableHeader>

                        <TableHeader>
                            Duration
                        </TableHeader>

                        <TableHeader>
                            Payroll
                        </TableHeader>

                        <TableHeader>
                            Billing
                        </TableHeader>

                        <TableHeader>
                            Status
                        </TableHeader>

                        <TableHeader align="right">
                            Actions
                        </TableHeader>
                    </tr>
                </thead>

                <tbody className="divide-y divide-gray-200 bg-white">
                    {breakTypes.map(
                        (breakType) => (
                            <tr
                                key={
                                    breakType.id
                                }
                                className="hover:bg-gray-50"
                            >
                                <TableCell>
                                    <span className="font-mono text-xs font-medium text-gray-700">
                                        {
                                            breakType.code
                                        }
                                    </span>
                                </TableCell>

                                <TableCell>
                                    <span className="font-medium text-gray-900">
                                        {
                                            breakType.name
                                        }
                                    </span>
                                </TableCell>

                                <TableCell>
                                    {breakType.defaultDurationMinutes !=
                                    null
                                        ? `${breakType.defaultDurationMinutes} min`
                                        : '—'}
                                </TableCell>

                                <TableCell>
                                    <TreatmentBadge
                                        value={
                                            breakType.payrollTreatment
                                        }
                                    />
                                </TableCell>

                                <TableCell>
                                    <TreatmentBadge
                                        value={
                                            breakType.billingTreatment
                                        }
                                    />
                                </TableCell>

                                <TableCell>
                                    <StatusBadge
                                        status={
                                            breakType.status
                                        }
                                    />
                                </TableCell>

                                <TableCell align="right">
                                    <button
                                        type="button"
                                        onClick={() =>
                                            onEdit(
                                                breakType,
                                            )
                                        }
                                        className="text-sm font-semibold text-gray-700 hover:text-gray-950"
                                    >
                                        Edit
                                    </button>
                                </TableCell>
                            </tr>
                        ),
                    )}
                </tbody>
            </table>
        </div>
    )
}

function BreakTypeEditor({
    mode,
    breakType,
    createMutation,
    updateMutation,
    onClose,
}: {
    mode: 'create' | 'edit'

    breakType: BreakType | null

    createMutation:
        ReturnType<
            typeof useCreateBreakType
        >

    updateMutation:
        ReturnType<
            typeof useUpdateBreakType
        >

    onClose: () => void
}) {
    const [
        code,
        setCode,
    ] = useState('')

    const [
        name,
        setName,
    ] = useState('')

    const [
        defaultDuration,
        setDefaultDuration,
    ] = useState('')

    const [
        payrollTreatment,
        setPayrollTreatment,
    ] = useState<BreakTreatment>(
        'NONE',
    )

    const [
        billingTreatment,
        setBillingTreatment,
    ] = useState<BreakTreatment>(
        'NONE',
    )

    const [
        status,
        setStatus,
    ] = useState<BreakTypeStatus>(
        'ACTIVE',
    )

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(
        null,
    )

    useEffect(() => {
        if (!breakType) {
            setCode('')
            setName('')
            setDefaultDuration('')
            setPayrollTreatment(
                'NONE',
            )
            setBillingTreatment(
                'NONE',
            )
            setStatus('ACTIVE')

            return
        }

        setCode(
            breakType.code,
        )

        setName(
            breakType.name,
        )

        setDefaultDuration(
            breakType.defaultDurationMinutes !=
                null
                ? String(
                      breakType.defaultDurationMinutes,
                  )
                : '',
        )

        setPayrollTreatment(
            breakType.payrollTreatment,
        )

        setBillingTreatment(
            breakType.billingTreatment,
        )

        setStatus(
            breakType.status,
        )
    }, [breakType])

    const mutation =
        mode === 'create'
            ? createMutation
            : updateMutation

    const apiError =
        mutation.error instanceof ApiError
            ? mutation.error
            : null

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        const normalizedCode =
            code.trim().toUpperCase()

        const normalizedName =
            name.trim()

        if (!normalizedCode) {
            setValidationError(
                'Code is required.',
            )

            return
        }

        if (!normalizedName) {
            setValidationError(
                'Name is required.',
            )

            return
        }

        let duration:
            number | null =
            null

        if (
            defaultDuration.trim() !==
            ''
        ) {
            duration =
                Number(
                    defaultDuration,
                )

            if (
                !Number.isInteger(
                    duration,
                ) ||
                duration <= 0
            ) {
                setValidationError(
                    'Default duration must be a positive whole number.',
                )

                return
            }
        }

        try {
            if (mode === 'create') {
                const request:
                    CreateBreakTypeRequest =
                    {
                        code:
                            normalizedCode,

                        name:
                            normalizedName,

                        defaultDurationMinutes:
                            duration,

                        payrollTreatment,

                        billingTreatment,
                    }

                await createMutation
                    .mutateAsync(
                        request,
                    )
            } else {
                if (!breakType) {
                    return
                }

                const request:
                    UpdateBreakTypeRequest =
                    {
                        code:
                            normalizedCode,

                        name:
                            normalizedName,

                        defaultDurationMinutes:
                            duration,

                        payrollTreatment,

                        billingTreatment,

                        status,
                    }

                await updateMutation
                    .mutateAsync({
                        breakTypeId:
                            breakType.id,

                        request,
                    })
            }

            onClose()
        } catch {
            // Rendered below.
        }
    }

    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4"
            role="presentation"
            onMouseDown={(
                event,
            ) => {
                if (
                    event.target ===
                    event.currentTarget
                ) {
                    onClose()
                }
            }}
        >
            <div
                role="dialog"
                aria-modal="true"
                aria-labelledby="break-type-editor-title"
                className="w-full max-w-2xl overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xl"
            >
                <div className="flex items-start justify-between gap-6 border-b border-gray-200 px-6 py-5">
                    <div>
                        <h2
                            id="break-type-editor-title"
                            className="text-base font-semibold text-gray-900"
                        >
                            {mode ===
                            'create'
                                ? 'Add Break Type'
                                : 'Edit Break Type'}
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Configure how this
                            break affects payroll
                            and billing.
                        </p>
                    </div>

                    <button
                        type="button"
                        onClick={onClose}
                        className="rounded-lg px-2 py-1 text-xl leading-none text-gray-400 hover:bg-gray-100 hover:text-gray-700"
                        aria-label="Close"
                    >
                        ×
                    </button>
                </div>

                <form
                    onSubmit={
                        handleSubmit
                    }
                >
                    <div className="space-y-6 px-6 py-6">
                        {(validationError ||
                            mutation.isError) && (
                            <div
                                role="alert"
                                className="rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                            >
                                <p className="text-sm font-semibold text-red-800">
                                    Unable to save
                                    break type
                                </p>

                                <p className="mt-1 text-sm text-red-700">
                                    {validationError ??
                                        apiError?.message ??
                                        'An unexpected error occurred.'}
                                </p>
                            </div>
                        )}

                        <div className="grid gap-5 sm:grid-cols-2">
                            <Field
                                label="Code"
                                required
                            >
                                <input
                                    value={
                                        code
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setCode(
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    placeholder="MEAL_30"
                                    className={inputClassName}
                                />
                            </Field>

                            <Field
                                label="Name"
                                required
                            >
                                <input
                                    value={
                                        name
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setName(
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    placeholder="Meal Break"
                                    className={inputClassName}
                                />
                            </Field>
                        </div>

                        <Field
                            label="Default Duration"
                            description="Optional default duration used when adding this break to a shift."
                        >
                            <div className="flex max-w-xs items-center gap-3">
                                <input
                                    type="number"
                                    min="1"
                                    step="1"
                                    value={
                                        defaultDuration
                                    }
                                    onChange={(
                                        event,
                                    ) =>
                                        setDefaultDuration(
                                            event
                                                .target
                                                .value,
                                        )
                                    }
                                    placeholder="30"
                                    className={inputClassName}
                                />

                                <span className="shrink-0 text-sm text-gray-500">
                                    minutes
                                </span>
                            </div>
                        </Field>

                        <div className="grid gap-5 sm:grid-cols-2">
                            <TreatmentField
                                label="Payroll Treatment"
                                value={
                                    payrollTreatment
                                }
                                onChange={
                                    setPayrollTreatment
                                }
                            />

                            <TreatmentField
                                label="Billing Treatment"
                                value={
                                    billingTreatment
                                }
                                onChange={
                                    setBillingTreatment
                                }
                            />
                        </div>

                        {mode ===
                            'edit' && (
                            <Field
                                label="Status"
                                description="Inactive break types remain available on historical shifts but cannot be assigned to new shifts."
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
                                                .value as
                                                BreakTypeStatus,
                                        )
                                    }
                                    className={inputClassName}
                                >
                                    <option value="ACTIVE">
                                        Active
                                    </option>

                                    <option value="INACTIVE">
                                        Inactive
                                    </option>
                                </select>
                            </Field>
                        )}
                    </div>

                    <div className="flex justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                        <button
                            type="button"
                            onClick={
                                onClose
                            }
                            disabled={
                                mutation.isPending
                            }
                            className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                mutation.isPending
                            }
                            className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {mutation.isPending
                                ? 'Saving...'
                                : mode ===
                                    'create'
                                  ? 'Add Break Type'
                                  : 'Save Changes'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    )
}

function TreatmentField({
    label,
    value,
    onChange,
}: {
    label: string
    value: BreakTreatment
    onChange: (
        value: BreakTreatment,
    ) => void
}) {
    const treatment =
        TREATMENTS.find(
            (item) =>
                item.value === value,
        )

    return (
        <Field
            label={label}
            description={
                treatment?.description
            }
        >
            <select
                value={value}
                onChange={(event) =>
                    onChange(
                        event.target
                            .value as
                            BreakTreatment,
                    )
                }
                className={inputClassName}
            >
                {TREATMENTS.map(
                    (treatment) => (
                        <option
                            key={
                                treatment.value
                            }
                            value={
                                treatment.value
                            }
                        >
                            {
                                treatment.label
                            }
                        </option>
                    ),
                )}
            </select>
        </Field>
    )
}

function TreatmentBadge({
    value,
}: {
    value: BreakTreatment
}) {
    return (
        <span className="inline-flex rounded-md bg-gray-100 px-2 py-1 text-xs font-semibold text-gray-700">
            {value}
        </span>
    )
}

function StatusBadge({
    status,
}: {
    status: BreakTypeStatus
}) {
    return (
        <span
            className={[
                'inline-flex rounded-full px-2.5 py-1 text-xs font-semibold',
                status === 'ACTIVE'
                    ? 'bg-green-50 text-green-700'
                    : 'bg-gray-100 text-gray-600',
            ].join(' ')}
        >
            {status === 'ACTIVE'
                ? 'Active'
                : 'Inactive'}
        </span>
    )
}

function EmptyState({
    onCreate,
}: {
    onCreate: () => void
}) {
    return (
        <div className="px-6 py-16 text-center">
            <p className="text-sm font-semibold text-gray-900">
                No break types yet
            </p>

            <p className="mt-1 text-sm text-gray-500">
                Add a break type to start
                configuring scheduled breaks.
            </p>

            <button
                type="button"
                onClick={onCreate}
                className="mt-5 inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
            >
                Add Break Type
            </button>
        </div>
    )
}

function Field({
    label,
    description,
    required = false,
    children,
}: {
    label: string
    description?: string
    required?: boolean
    children: React.ReactNode
}) {
    return (
        <label className="block">
            <span className="text-sm font-medium text-gray-700">
                {label}

                {required && (
                    <span className="text-red-500">
                        {' '}
                        *
                    </span>
                )}
            </span>

            {description && (
                <span className="mt-1 block text-xs text-gray-500">
                    {description}
                </span>
            )}

            <div className="mt-2">
                {children}
            </div>
        </label>
    )
}

function TableHeader({
    children,
    align = 'left',
}: {
    children: React.ReactNode
    align?: 'left' | 'right'
}) {
    return (
        <th
            scope="col"
            className={[
                'px-6 py-3 text-xs font-semibold uppercase tracking-wide text-gray-500',
                align === 'right'
                    ? 'text-right'
                    : 'text-left',
            ].join(' ')}
        >
            {children}
        </th>
    )
}

function TableCell({
    children,
    align = 'left',
}: {
    children: React.ReactNode
    align?: 'left' | 'right'
}) {
    return (
        <td
            className={[
                'whitespace-nowrap px-6 py-4 text-sm text-gray-600',
                align === 'right'
                    ? 'text-right'
                    : 'text-left',
            ].join(' ')}
        >
            {children}
        </td>
    )
}

const inputClassName =
    'h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100'