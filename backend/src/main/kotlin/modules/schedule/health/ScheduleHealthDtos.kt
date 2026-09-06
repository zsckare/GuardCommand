package com.modules.schedule.health

import kotlinx.serialization.Serializable

@Serializable
data class ScheduleHealthIssueResponse(
    val code: String,
    val severity: String,
    val message: String,
    val shiftId: String,
    val employeeId: String? = null,
    val employeeName: String? = null,
    val clientName: String,
    val locationName: String,
    val siteName: String? = null,
    val startLocalDateTime: String,
    val endLocalDateTime: String,
)

@Serializable
data class ScheduleHealthResponse(
    val totalShifts: Int,
    val healthyShifts: Int,
    val blockingShifts: Int,
    val warningShifts: Int,
    val issues: List<ScheduleHealthIssueResponse>,
)
