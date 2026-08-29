import {
    apiClient,
} from '../../api/apiClient'

export type ClientTaskGroupStatus =
    | 'ACTIVE'
    | 'ARCHIVED'

export type ClientTaskGroupItem = {
    taskId: string
    taskName: string
    taskInstructions:
        string | null
    sortOrder: number
    dueOffsetMinutes:
        number | null
    required: boolean
}

export type ClientTaskGroupAssignment = {
    locationId: string
    locationName: string
    siteId:
        string | null
    siteName:
        string | null
}

export type ClientTaskGroup = {
    id: string
    clientId: string
    name: string
    description:
        string | null
    status:
        ClientTaskGroupStatus
    items:
        ClientTaskGroupItem[]
    assignments:
        ClientTaskGroupAssignment[]
    createdAt: string
    updatedAt: string
}

export type ClientTaskGroupItemInput = {
    taskId: string
    sortOrder: number
    dueOffsetMinutes?:
        number | null
    required: boolean
}

export type ClientTaskGroupAssignmentInput = {
    locationId: string
    siteId?:
        string | null
}

export type CreateClientTaskGroupInput = {
    name: string
    description?:
        string | null
    items:
        ClientTaskGroupItemInput[]
    assignments:
        ClientTaskGroupAssignmentInput[]
}

export type UpdateClientTaskGroupInput =
    CreateClientTaskGroupInput & {
        status:
            ClientTaskGroupStatus
    }

export function getClientTaskGroups(
    clientId: string,
): Promise<
    ClientTaskGroup[]
> {
    return apiClient.get<
        ClientTaskGroup[]
    >(
        `/api/v1/clients/${clientId}/task-groups`,
    )
}

export function createClientTaskGroup(
    clientId: string,
    input:
        CreateClientTaskGroupInput,
): Promise<ClientTaskGroup> {
    return apiClient.post<
        ClientTaskGroup
    >(
        `/api/v1/clients/${clientId}/task-groups`,
        input,
    )
}

export function updateClientTaskGroup(
    clientId: string,
    groupId: string,
    input:
        UpdateClientTaskGroupInput,
): Promise<ClientTaskGroup> {
    return apiClient.put<
        ClientTaskGroup
    >(
        `/api/v1/clients/${clientId}/task-groups/${groupId}`,
        input,
    )
}
