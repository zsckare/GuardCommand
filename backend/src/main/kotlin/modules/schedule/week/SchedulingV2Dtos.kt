package com.modules.schedule.week

import kotlinx.serialization.Serializable

@Serializable
data class SchedulePreflightRequest(val branchId: String, val localDateTime: String)

@Serializable
data class SchedulePreflightIssue(
    val shiftId: String,
    val severity: String,
    val code: String,
    val message: String,
)

@Serializable
data class SchedulePreflightResponse(
    val branchId: String,
    val weekStart: String,
    val rangeStart: String,
    val rangeEnd: String,
    val totalShifts: Int,
    val draftShifts: Int,
    val blockingIssues: Int,
    val warnings: Int,
    val readyToPublish: Boolean,
    val issues: List<SchedulePreflightIssue>,
)

@Serializable
data class CopyScheduleWeekRequest(
    val branchId: String,
    val sourceLocalDateTime: String,
    val destinationLocalDateTime: String,
)

@Serializable
data class CopyScheduleWeekResponse(
    val sourceWeekStart: String,
    val destinationWeekStart: String,
    val sourceShifts: Int,
    val copiedShifts: Int,
    val assignmentsPreserved: Int,
    val assignmentsRemoved: Int,
    val warnings: List<String>,
)
