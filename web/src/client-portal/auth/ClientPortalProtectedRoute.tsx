import {
    Navigate,
    Outlet,
    useLocation,
} from 'react-router-dom'

import {
    useClientPortalAuth,
} from './ClientPortalAuthProvider'

export function ClientPortalProtectedRoute() {
    const {
        user,
        loading,
    } =
        useClientPortalAuth()

    const location =
        useLocation()

    if (loading) {
        return (
            <div className="flex min-h-screen items-center justify-center bg-gray-50 text-sm text-gray-500">
                Loading Client Portal...
            </div>
        )
    }

    if (!user) {
        return (
            <Navigate
                to="/portal/login"
                replace
                state={{
                    from:
                        location.pathname,
                }}
            />
        )
    }

    return <Outlet />
}
