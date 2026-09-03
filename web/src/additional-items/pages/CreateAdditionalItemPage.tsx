import { ArrowLeft } from '@untitledui/icons'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useCreateAdditionalItem } from '../hooks/useCreateAdditionalItem'

export function CreateAdditionalItemPage() {
    const navigate = useNavigate()
    const createItem = useCreateAdditionalItem()

    const [name, setName] = useState('')
    const [description, setDescription] = useState('')
    const [validationError, setValidationError] = useState<string | null>(null)

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        setValidationError(null)

        if (!name.trim()) {
            setValidationError('Name is required.')
            return
        }

        if (name.trim().length > 150) {
            setValidationError('Name cannot exceed 150 characters.')
            return
        }

        if (description.trim().length > 500) {
            setValidationError('Description cannot exceed 500 characters.')
            return
        }

        try {
            await createItem.mutateAsync({
                name: name.trim(),
                description: description.trim() || null,
            })
            navigate('/additional-items', { replace: true })
        } catch {
            // Error rendered below.
        }
    }

    const apiError = createItem.error instanceof ApiError ? createItem.error : null

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to="/additional-items"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Additional Items
            </Link>

            <div className="mb-8">
                <h1 className="text-2xl font-semibold text-gray-900">
                    Add Additional Item
                </h1>
                <p className="mt-1 text-sm text-gray-600">
                    Create a reusable item for contract billing configuration.
                </p>
            </div>

            <form onSubmit={handleSubmit} className="space-y-6">
                {(validationError || apiError) && (
                    <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                        <p className="text-sm font-semibold text-red-800">
                            Unable to save Additional Item
                        </p>
                        <p className="mt-1 text-sm text-red-700">
                            {validationError ?? apiError?.message}
                        </p>
                    </div>
                )}

                <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                    <div className="space-y-5">
                        <Field label="Name" required>
                            <input
                                value={name}
                                onChange={(event) => setName(event.target.value)}
                                maxLength={150}
                                className={inputClassName}
                                placeholder="Uniform replacement"
                            />
                        </Field>

                        <Field label="Description">
                            <textarea
                                value={description}
                                onChange={(event) => setDescription(event.target.value)}
                                maxLength={500}
                                rows={4}
                                className={inputClassName}
                                placeholder="Optional description shown when selecting the item."
                            />
                        </Field>
                    </div>
                </div>

                <div className="flex justify-end gap-3">
                    <Link
                        to="/additional-items"
                        className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                    >
                        Cancel
                    </Link>
                    <button
                        type="submit"
                        disabled={createItem.isPending}
                        className="inline-flex h-10 items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {createItem.isPending ? 'Saving...' : 'Save item'}
                    </button>
                </div>
            </form>
        </section>
    )
}

function Field({
    label,
    required = false,
    children,
}: {
    label: string
    required?: boolean
    children: React.ReactNode
}) {
    return (
        <label className="block">
            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                {label}{required ? ' *' : ''}
            </span>
            {children}
        </label>
    )
}

const inputClassName =
    'w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 text-sm text-gray-900 shadow-xs outline-none placeholder:text-gray-400 focus:border-gray-400 focus:ring-2 focus:ring-gray-100'
