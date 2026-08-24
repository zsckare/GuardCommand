import {
  Navigate,
  Outlet,
} from 'react-router-dom'

import { useAuth } from '../hooks/useAuth'

type PermissionRouteProps = {
  permission: string
}

export function PermissionRoute({
  permission,
}: PermissionRouteProps) {
  const { hasPermission } = useAuth()

  if (!hasPermission(permission)) {
    return (
      <Navigate
        to="/forbidden"
        replace
      />
    )
  }

  return <Outlet />
}