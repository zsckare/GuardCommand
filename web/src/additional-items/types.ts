export type AdditionalItem = {
    id: string
    companyId: string
    name: string
    description: string | null
}

export type CreateAdditionalItemRequest = {
    name: string
    description?: string | null
}

export type UpdateAdditionalItemRequest = {
    name?: string
    description?: string | null
}
