import {
  Navigate,
  Outlet,
} from 'react-router-dom'

import { useAuth } from '../hooks/useAuth'

export function ProtectedRoute() {
  const {
    isAuthenticated,
    isLoading,
  } = useAuth()

  if (isLoading) {
    return <div>Loading...</div>
  }

  if (!isAuthenticated) {
    return (
      <Navigate
  to="/login"
  replace
  state={{
    from:
      window.location.pathname +
      window.location.search,
  }}
/>
    )
  }

  return <Outlet />
}