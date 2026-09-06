import {
    useState,
} from 'react'

import {
    Navigate,
    useLocation,
    useNavigate,
} from 'react-router-dom'

import {
    ApiError,
} from '@/api/apiError'

import {
    useClientPortalAuth,
} from '../auth/ClientPortalAuthProvider'

export function ClientPortalLoginPage() {
    const {
        user,
        login,
    } =
        useClientPortalAuth()

    const navigate =
        useNavigate()

    const location =
        useLocation()

    const [
        tenantCode,
        setTenantCode,
    ] = useState('')

    const [
        email,
        setEmail,
    ] = useState('')

    const [
        password,
        setPassword,
    ] = useState('')

    const [
        submitting,
        setSubmitting,
    ] = useState(false)

    const [
        error,
        setError,
    ] = useState('')

    if (user) {
        return (
            <Navigate
                to="/portal"
                replace
            />
        )
    }

    async function submit(
        event:
            React.FormEvent<HTMLFormElement>,
    ) {
        event.preventDefault()
        setSubmitting(true)
        setError('')

        try {
            await login(
                tenantCode,
                email,
                password,
            )

            const from =
                (
                    location.state as
                    | {
                        from?: string
                    }
                    | undefined
                )?.from

            navigate(
                from?.startsWith(
                    '/portal',
                )
                    ? from
                    : '/portal',
                {
                    replace: true,
                },
            )
        } catch (error) {
            setError(
                error instanceof ApiError
                    ? error.message
                    : 'Unable to sign in.',
            )
        } finally {
            setSubmitting(false)
        }
    }

    return (
        <main className="flex min-h-screen items-center justify-center bg-gray-950 px-4 py-12">
            <div className="w-full max-w-md rounded-2xl border border-white/10 bg-white p-7 shadow-2xl">
                <div>
                    <p className="text-xs font-semibold uppercase tracking-[0.2em] text-gray-400">
                        GuardCommand
                    </p>
                    <h1 className="mt-2 text-2xl font-semibold text-gray-950">
                        Client Portal
                    </h1>
                    <p className="mt-1 text-sm text-gray-500">
                        Secure access to your operations, reports and invoices.
                    </p>
                </div>

                <form
                    onSubmit={submit}
                    className="mt-7 space-y-4"
                >
                    <Field
                        label="Company code"
                        value={tenantCode}
                        onChange={setTenantCode}
                        autoComplete="organization"
                    />

                    <Field
                        label="Email"
                        value={email}
                        onChange={setEmail}
                        type="email"
                        autoComplete="email"
                    />

                    <Field
                        label="Password"
                        value={password}
                        onChange={setPassword}
                        type="password"
                        autoComplete="current-password"
                    />

                    {error && (
                        <p className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
                            {error}
                        </p>
                    )}

                    <button
                        type="submit"
                        disabled={
                            submitting ||
                            !tenantCode ||
                            !email ||
                            !password
                        }
                        className="h-11 w-full rounded-lg bg-gray-950 px-4 text-sm font-semibold text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {submitting
                            ? 'Signing in...'
                            : 'Sign in'}
                    </button>
                </form>
            </div>
        </main>
    )
}

function Field({
    label,
    value,
    onChange,
    type = 'text',
    autoComplete,
}: {
    label: string
    value: string
    onChange: (value: string) => void
    type?: string
    autoComplete?: string
}) {
    return (
        <label className="block">
            <span className="mb-1 block text-sm font-medium text-gray-700">
                {label}
            </span>
            <input
                type={type}
                value={value}
                autoComplete={autoComplete}
                onChange={(event) =>
                    onChange(
                        event.target.value,
                    )
                }
                className="h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-950 outline-none focus:border-gray-500"
            />
        </label>
    )
}
