import { Link } from 'react-router-dom'

export function ForbiddenPage() {
  return (
    <main>
      <h1>Access Denied</h1>

      <p>
        You do not have permission to access this page.
      </p>

      <Link to="/">
        Return home
      </Link>
    </main>
  )
}