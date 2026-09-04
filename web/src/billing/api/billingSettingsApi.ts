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
