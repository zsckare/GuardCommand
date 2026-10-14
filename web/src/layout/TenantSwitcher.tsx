import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { authApi } from '../auth/api/authApi'
import { useAuth } from '../auth/hooks/useAuth'

/**
 * Platform-only tenant selector. Authorization remains enforced by Ktor.
 * Selector exclusivo de plataforma. Ktor sigue validando los permisos.
 */
export function TenantSwitcher() {
  const { user, switchTenant } = useAuth()
  const [switching, setSwitching] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const { data, isLoading } = useQuery({
    queryKey: ['platform', 'tenants'],
    queryFn: () => authApi.tenants(),
    enabled: user?.isPlatformSuperAdmin === true,
    staleTime: 60_000,
  })

  if (!user?.isPlatformSuperAdmin) return null

  async function handleChange(companyId: string) {
    if (!companyId || companyId === user?.companyId) return
    setSwitching(true)
    setError(null)
    try {
      await switchTenant(companyId)
    } catch {
      setError('No se pudo cambiar de compañía. Inténtalo nuevamente.')
      setSwitching(false)
    }
  }

  return (
    <div className="mr-4 flex min-w-0 items-center gap-2">
      <label htmlFor="platform-tenant" className="text-xs font-medium text-gray-600">
        Compañía activa
      </label>
      <select
        id="platform-tenant"
        aria-label="Seleccionar compañía activa"
        value={user.companyId}
        onChange={(event) => void handleChange(event.target.value)}
        disabled={switching || isLoading || !data}
        className="max-w-56 rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 disabled:opacity-50"
      >
        {!data?.tenants.some((tenant) => tenant.id === user.companyId) && (
          <option value={user.companyId}>Compañía actual</option>
        )}
        {data?.tenants.map((tenant) => (
          <option key={tenant.id} value={tenant.id}>
            {tenant.name} ({tenant.tenantCode})
          </option>
        ))}
      </select>
      {switching && <span className="text-xs text-gray-500">Cambiando…</span>}
      {error && <span role="alert" className="text-xs text-red-600">{error}</span>}
    </div>
  )
}
