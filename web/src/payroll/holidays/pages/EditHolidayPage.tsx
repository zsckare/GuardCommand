import {
    ArrowLeft,
    Calendar,
} from '@untitledui/icons'
import {
    useEffect,
    useState,
    type FormEvent,
    type ReactNode,
} from 'react'
import {
    Link,
    useNavigate,
    useParams,
} from 'react-router-dom'

import { ApiError } from '../../../api/apiError'
import { useHoliday } from '../hooks/useHoliday'
import { useUpdateHoliday } from '../hooks/useUpdateHoliday'

export function EditHolidayPage() {
    const { holidayId = '' } =
        useParams()

    const navigate =
        useNavigate()

    const holidayQuery =
        useHoliday(holidayId)

    const updateHoliday =
        useUpdateHoliday()

    const [name, setName] =
        useState('')

    const [date, setDate] =
        useState('')

    const [active, setActive] =
        useState(true)

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    useEffect(() => {
        if (!holidayQuery.data) {
            return
        }

        setName(
            holidayQuery.data.name,
        )

        setDate(
            holidayQuery.data.date,
        )

        setActive(
            holidayQuery.data.active,
        )
    }, [holidayQuery.data])

    if (holidayQuery.isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading holiday...
            </div>
        )
    }

    if (
        holidayQuery.isError ||
        !holidayQuery.data
    ) {
        return (
            <section className="mx-auto max-w-3xl">
                <Link
                    to="/payroll/holidays"
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Holidays
                </Link>

                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">
                        Unable to load holiday
                    </p>

                    <p className="mt-1 text-sm text-gray-500">
                        {holidayQuery.error instanceof
                            ApiError
                            ? holidayQuery.error
                                .message
                            : 'An unexpected error occurred.'}
                    </p>
                </div>
            </section>
        )
    }

    const holiday =
        holidayQuery.data

    const hasChanges =
        name.trim() !==
        holiday.name ||
        date !==
        holiday.date ||
        active !==
        holiday.active

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        if (!name.trim()) {
            setValidationError(
                'Holiday name is required.',
            )
            return
        }

        if (!date) {
            setValidationError(
                'Holiday date is required.',
            )
            return
        }

        const selectedYear =
            Number(
                date.substring(0, 4),
            )

        /*
         * A holiday stays inside the year
         * it belongs to.
         */
        if (
            selectedYear !==
            holiday.year
        ) {
            setValidationError(
                `Holiday date must be within ${holiday.year}.`,
            )
            return
        }

        try {
            await updateHoliday.mutateAsync({
                holidayId:
                    holiday.id,

                request: {
                    name:
                        name.trim(),

                    date,

                    active,
                },
            })

            navigate(
                '/payroll/holidays',
                {
                    replace: true,
                },
            )
        } catch {
            // Mutation error rendered below.
        }
    }

    const apiError =
        updateHoliday.error instanceof
            ApiError
            ? updateHoliday.error
            : null

    const minDate =
        `${holiday.year}-01-01`

    const maxDate =
        `${holiday.year}-12-31`

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to="/payroll/holidays"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Holidays
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <Calendar className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Edit holiday
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Update this company holiday
                    for {holiday.year}.
                </p>
            </div>

            {(validationError ||
                updateHoliday.isError) && (
                    <div
                        role="alert"
                        className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                    >
                        <p className="text-sm font-semibold text-red-800">
                            Unable to update holiday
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
                    title="Holiday information"
                    description={`Update this holiday for ${holiday.year}.`}
                >
                    <FormField
                        label="Name"
                        description="Name used to identify this company holiday."
                    >
                        <input
                            value={name}
                            onChange={(event) =>
                                setName(
                                    event.target.value,
                                )
                            }
                            required
                            autoFocus
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Date"
                        description={`The holiday date must remain within ${holiday.year}.`}
                    >
                        <input
                            type="date"
                            value={date}
                            min={minDate}
                            max={maxDate}
                            onChange={(event) =>
                                setDate(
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
                        description="Inactive holidays are retained but are not considered active company holidays."
                    >
                        <label className="inline-flex cursor-pointer items-center gap-3">
                            <input
                                type="checkbox"
                                checked={active}
                                onChange={(event) =>
                                    setActive(
                                        event.target.checked,
                                    )
                                }
                                className="size-4 rounded border-gray-300"
                            />

                            <span className="text-sm font-medium text-gray-700">
                                Active
                            </span>
                        </label>
                    </FormField>
                </FormCard>

                <div className="flex items-center justify-end gap-3">
                    <Link
                        to="/payroll/holidays"
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            updateHoliday.isPending ||
                            !hasChanges ||
                            !name.trim() ||
                            !date
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {updateHoliday.isPending
                            ? 'Saving...'
                            : 'Save changes'}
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