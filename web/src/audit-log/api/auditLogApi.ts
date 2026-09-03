import { apiClient } from '../../api/apiClient'
import type {
    AuditLogFilters,
    AuditLogPage,
} from '../types'

function buildQuery(filters: AuditLogFilters): string {
    const params = new URLSearchParams()

    if (filters.actorEmployeeId) params.set('actorEmployeeId', filters.actorEmployeeId)
    if (filters.actionCode) params.set('actionCode', filters.actionCode)
    if (filters.entityType) params.set('entityType', filters.entityType)
    if (filters.entityId) params.set('entityId', filters.entityId)
    if (filters.outcome) params.set('outcome', filters.outcome)
    if (filters.requestId) params.set('requestId', filters.requestId)
    if (filters.from) params.set('from', filters.from)
    if (filters.to) params.set('to', filters.to)
    if (filters.page) params.set('page', String(filters.page))
    if (filters.pageSize) params.set('pageSize', String(filters.pageSize))

    const query = params.toString()
    return query ? `?${query}` : ''
}

export const auditLogApi = {
    list(filters: AuditLogFilters = {}): Promise<AuditLogPage> {
        return apiClient.get<AuditLogPage>(
            `/api/v1/audit-log${buildQuery(filters)}`,
        )
    },
}
