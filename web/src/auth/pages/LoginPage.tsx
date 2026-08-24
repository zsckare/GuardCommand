import { Shield01 } from '@untitledui/icons'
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
    return (
      <div className="flex min-h-screen items-center justify-center bg-white">
        <p className="text-sm text-gray-500">
          Loading...
        </p>
      </div>
    )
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
    <div className="flex min-h-screen bg-white">
      <main className="flex w-full items-center justify-center px-6 py-12 lg:w-1/2">
        <div className="w-full max-w-sm">
          <div className="mb-8">
            <div className="mb-6 flex size-12 items-center justify-center rounded-xl bg-gray-900 text-white shadow-xs">
              <Shield01 className="size-6" />
            </div>

            <h1 className="text-3xl font-semibold tracking-tight text-gray-900">
              Welcome back
            </h1>

            <p className="mt-2 text-sm text-gray-600">
              Sign in to your GuardCommand
              account.
            </p>
          </div>

          {error && (
            <div
              role="alert"
              className="mb-6 rounded-lg border border-red-200 bg-red-50 px-4 py-3"
            >
              <p className="text-sm font-semibold text-red-800">
                Sign in failed
              </p>

              <p className="mt-1 text-sm text-red-700">
                {error}
              </p>
            </div>
          )}

          <form
            onSubmit={handleSubmit}
            className="space-y-5"
          >
            <div>
              <label
                htmlFor="tenantCode"
                className="mb-1.5 block text-sm font-medium text-gray-700"
              >
                Tenant code
              </label>

              <input
                id="tenantCode"
                name="tenantCode"
                value={tenantCode}
                onChange={(event) =>
                  setTenantCode(
                    event.target.value
                      .toUpperCase()
                      .replace(
                        /[^A-Z0-9]/g,
                        '',
                      ),
                  )
                }
                placeholder="ACME"
                autoComplete="organization"
                minLength={4}
                maxLength={12}
                required
                autoFocus
                className={`${inputClasses} font-mono`}
              />

              <p className="mt-1.5 text-xs text-gray-500">
                Enter your organization's
                GuardCommand code.
              </p>
            </div>

            <div>
              <label
                htmlFor="email"
                className="mb-1.5 block text-sm font-medium text-gray-700"
              >
                Email
              </label>

              <input
                id="email"
                name="email"
                type="email"
                value={email}
                onChange={(event) =>
                  setEmail(
                    event.target.value,
                  )
                }
                placeholder="you@company.com"
                autoComplete="email"
                required
                className={inputClasses}
              />
            </div>

            <div>
              <label
                htmlFor="password"
                className="mb-1.5 block text-sm font-medium text-gray-700"
              >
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
                placeholder="••••••••"
                autoComplete="current-password"
                required
                className={inputClasses}
              />
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="inline-flex h-11 w-full items-center justify-center rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs transition hover:bg-gray-800 focus:outline-none focus:ring-2 focus:ring-gray-300 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {isSubmitting
                ? 'Signing in...'
                : 'Sign in'}
            </button>
          </form>

          <p className="mt-8 text-center text-xs text-gray-500">
            GuardCommand Security Operations
          </p>
        </div>
      </main>

      <aside className="relative hidden flex-1 overflow-hidden bg-gray-950 lg:flex lg:items-center lg:justify-center">
        <div className="absolute inset-0 opacity-40">
          <div className="absolute left-1/2 top-1/2 size-[600px] -translate-x-1/2 -translate-y-1/2 rounded-full border border-gray-700" />
          <div className="absolute left-1/2 top-1/2 size-[450px] -translate-x-1/2 -translate-y-1/2 rounded-full border border-gray-700" />
          <div className="absolute left-1/2 top-1/2 size-[300px] -translate-x-1/2 -translate-y-1/2 rounded-full border border-gray-700" />
        </div>

        <div className="relative max-w-lg px-12">
          <div className="mb-8 flex size-14 items-center justify-center rounded-2xl border border-gray-700 bg-gray-900">
            <Shield01 className="size-7 text-white" />
          </div>

          <h2 className="text-4xl font-semibold tracking-tight text-white">
            Security operations,
            <br />
            under command.
          </h2>

          <p className="mt-5 max-w-md text-base leading-7 text-gray-400">
            Manage your workforce,
            scheduling, companies and
            security operations from one
            platform.
          </p>
        </div>
      </aside>
    </div>
  )
}

const inputClasses = [
  'h-11 w-full rounded-lg',
  'border border-gray-300',
  'bg-white px-3',
  'text-sm text-gray-900',
  'shadow-xs outline-none',
  'placeholder:text-gray-400',
  'transition',
  'focus:border-gray-400',
  'focus:ring-2',
  'focus:ring-gray-100',
].join(' ')