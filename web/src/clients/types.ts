export type ClientStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type Client = {
    id: string
    companyId: string

    branchId: string | null 
    branchCode: string | null
    branchName: string | null


    code: string
    name: string
    status: ClientStatus

    contactName: string | null
    contactEmail: string | null
    contactPhone: string | null

    billingEmail: string | null

    address: string | null
    aptSuite: string | null
}

export type CreateClientRequest = {
    branchId: string

    code: string
    name: string

    contactName: string | null
    contactEmail: string | null
    contactPhone: string | null

    billingEmail: string | null

    address: string | null
    aptSuite: string | null
}

export type UpdateClientRequest = {
    branchId?: string

    code?: string
    name?: string
    status?: ClientStatus

    contactName?: string | null
    contactEmail?: string | null
    contactPhone?: string | null

    billingEmail?: string | null

    address?: string | null
    aptSuite?: string | null
}