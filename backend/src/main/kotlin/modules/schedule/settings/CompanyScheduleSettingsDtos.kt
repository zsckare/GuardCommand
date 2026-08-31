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

    /*
     * Number of minutes after the scheduled start time
     * during which a Clock In is still considered on time.
     */
    val clockInGraceMinutes: Int,

    /*
     * Number of minutes after the scheduled end time
     * before a missing Clock Out is reported.
     */
    val clockOutGraceMinutes: Int,
)

@Serializable
data class UpdateCompanyScheduleSettingsRequest(
    val weekStartDay: String,
    val weekStartTime: String,

    val payrollSplitDay: Boolean,
    val billingSplitDay: Boolean,
    val useMilitaryTime: Boolean,

    val clockInGraceMinutes: Int,
    val clockOutGraceMinutes: Int,
)