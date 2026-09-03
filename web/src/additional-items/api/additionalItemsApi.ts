import { apiClient } from '../../api/apiClient'

import type {
    AdditionalItem,
    CreateAdditionalItemRequest,
    UpdateAdditionalItemRequest,
} from '../types'

export function getAdditionalItems(): Promise<AdditionalItem[]> {
    return apiClient.get<AdditionalItem[]>('/api/v1/additional-items')
}

export function getAdditionalItem(additionalItemId: string): Promise<AdditionalItem> {
    return apiClient.get<AdditionalItem>(`/api/v1/additional-items/${additionalItemId}`)
}

export function createAdditionalItem(
    request: CreateAdditionalItemRequest,
): Promise<AdditionalItem> {
    return apiClient.post<AdditionalItem>('/api/v1/additional-items', request)
}

export function updateAdditionalItem(
    additionalItemId: string,
    request: UpdateAdditionalItemRequest,
): Promise<AdditionalItem> {
    return apiClient.patch<AdditionalItem>(
        `/api/v1/additional-items/${additionalItemId}`,
        request,
    )
}
