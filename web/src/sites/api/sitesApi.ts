import { apiClient } from '../../api/apiClient'

import type {
    CreateSiteRequest,
    Site,
    UpdateSiteRequest,
} from '../types'

export async function getSitesByLocation(
    locationId: string,
): Promise<Site[]> {
    return apiClient.get<Site[]>(
        `/api/v1/locations/${locationId}/sites`,
    )
}

export async function getSite(
    siteId: string,
): Promise<Site> {
    return apiClient.get<Site>(
        `/api/v1/sites/${siteId}`,
    )
}

export async function createSite(
    locationId: string,
    request: CreateSiteRequest,
): Promise<Site> {
    return apiClient.post<Site>(
        `/api/v1/locations/${locationId}/sites`,
        request,
    )
}

export async function updateSite(
    siteId: string,
    request: UpdateSiteRequest,
): Promise<Site> {
    return apiClient.patch<Site>(
        `/api/v1/sites/${siteId}`,
        request,
    )
}

export async function getSitesByBranch(
    branchId: string,
): Promise<Site[]> {
    return apiClient.get<Site[]>(
        `/api/v1/branches/${branchId}/sites`,
    )
}