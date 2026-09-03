import { useQuery } from '@tanstack/react-query'

import { auditLogApi } from '../api/auditLogApi'
import type { AuditLogFilters } from '../types'

export const auditLogKeys = {
    all: ['audit-log'] as const,
    list: (filters: AuditLogFilters) => [
        ...auditLogKeys.all,
        'list',
        filters,
    ] as const,
}

export function useAuditLog(filters: AuditLogFilters) {
    return useQuery({
        queryKey: auditLogKeys.list(filters),
        queryFn: () => auditLogApi.list(filters),
    })
}
