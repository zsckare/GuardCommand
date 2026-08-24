import {
    ArrowLeft,
    UsersPlus,
} from '@untitledui/icons'
import {
    useState,
    type FormEvent,
} from 'react'
import {
    Link,
    useNavigate,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useCreateRole } from '../hooks/useCreateRole'

export function CreateRolePage() {
    const navigate = useNavigate()

    const createRole =
        useCreateRole()

    const [name, setName] =
        useState('')

    const [description, setDescription] =
        useState('')

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()

        try {
            const role =
                await createRole.mutateAsync({
                    name: name.trim(),
                    description:
                        description.trim() || null,
                })

            navigate(
                `/roles/${role.id}`,
                {
                    replace: true,
                },
            )
        } catch {
            // Error rendered below.
        }
    }

    const apiError =
        createRole.error instanceof ApiError
            ? createRole.error
            : null

    return (
        <section className="mx-auto max-w-3xl">
            <Link
                to="/roles"
                className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                <ArrowLeft className="size-4" />
                Roles
            </Link>

            <div className="mb-8">
                <div className="mb-4 flex size-12 items-center justify-center rounded-xl border border-gray-200 bg-white shadow-xs">
                    <UsersPlus className="size-6 text-gray-600" />
                </div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Create role
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Create a role for employees in your company.
                </p>
            </div>

            <form onSubmit={handleSubmit}>
                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                    <div className="border-b border-gray-200 px-6 py-5">
                        <h2 className="text-base font-semibold text-gray-900">
                            Role information
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Define the role before assigning permissions.
                        </p>
                    </div>

                    <div className="space-y-6 px-6 py-6">
                        {createRole.isError && (
                            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                                <p className="text-sm font-semibold text-red-800">
                                    Unable to create role
                                </p>

                                <p className="mt-1 text-sm text-red-700">
                                    {apiError?.message ??
                                        'An unexpected error occurred.'}
                                </p>
                            </div>
                        )}

                        <div>
                            <label
                                htmlFor="roleName"
                                className="mb-1.5 block text-sm font-semibold text-gray-700"
                            >
                                Role name
                            </label>

                            <input
                                id="roleName"
                                value={name}
                                onChange={(event) =>
                                    setName(
                                        event.target.value,
                                    )
                                }
                                placeholder="Supervisor"
                                required
                                autoFocus
                                className={inputClasses}
                            />
                        </div>

                        <div>
                            <label
                                htmlFor="roleDescription"
                                className="mb-1.5 block text-sm font-semibold text-gray-700"
                            >
                                Description
                            </label>

                            <textarea
                                id="roleDescription"
                                value={description}
                                onChange={(event) =>
                                    setDescription(
                                        event.target.value,
                                    )
                                }
                                placeholder="Describe what this role is intended for..."
                                rows={4}
                                className={`${inputClasses} h-auto resize-none py-3`}
                            />
                        </div>
                    </div>

                    <div className="flex items-center justify-end gap-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
                        <Link
                            to="/roles"
                            className="inline-flex h-10 items-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50"
                        >
                            Cancel
                        </Link>

                        <button
                            type="submit"
                            disabled={
                                createRole.isPending ||
                                !name.trim()
                            }
                            className="inline-flex h-10 items-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {createRole.isPending
                                ? 'Creating...'
                                : 'Create role'}
                        </button>
                    </div>
                </div>
            </form>
        </section>
    )
}

const inputClasses = [
    'w-full rounded-lg',
    'border border-gray-300',
    'bg-white px-3',
    'text-sm text-gray-900',
    'shadow-xs outline-none',
    'placeholder:text-gray-400',
    'focus:border-gray-400',
    'focus:ring-2 focus:ring-gray-100',
].join(' ')