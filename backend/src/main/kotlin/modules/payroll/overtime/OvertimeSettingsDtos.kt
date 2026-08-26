package com.modules.payroll.overtime

import kotlinx.serialization.Serializable

@Serializable
data class OvertimeStateListItemResponse(
    val stateId: String,
    val stateCode: String,
    val stateName: String,
    val configured: Boolean,
)

@Serializable
data class OvertimeRuleDto(
    val active: Boolean,
    val minimumHours: String,
    val multiplier: String,
)

@Serializable
data class OvertimeSettingsResponse(
    val stateId: String,
    val stateCode: String,
    val stateName: String,
    val configured: Boolean,

    val dailyOvertime: OvertimeRuleDto,
    val dailyDoubleOvertime: OvertimeRuleDto,

    val weeklyOvertime: OvertimeRuleDto,
    val weeklyDoubleOvertime: OvertimeRuleDto,

    val seventhDayOvertime: OvertimeRuleDto,
    val seventhDayDoubleOvertime: OvertimeRuleDto,

    val allowPyramidOvertime: Boolean,
)

@Serializable
data class UpdateOvertimeSettingsRequest(
    val dailyOvertime: OvertimeRuleDto,
    val dailyDoubleOvertime: OvertimeRuleDto,

    val weeklyOvertime: OvertimeRuleDto,
    val weeklyDoubleOvertime: OvertimeRuleDto,

    val seventhDayOvertime: OvertimeRuleDto,
    val seventhDayDoubleOvertime: OvertimeRuleDto,

    val allowPyramidOvertime: Boolean,
)