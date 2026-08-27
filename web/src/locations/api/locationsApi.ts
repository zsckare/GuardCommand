import { apiClient } from '../../api/apiClient'

import type {
    CreateLocationRequest,
    Location,
    UpdateLocationRequest,
} from '../types'

export async function getLocations(
    clientId: string,
): Promise<Location[]> {
    return apiClient.get<Location[]>(
        `/api/v1/clients/${clientId}/locations`,
    )
}

export async function getLocation(
    locationId: string,
): Promise<Location> {
    return apiClient.get<Location>(
        `/api/v1/locations/${locationId}`,
    )
}

export async function createLocation(
    clientId: string,
    request: CreateLocationRequest,
): Promise<Location> {
    return apiClient.post<Location>(
        `/api/v1/clients/${clientId}/locations`,
        request,
    )
}

export async function updateLocation(
    locationId: string,
    request: UpdateLocationRequest,
): Promise<Location> {
    return apiClient.patch<Location>(
        `/api/v1/locations/${locationId}`,
        request,
    )
}

export async function getLocationsByBranch(
    branchId: string,
): Promise<Location[]> {
    return apiClient.get<Location[]>(
        `/api/v1/branches/${branchId}/locations`,
    )
}