import { apiClient } from '../../api/apiClient'

import type {
    Company,
    CreateCompanyRequest,
    UpdateCompanyRequest,
} from '../types'

export const companiesApi = {
    findAll(): Promise<Company[]> {
        return apiClient.get<Company[]>(
            '/api/v1/companies',
        )
    },

    findById(
        companyId: string,
    ): Promise<Company> {
        return apiClient.get<Company>(
            `/api/v1/companies/${companyId}`,
        )
    },

    create(
        request: CreateCompanyRequest,
    ): Promise<Company> {
        return apiClient.post<Company>(
            '/api/v1/companies',
            request,
        )
    },

    update(
        companyId: string,
        request: UpdateCompanyRequest,
    ): Promise<Company> {
        return apiClient.patch<Company>(
            `/api/v1/companies/${companyId}`,
            request,
        )
    },
}