import {
  createContext,
  useCallback,
  useMemo,
  type ReactNode,
} from 'react'
import {
  useQuery,
  useQueryClient,
} from '@tanstack/react-query'

import { authApi } from './api/authApi'
import { authStorage } from './authStorage'

import type {
  CurrentUser,
  LoginRequest,
} from './types'

type AuthContextValue = {
  user: CurrentUser | null
  isAuthenticated: boolean
  isLoading: boolean

  login: (
    request: LoginRequest,
  ) => Promise<void>

  logout: () => Promise<void>

  hasPermission: (
    permission: string,
  ) => boolean
}

export const AuthContext =
  createContext<AuthContextValue | null>(null)

type AuthProviderProps = {
  children: ReactNode
}

export function AuthProvider({
  children,
}: AuthProviderProps) {
  const queryClient = useQueryClient()

  const {
    data: user,
    isLoading,
  } = useQuery<CurrentUser | null>({
    queryKey: ['me'],

    queryFn: async () => {
      return authApi.me()
    },

    enabled: authStorage.hasSession(),

    retry: false,
  })

  const login = useCallback(
    async (
      request: LoginRequest,
    ): Promise<void> => {
      const response =
        await authApi.login(request)

      authStorage.setTokens(
        response.accessToken,
        response.refreshToken,
      )

      await queryClient.fetchQuery({
        queryKey: ['me'],
        queryFn: authApi.me,
      })
    },
    [queryClient],
  )

  const logout =
    useCallback(async (): Promise<void> => {
      try {
        if (authStorage.hasSession()) {
          await authApi.logout()
        }
      } catch {
        // Even if the backend logout fails,
        // the local session must still be cleared.
      } finally {
        authStorage.clearTokens()

        /*
         * Clear every authenticated query, not only ['me'].
         * This prevents data from the previous employee/company from being
         * reused if another user signs in on the same browser session.
         *
         * Limpiamos todas las queries autenticadas, no solamente ['me'].
         * Esto evita reutilizar datos del empleado/compañía anterior si otro
         * usuario inicia sesión en el mismo navegador.
         */
        queryClient.clear()
      }
    }, [queryClient])

  const hasPermission =
    useCallback(
      (permission: string): boolean => {
        return Boolean(
          user?.permissions.includes(
            permission,
          ),
        )
      },
      [user],
    )

  const value =
    useMemo<AuthContextValue>(
      () => ({
        user: user ?? null,
        isAuthenticated: Boolean(user),
        isLoading,
        login,
        logout,
        hasPermission,
      }),
      [
        user,
        isLoading,
        login,
        logout,
        hasPermission,
      ],
    )

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  )
}