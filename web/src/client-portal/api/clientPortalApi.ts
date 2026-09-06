import {
    ApiError,
    type ApiErrorPayload,
} from '@/api/apiError'

import type {
    ClientPortalMe,
    ClientPortalUser,
    PortalAttachment,
    PortalDashboard,
    PortalDarEntry,
    PortalDocument,
    PortalIncident,
    PortalInvoice,
    PortalLiveShift,
    PortalPatrol,
    PortalPatrolDetail,
    PortalPostOrder,
    PortalScheduleShift,
    ClientPortalPermission,
} from '../types'

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL

const TOKEN_KEY =
    'guardcommand.clientPortal.accessToken'

export const clientPortalStorage = {
    getToken: () =>
        localStorage.getItem(TOKEN_KEY),

    setToken: (token: string) =>
        localStorage.setItem(
            TOKEN_KEY,
            token,
        ),

    clear: () =>
        localStorage.removeItem(
            TOKEN_KEY,
        ),
}

async function portalRequest<T>(
    path: string,
    options: RequestInit = {},
): Promise<T> {
    const headers =
        new Headers(
            options.headers,
        )

    if (
        options.body &&
        !(options.body instanceof FormData) &&
        !headers.has('Content-Type')
    ) {
        headers.set(
            'Content-Type',
            'application/json',
        )
    }

    const token =
        clientPortalStorage
            .getToken()

    if (token) {
        headers.set(
            'Authorization',
            `Bearer ${token}`,
        )
    }

    const response =
        await fetch(
            `${API_BASE_URL}${path}`,
            {
                ...options,
                headers,
            },
        )

    if (!response.ok) {
        let payload:
            | ApiErrorPayload
            | undefined

        try {
            payload =
                (await response.json()) as ApiErrorPayload
        } catch {
            payload =
                undefined
        }

        if (response.status === 401) {
            clientPortalStorage.clear()
        }

        throw new ApiError(
            response.status,
            payload ?? {
                error: {
                    code: 'CLIENT_PORTAL_ERROR',
                    message:
                        'Unable to complete Client Portal request.',
                },
            },
        )
    }

    if (response.status === 204) {
        return undefined as T
    }

    return response.json() as Promise<T>
}

async function portalBlob(
    path: string,
): Promise<Blob> {
    const token =
        clientPortalStorage
            .getToken()

    const response =
        await fetch(
            `${API_BASE_URL}${path}`,
            {
                headers: token
                    ? {
                        Authorization:
                            `Bearer ${token}`,
                    }
                    : undefined,
            },
        )

    if (!response.ok) {
        if (response.status === 401) {
            clientPortalStorage.clear()
        }

        throw new Error(
            'Unable to download document.',
        )
    }

    return response.blob()
}

function range(
    from: string,
    to: string,
) {
    const params =
        new URLSearchParams({
            from,
            to,
        })

    return params.toString()
}

export const clientPortalApi = {
    login: (
        tenantCode: string,
        email: string,
        password: string,
    ) =>
        portalRequest<{
            accessToken: string
            expiresIn: number
        }>(
            '/api/v1/client-portal/auth/login',
            {
                method: 'POST',
                body: JSON.stringify({
                    tenantCode,
                    email,
                    password,
                }),
            },
        ),

    me: () =>
        portalRequest<ClientPortalMe>(
            '/api/v1/client-portal/me',
        ),

    logout: () =>
        portalRequest<{
            loggedOut: boolean
        }>(
            '/api/v1/client-portal/auth/logout',
            {
                method: 'POST',
            },
        ),

    dashboard: () =>
        portalRequest<PortalDashboard>(
            '/api/v1/client-portal/dashboard',
        ),

    schedule: (
        from: string,
        to: string,
    ) =>
        portalRequest<
            PortalScheduleShift[]
        >(
            `/api/v1/client-portal/schedule?${range(from, to)}`,
        ),

    live: () =>
        portalRequest<
            PortalLiveShift[]
        >(
            '/api/v1/client-portal/live',
        ),

    dar: (
        from: string,
        to: string,
    ) =>
        portalRequest<
            PortalDarEntry[]
        >(
            `/api/v1/client-portal/dar?${range(from, to)}`,
        ),

    darAttachments: (
        entryId: string,
    ) =>
        portalRequest<
            PortalAttachment[]
        >(
            `/api/v1/client-portal/dar/${entryId}/attachments`,
        ),

    darAttachment: (
        entryId: string,
        attachmentId: string,
    ) =>
        portalBlob(
            `/api/v1/client-portal/dar/${entryId}/attachments/${attachmentId}`,
        ),

    incidents: (
        from: string,
        to: string,
    ) =>
        portalRequest<
            PortalIncident[]
        >(
            `/api/v1/client-portal/incidents?${range(from, to)}`,
        ),

    incidentAttachments: (
        reportId: string,
    ) =>
        portalRequest<
            PortalAttachment[]
        >(
            `/api/v1/client-portal/incidents/${reportId}/attachments`,
        ),

    incidentAttachment: (
        reportId: string,
        attachmentId: string,
    ) =>
        portalBlob(
            `/api/v1/client-portal/incidents/${reportId}/attachments/${attachmentId}`,
        ),

    patrols: (
        from: string,
        to: string,
    ) =>
        portalRequest<
            PortalPatrol[]
        >(
            `/api/v1/client-portal/patrols?${range(from, to)}`,
        ),

    patrol: (
        patrolId: string,
    ) =>
        portalRequest<
            PortalPatrolDetail
        >(
            `/api/v1/client-portal/patrols/${patrolId}`,
        ),

    postOrders: () =>
        portalRequest<
            PortalPostOrder[]
        >(
            '/api/v1/client-portal/post-orders',
        ),

    postOrderFile: (
        postOrderId: string,
        versionId: string,
    ) =>
        portalBlob(
            `/api/v1/client-portal/post-orders/${postOrderId}/versions/${versionId}/file`,
        ),

    invoices: () =>
        portalRequest<
            PortalInvoice[]
        >(
            '/api/v1/client-portal/invoices',
        ),

    invoicePdf: (
        invoiceId: string,
    ) =>
        portalBlob(
            `/api/v1/client-portal/invoices/${invoiceId}/pdf`,
        ),

    documents: () =>
        portalRequest<
            PortalDocument[]
        >(
            '/api/v1/client-portal/documents',
        ),

    documentFile: (
        documentId: string,
    ) =>
        portalBlob(
            `/api/v1/client-portal/documents/${documentId}/file`,
        ),
}

/**
 * Back-office API uses the normal employee apiClient and lives in a separate
 * module so Client Portal auth tokens never leak into admin requests.
 */
export type CreatePortalUserInput = {
    name: string
    email: string
    password: string
    permissions: ClientPortalPermission[]
}

export type UpdatePortalUserInput = {
    name?: string
    status?: 'ACTIVE' | 'DISABLED'
    password?: string
    permissions?: ClientPortalPermission[]
}

export type { ClientPortalUser }
