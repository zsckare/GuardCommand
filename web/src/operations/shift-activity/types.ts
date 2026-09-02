export type ShiftActivityLifecycleStatus =
    | 'ACTIVE'
    | 'IN_PROGRESS'
    | 'COMPLETED'
    | 'CANCELLED'

export type ShiftActivityItem = {
    shiftId: string
    branchId: string
    clientId: string
    clientName: string
    locationId: string
    locationName: string
    siteId: string | null
    siteName: string | null
    employeeId: string | null
    employeeNumber: string | null
    employeeName: string | null
    startLocalDateTime: string
    endLocalDateTime: string
    employeeClockInUtc: string | null
    employeeClockOutUtc: string | null
    lifecycleStatus: ShiftActivityLifecycleStatus
    taskCompletedCount: number
    taskTotalCount: number
    requiredTaskIncompleteCount: number
    patrolCompletedCount: number
    patrolTotalCount: number
    darCount: number
    incidentCount: number
    highestIncidentSeverity: string | null
    needsAttention: boolean
}

export type ShiftActivityPage = {
    items: ShiftActivityItem[]
    page: number
    pageSize: number
    total: number
    totalPages: number
}

export type ShiftActivityFilters = {
    from: string
    to: string
    branchId?: string
    clientId?: string
    locationId?: string
    siteId?: string
    employeeId?: string
    status?: ShiftActivityLifecycleStatus
    page: number
    pageSize: number
}

export type ShiftActivityIncidentSeverity =
    | 'LOW'
    | 'MEDIUM'
    | 'HIGH'
    | 'CRITICAL'

export type ShiftActivityAttendance = {
    scheduledStartLocalDateTime: string
    scheduledEndLocalDateTime: string
    actualClockInUtc: string | null
    actualClockOutUtc: string | null
    scheduledMinutes: number
    onSiteMinutes: number | null
    breakMinutes: number
    workedMinutes: number | null
}

export type ShiftActivityPostOrderAcknowledgement = {
    postOrderId: string
    postOrderTitle: string
    versionId: string
    versionNumber: number
    acknowledgedAtUtc: string
}

export type ShiftActivityTimelineType =
    | 'CLOCK_IN'
    | 'BREAK_IN'
    | 'BREAK_OUT'
    | 'POST_ORDER_ACKNOWLEDGED'
    | 'TASK_COMPLETED'
    | 'PATROL_STARTED'
    | 'PATROL_CHECKPOINT_COMPLETED'
    | 'PATROL_COMPLETED'
    | 'DAR_ENTRY'
    | 'INCIDENT_OCCURRED'
    | 'INCIDENT_SUBMITTED'
    | 'CLOCK_OUT'

export type ShiftActivityTimelineItem = {
    type: ShiftActivityTimelineType
    occurredAtUtc: string
    title: string
    description: string | null
    entityId: string | null
}

export type ShiftActivityDetail = {
    shiftId: string
    branchId: string
    clientId: string
    clientName: string
    locationId: string
    locationName: string
    siteId: string | null
    siteName: string | null
    employeeId: string | null
    employeeNumber: string | null
    employeeName: string | null
    lifecycleStatus: ShiftActivityLifecycleStatus
    needsAttention: boolean
    attendance: ShiftActivityAttendance
    taskCompletedCount: number
    taskTotalCount: number
    requiredTaskIncompleteCount: number
    patrolCompletedCount: number
    patrolTotalCount: number
    darCount: number
    incidentCount: number
    highestIncidentSeverity: ShiftActivityIncidentSeverity | null
    postOrderAcknowledgements: ShiftActivityPostOrderAcknowledgement[]
    timeline: ShiftActivityTimelineItem[]
}


export type ShiftActivityDarAttachment = {
    id: string
    attachmentType: string
    originalFileName: string
    mimeType: string
    fileSizeBytes: number
    createdAtUtc: string
}

export type ShiftActivityDarEntry = {
    id: string
    activityType: string
    priority: string
    occurredAtUtc: string
    notes: string
    createdAtUtc: string
    updatedAtUtc: string
    attachments: ShiftActivityDarAttachment[]
}


export type ShiftActivityIncidentAttachment = {
    id: string
    attachmentType: string
    originalFileName: string
    mimeType: string
    fileSizeBytes: number
    createdAtUtc: string
}

export type ShiftActivityIncident = {
    id: string
    incidentType: string
    severity: ShiftActivityIncidentSeverity
    status: string
    occurredAtUtc: string
    locationDetails: string | null
    personsInvolved: string | null
    description: string
    actionTaken: string | null
    submittedAtUtc: string | null
    attachments: ShiftActivityIncidentAttachment[]
}

export type ShiftActivityExecutionAttachment = {
    id: string
    originalFileName: string
    mimeType: string
    fileSizeBytes: number
    createdByEmployeeId: string
    createdAtUtc: string
}

export type ShiftActivityPatrolCheckpoint = {
    id: string
    name: string
    instructions: string | null
    sortOrder: number
    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
    status: string
    completedAtUtc: string | null
    completionNote: string | null
    completionLatitude: number | null
    completionLongitude: number | null
    attachments: ShiftActivityExecutionAttachment[]
}

export type ShiftActivityPatrol = {
    id: string
    name: string
    description: string | null
    scheduledAtUtc: string | null
    status: string
    startedAtUtc: string | null
    completedAtUtc: string | null
    assignedAtUtc: string
    checkpoints: ShiftActivityPatrolCheckpoint[]
}

export type ShiftActivityTask = {
    id: string
    title: string
    instructions: string | null
    sortOrder: number
    dueAtUtc: string | null
    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
    status: string
    completedAtUtc: string | null
    completedByEmployeeId: string | null
    completionNote: string | null
    completionLatitude: number | null
    completionLongitude: number | null
    attachments: ShiftActivityExecutionAttachment[]
}
