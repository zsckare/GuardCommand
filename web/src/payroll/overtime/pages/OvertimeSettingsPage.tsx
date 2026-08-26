import {
    useMemo,
    useState,
} from 'react'
import {
    Link,
} from 'react-router-dom'

import {
    ApiError,
} from '../../../api/apiError'
import {
    useAuth,
} from '../../../auth/hooks/useAuth'
import {
    useOvertimeSettings,
} from '../hooks/useOvertimeSettings'

export function OvertimeSettingsPage() {
    const { hasPermission } =
        useAuth()

    const settingsQuery =
        useOvertimeSettings()

    const [
        search,
        setSearch,
    ] = useState('')

    const canUpdate =
        hasPermission(
            'payroll.overtime.update',
        )

    const states =
        useMemo(() => {
            const items =
                settingsQuery.data ?? []

            const normalizedSearch =
                search
                    .trim()
                    .toLowerCase()

            if (!normalizedSearch) {
                return items
            }

            return items.filter(
                (state) =>
                    state.stateName
                        .toLowerCase()
                        .includes(
                            normalizedSearch,
                        ) ||
                    state.stateCode
                        .toLowerCase()
                        .includes(
                            normalizedSearch,
                        ),
            )
        }, [
            search,
            settingsQuery.data,
        ])

    return (
        <section className="mx-auto max-w-6xl">
            <div className="mb-8">
                <h1 className="text-2xl font-semibold text-gray-900">
                    Overtime Settings
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Configure overtime rules
                    by U.S. state.
                </p>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <h2 className="text-base font-semibold text-gray-900">
                            State overtime rules
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            Select a state to
                            configure its overtime
                            rules.
                        </p>
                    </div>

                    <input
                        type="search"
                        value={search}
                        onChange={(event) =>
                            setSearch(
                                event.target.value,
                            )
                        }
                        placeholder="Search states..."
                        className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none placeholder:text-gray-400 focus:border-gray-400 focus:ring-2 focus:ring-gray-100 sm:w-64"
                    />
                </div>

                {settingsQuery.isLoading && (
                    <div className="px-6 py-16 text-center text-sm text-gray-500">
                        Loading overtime settings...
                    </div>
                )}

                {settingsQuery.isError && (
                    <div className="px-6 py-16 text-center">
                        <p className="text-sm font-semibold text-gray-900">
                            Unable to load overtime
                            settings
                        </p>

                        <p className="mt-1 text-sm text-gray-500">
                            {settingsQuery.error instanceof
                            ApiError
                                ? settingsQuery
                                    .error.message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!settingsQuery.isLoading &&
                    !settingsQuery.isError &&
                    states.length === 0 && (
                        <div className="px-6 py-16 text-center">
                            <p className="text-sm font-semibold text-gray-900">
                                No states found
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Try a different
                                search term.
                            </p>
                        </div>
                    )}

                {!settingsQuery.isLoading &&
                    !settingsQuery.isError &&
                    states.length > 0 && (
                        <div className="divide-y divide-gray-200">
                            {states.map(
                                (state) => (
                                    <div
                                        key={
                                            state.stateId
                                        }
                                        className="flex items-center justify-between gap-4 px-6 py-5"
                                    >
                                        <div className="flex min-w-0 items-center gap-4">
                                            <div className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-gray-100 text-sm font-semibold text-gray-700">
                                                {
                                                    state.stateCode
                                                }
                                            </div>

                                            <div className="min-w-0">
                                                <div className="flex flex-wrap items-center gap-2">
                                                    <p className="truncate text-sm font-semibold text-gray-900">
                                                        {
                                                            state.stateName
                                                        }
                                                    </p>

                                                    <ConfiguredBadge
                                                        configured={
                                                            state.configured
                                                        }
                                                    />
                                                </div>

                                                <p className="mt-1 text-sm text-gray-500">
                                                    {state.configured
                                                        ? 'Company-specific overtime rules configured.'
                                                        : 'Using default overtime settings.'}
                                                </p>
                                            </div>
                                        </div>

                                        {canUpdate ? (
                                            <Link
                                                to={`/payroll/overtime-settings/${state.stateCode}`}
                                                className="shrink-0 text-sm font-semibold text-gray-600 hover:text-gray-900"
                                            >
                                                Configure
                                            </Link>
                                        ) : (
                                            <Link
                                                to={`/payroll/overtime-settings/${state.stateCode}`}
                                                className="shrink-0 text-sm font-semibold text-gray-600 hover:text-gray-900"
                                            >
                                                View
                                            </Link>
                                        )}
                                    </div>
                                ),
                            )}
                        </div>
                    )}
            </div>
        </section>
    )
}

function ConfiguredBadge({
    configured,
}: {
    configured: boolean
}) {
    return (
        <span
            className={[
                'inline-flex items-center rounded-full px-2 py-1 text-xs font-medium',
                configured
                    ? 'bg-green-50 text-green-700'
                    : 'bg-gray-100 text-gray-600',
            ].join(' ')}
        >
            {configured
                ? 'Configured'
                : 'Default'}
        </span>
    )
}