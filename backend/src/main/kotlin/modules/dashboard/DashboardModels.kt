package com.modules.dashboard

import kotlinx.serialization.Serializable

/**
 * High-level counters displayed at the top of the Home dashboard.
 */
@Serializable
data class DashboardHeadlineSummary(
    val scheduled: Int,
    val onDuty: Int,
    val coverageNeeded: Int,
    val exceptions: Int,
)

/**
 * Current Live Operations counters for the selected operational date.
 */
@Serializable
data class DashboardLiveOperationsSummary(
    val upcoming: Int,
    val clockedIn: Int,
    val onBreak: Int,
    val completed: Int,
)

/**
 * Operational conditions that currently require supervisor attention.
 */
@Serializable
data class DashboardAttentionSummary(
    val missingClockIn: Int,
    val missingClockOut: Int,
    val lateClockIn: Int,
    val overdueTasks: Int,
    val missedPatrols: Int,
)

/**
 * OPEN Coverage workflows for Shifts overlapping the selected date.
 */
@Serializable
data class DashboardCoverageSummary(
    val total: Int,
    val unassigned: Int,
    val callOut: Int,
    val replacementRequired: Int,
)

/**
 * Operational activity recorded against Shifts on the selected date.
 */
@Serializable
data class DashboardActivitySummary(
    val incidents: Int,
    val tasksTotal: Int,
    val tasksCompleted: Int,
    val tasksPending: Int,
    val patrolsTotal: Int,
    val patrolsCompleted: Int,
    val patrolsInProgress: Int,
    val patrolsMissed: Int,
)

/**
 * Read-only Home / Overview projection.
 *
 * The Dashboard intentionally does not own operational state. Every value is
 * derived from Live Operations and Coverage, which remain the authoritative
 * projections for those domains.
 */
@Serializable
data class DashboardOverviewResponse(
    val date: String,
    val generatedAtUtc: String,
    val branchId: String? = null,
    val headline: DashboardHeadlineSummary,
    val liveOperations: DashboardLiveOperationsSummary,
    val attention: DashboardAttentionSummary,
    val coverage: DashboardCoverageSummary,
    val activity: DashboardActivitySummary,
)
