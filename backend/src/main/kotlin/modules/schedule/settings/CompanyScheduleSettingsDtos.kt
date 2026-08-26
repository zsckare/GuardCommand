package com.modules.schedule.settings

import kotlinx.serialization.Serializable

@Serializable
data class CompanyScheduleSettingsResponse(
    val id: String,
    val companyId: String,

    val weekStartDay: String,
    val weekStartTime: String,

    val payrollSplitDay: Boolean,
    val billingSplitDay: Boolean,
    val useMilitaryTime: Boolean,
)

@Serializable
data class UpdateCompanyScheduleSettingsRequest(
    val weekStartDay: String,
    val weekStartTime: String,

    val payrollSplitDay: Boolean,
    val billingSplitDay: Boolean,
    val useMilitaryTime: Boolean,
)