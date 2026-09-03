export type LocationStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type Location = {
    id: string
    companyId: string
    clientId: string

    branchId: string | null

    name: string

    addressLine1: string | null
    addressLine2: string | null
    city: string | null
    state: string | null
    postalCode: string | null
    country: string | null
    timezone: string | null

    status: LocationStatus

    payRate: string | null
    billRate: string | null

    purchaseOrderNumber: string | null
    salesTaxRate: string

    supervisorEmployeeId: string | null

    geofenceActive: boolean
    geofenceRadius: string | null
}

export type CreateLocationRequest = {
    clientId: string
    branchId: string

    name: string

    addressLine1: string | null
    addressLine2: string | null
    city: string | null
    state: string | null
    postalCode: string | null
    country: string | null
    timezone: string | null

    payRate: string | null
    billRate: string | null

    purchaseOrderNumber: string | null
    salesTaxRate: string

    supervisorEmployeeId: string | null

    geofenceActive: boolean
    geofenceRadius: string | null
}

export type UpdateLocationRequest = {
    branchId?: string

    name?: string

    addressLine1?: string | null
    addressLine2?: string | null
    city?: string | null
    state?: string | null
    postalCode?: string | null
    country?: string | null
    timezone?: string | null

    status?: LocationStatus

    payRate?: string | null
    billRate?: string | null

    purchaseOrderNumber?: string | null
    salesTaxRate?: string

    supervisorEmployeeId?: string | null

    geofenceActive?: boolean
    geofenceRadius?: string | null
}