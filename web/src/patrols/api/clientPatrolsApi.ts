import { apiClient } from '../../api/apiClient'

export type ClientPatrolTemplateStatus = 'ACTIVE' | 'ARCHIVED'

export type ClientPatrolCheckpoint = {
    id: string
    name: string
    instructions: string | null
    sortOrder: number
    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
}

export type ClientPatrolAssignment = {
    locationId: string
    locationName: string
    siteId: string | null
    siteName: string | null
}

export type ClientPatrolTemplate = {
    id: string
    clientId: string
    name: string
    description: string | null
    status: ClientPatrolTemplateStatus
    checkpoints: ClientPatrolCheckpoint[]
    assignments: ClientPatrolAssignment[]
    createdAt: string
    updatedAt: string
}

export type ClientPatrolCheckpointInput = {
    name: string
    instructions?: string | null
    sortOrder: number
    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
}

export type ClientPatrolAssignmentInput = {
    locationId: string
    siteId?: string | null
}

export type CreateClientPatrolTemplateInput = {
    name: string
    description?: string | null
    checkpoints: ClientPatrolCheckpointInput[]
    assignments: ClientPatrolAssignmentInput[]
}

export type UpdateClientPatrolTemplateInput =
    CreateClientPatrolTemplateInput & {
        status: ClientPatrolTemplateStatus
    }

export function getClientPatrolTemplates(clientId: string): Promise<ClientPatrolTemplate[]> {
    return apiClient.get<ClientPatrolTemplate[]>(
        `/api/v1/clients/${clientId}/patrol-templates`,
    )
}

export function createClientPatrolTemplate(
    clientId: string,
    input: CreateClientPatrolTemplateInput,
): Promise<ClientPatrolTemplate> {
    return apiClient.post<ClientPatrolTemplate>(
        `/api/v1/clients/${clientId}/patrol-templates`,
        input,
    )
}

export function updateClientPatrolTemplate(
    clientId: string,
    templateId: string,
    input: UpdateClientPatrolTemplateInput,
): Promise<ClientPatrolTemplate> {
    return apiClient.put<ClientPatrolTemplate>(
        `/api/v1/clients/${clientId}/patrol-templates/${templateId}`,
        input,
    )
}
