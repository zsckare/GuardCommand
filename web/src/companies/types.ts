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


export type UpdateCompanyRequest = {
    name?: string
    status?: CompanyStatus
}

export type CreateCompanyAdministratorRequest = {
  employeeNumber: string
  firstName: string
  lastName: string
  email: string
  password: string
}

export type CreateCompanyRequest = {
  name: string
  slug: string
  tenantCode: string
  administrator: CreateCompanyAdministratorRequest
}

export type CompanyAdministrator = {
  employeeId: string
  companyId: string
  employeeNumber: string
  firstName: string
  lastName: string
  email: string | null
  status: string
  accessStatus: string
}
