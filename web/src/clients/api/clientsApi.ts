import { apiClient } from '../../api/apiClient'
import type {
    Client,
    CreateClientRequest,
    UpdateClientRequest,
} from '../types'

export async function getClients(): Promise<
    Client[]
> {
    return apiClient.get<Client[]>(
        '/api/v1/clients',
    )
}

export async function getClient(
    clientId: string,
): Promise<Client> {
    return apiClient.get<Client>(
        `/api/v1/clients/${clientId}`,
    )
}

export async function createClient(
    request: CreateClientRequest,
): Promise<Client> {
    return apiClient.post<Client>(
        '/api/v1/clients',
        request,
    )
}

export async function updateClient(
    clientId: string,
    request: UpdateClientRequest,
): Promise<Client> {
    return apiClient.patch<Client>(
        `/api/v1/clients/${clientId}`,
        request,
    )
}