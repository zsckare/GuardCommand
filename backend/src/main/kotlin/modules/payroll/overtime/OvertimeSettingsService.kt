package com.modules.payroll.overtime

import com.common.NotFoundException
import com.common.ValidationException
import java.math.BigDecimal
import java.util.UUID

class OvertimeSettingsService(
    private val stateRepository:
    UsStateRepository,

    private val settingsRepository:
    OvertimeSettingsRepository,
) {

    suspend fun findAll(
        companyId: UUID,
    ): List<OvertimeStateListItemResponse> {

        val states =
            stateRepository.findAll()

        val configuredSettings =
            settingsRepository
                .findAllByCompany(
                    companyId
                )
                .associateBy {
                    it.stateId
                }

        /*
         * Every state is returned regardless
         * of whether the Company has created
         * an overtime configuration for it.
         */
        return states.map { state ->
            OvertimeStateListItemResponse(
                stateId =
                    state.id.toString(),

                stateCode =
                    state.code,

                stateName =
                    state.name,

                configured =
                    configuredSettings
                        .containsKey(
                            state.id
                        ),
            )
        }
    }

    suspend fun findByStateCode(
        companyId: UUID,
        stateCode: String,
    ): OvertimeSettingsResponse {

        val state =
            findState(
                stateCode
            )

        val settings =
            settingsRepository
                .findByCompanyAndState(
                    companyId =
                        companyId,

                    stateId =
                        state.id,
                )

        return if (settings == null) {
            defaultResponse(
                state
            )
        } else {
            settings.toResponse(
                state =
                    state,

                configured =
                    true,
            )
        }
    }

    suspend fun update(
        companyId: UUID,
        stateCode: String,
        request:
        UpdateOvertimeSettingsRequest,
    ): OvertimeSettingsResponse {

        val state =
            findState(
                stateCode
            )

        val dailyOvertime =
            parseRule(
                name =
                    "dailyOvertime",

                rule =
                    request.dailyOvertime,
            )

        val dailyDoubleOvertime =
            parseRule(
                name =
                    "dailyDoubleOvertime",

                rule =
                    request.dailyDoubleOvertime,
            )

        val weeklyOvertime =
            parseRule(
                name =
                    "weeklyOvertime",

                rule =
                    request.weeklyOvertime,
            )

        val weeklyDoubleOvertime =
            parseRule(
                name =
                    "weeklyDoubleOvertime",

                rule =
                    request.weeklyDoubleOvertime,
            )

        val seventhDayOvertime =
            parseRule(
                name =
                    "seventhDayOvertime",

                rule =
                    request.seventhDayOvertime,
            )

        val seventhDayDoubleOvertime =
            parseRule(
                name =
                    "seventhDayDoubleOvertime",

                rule =
                    request
                        .seventhDayDoubleOvertime,
            )

        /*
         * Double overtime cannot exist without
         * its corresponding overtime rule.
         *
         * When the parent is disabled we
         * normalize the child to disabled
         * instead of persisting an invalid
         * combination.
         */
        val normalizedDailyDoubleActive =
            dailyOvertime.active &&
                    dailyDoubleOvertime.active

        val normalizedWeeklyDoubleActive =
            weeklyOvertime.active &&
                    weeklyDoubleOvertime.active

        val normalizedSeventhDayDoubleActive =
            seventhDayOvertime.active &&
                    seventhDayDoubleOvertime.active

        val settings =
            settingsRepository.upsert(
                companyId =
                    companyId,

                stateId =
                    state.id,

                dailyOvertimeActive =
                    dailyOvertime.active,

                dailyOvertimeMinimumHours =
                    dailyOvertime.minimumHours,

                dailyOvertimeMultiplier =
                    dailyOvertime.multiplier,

                dailyDoubleOvertimeActive =
                    normalizedDailyDoubleActive,

                dailyDoubleOvertimeMinimumHours =
                    dailyDoubleOvertime
                        .minimumHours,

                dailyDoubleOvertimeMultiplier =
                    dailyDoubleOvertime
                        .multiplier,

                weeklyOvertimeActive =
                    weeklyOvertime.active,

                weeklyOvertimeMinimumHours =
                    weeklyOvertime.minimumHours,

                weeklyOvertimeMultiplier =
                    weeklyOvertime.multiplier,

                weeklyDoubleOvertimeActive =
                    normalizedWeeklyDoubleActive,

                weeklyDoubleOvertimeMinimumHours =
                    weeklyDoubleOvertime
                        .minimumHours,

                weeklyDoubleOvertimeMultiplier =
                    weeklyDoubleOvertime
                        .multiplier,

                seventhDayOvertimeActive =
                    seventhDayOvertime.active,

                seventhDayOvertimeMultiplier =
                    seventhDayOvertime.multiplier,

                seventhDayDoubleOvertimeActive =
                    normalizedSeventhDayDoubleActive,

                seventhDayDoubleOvertimeMultiplier =
                    seventhDayDoubleOvertime
                        .multiplier,

                allowPyramidOvertime =
                    request.allowPyramidOvertime,
            )

        return settings.toResponse(
            state =
                state,

            configured =
                true,
        )
    }

    private suspend fun findState(
        stateCode: String,
    ): UsState {

        val normalizedCode =
            stateCode
                .trim()
                .uppercase()

        if (
            normalizedCode.length != 2
        ) {
            throw NotFoundException(
                code =
                    "STATE_NOT_FOUND",

                message =
                    "The requested state does not exist.",
            )
        }

        return stateRepository
            .findByCode(
                normalizedCode
            )
            ?: throw NotFoundException(
                code =
                    "STATE_NOT_FOUND",

                message =
                    "The requested state does not exist.",
            )
    }

    private fun parseRule(
        name: String,
        rule: OvertimeRuleDto,
    ): ParsedOvertimeRule {

        val minimumHours =
            parseDecimal(
                field =
                    "$name.minimumHours",

                value =
                    rule.minimumHours,
            )

        val multiplier =
            parseDecimal(
                field =
                    "$name.multiplier",

                value =
                    rule.multiplier,
            )

        if (
            minimumHours <
            BigDecimal.ZERO
        ) {
            throw ValidationException(
                message =
                    "$name minimum hours must be greater than or equal to zero.",
            )
        }

        if (
            multiplier <=
            BigDecimal.ZERO
        ) {
            throw ValidationException(
                message =
                    "$name multiplier must be greater than zero.",
            )
        }

        return ParsedOvertimeRule(
            active =
                rule.active,

            minimumHours =
                minimumHours,

            multiplier =
                multiplier,
        )
    }

    private fun parseDecimal(
        field: String,
        value: String,
    ): BigDecimal {

        return try {
            BigDecimal(
                value.trim()
            )
        } catch (_: NumberFormatException) {
            throw ValidationException(
                message =
                    "$field must be a valid decimal number.",
            )
        }
    }

    private fun defaultResponse(
        state: UsState,
    ) =
        OvertimeSettingsResponse(
            stateId =
                state.id.toString(),

            stateCode =
                state.code,

            stateName =
                state.name,

            configured =
                false,

            dailyOvertime =
                OvertimeRuleDto(
                    active = false,
                    minimumHours = "8.00",
                    multiplier = "1.500",
                ),

            dailyDoubleOvertime =
                OvertimeRuleDto(
                    active = false,
                    minimumHours = "12.00",
                    multiplier = "2.000",
                ),

            weeklyOvertime =
                OvertimeRuleDto(
                    active = false,
                    minimumHours = "40.00",
                    multiplier = "1.500",
                ),

            weeklyDoubleOvertime =
                OvertimeRuleDto(
                    active = false,
                    minimumHours = "60.00",
                    multiplier = "2.000",
                ),

            seventhDayOvertime =
                OvertimeRuleDto(
                    active = false,
                    minimumHours = "0.00",
                    multiplier = "1.500",
                ),

            seventhDayDoubleOvertime =
                OvertimeRuleDto(
                    active = false,
                    minimumHours = "8.00",
                    multiplier = "2.000",
                ),

            allowPyramidOvertime =
                false,
        )

    private fun OvertimeSettings.toResponse(
        state: UsState,
        configured: Boolean,
    ) =
        OvertimeSettingsResponse(
            stateId =
                state.id.toString(),

            stateCode =
                state.code,

            stateName =
                state.name,

            configured =
                configured,

            dailyOvertime =
                OvertimeRuleDto(
                    active =
                        dailyOvertimeActive,

                    minimumHours =
                        dailyOvertimeMinimumHours
                            .toPlainString(),

                    multiplier =
                        dailyOvertimeMultiplier
                            .toPlainString(),
                ),

            dailyDoubleOvertime =
                OvertimeRuleDto(
                    active =
                        dailyDoubleOvertimeActive,

                    minimumHours =
                        dailyDoubleOvertimeMinimumHours
                            .toPlainString(),

                    multiplier =
                        dailyDoubleOvertimeMultiplier
                            .toPlainString(),
                ),

            weeklyOvertime =
                OvertimeRuleDto(
                    active =
                        weeklyOvertimeActive,

                    minimumHours =
                        weeklyOvertimeMinimumHours
                            .toPlainString(),

                    multiplier =
                        weeklyOvertimeMultiplier
                            .toPlainString(),
                ),

            weeklyDoubleOvertime =
                OvertimeRuleDto(
                    active =
                        weeklyDoubleOvertimeActive,

                    minimumHours =
                        weeklyDoubleOvertimeMinimumHours
                            .toPlainString(),

                    multiplier =
                        weeklyDoubleOvertimeMultiplier
                            .toPlainString(),
                ),

            seventhDayOvertime =
                OvertimeRuleDto(
                    active =
                        seventhDayOvertimeActive,

                    minimumHours =
                        seventhDayOvertimeMinimumHours
                            .toPlainString(),

                    multiplier =
                        seventhDayOvertimeMultiplier
                            .toPlainString(),
                ),

            seventhDayDoubleOvertime =
                OvertimeRuleDto(
                    active =
                        seventhDayDoubleOvertimeActive,

                    minimumHours =
                        seventhDayDoubleOvertimeMinimumHours
                            .toPlainString(),

                    multiplier =
                        seventhDayDoubleOvertimeMultiplier
                            .toPlainString(),
                ),

            allowPyramidOvertime =
                allowPyramidOvertime,
        )
}

private data class ParsedOvertimeRule(
    val active: Boolean,
    val minimumHours: BigDecimal,
    val multiplier: BigDecimal,
)