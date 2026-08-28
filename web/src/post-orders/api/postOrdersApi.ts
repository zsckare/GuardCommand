import {
    authStorage,
} from '../../auth/authStorage'

import type {
    AddPostOrderVersionInput,
    CreatePostOrderInput,
    PostOrder,
} from '../types'

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL

export async function getClientPostOrders(
    clientId: string,
): Promise<PostOrder[]> {
    return requestJson<PostOrder[]>(
        `/api/v1/clients/${clientId}/post-orders`,
    )
}

export async function createPostOrder(
    input: CreatePostOrderInput,
): Promise<PostOrder> {
    const formData =
        new FormData()

    formData.append(
        'locationId',
        input.locationId,
    )

    formData.append(
        'title',
        input.title,
    )

    if (input.notes.trim()) {
        formData.append(
            'notes',
            input.notes.trim(),
        )
    }

    formData.append(
        'file',
        input.file,
    )

    return requestJson<PostOrder>(
        `/api/v1/clients/${input.clientId}/post-orders`,
        {
            method: 'POST',
            body: formData,
        },
    )
}

export async function addPostOrderVersion(
    input: AddPostOrderVersionInput,
): Promise<PostOrder> {
    const formData =
        new FormData()

    if (input.notes.trim()) {
        formData.append(
            'notes',
            input.notes.trim(),
        )
    }

    formData.append(
        'file',
        input.file,
    )

    return requestJson<PostOrder>(
        `/api/v1/post-orders/${input.postOrderId}/versions`,
        {
            method: 'POST',
            body: formData,
        },
    )
}

export async function openPostOrderVersion(
    postOrderId: string,
    versionId: string,
) {
    const response =
        await authenticatedFetch(
            `/api/v1/post-orders/${postOrderId}/versions/${versionId}/file`,
        )

    if (!response.ok) {
        throw await responseError(
            response,
        )
    }

    const blob =
        await response.blob()

    const url =
        URL.createObjectURL(
            blob,
        )

    window.open(
        url,
        '_blank',
        'noopener,noreferrer',
    )

    /*
     * Give the new tab enough time to consume the object URL.
     */
    window.setTimeout(
        () =>
            URL.revokeObjectURL(
                url,
            ),
        60_000,
    )
}

async function requestJson<T>(
    path: string,
    init?: RequestInit,
): Promise<T> {
    const response =
        await authenticatedFetch(
            path,
            init,
        )

    if (!response.ok) {
        throw await responseError(
            response,
        )
    }

    return await response.json() as T
}

async function authenticatedFetch(
    path: string,
    init?: RequestInit,
) {
    if (!API_BASE_URL) {
        throw new Error(
            'VITE_API_BASE_URL is not configured.',
        )
    }

    const token =
        authStorage.getAccessToken()

    if (!token) {
        throw new Error(
            'Your session is no longer available.',
        )
    }

    const headers =
        new Headers(
            init?.headers,
        )

    headers.set(
        'Accept',
        'application/json',
    )

    headers.set(
        'Authorization',
        `Bearer ${token}`,
    )

    /*
     * Do NOT set Content-Type for FormData. The browser supplies the required
     * multipart boundary automatically.
     */
    return fetch(
        `${API_BASE_URL}${path}`,
        {
            ...init,
            headers,
        },
    )
}

async function responseError(
    response: Response,
): Promise<Error> {
    try {
        const payload =
            await response.json() as {
                error?: {
                    message?: string
                }
            }

        return new Error(
            payload.error?.message ??
                'Unable to complete the request.',
        )
    } catch {
        return new Error(
            'Unable to complete the request.',
        )
    }
}
