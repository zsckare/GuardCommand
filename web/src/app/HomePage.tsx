import { useAuth } from '../auth/hooks/useAuth'

export function HomePage() {
  const { user } = useAuth()

  return (
    <section>
      <div className="mb-8">
        <h1 className="text-2xl font-semibold text-gray-900">
          Overview
        </h1>

        <p className="mt-1 text-sm text-gray-600">
          Welcome back, {user?.firstName}.
        </p>
      </div>

      <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
        <p className="text-sm text-gray-600">
          GuardCommand dashboard content will live here.
        </p>
      </div>
    </section>
  )
}