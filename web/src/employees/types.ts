
export type EmployeeStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type EmployeePayFrequency =
    | 'DAILY'
    | 'WEEKLY'
    | 'BIWEEKLY'
    | 'MONTHLY'
export type EmployeePayType =
    | 'SALARY'
    | 'HOURLY'


export type Employee = {
    id: string
    companyId: string
    employeeNumber: string
    firstName: string
    lastName: string
    email: string | null
    phone: string | null

    payType: EmployeePayType | null
    salaryAmount: string | null
    payFrequency: EmployeePayFrequency | null
    hourlyRate: string | null
    socialSecurityLast4: string | null

    status: string
    accessStatus: string
}

export type CreateEmployeeRequest = {
    employeeNumber: string
    firstName: string
    lastName: string
    email: string | null
    phone: string | null

    payType: EmployeePayType | null
    salaryAmount: string | null
    payFrequency: EmployeePayFrequency | null
    hourlyRate: string | null

    socialSecurityNumber: string | null
}


export type EmployeeRole = {
    id: string
    companyId: string | null
    name: string
    scope: 'TENANT' | 'PLATFORM'
    description: string | null
    status: 'ACTIVE' | 'INACTIVE'
    createdAt: string
    updatedAt: string
}

export type EmployeeRolesResponse = {
    employeeId: string
    roles: EmployeeRole[]
}

export type UpdateEmployeeRolesRequest = {
    roleIds: string[]
}

export type UpdateEmployeeRequest = {
    employeeNumber?: string
    firstName?: string
    lastName?: string
    email?: string | null
    phone?: string | null

    payType?: EmployeePayType | null
    salaryAmount?: string | null
    payFrequency?: EmployeePayFrequency | null
    hourlyRate?: string | null

    socialSecurityNumber?: string | null

    status?: string
}

export type EmployeeBranchAccess = {
    branchIds: string[]
}

export type UpdateEmployeeBranchAccessRequest = {
    branchIds: string[]
}