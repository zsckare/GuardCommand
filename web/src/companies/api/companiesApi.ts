import { apiClient } from '../../api/apiClient'

import type {
    Company,
    CompanyAdministrator,
    CreateCompanyAdministratorRequest,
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
    listAdministrators(
        companyId: string,
    ): Promise<CompanyAdministrator[]> {
        return apiClient.get<CompanyAdministrator[]>(
            `/api/v1/companies/${companyId}/administrators`,
        )
    },

    createAdministrator(
        companyId: string,
        request: CreateCompanyAdministratorRequest,
    ): Promise<CompanyAdministrator> {
        return apiClient.post<CompanyAdministrator>(
            `/api/v1/companies/${companyId}/administrators`,
            request,
        )
    },

    removeAdministrator(
        companyId: string,
        employeeId: string,
    ): Promise<void> {
        return apiClient.delete<void>(
            `/api/v1/companies/${companyId}/administrators/${employeeId}`,
        )
    },
}