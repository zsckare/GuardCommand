import {
    apiClient,
} from '@/api/apiClient'

import type {
    ClientPortalPermission,
    ClientPortalUser,
    PortalDocument,
} from '../types'

export const clientPortalAdminApi = {
    users: (
        clientId: string,
    ) =>
        apiClient.get<
            ClientPortalUser[]
        >(
            `/api/v1/clients/${clientId}/portal/users`,
        ),

    createUser: (
        clientId: string,
        body: {
            name: string
            email: string
            password: string
            permissions:
            ClientPortalPermission[]
        },
    ) =>
        apiClient.post<
            ClientPortalUser
        >(
            `/api/v1/clients/${clientId}/portal/users`,
            body,
        ),

    updateUser: (
        clientId: string,
        userId: string,
        body: {
            name?: string
            status?:
            | 'ACTIVE'
            | 'DISABLED'
            password?: string
            permissions?:
            ClientPortalPermission[]
        },
    ) =>
        apiClient.patch<
            ClientPortalUser
        >(
            `/api/v1/clients/${clientId}/portal/users/${userId}`,
            body,
        ),

    documents: (
        clientId: string,
    ) =>
        apiClient.get<
            PortalDocument[]
        >(
            `/api/v1/clients/${clientId}/portal/documents`,
        ),

    uploadDocument: (
        clientId: string,
        input: {
            title: string
            description: string
            category: string
            file: File
        },
    ) => {
        const data =
            new FormData()

        data.append(
            'title',
            input.title,
        )

        data.append(
            'description',
            input.description,
        )

        data.append(
            'category',
            input.category,
        )

        data.append(
            'file',
            input.file,
        )

        return apiClient.postForm<
            PortalDocument
        >(
            `/api/v1/clients/${clientId}/portal/documents`,
            data,
        )
    },

    deleteDocument: (
        clientId: string,
        documentId: string,
    ) =>
        apiClient.delete<{
            deleted: boolean
        }>(
            `/api/v1/clients/${clientId}/portal/documents/${documentId}`,
        ),
}
