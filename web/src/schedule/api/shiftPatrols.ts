import {
    apiClient,
} from '../../api/apiClient'

export type ShiftPatrolStatus =
    | 'PENDING'
    | 'IN_PROGRESS'
    | 'COMPLETED'

export type ShiftPatrolCheckpointStatus =
    | 'PENDING'
    | 'COMPLETED'
    | 'SKIPPED'

export type ShiftPatrolCheckpoint = {
    id: string
    name: string
    instructions:
        string | null
    sortOrder: number
    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
    status:
        ShiftPatrolCheckpointStatus
    completedAt:
        string | null
    completionNote:
        string | null
    completionLatitude:
        number | null
    completionLongitude:
        number | null
}

export type ShiftPatrol = {
    id: string
    shiftId: string
    sourcePatrolTemplateId: string
    name: string
    description:
        string | null
    scheduledAt:
        string | null
    status:
        ShiftPatrolStatus
    startedAt:
        string | null
    completedAt:
        string | null
    checkpoints:
        ShiftPatrolCheckpoint[]
    assignedAt: string
}

export type ShiftPatrolOption = {
    templateId: string
    name: string
    description:
        string | null
    templateStatus:
        'ACTIVE' |
        'ARCHIVED'
    checkpointCount: number
    recommended: boolean
    assigned: boolean
    assignedPatrol:
        ShiftPatrol | null
}

export type AssignShiftPatrolInput = {
    scheduledAt?:
        string | null
}

/**
 * Administrative Shift Patrol API.
 *
 * The backend returns Template options and, when assigned, the immutable
 * operational snapshot created for this concrete Shift.
 */
export function getShiftPatrols(
    shiftId: string,
): Promise<ShiftPatrolOption[]> {
    return apiClient.get<
        ShiftPatrolOption[]
    >(
        `/api/v1/schedule/shifts/${shiftId}/patrols`,
    )
}

export function assignShiftPatrol(
    shiftId: string,
    templateId: string,
    input:
        AssignShiftPatrolInput,
): Promise<ShiftPatrol> {
    return apiClient.post<
        ShiftPatrol
    >(
        `/api/v1/schedule/shifts/${shiftId}/patrols/${templateId}`,
        input,
    )
}

export async function unassignShiftPatrol(
    shiftId: string,
    shiftPatrolId: string,
): Promise<void> {
    await apiClient.delete(
        `/api/v1/schedule/shifts/${shiftId}/patrols/${shiftPatrolId}`,
    )
}
