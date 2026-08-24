export type ApiErrorPayload = {
  error: {
    code: string
    message: string
    requestId?: string | null
    details?: Record<string, string> | null
  }
}

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly requestId?: string
  readonly details?: Record<string, string>

  constructor(
    status: number,
    payload: ApiErrorPayload,
  ) {
    super(payload.error.message)

    this.name = 'ApiError'
    this.status = status
    this.code = payload.error.code
    this.requestId =
      payload.error.requestId ?? undefined
    this.details =
      payload.error.details ?? undefined
  }
}