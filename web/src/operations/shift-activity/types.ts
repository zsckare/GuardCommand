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
