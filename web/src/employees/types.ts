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