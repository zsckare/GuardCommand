export type SiteStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type Site = {
    id: string
    companyId: string
    locationId: string

    name: string

    status: SiteStatus

    payRate: string | null
    billRate: string | null

    geofenceActive: boolean
    geofenceRadius: string | null
}

export type CreateSiteRequest = {
    locationId: string

    name: string

    payRate: string | null
    billRate: string | null

    geofenceActive: boolean
    geofenceRadius: string | null
}

export type UpdateSiteRequest = {
    name?: string

    status?: SiteStatus

    payRate?: string | null
    billRate?: string | null

    geofenceActive?: boolean
    geofenceRadius?: string | null
}