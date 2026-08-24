import { apiClient } from '../../api/apiClient'
import type {
  CurrentUser,
  LoginRequest,
  LoginResponse,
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

  logout(): Promise<void> {
    return apiClient.post<void>(
      '/api/v1/auth/logout',
    )
  },
}