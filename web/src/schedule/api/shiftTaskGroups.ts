import {
    apiClient,
} from '../../api/apiClient'

export type ShiftTaskGroupOption = {
    id: string
    name: string
    description:
        string | null
    status:
        'ACTIVE' |
        'ARCHIVED'
    taskCount: number
    assigned: boolean
    recommended: boolean
}

export function getShiftTaskGroups(
    shiftId: string,
): Promise<
    ShiftTaskGroupOption[]
> {
    return apiClient.get<
        ShiftTaskGroupOption[]
    >(
        `/api/v1/schedule/shifts/${shiftId}/task-groups`,
    )
}

export async function assignShiftTaskGroup(
    shiftId: string,
    groupId: string,
): Promise<void> {
    await apiClient.post(
        `/api/v1/schedule/shifts/${shiftId}/task-groups/${groupId}`,
        {},
    )
}

export async function unassignShiftTaskGroup(
    shiftId: string,
    groupId: string,
): Promise<void> {
    await apiClient.delete(
        `/api/v1/schedule/shifts/${shiftId}/task-groups/${groupId}`,
    )
}
