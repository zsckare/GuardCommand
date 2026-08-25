import {
    ArrowLeft,
    Calendar,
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

import { ApiError } from '../../../api/apiError'
import { useCreateHoliday } from '../hooks/useCreateHoliday'

export function CreateHolidayPage() {
    const navigate = useNavigate()

    const createHoliday =
        useCreateHoliday()

    const currentYear =
        new Date().getFullYear()

    const [
        name,
        setName,
    ] = useState('')

    const [
        date,
        setDate,
    ] = useState('')

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(null)

    const minDate =
        `${currentYear}-01-01`

    const maxDate =
        `${currentYear}-12-31`

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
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
                date.slice(0, 4),
            )

        if (
            selectedYear !== currentYear
        ) {
            setValidationError(
                `Holiday date must be within ${currentYear}.`,
            )
            return
        }

        try {
            await createHoliday.mutateAsync({
                name:
                    name.trim(),

                date,
            })

            navigate(
                '/payroll/holidays',
                {
                    replace: true,
                },
            )
        } catch {
            // Error rendered below.
        }
    }

    const apiError =
        createHoliday.error instanceof ApiError
            ? createHoliday.error
            : null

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
                    Add holiday
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Add a company holiday for{' '}
                    {currentYear}.
                </p>
            </div>

            {(validationError ||
                createHoliday.isError) && (
                    <div
                        role="alert"
                        className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                    >
                        <p className="text-sm font-semibold text-red-800">
                            Unable to create holiday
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
                    description={`Create a holiday for ${currentYear}.`}
                >
                    <FormField
                        label="Name"
                        description="Name used to identify this company holiday."
                    >
                        <input
                            value={name}
                            onChange={(event) => {
                                setName(
                                    event.target.value,
                                )

                                setValidationError(
                                    null,
                                )
                            }}
                            placeholder="Christmas Day"
                            required
                            autoFocus
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Date"
                        description={`The holiday date must be within ${currentYear}.`}
                    >
                        <input
                            type="date"
                            value={date}
                            min={minDate}
                            max={maxDate}
                            onChange={(event) => {
                                setDate(
                                    event.target.value,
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
                            createHoliday.isPending ||
                            !name.trim() ||
                            !date
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createHoliday.isPending
                            ? 'Creating...'
                            : 'Create holiday'}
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