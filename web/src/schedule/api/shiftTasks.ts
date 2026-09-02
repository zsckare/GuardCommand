import {
    apiClient,
} from '../../api/apiClient'

export type ShiftTaskStatus =
    | 'PENDING'
    | 'COMPLETED'

export type ShiftTask = {
    id: string
    shiftId: string
    sourceTaskCatalogId:
        string | null
    sourceTaskGroupId:
        string | null

    title: string
    instructions:
        string | null

    sortOrder: number

    dueAt:
        string | null

    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean

    status:
        ShiftTaskStatus

    completedAt:
        string | null

    completedByEmployeeId:
        string | null

    completionNote:
        string | null

    completionLatitude:
        number | null

    completionLongitude:
        number | null

    createdAt: string
    updatedAt: string
}

export type ShiftTaskInput = {
    title: string

    instructions?:
        string | null

    sortOrder: number

    dueAt?:
        string | null

    required?: boolean
    requireNote?: boolean
    requirePhoto?: boolean
    requireGps?: boolean
}

/**
 * Administrative Shift Task API.
 *
 * These endpoints manage the checklist assigned to one concrete Shift.
 * Employee completion uses a separate mobile endpoint.
 */
export async function getShiftTasks(
    shiftId: string,
): Promise<ShiftTask[]> {
    return apiClient.get<
        ShiftTask[]
    >(
        `/api/v1/schedule/shifts/${shiftId}/tasks`,
    )
}

export async function createShiftTask(
    shiftId: string,
    input: ShiftTaskInput,
): Promise<ShiftTask> {
    return apiClient.post<
        ShiftTask
    >(
        `/api/v1/schedule/shifts/${shiftId}/tasks`,
        input,
    )
}

export async function updateShiftTask(
    shiftId: string,
    taskId: string,
    input: ShiftTaskInput,
): Promise<ShiftTask> {
    return apiClient.put<
        ShiftTask
    >(
        `/api/v1/schedule/shifts/${shiftId}/tasks/${taskId}`,
        input,
    )
}

export async function deleteShiftTask(
    shiftId: string,
    taskId: string,
): Promise<void> {
    await apiClient.delete(
        `/api/v1/schedule/shifts/${shiftId}/tasks/${taskId}`,
    )
}
