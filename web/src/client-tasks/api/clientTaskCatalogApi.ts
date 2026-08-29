import {
    apiClient,
} from '../../api/apiClient'

export type ClientTaskCatalogStatus =
    | 'ACTIVE'
    | 'ARCHIVED'

export type ClientTaskCatalogItem = {
    id: string
    clientId: string
    name: string
    instructions:
        string | null
    status:
        ClientTaskCatalogStatus
    createdAt: string
    updatedAt: string
}

export type CreateClientTaskCatalogInput = {
    name: string
    instructions?:
        string | null
}

export type UpdateClientTaskCatalogInput = {
    name: string
    instructions?:
        string | null
    status:
        ClientTaskCatalogStatus
}

export function getClientTaskCatalog(
    clientId: string,
): Promise<
    ClientTaskCatalogItem[]
> {
    return apiClient.get<
        ClientTaskCatalogItem[]
    >(
        `/api/v1/clients/${clientId}/task-catalog`,
    )
}

export function createClientTaskCatalogItem(
    clientId: string,
    input:
        CreateClientTaskCatalogInput,
): Promise<
    ClientTaskCatalogItem
> {
    return apiClient.post<
        ClientTaskCatalogItem
    >(
        `/api/v1/clients/${clientId}/task-catalog`,
        input,
    )
}

export function updateClientTaskCatalogItem(
    clientId: string,
    taskId: string,
    input:
        UpdateClientTaskCatalogInput,
): Promise<
    ClientTaskCatalogItem
> {
    return apiClient.put<
        ClientTaskCatalogItem
    >(
        `/api/v1/clients/${clientId}/task-catalog/${taskId}`,
        input,
    )
}
