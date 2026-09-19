package com.modules.operations.commandcenter

import kotlinx.serialization.Serializable

@Serializable
data class CommandCenterSummaryResponse(
    val activeShifts: Int,
    val criticalExceptions: Int,
    val coverageOpen: Int,
    val pendingOpenShiftRequests: Int,
    val pendingShiftSwaps: Int,
    val complianceRisks: Int,
    val recentIncidents: Int,
)

@Serializable
data class CommandCenterAttentionItemResponse(
    val id: String,
    val type: String,
    val severity: String,
    val title: String,
    val description: String,
    val shiftId: String? = null,
    val employeeId: String? = null,
    val employeeName: String? = null,
    val clientName: String? = null,
    val locationName: String? = null,
    val siteName: String? = null,
    val occurredAt: String? = null,
    val actionPath: String,
)

@Serializable
data class CommandCenterFeedItemResponse(
    val id: String,
    val type: String,
    val title: String,
    val description: String? = null,
    val occurredAt: String,
    val employeeName: String? = null,
    val clientName: String? = null,
    val locationName: String? = null,
    val actionPath: String? = null,
)

@Serializable
data class CommandCenterResponse(
    val generatedAtUtc: String,
    val operationalDate: String,
    val summary: CommandCenterSummaryResponse,
    val attention: List<CommandCenterAttentionItemResponse>,
    val feed: List<CommandCenterFeedItemResponse>,
)
