export type CommandCenterSummary = {
    activeShifts: number
    criticalExceptions: number
    coverageOpen: number
    pendingOpenShiftRequests: number
    pendingShiftSwaps: number
    complianceRisks: number
    recentIncidents: number
}

export type CommandCenterAttentionItem = {
    id: string
    type: string
    severity: 'INFO' | 'WARNING' | 'CRITICAL'
    title: string
    description: string
    shiftId?: string | null
    employeeId?: string | null
    employeeName?: string | null
    clientName?: string | null
    locationName?: string | null
    siteName?: string | null
    occurredAt?: string | null
    actionPath: string
}

export type CommandCenterFeedItem = {
    id: string
    type: string
    title: string
    description?: string | null
    occurredAt: string
    employeeName?: string | null
    clientName?: string | null
    locationName?: string | null
    actionPath?: string | null
}

export type CommandCenterResponse = {
    generatedAtUtc: string
    operationalDate: string
    summary: CommandCenterSummary
    attention: CommandCenterAttentionItem[]
    feed: CommandCenterFeedItem[]
}
