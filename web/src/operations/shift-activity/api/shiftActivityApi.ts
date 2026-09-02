import { apiClient } from '../../../api/apiClient'
import type {
    ShiftActivityDarEntry,
    ShiftActivityDetail,
    ShiftActivityFilters,
    ShiftActivityIncident,
    ShiftActivityPage,
    ShiftActivityPatrol,
    ShiftActivityTask,
} from '../types'

/** Loads the administrative Shift Activity projection from the backend. */
export async function getShiftActivity(
    filters: ShiftActivityFilters,
): Promise<ShiftActivityPage> {
    const params = new URLSearchParams({
        from: filters.from,
        to: filters.to,
        page: String(filters.page),
        pageSize: String(filters.pageSize),
    })

    if (filters.branchId) params.set('branchId', filters.branchId)
    if (filters.clientId) params.set('clientId', filters.clientId)
    if (filters.locationId) params.set('locationId', filters.locationId)
    if (filters.siteId) params.set('siteId', filters.siteId)
    if (filters.employeeId) params.set('employeeId', filters.employeeId)
    if (filters.status) params.set('status', filters.status)

    return apiClient.get<ShiftActivityPage>(
        `/api/v1/operations/shift-activity?${params.toString()}`,
    )
}

/** Loads the administrative detail projection for one Shift. */
export async function getShiftActivityDetail(
    shiftId: string,
): Promise<ShiftActivityDetail> {
    return apiClient.get<ShiftActivityDetail>(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}`,
    )
}

/** Loads DAR entries for one Shift Activity record. */
export async function getShiftActivityDar(
    shiftId: string,
): Promise<ShiftActivityDarEntry[]> {
    return apiClient.get<ShiftActivityDarEntry[]>(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/dar`,
    )
}

export async function getShiftActivityIncidents(shiftId: string): Promise<ShiftActivityIncident[]> {
    return apiClient.get<ShiftActivityIncident[]>(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/incidents`,
    )
}

export async function getShiftActivityPatrols(shiftId: string): Promise<ShiftActivityPatrol[]> {
    return apiClient.get<ShiftActivityPatrol[]>(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/patrols`,
    )
}

export async function getShiftActivityTasks(shiftId: string): Promise<ShiftActivityTask[]> {
    return apiClient.get<ShiftActivityTask[]>(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/tasks`,
    )
}

export type ShiftActivityAttachmentSource = 'dar' | 'incidents'

/** Loads protected DAR / Incident evidence as a browser Blob. */
export async function getShiftActivityAttachmentBlob(
    shiftId: string,
    source: ShiftActivityAttachmentSource,
    attachmentId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/${source}/attachments/${encodeURIComponent(attachmentId)}`,
    )
}

/** Loads protected Task execution photo evidence. */
export async function getShiftActivityTaskAttachmentBlob(
    shiftId: string,
    taskId: string,
    attachmentId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/tasks/${encodeURIComponent(taskId)}/attachments/${encodeURIComponent(attachmentId)}`,
    )
}

/** Loads protected Patrol checkpoint execution photo evidence. */
export async function getShiftActivityPatrolCheckpointAttachmentBlob(
    shiftId: string,
    patrolId: string,
    checkpointId: string,
    attachmentId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/patrols/${encodeURIComponent(patrolId)}/checkpoints/${encodeURIComponent(checkpointId)}/attachments/${encodeURIComponent(attachmentId)}`,
    )
}

/** Downloads the DAR report for one Shift Activity record as PDF. */
export async function getShiftActivityDarReportBlob(
    shiftId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/dar/report.pdf`,
    )
}

/** Downloads all Incident reports for one Shift Activity record as one PDF. */
export async function getShiftActivityIncidentsReportBlob(
    shiftId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/incidents/report.pdf`,
    )
}


/** Downloads the Patrol execution report for one Shift Activity record. */
export async function getShiftActivityPatrolsReportBlob(
    shiftId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/patrols/report.pdf`,
    )
}

/** Downloads the Task execution report for one Shift Activity record. */
export async function getShiftActivityTasksReportBlob(
    shiftId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/tasks/report.pdf`,
    )
}

/** Downloads the complete Shift Activity overview report. */
export async function getShiftActivityOverviewReportBlob(
    shiftId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}/overview/report.pdf`,
    )
}
