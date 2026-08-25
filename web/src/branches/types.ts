export type Branch = {
    id: string
    companyId: string
    code: string
    name: string
}

export type CreateBranchRequest = {
    code: string
    name: string
}

export type UpdateBranchRequest = {
    code?: string
    name?: string
}