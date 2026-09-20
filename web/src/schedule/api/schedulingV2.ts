import { apiClient } from '../../api/apiClient'

export type SchedulePreflightIssue = {
    shiftId: string
    severity: 'BLOCKING' | 'WARNING'
    code: string
    message: string
}
export type SchedulePreflightResponse = {
    branchId: string
    weekStart: string
    rangeStart: string
    rangeEnd: string
    totalShifts: number
    draftShifts: number
    blockingIssues: number
    warnings: number
    readyToPublish: boolean
    issues: SchedulePreflightIssue[]
}
export async function preflightScheduleWeek(request: {branchId: string; localDateTime: string}) {
    return apiClient.post<SchedulePreflightResponse>('/api/v1/schedule/weeks/preflight', request)
}
export type CopyScheduleWeekResponse = {
    sourceWeekStart: string
    destinationWeekStart: string
    sourceShifts: number
    copiedShifts: number
    assignmentsPreserved: number
    assignmentsRemoved: number
    warnings: string[]
}
export async function copyScheduleWeek(request: {branchId: string; sourceLocalDateTime: string; destinationLocalDateTime: string}) {
    return apiClient.post<CopyScheduleWeekResponse>('/api/v1/schedule/weeks/copy', request)
}
