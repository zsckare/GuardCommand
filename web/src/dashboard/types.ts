/**
 * High-level counters displayed at the top of Overview.
 */
export type DashboardHeadlineSummary = {
    scheduled: number
    onDuty: number
    coverageNeeded: number
    exceptions: number
}

/**
 * Current Live Operations state for the selected operational date.
 */
export type DashboardLiveOperationsSummary = {
    upcoming: number
    clockedIn: number
    onBreak: number
    completed: number
}

/**
 * Operational conditions that require supervisor attention.
 */
export type DashboardAttentionSummary = {
    missingClockIn: number
    missingClockOut: number
    lateClockIn: number
    overdueTasks: number
    missedPatrols: number
}

/**
 * OPEN Coverage workflows for the selected operational date.
 */
export type DashboardCoverageSummary = {
    total: number
    unassigned: number
    callOut: number
    replacementRequired: number
}

/**
 * Task, Patrol and Incident activity for the selected date.
 */
export type DashboardActivitySummary = {
    incidents: number

    tasksTotal: number
    tasksCompleted: number
    tasksPending: number

    patrolsTotal: number
    patrolsCompleted: number
    patrolsInProgress: number
    patrolsMissed: number
}

/**
 * Response returned by GET /api/v1/dashboard/overview.
 */
export type DashboardOverview = {
    date: string
    generatedAtUtc: string
    branchId: string | null

    headline: DashboardHeadlineSummary
    liveOperations: DashboardLiveOperationsSummary
    attention: DashboardAttentionSummary
    coverage: DashboardCoverageSummary
    activity: DashboardActivitySummary
}

export type GetDashboardOverviewRequest = {
    date: string
    branchId?: string | null
}
