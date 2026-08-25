import {
    ArrowLeft,
    Building07,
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

import { ApiError } from '../../api/apiError'
import { useCreateBranch } from '../hooks/useCreateBranch'

export function CreateBranchPage() {
    const navigate =
        useNavigate()

    const createBranch =
        useCreateBranch()

    const [
        code,
        setCode,
    ] = useState('')

    const [
        name,
        setName,
    ] = useState('')

    const [
        validationError,
        setValidationError,
    ] = useState<string | null>(
        null,
    )

    async function handleSubmit(
        event:
            FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        setValidationError(null)

        if (!code.trim()) {
            setValidationError(
                'Branch code is required.',
            )

            return
        }

        if (!name.trim()) {
            setValidationError(
                'Branch name is required.',
            )

            return
        }

        try {
            await createBranch.mutateAsync({
                code:
                    code
                        .trim()
                        .toUpperCase(),

                name:
                    name.trim(),
            })

            navigate(
                '/branches',
                {
                    replace: true,
                },
            )
        } catch {
            // Mutation error rendered below.
        }
    }

    const apiError =
        createBranch.error instanceof
        ApiError
            ? createBranch.error
            : null

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to="/branches"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />

                Branches
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <Building07 className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Add branch
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Create a new branch for
                    this company.
                </p>
            </div>

            {(validationError ||
                createBranch.isError) && (
                <div
                    role="alert"
                    className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
                >
                    <p className="text-sm font-semibold text-red-800">
                        Unable to create branch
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
                    title="Branch information"
                    description="Enter the code and name used to identify this branch."
                >
                    <FormField
                        label="Code"
                        description="Short code used to identify this branch."
                    >
                        <input
                            value={code}
                            onChange={(
                                event,
                            ) => {
                                setCode(
                                    event.target
                                        .value,
                                )

                                setValidationError(
                                    null,
                                )
                            }}
                            placeholder="DFW"
                            maxLength={50}
                            required
                            autoFocus
                            className={
                                inputClasses
                            }
                        />
                    </FormField>

                    <FormField
                        label="Name"
                        description="Display name for this branch."
                    >
                        <input
                            value={name}
                            onChange={(
                                event,
                            ) => {
                                setName(
                                    event.target
                                        .value,
                                )

                                setValidationError(
                                    null,
                                )
                            }}
                            placeholder="Dallas / Fort Worth"
                            maxLength={200}
                            required
                            className={
                                inputClasses
                            }
                        />
                    </FormField>
                </FormCard>

                <div className="flex items-center justify-end gap-3">
                    <Link
                        to="/branches"
                        className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>

                    <button
                        type="submit"
                        disabled={
                            createBranch
                                .isPending ||
                            !code.trim() ||
                            !name.trim()
                        }
                        className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createBranch
                            .isPending
                            ? 'Creating...'
                            : 'Create branch'}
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