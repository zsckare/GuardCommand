import {
  useState,
  type FormEvent,
} from 'react'
import {
  Navigate,
  useLocation,
  useNavigate,
} from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../hooks/useAuth'

type LocationState = {
  from?: string
}

export function LoginPage() {
  const {
    login,
    isAuthenticated,
    isLoading,
  } = useAuth()

  const navigate = useNavigate()
  const location = useLocation()

  const [tenantCode, setTenantCode] =
    useState('')
  const [email, setEmail] =
    useState('')
  const [password, setPassword] =
    useState('')

  const [error, setError] =
    useState<string | null>(null)

  const [isSubmitting, setIsSubmitting] =
    useState(false)

  if (isLoading) {
    return <div>Loading...</div>
  }

  if (isAuthenticated) {
    return (
      <Navigate
        to="/"
        replace
      />
    )
  }

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    setError(null)
    setIsSubmitting(true)

    try {
      await login({
        tenantCode:
          tenantCode.trim().toUpperCase(),
        email:
          email.trim().toLowerCase(),
        password,
      })

      const state =
        location.state as LocationState | null

      navigate(
        state?.from ?? '/',
        {
          replace: true,
        },
      )
    } catch (error) {
      if (error instanceof ApiError) {
        setError(error.message)
      } else {
        setError(
          'Unable to sign in. Please try again.',
        )
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main>
      <section>
        <h1>GuardCommand</h1>

        <p>
          Sign in to your account
        </p>

        {error && (
          <div role="alert">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div>
            <label htmlFor="tenantCode">
              Tenant Code
            </label>

            <input
              id="tenantCode"
              name="tenantCode"
              type="text"
              value={tenantCode}
              onChange={(event) =>
                setTenantCode(
                  event.target.value.toUpperCase(),
                )
              }
              autoComplete="organization"
              required
              minLength={4}
              maxLength={12}
              autoFocus
            />
          </div>

          <div>
            <label htmlFor="email">
              Email
            </label>

            <input
              id="email"
              name="email"
              type="email"
              value={email}
              onChange={(event) =>
                setEmail(event.target.value)
              }
              autoComplete="email"
              required
            />
          </div>

          <div>
            <label htmlFor="password">
              Password
            </label>

            <input
              id="password"
              name="password"
              type="password"
              value={password}
              onChange={(event) =>
                setPassword(
                  event.target.value,
                )
              }
              autoComplete="current-password"
              required
            />
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
          >
            {isSubmitting
              ? 'Signing in...'
              : 'Sign In'}
          </button>
        </form>
      </section>
    </main>
  )
}