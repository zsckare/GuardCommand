export type CompanyStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type Company = {
    id: string
    name: string
    slug: string
    tenantCode: string
    status: CompanyStatus
    createdAt: string
    updatedAt: string
}

export type CreateCompanyRequest = {
    name: string
    slug: string
    tenantCode: string
}

export type UpdateCompanyRequest = {
    name?: string
    status?: CompanyStatus
}