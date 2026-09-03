export type AuditOutcome = 'SUCCESS' | 'FAILURE'

export type AuditLogItem = {
    id: string
    actorEmployeeId: string | null
    actorName: string
    actionCode: string
    entityType: string
    entityId: string | null
    outcome: AuditOutcome
    requestMethod: string
    requestPath: string
    requestId: string | null
    responseStatus: number
    ipAddress: string | null
    userAgent: string | null
    metadata: Record<string, string>
    beforeData: string | null
    afterData: string | null
    createdAt: string
}

export type AuditLogPage = {
    items: AuditLogItem[]
    page: number
    pageSize: number
    total: number
}

export type AuditLogFilters = {
    actorEmployeeId?: string
    actionCode?: string
    entityType?: string
    entityId?: string
    outcome?: AuditOutcome | ''
    requestId?: string
    from?: string
    to?: string
    page?: number
    pageSize?: number
}
