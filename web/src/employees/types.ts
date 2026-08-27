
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
export type EmployeeAvailabilityDay =
    | 'MONDAY'
    | 'TUESDAY'
    | 'WEDNESDAY'
    | 'THURSDAY'
    | 'FRIDAY'
    | 'SATURDAY'
    | 'SUNDAY'

export type EmployeeAvailabilityRule = {
    id: string
    dayOfWeek: EmployeeAvailabilityDay
    startTime: string
    endTime: string
}

export type EmployeeAvailability = {
    employeeId: string
    rules: EmployeeAvailabilityRule[]
}

export type EmployeeAvailabilityRuleRequest = {
    dayOfWeek: EmployeeAvailabilityDay
    startTime: string
    endTime: string
}

export type UpdateEmployeeAvailabilityRequest = {
    rules: EmployeeAvailabilityRuleRequest[]
}

export type EmployeeAvailabilityExceptionWindow = {
    id: string
    startTime: string
    endTime: string
}

export type EmployeeAvailabilityException = {
    employeeId: string
    date: string
    available: boolean
    windows: EmployeeAvailabilityExceptionWindow[]
}

export type UpdateEmployeeAvailabilityExceptionRequest = {
    available: boolean
    windows: Array<{
        startTime: string
        endTime: string
    }>
}

export type EmployeeAvailabilityCheck = {
    employeeId: string
    startLocalDateTime: string
    endLocalDateTime: string
    available: boolean
}
