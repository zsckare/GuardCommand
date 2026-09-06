import {
    Outlet,
} from 'react-router-dom'

import {
    ClientPortalAuthProvider,
} from './ClientPortalAuthProvider'

export function ClientPortalAuthRoot() {
    return (
        <ClientPortalAuthProvider>
            <Outlet />
        </ClientPortalAuthProvider>
    )
}
