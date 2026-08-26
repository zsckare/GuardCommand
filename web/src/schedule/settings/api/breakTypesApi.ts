import { apiClient } from '../../../api/apiClient'

import type {
    BreakType,
    CreateBreakTypeRequest,
    UpdateBreakTypeRequest,
} from '../types'

export async function getBreakTypes():
    Promise<BreakType[]> {
    return apiClient.get<BreakType[]>(
        '/api/v1/schedule/break-types',
    )
}

export async function createBreakType(
    request: CreateBreakTypeRequest,
): Promise<BreakType> {
    return apiClient.post<BreakType>(
        '/api/v1/schedule/break-types',
        request,
    )
}

export async function updateBreakType(
    breakTypeId: string,
    request: UpdateBreakTypeRequest,
): Promise<BreakType> {
    return apiClient.put<BreakType>(
        `/api/v1/schedule/break-types/${breakTypeId}`,
        request,
    )
}