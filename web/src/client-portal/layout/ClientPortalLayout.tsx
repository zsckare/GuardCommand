import {
    NavLink,
    Outlet,
    useNavigate,
} from 'react-router-dom'

import {
    useClientPortalAuth,
} from '../auth/ClientPortalAuthProvider'

import type {
    ClientPortalPermission,
} from '../types'

const navigation: Array<{
    to: string
    label: string
    permission: ClientPortalPermission
    end?: boolean
}> = [
        {
            to: '/portal',
            label: 'Dashboard',
            permission: 'dashboard',
            end: true,
        },
        {
            to: '/portal/schedule',
            label: 'Schedule',
            permission: 'schedule',
        },
        {
            to: '/portal/live',
            label: 'Live Operations',
            permission: 'live_operations',
        },
        {
            to: '/portal/dar',
            label: 'DAR',
            permission: 'dar',
        },
        {
            to: '/portal/incidents',
            label: 'Incidents',
            permission: 'incidents',
        },
        {
            to: '/portal/patrols',
            label: 'Patrols',
            permission: 'patrols',
        },
        {
            to: '/portal/post-orders',
            label: 'Post Orders',
            permission: 'post_orders',
        },
        {
            to: '/portal/invoices',
            label: 'Invoices',
            permission: 'invoices',
        },
        {
            to: '/portal/documents',
            label: 'Documents',
            permission: 'documents',
        },
    ]

export function ClientPortalLayout() {
    const {
        user,
        logout,
        hasPermission,
    } =
        useClientPortalAuth()

    const navigate =
        useNavigate()

    async function signOut() {
        await logout()
        navigate(
            '/portal/login',
            {
                replace: true,
            },
        )
    }

    return (
        <div className="min-h-screen bg-gray-50">
            <header className="border-b border-gray-200 bg-white">
                <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-5 py-4">
                    <div>
                        <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                            GuardCommand
                        </p>
                        <p className="mt-0.5 font-semibold text-gray-950">
                            {user?.clientName}
                        </p>
                    </div>

                    <div className="flex items-center gap-3">
                        <div className="hidden text-right sm:block">
                            <p className="text-sm font-medium text-gray-800">
                                {user?.name}
                            </p>
                            <p className="text-xs text-gray-500">
                                {user?.email}
                            </p>
                        </div>

                        <button
                            type="button"
                            onClick={signOut}
                            className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                        >
                            Sign out
                        </button>
                    </div>
                </div>

                <div className="mx-auto max-w-7xl overflow-x-auto px-5">
                    <nav className="flex min-w-max gap-5">
                        {navigation
                            .filter((item) =>
                                hasPermission(
                                    item.permission,
                                ),
                            )
                            .map((item) => (
                                <NavLink
                                    key={item.to}
                                    to={item.to}
                                    end={item.end}
                                    className={({ isActive }) =>
                                        [
                                            'border-b-2 py-3 text-sm font-semibold transition',
                                            isActive
                                                ? 'border-gray-950 text-gray-950'
                                                : 'border-transparent text-gray-500 hover:text-gray-800',
                                        ].join(' ')
                                    }
                                >
                                    {item.label}
                                </NavLink>
                            ))}
                    </nav>
                </div>
            </header>

            <main className="mx-auto max-w-7xl px-5 py-7">
                <Outlet />
            </main>
        </div>
    )
}
