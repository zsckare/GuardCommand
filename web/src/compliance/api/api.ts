import { apiClient } from '@/api/apiClient'
import type { AssignmentRequirement, ComplianceDashboard, CredentialType, EmployeeCredential } from '../types'

export const complianceApi = {
    dashboard: () => apiClient.get<ComplianceDashboard>('/api/v1/compliance/dashboard'),
    types: () => apiClient.get<CredentialType[]>('/api/v1/compliance/credential-types'),
    createType: (body: { name: string; description?: string; requiresExpiration: boolean; warningDaysBeforeExpiration: number }) =>
        apiClient.post<CredentialType>('/api/v1/compliance/credential-types', body),
    credentials: (employeeId: string) => apiClient.get<EmployeeCredential[]>(`/api/v1/compliance/employees/${employeeId}/credentials`),
    createCredential: (body: { employeeId: string; credentialTypeId: string; credentialNumber?: string; issuedDate?: string; expirationDate?: string; issuingAuthority?: string; status?: string; notes?: string }) =>
        apiClient.post<EmployeeCredential>('/api/v1/compliance/employee-credentials', body),
    uploadCredentialDocument: (credentialId: string, file: File) => {
        const formData = new FormData()
        formData.append('file', file)
        return apiClient.postForm<EmployeeCredential>(
            `/api/v1/compliance/employee-credentials/${credentialId}/document`,
            formData,
        )
    },
    credentialDocument: (credentialId: string) =>
        apiClient.getBlob(`/api/v1/compliance/employee-credentials/${credentialId}/document`),
    removeCredentialDocument: (credentialId: string) =>
        apiClient.delete<EmployeeCredential>(`/api/v1/compliance/employee-credentials/${credentialId}/document`),
    requirements: (scope: { locationId?: string; siteId?: string }) => {
        const params = new URLSearchParams()
        if (scope.locationId) params.set('locationId', scope.locationId)
        if (scope.siteId) params.set('siteId', scope.siteId)
        return apiClient.get<AssignmentRequirement[]>(`/api/v1/compliance/requirements?${params.toString()}`)
    },
    createRequirement: (body: { credentialTypeId: string; locationId?: string; siteId?: string; requirementLevel: string }) =>
        apiClient.post<AssignmentRequirement>('/api/v1/compliance/requirements', body),
}
