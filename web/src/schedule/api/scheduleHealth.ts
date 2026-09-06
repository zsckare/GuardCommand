import {
    apiClient,
} from '@/api/apiClient'

export type ScheduleHealthIssue = {
    code: string
    severity: 'BLOCKING' | 'WARNING'
    message: string
    shiftId: string
    employeeId?: string | null
    employeeName?: string | null
    clientName: string
    locationName: string
    siteName?: string | null
    startLocalDateTime: string
    endLocalDateTime: string
}

export type ScheduleHealth = {
    totalShifts: number
    healthyShifts: number
    blockingShifts: number
    warningShifts: number
    issues: ScheduleHealthIssue[]
}

export function getScheduleHealth({
    branchId,
    from,
    to,
}: {
    branchId: string
    from: string
    to: string
}) {
    const params =
        new URLSearchParams({
            branchId,
            from,
            to,
        })

    return apiClient.get<ScheduleHealth>(
        `/api/v1/schedule/health?${params.toString()}`,
    )
}
