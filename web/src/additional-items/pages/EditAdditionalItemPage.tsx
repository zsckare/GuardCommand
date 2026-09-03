import { ArrowLeft } from '@untitledui/icons'
import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'

import { ApiError } from '../../api/apiError' 
import { useUpdateAdditionalItem } from '../hooks/useUpdateAdditionalItem'
import { useAdditionalItem } from '../api/useAdditionalItem'

export function EditAdditionalItemPage() {
    const { additionalItemId = '' } = useParams()
    const navigate = useNavigate()
    const itemQuery = useAdditionalItem(additionalItemId)
    const updateItem = useUpdateAdditionalItem()

    const [name, setName] = useState('')
    const [description, setDescription] = useState('')
    const [initialized, setInitialized] = useState(false)
    const [validationError, setValidationError] = useState<string | null>(null)

    useEffect(() => {
        if (!itemQuery.data || initialized) {
            return
        }

        setName(itemQuery.data.name)
        setDescription(itemQuery.data.description ?? '')
        setInitialized(true)
    }, [itemQuery.data, initialized])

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
            await updateItem.mutateAsync({
                additionalItemId,
                request: {
                    name: name.trim(),
                    // Empty string intentionally clears the nullable description on the backend.
                    description: description.trim(),
                },
            })
            navigate('/additional-items', { replace: true })
        } catch {
            // Error rendered below.
        }
    }

    if (itemQuery.isLoading) {
        return <div className="py-16 text-center text-sm text-gray-500">Loading Additional Item...</div>
    }

    if (itemQuery.isError || !itemQuery.data) {
        return (
            <section className="mx-auto max-w-3xl">
                <Link
                    to="/additional-items"
                    className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
                >
                    <ArrowLeft className="size-4" />
                    Additional Items
                </Link>
                <div className="rounded-xl border border-gray-200 bg-white px-6 py-16 text-center shadow-xs">
                    <p className="text-sm font-semibold text-gray-900">Unable to load Additional Item</p>
                </div>
            </section>
        )
    }

    const apiError = updateItem.error instanceof ApiError ? updateItem.error : null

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
                <h1 className="text-2xl font-semibold text-gray-900">Edit Additional Item</h1>
                <p className="mt-1 text-sm text-gray-600">
                    Changes affect the catalog only. Existing contract versions keep their stored snapshot.
                </p>
            </div>

            <form onSubmit={handleSubmit} className="space-y-6">
                {(validationError || apiError) && (
                    <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                        <p className="text-sm font-semibold text-red-800">Unable to save Additional Item</p>
                        <p className="mt-1 text-sm text-red-700">{validationError ?? apiError?.message}</p>
                    </div>
                )}

                <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                    <div className="space-y-5">
                        <label className="block">
                            <span className="mb-1.5 block text-sm font-medium text-gray-700">Name *</span>
                            <input
                                value={name}
                                onChange={(event) => setName(event.target.value)}
                                maxLength={150}
                                className={inputClassName}
                            />
                        </label>

                        <label className="block">
                            <span className="mb-1.5 block text-sm font-medium text-gray-700">Description</span>
                            <textarea
                                value={description}
                                onChange={(event) => setDescription(event.target.value)}
                                maxLength={500}
                                rows={4}
                                className={inputClassName}
                            />
                        </label>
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
                        disabled={updateItem.isPending}
                        className="inline-flex h-10 items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {updateItem.isPending ? 'Saving...' : 'Save changes'}
                    </button>
                </div>
            </form>
        </section>
    )
}

const inputClassName =
    'w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 text-sm text-gray-900 shadow-xs outline-none placeholder:text-gray-400 focus:border-gray-400 focus:ring-2 focus:ring-gray-100'
