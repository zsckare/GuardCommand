import { useState, type FormEvent } from 'react'
import { ApiError } from '../../api/apiError'
import { useEmployeeLoginAccess } from '../hooks/useEmployeeLoginAccess'
import { useSetEmployeePassword } from '../hooks/useSetEmployeePassword'
import { useUpdateEmployeeLoginAccess } from '../hooks/useUpdateEmployeeLoginAccess'

type Props = { employeeId: string }

export function EmployeeLoginAccessEditor({ employeeId }: Props) {
    const accessQuery = useEmployeeLoginAccess(employeeId)
    const setPasswordMutation = useSetEmployeePassword()
    const updateAccessMutation = useUpdateEmployeeLoginAccess()

    const [password, setPassword] = useState('')
    const [confirmPassword, setConfirmPassword] = useState('')
    const [validationError, setValidationError] = useState<string | null>(null)

    const access = accessQuery.data

    async function handlePasswordSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        setValidationError(null)

        if (password.length < 12) {
            setValidationError('Password must contain at least 12 characters.')
            return
        }
        if (password !== confirmPassword) {
            setValidationError('Passwords do not match.')
            return
        }

        try {
            await setPasswordMutation.mutateAsync({ employeeId, password })
            setPassword('')
            setConfirmPassword('')
        } catch {
            // rendered below
        }
    }

    async function handleToggleAccess() {
        if (!access) return
        try {
            await updateAccessMutation.mutateAsync({
                employeeId,
                enabled: !access.enabled,
            })
        } catch {
            // rendered below
        }
    }

    const mutationError =
        setPasswordMutation.error instanceof ApiError
            ? setPasswordMutation.error
            : updateAccessMutation.error instanceof ApiError
                ? updateAccessMutation.error
                : null

    return (
        <div className="mt-6 overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-5">
                <h2 className="text-base font-semibold text-gray-900">Login access</h2>
                <p className="mt-1 text-sm text-gray-500">Manage credentials used by this employee to sign in to GuardCommand Mobile.</p>
            </div>

            {accessQuery.isLoading && (
                <div className="px-6 py-8 text-sm text-gray-500">Loading login access...</div>
            )}

            {accessQuery.isError && (
                <div className="px-6 py-6 text-sm text-red-600">Unable to load employee login access.</div>
            )}

            {access && (
                <>
                    <div className="grid gap-6 px-6 py-6 md:grid-cols-2">
                        <ReadOnlyField label="Tenant code" value={access.tenantCode} />
                        <ReadOnlyField label="Employee number" value={access.employeeNumber} />

                        <div className="md:col-span-2 flex items-center justify-between gap-4 rounded-lg border border-gray-200 p-4">
                            <div>
                                <p className="text-sm font-semibold text-gray-900">Mobile login access</p>
                                <p className="mt-1 text-xs text-gray-500">{access.enabled ? 'Employee can currently sign in.' : 'Employee cannot currently sign in.'}</p>
                            </div>
                            <button
                                type="button"
                                onClick={() => void handleToggleAccess()}
                                disabled={updateAccessMutation.isPending || (!access.passwordConfigured && !access.enabled)}
                                className={[
                                    'relative inline-flex h-6 w-11 items-center rounded-full transition disabled:cursor-not-allowed disabled:opacity-50',
                                    access.enabled ? 'bg-gray-900' : 'bg-gray-300',
                                ].join(' ')}
                                aria-pressed={access.enabled}
                            >
                                <span className={[
                                    'inline-block size-5 rounded-full bg-white shadow transition',
                                    access.enabled ? 'translate-x-5' : 'translate-x-0.5',
                                ].join(' ')} />
                            </button>
                        </div>

                        <ReadOnlyField
                            label="Password"
                            value={access.passwordConfigured ? 'Configured' : 'Not configured'}
                            description={
                                access.passwordChangedAt
                                    ? `Last changed ${formatDate(access.passwordChangedAt)}`
                                    : 'Set a password before enabling login access.'
                            }
                        />
                    </div>

                    <form onSubmit={handlePasswordSubmit} className="border-t border-gray-200 px-6 py-6">
                        <div className="mb-5">
                            <h3 className="text-sm font-semibold text-gray-900">{access.passwordConfigured ? 'Change password' : 'Set password'}</h3>
                            <p className="mt-1 text-xs text-gray-500">The current password is never displayed. New passwords must contain at least 12 characters.</p>
                        </div>

                        {(validationError || mutationError) && (
                            <div className="mb-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                                {validationError ?? mutationError?.message}
                            </div>
                        )}

                        {setPasswordMutation.isSuccess && !validationError && (
                            <div className="mb-4 rounded-lg border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700">Password updated successfully.</div>
                        )}

                        <div className="grid gap-4 md:grid-cols-2">
                            <label className="block">
                                <span className="text-sm font-medium text-gray-700">New password</span>
                                <input type="password" autoComplete="new-password" value={password} onChange={(e) => { setPassword(e.target.value); setValidationError(null); setPasswordMutation.reset() }} className="mt-1 h-10 w-full rounded-lg border border-gray-300 px-3 text-sm outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100" />
                            </label>
                            <label className="block">
                                <span className="text-sm font-medium text-gray-700">Confirm password</span>
                                <input type="password" autoComplete="new-password" value={confirmPassword} onChange={(e) => { setConfirmPassword(e.target.value); setValidationError(null); setPasswordMutation.reset() }} className="mt-1 h-10 w-full rounded-lg border border-gray-300 px-3 text-sm outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100" />
                            </label>
                        </div>

                        <div className="mt-5 flex justify-end">
                            <button type="submit" disabled={setPasswordMutation.isPending || !password || !confirmPassword} className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50">
                                {setPasswordMutation.isPending ? 'Saving...' : access.passwordConfigured ? 'Change password' : 'Set password'}
                            </button>
                        </div>
                    </form>
                </>
            )}
        </div>
    )
}

function ReadOnlyField({ label, value, description }: { label: string; value: string; description?: string }) {
    return (
        <div>
            <p className="text-sm font-medium text-gray-700">{label}</p>
            <div className="mt-1 rounded-lg border border-gray-200 bg-gray-50 px-3 py-2.5 text-sm text-gray-900">{value}</div>
            {description && <p className="mt-1 text-xs text-gray-500">{description}</p>}
        </div>
    )
}

function formatDate(value: string): string {
    const date = new Date(value)
    return Number.isNaN(date.getTime())
        ? value
        : new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' }).format(date)
}
