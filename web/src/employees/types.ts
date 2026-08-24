export type Employee = {
    id: string
    companyId: string
    employeeNumber: string
    firstName: string
    lastName: string
    email: string | null
    phone: string | null
    status: string
    accessStatus: string
}

export type CreateEmployeeRequest = {
    employeeNumber: string
    firstName: string
    lastName: string
    email: string | null
    phone: string | null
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
export type EmployeeStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type UpdateEmployeeRequest = {
    employeeNumber?: string
    firstName?: string
    lastName?: string
    email?: string | null
    phone?: string | null
    status?: EmployeeStatus
}