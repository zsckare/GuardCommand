export type ClientStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type Client = {
    id: string
    companyId: string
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