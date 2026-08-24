import { useAuth } from '../auth/hooks/useAuth'

export function HomePage() {
  const {
    user,
    logout,
    hasPermission,
  } = useAuth()

  return (
    <main>
      <h1>GuardCommand</h1>

      <h2>
        Welcome, {user?.firstName}
      </h2>

      <p>
        {user?.email}
      </p>

      <h3>Permissions</h3>

      <ul>
        {user?.permissions.map(
          (permission) => (
            <li key={permission}>
              {permission}
            </li>
          ),
        )}
      </ul>

      {hasPermission(
        'platform.company.view',
      ) && (
        <p>
          You have access to Companies.
        </p>
      )}

      <button
        type="button"
        onClick={() => void logout()}
      >
        Logout
      </button>
    </main>
  )
}