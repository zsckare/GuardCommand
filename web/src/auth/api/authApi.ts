import { apiClient } from '../../api/apiClient'
import type {
  CurrentUser,
  LoginRequest,
  LoginResponse,
  AvailableTenantsResponse,
  TenantSwitchResponse,
} from '../types'

export const authApi = {
  login(
    request: LoginRequest,
  ): Promise<LoginResponse> {
    return apiClient.post<LoginResponse>(
      '/api/v1/auth/login',
      request,
      {
        skipAuth: true,
        skipRefresh: true,
      },
    )
  },

  me(): Promise<CurrentUser> {
    return apiClient.get<CurrentUser>(
      '/api/v1/auth/me',
    )
  },

  tenants(): Promise<AvailableTenantsResponse> {
    return apiClient.get<AvailableTenantsResponse>('/api/v1/auth/tenants')
  },

  switchTenant(companyId: string): Promise<TenantSwitchResponse> {
    return apiClient.post<TenantSwitchResponse>('/api/v1/auth/switch-tenant', { companyId })
  },

  logout(): Promise<void> {
    return apiClient.post<void>(
      '/api/v1/auth/logout',
    )
  },
}