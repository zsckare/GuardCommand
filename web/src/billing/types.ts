export type InvoiceStatus =
    | 'DRAFT'
    | 'FINALIZED'
    | 'VOID'

export type InvoiceGenerationFrequency =
    | 'WEEKLY'
    | 'BIWEEKLY'
    | 'MONTHLY'

export type InvoiceRunStatus =
    | 'GENERATING'
    | 'COMPLETED'
    | 'FAILED'

export type GenerateInvoicesRequest = {
    frequency: InvoiceGenerationFrequency
    periodFrom: string
    periodTo: string
    invoiceDate?: string | null
}

export type GenerateInvoicesResponse = {
    invoiceRunId: string
    generatedInvoiceIds: string[]
    generatedInvoiceCount: number
    subtotal: string
    salesTaxTotal: string
    total: string
}

export type UpdateInvoiceRequest = {
    dueDate?: string | null
    notes?: string | null
}

export type CreateManualInvoiceLineRequest = {
    description: string
    quantity: string
    unitPrice: string
}

export type UpdateInvoiceLineRequest = {
    description?: string | null
    quantity: string
    unitPrice: string
}

export type InvoiceRunListItem = {
    id: string
    periodFrom: string
    periodTo: string
    status: InvoiceRunStatus
    generatedInvoiceCount: number
    subtotal: string
    salesTaxTotal: string
    total: string
    createdAt: string
}

export type InvoiceListItem = {
    id: string
    invoiceNumber: string | null
    status: InvoiceStatus
    clientId: string
    clientName: string
    contractNumber: string
    scopeLabel: string | null
    periodFrom: string
    periodTo: string
    invoiceDate: string
    dueDate: string | null
    subtotal: string
    salesTaxTotal: string
    total: string
    createdAt: string
}

export type InvoiceLine = {
    id: string
    type:
        | 'REGULAR'
        | 'OVERTIME'
        | 'DOUBLE_TIME'
        | 'HOLIDAY'
        | 'ADDITIONAL_ITEM'
        | 'MANUAL'
    description: string
    quantity: string
    unitPrice: string
    amount: string
    taxable: boolean
    sourceType: string | null
    sourceId: string | null
}

export type AvailableContractAdditionalItem = {
    sourceId: string
    itemName: string
    itemDescription: string | null
    quantity: string
    unitPrice: string
}

export type InvoiceShift = {
    id: string
    shiftId: string
    employeeId: string | null
    employeeName: string | null
    shiftDate: string
    shiftStartUtc: string
    shiftEndUtc: string

    regularHours: string
    overtimeHours: string
    doubleTimeHours: string
    holidayHours: string

    baseBillRate: string
    overtimeMultiplier: string
    doubleTimeMultiplier: string
    holidayMultiplier: string

    subtotal: string

    lines: InvoiceLine[]
}

export type InvoiceLocation = {
    id: string
    locationId: string
    locationName: string
    siteId: string | null
    siteName: string | null

    addressLine1: string | null
    addressLine2: string | null
    city: string | null
    state: string | null
    postalCode: string | null
    country: string | null

    purchaseOrderNumber: string | null
    salesTaxRate: string

    subtotal: string
    salesTaxAmount: string
    total: string

    shifts: InvoiceShift[]
    additionalItems: InvoiceLine[]
    manualItems: InvoiceLine[]
    availableAdditionalItems: AvailableContractAdditionalItem[]
}

export type InvoiceDetail = {
    id: string
    invoiceRunId: string
    invoiceNumber: string | null
    status: InvoiceStatus

    companyName: string
    clientId: string
    clientName: string
    contractId: string
    contractNumber: string
    contractName: string
    contractVersionId: string
    contractVersion: number

    periodFrom: string
    periodTo: string
    invoiceDate: string
    dueDate: string | null

    billingName: string
    billingAddressLine1: string | null
    billingAddressLine2: string | null
    billingCity: string | null
    billingState: string | null
    billingPostalCode: string | null
    billingCountry: string | null

    notes: string | null

    subtotal: string
    salesTaxTotal: string
    total: string

    finalizedAt: string | null
    voidedAt: string | null
    createdAt: string
    updatedAt: string

    locations: InvoiceLocation[]
}
