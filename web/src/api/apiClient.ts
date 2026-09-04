import { ApiError, type ApiErrorPayload } from './apiError'
import { authStorage } from '../auth/authStorage'
import type {
  RefreshResponse,
} from '../auth/types'

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL

if (!API_BASE_URL) {
  throw new Error(
    'VITE_API_BASE_URL is not configured.',
  )
}

type RequestOptions = RequestInit & {
  skipAuth?: boolean
  skipRefresh?: boolean
}

let refreshPromise: Promise<boolean> | null = null

async function refreshSession(): Promise<boolean> {
  const refreshToken =
    authStorage.getRefreshToken()

  if (!refreshToken) {
    return false
  }

  try {
    const response = await fetch(
      `${API_BASE_URL}/api/v1/auth/refresh`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          refreshToken,
        }),
      },
    )

    if (!response.ok) {
      authStorage.clearTokens()
      return false
    }

    const data =
      (await response.json()) as RefreshResponse

    authStorage.setTokens(
      data.accessToken,
      data.refreshToken,
    )

    return true
  } catch {
    authStorage.clearTokens()
    return false
  }
}

async function getError(
  response: Response,
): Promise<ApiError> {
  try {
    const payload =
      (await response.json()) as ApiErrorPayload

    return new ApiError(
      response.status,
      payload,
    )
  } catch {
    return new ApiError(
      response.status,
      {
        error: {
          code: 'UNKNOWN_ERROR',
          message: 'An unexpected error occurred.',
        },
      },
    )
  }
}

async function request<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const {
    skipAuth = false,
    skipRefresh = false,
    ...fetchOptions
  } = options

  const headers =
    new Headers(fetchOptions.headers)

  if (
    fetchOptions.body &&
    !(fetchOptions.body instanceof FormData) &&
    !headers.has('Content-Type')
  ) {
    headers.set(
      'Content-Type',
      'application/json',
    )
  }

  if (!skipAuth) {
    const accessToken =
      authStorage.getAccessToken()

    if (accessToken) {
      headers.set(
        'Authorization',
        `Bearer ${accessToken}`,
      )
    }
  }

  let response = await fetch(
    `${API_BASE_URL}${path}`,
    {
      ...fetchOptions,
      headers,
    },
  )

  if (
    response.status === 401 &&
    !skipAuth &&
    !skipRefresh
  ) {
    if (!refreshPromise) {
      refreshPromise =
        refreshSession().finally(() => {
          refreshPromise = null
        })
    }

    const refreshed =
      await refreshPromise

    if (refreshed) {
      const newAccessToken =
        authStorage.getAccessToken()

      if (newAccessToken) {
        headers.set(
          'Authorization',
          `Bearer ${newAccessToken}`,
        )
      }

      response = await fetch(
        `${API_BASE_URL}${path}`,
        {
          ...fetchOptions,
          headers,
        },
      )
    }
  }

  if (!response.ok) {
    throw await getError(response)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}

async function requestBlob(
  path: string,
  options: RequestOptions = {},
): Promise<Blob> {
  const {
    skipAuth = false,
    skipRefresh = false,
    ...fetchOptions
  } = options

  const headers = new Headers(fetchOptions.headers)

  if (!skipAuth) {
    const accessToken = authStorage.getAccessToken()

    if (accessToken) {
      headers.set('Authorization', `Bearer ${accessToken}`)
    }
  }

  let response = await fetch(
    `${API_BASE_URL}${path}`,
    { ...fetchOptions, headers },
  )

  if (
    response.status === 401 &&
    !skipAuth &&
    !skipRefresh
  ) {
    if (!refreshPromise) {
      refreshPromise = refreshSession().finally(() => {
        refreshPromise = null
      })
    }

    const refreshed = await refreshPromise

    if (refreshed) {
      const newAccessToken = authStorage.getAccessToken()
      if (newAccessToken) {
        headers.set('Authorization', `Bearer ${newAccessToken}`)
      }

      response = await fetch(
        `${API_BASE_URL}${path}`,
        { ...fetchOptions, headers },
      )
    }
  }

  if (!response.ok) {
    throw await getError(response)
  }

  return response.blob()
}

export const apiClient = {
  getBlob(
    path: string,
    options?: RequestOptions,
  ): Promise<Blob> {
    return requestBlob(path, {
      ...options,
      method: 'GET',
    })
  },

  get<T>(
    path: string,
    options?: RequestOptions,
  ): Promise<T> {
    return request<T>(
      path,
      {
        ...options,
        method: 'GET',
      },
    )
  },

  postForm<T>(
    path: string,
    formData: FormData,
    options?: RequestOptions,
  ): Promise<T> {
    return request<T>(
      path,
      {
        ...options,
        method: 'POST',
        body: formData,
      },
    )
  },

  post<T>(
    path: string,
    body?: unknown,
    options?: RequestOptions,
  ): Promise<T> {
    return request<T>(
      path,
      {
        ...options,
        method: 'POST',
        body:
          body === undefined
            ? undefined
            : JSON.stringify(body),
      },
    )
  },

  patch<T>(
    path: string,
    body: unknown,
    options?: RequestOptions,
  ): Promise<T> {
    return request<T>(
      path,
      {
        ...options,
        method: 'PATCH',
        body: JSON.stringify(body),
      },
    )
  },

  put<T>(
    path: string,
    body: unknown,
    options?: RequestOptions,
  ): Promise<T> {
    return request<T>(
      path,
      {
        ...options,
        method: 'PUT',
        body: JSON.stringify(body),
      },
    )
  },
  delete<T>(
    path: string,
    options?: RequestOptions,
  ): Promise<T> {
    return request<T>(path, {
      ...options,
      method: 'DELETE',
    })
  },
}