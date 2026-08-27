// src/api/getApiErrorMessage.ts

export function getApiErrorMessage(
    error: unknown,
    fallback: string,
): string {

    if (
        error instanceof Error &&
        error.message.trim()
    ) {
        return error.message
    }

    return fallback
}