export type InvoiceGenerationFrequency =
    | 'WEEKLY'
    | 'BIWEEKLY'
    | 'MONTHLY'

export type InvoiceGenerationMode =
    | 'SINGLE_SITE'
    | 'COMBINED_BY_CLIENT'

export type ContractVersionStatus =
    | 'DRAFT'
    | 'ACTIVE'
    | 'SUPERSEDED'

export type ContractHolidayRateType =
    | 'HOLIDAY'
    | 'REGULAR'

export type ContractHoliday = {
    id: string
    holidayId: string

    holidayName: string
    holidayDate: string

    rateType: ContractHolidayRateType
}


export type ContractAdditionalItem = {
    id: string
    locationId: string | null
    locationName: string | null
    additionalItemId: string
    itemName: string
    itemDescription: string | null
    quantity: number
    unitPrice: string
    lineTotal: string
}

export type ContractVersion = {
    id: string
    contractId: string

    version: number
    status: ContractVersionStatus

    invoiceGenerationFrequency:
    InvoiceGenerationFrequency

    invoiceGenerationMode:
    InvoiceGenerationMode

    allowEarlyCheckIn: boolean

    overtimeMultiplier: string
    doubleTimeMultiplier: string

    effectiveDate: string | null

    holidays: ContractHoliday[]
    additionalItems: ContractAdditionalItem[]
}

export type Contract = {
    id: string
    companyId: string
    clientId: string

    contractNumber: string
    name: string

    activeVersion:
        ContractVersion | null

    draftVersion:
        ContractVersion | null
}

export type ContractHolidayRequest = {
    holidayId: string
    rateType: ContractHolidayRateType
}


export type ContractAdditionalItemRequest = {
    locationId: string
    additionalItemId: string
    quantity: number
    unitPrice: string
}

export type CreateContractRequest = {
    clientId: string
    contractNumber: string
    name: string

    invoiceGenerationFrequency:
    InvoiceGenerationFrequency

    invoiceGenerationMode:
    InvoiceGenerationMode

    allowEarlyCheckIn: boolean

    overtimeMultiplier: string
    doubleTimeMultiplier: string

    effectiveDate?: string | null

    holidays: ContractHolidayRequest[]
    additionalItems: ContractAdditionalItemRequest[]
}

export type CreateContractRevisionRequest = {
    effectiveDate?: string | null
}

export type UpdateContractVersionRequest = {
    invoiceGenerationFrequency?:
    InvoiceGenerationFrequency

    invoiceGenerationMode?:
    InvoiceGenerationMode

    allowEarlyCheckIn?: boolean

    overtimeMultiplier?: string
    doubleTimeMultiplier?: string

    effectiveDate?: string | null

    holidays?: ContractHolidayRequest[]
    additionalItems?: ContractAdditionalItemRequest[]
}