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

    sellerName: string | null
    sellerAddressLine1: string | null
    sellerAddressLine2: string | null
    sellerCity: string | null
    sellerState: string | null
    sellerPostalCode: string | null
    sellerCountry: string | null
    sellerPhone: string | null
    sellerBillingEmail: string | null
    sellerLogoStorageKey: string | null
    sellerLogoFileName: string | null
    sellerLogoMimeType: string | null
    invoiceFooter: string | null
    paymentInstructions: string | null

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

export type CompanyBillingSettings = {
    id: string
    companyId: string
    legalName: string | null
    addressLine1: string | null
    addressLine2: string | null
    city: string | null
    state: string | null
    postalCode: string | null
    country: string | null
    phone: string | null
    billingEmail: string | null
    hasLogo: boolean
    logoFileName: string | null
    logoMimeType: string | null
    logoFileSizeBytes: number | null
    invoicePrefix: string
    defaultDueDays: number
    invoiceFooter: string | null
    paymentInstructions: string | null
}

export type UpdateCompanyBillingSettingsRequest = {
    legalName: string | null
    addressLine1: string | null
    addressLine2: string | null
    city: string | null
    state: string | null
    postalCode: string | null
    country: string | null
    phone: string | null
    billingEmail: string | null
    invoicePrefix: string
    defaultDueDays: number
    invoiceFooter: string | null
    paymentInstructions: string | null
}

export type InvoicePaymentMethod =
    | 'CASH'
    | 'CHECK'
    | 'ACH'
    | 'WIRE'
    | 'CREDIT_CARD'
    | 'OTHER'

export type InvoicePayment = {
    id: string
    paymentDate: string
    amount: string
    method: InvoicePaymentMethod
    reference: string | null
    notes: string | null
    createdAt: string
}

export type CreateInvoicePaymentRequest = {
    paymentDate: string
    amount: string
    method: InvoicePaymentMethod
    reference?: string | null
    notes?: string | null
}

export type InvoicePaymentSummary = {
    paymentStatus: 'UNPAID' | 'PARTIALLY_PAID' | 'PAID'
    invoiceTotal: string
    creditedTotal: string
    paidTotal: string
    balanceDue: string
}

export type AccountsReceivableInvoice = {
    invoiceId: string
    invoiceNumber: string
    clientId: string
    clientName: string
    invoiceDate: string
    dueDate: string | null
    originalTotal: string
    creditedTotal: string
    paidTotal: string
    balanceDue: string
    daysOverdue: number
    agingBucket: 'CURRENT' | '1_30' | '31_60' | '61_90' | '90_PLUS'
}

export type AccountsReceivableFilters = {
    search?: string
    periodFrom?: string
    periodTo?: string
    agingBucket?: '' | 'CURRENT' | '1_30' | '31_60' | '61_90' | '90_PLUS'
    clientId?: string
}

export type AccountsReceivable = {
    current: string
    days1To30: string
    days31To60: string
    days61To90: string
    days90Plus: string
    outstandingTotal: string
    overdueTotal: string
    outstandingInvoiceCount: number
    invoices: AccountsReceivableInvoice[]
}

export type CreditMemoStatus =
    | 'DRAFT'
    | 'FINALIZED'
    | 'VOID'

export type CreditMemo = {
    id: string
    invoiceId: string
    creditNumber: string | null
    status: CreditMemoStatus
    creditDate: string
    reason: string
    description: string
    quantity: string
    unitPrice: string
    salesTaxRate: string
    subtotal: string
    salesTaxTotal: string
    total: string
    finalizedAt: string | null
    voidedAt: string | null
    createdAt: string
}

export type CreateCreditMemoRequest = {
    creditDate: string
    reason: string
    description: string
    quantity: string
    unitPrice: string
    salesTaxRate: string
}

export type UpdateCreditMemoRequest =
    CreateCreditMemoRequest

export type InvoiceRunDetail = {
    id: string
    periodFrom: string
    periodTo: string
    status: InvoiceRunStatus
    generatedInvoiceCount: number
    subtotal: string
    salesTaxTotal: string
    total: string
    createdByName: string | null
    failureMessage: string | null
    createdAt: string
    invoices: InvoiceListItem[]
}


export type BillingReadinessIssue = {
    code: string
    severity: 'BLOCKING' | 'WARNING'
    message: string
    clientId?: string | null
    clientName?: string | null
    locationId?: string | null
    locationName?: string | null
    shiftId?: string | null
}

export type BillingReadiness = {
    frequency: InvoiceGenerationFrequency
    periodFrom: string
    periodTo: string
    ready: boolean
    eligibleClients: number
    billableShifts: number
    additionalItems: number
    blockingIssues: number
    warnings: number
    issues: BillingReadinessIssue[]
}

export type ArCollectionActivityType =
    | 'NOTE'
    | 'EMAIL'
    | 'PHONE_CALL'
    | 'PAYMENT_PROMISE'
    | 'DISPUTE'
    | 'OTHER'

export type ArCollectionActivity = {
    id: string
    invoiceId: string
    activityType: ArCollectionActivityType
    note: string
    promisedPaymentDate: string | null
    nextFollowUpDate: string | null
    createdByName: string | null
    createdAt: string
}

export type CreateArCollectionActivityRequest = {
    activityType: ArCollectionActivityType
    note: string
    promisedPaymentDate?: string | null
    nextFollowUpDate?: string | null
}
