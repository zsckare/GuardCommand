import { apiClient } from '../../api/apiClient'
import type {
    CompanyBillingSettings,
    UpdateCompanyBillingSettingsRequest,
} from '../types'

export function getCompanyBillingSettings():
    Promise<CompanyBillingSettings> {
    return apiClient.get<CompanyBillingSettings>(
        '/api/v1/billing/settings',
    )
}

export function updateCompanyBillingSettings(
    request: UpdateCompanyBillingSettingsRequest,
): Promise<CompanyBillingSettings> {
    return apiClient.put<CompanyBillingSettings>(
        '/api/v1/billing/settings',
        request,
    )
}

export function getCompanyBillingLogo(): Promise<Blob> {
    return apiClient.getBlob(
        '/api/v1/billing/settings/logo',
    )
}

export function uploadCompanyBillingLogo(
    file: File,
): Promise<CompanyBillingSettings> {
    const formData = new FormData()
    formData.append('file', file)

    return apiClient.postForm<CompanyBillingSettings>(
        '/api/v1/billing/settings/logo',
        formData,
    )
}

export function removeCompanyBillingLogo():
    Promise<CompanyBillingSettings> {
    return apiClient.delete<CompanyBillingSettings>(
        '/api/v1/billing/settings/logo',
    )
}
