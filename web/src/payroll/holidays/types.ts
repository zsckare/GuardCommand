export type Holiday = {
    id: string
    companyId: string

    name: string
    date: string
    year: number
    active: boolean
}

export type CreateHolidayRequest = {
    name: string
    date: string
}

export type UpdateHolidayRequest = {
    name?: string
    date?: string
    active?: boolean
}