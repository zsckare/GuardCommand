package com.modules.mobile.experience

import kotlinx.serialization.Serializable

@Serializable
data class MobileHoursPreviewResponse(
    val from: String,
    val to: String,
    val regularHours: String,
    val overtimeHours: String,
    val doubleTimeHours: String,
    val holidayHours: String,
    val status: String,
)
