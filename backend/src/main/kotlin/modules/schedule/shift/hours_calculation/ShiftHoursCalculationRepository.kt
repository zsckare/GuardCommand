package com.modules.schedule.shift.hours_calculation

import com.database.dbQuery
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Data-access layer for Shift Hours Calculation.
 *
 * The repository retrieves raw calculation inputs only. It intentionally
 * contains no Payroll, Billing, Break, OT, Holiday, or rounding rules.
 */
class ShiftHoursCalculationRepository {

    private val json =
        Json {
            ignoreUnknownKeys = true
        }

    suspend fun findShiftsToCalculate(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID?,
        currentEmployeeId: UUID?,
    ): List<ShiftHoursCalculationInput> =
        dbQuery {
            val jdbcConnection =
                TransactionManager
                    .current()
                    .connection
                    .connection as Connection

            jdbcConnection
                .prepareStatement(
                    """
                    SELECT *
                    FROM get_shifts_to_calculate(?, ?, ?, ?)
                    """.trimIndent()
                )
                .use { statement ->
                    statement.setObject(
                        1,
                        companyId,
                    )
                    statement.setObject(
                        2,
                        shiftId,
                    )
                    statement.setObject(
                        3,
                        previousEmployeeId,
                    )
                    statement.setObject(
                        4,
                        currentEmployeeId,
                    )

                    statement
                        .executeQuery()
                        .use { resultSet ->
                            buildList {
                                while (
                                    resultSet.next()
                                ) {
                                    add(
                                        resultSet
                                            .toShiftHoursCalculationInput()
                                    )
                                }
                            }
                        }
                }
        }

    private fun ResultSet
            .toShiftHoursCalculationInput():
            ShiftHoursCalculationInput {

        val overtimeRules =
            if (
                getObject(
                    "overtime_state_id"
                ) == null
            ) {
                null
            } else {
                ShiftHoursOvertimeRulesInput(
                    dailyOtActive =
                        getBoolean(
                            "daily_ot_active"
                        ),
                    dailyOtMinHours =
                        getBigDecimal(
                            "daily_ot_min_hours"
                        ),
                    dailyOtMultiplier =
                        getBigDecimal(
                            "daily_ot_multiplier"
                        ),

                    dailyDoubleOtActive =
                        getBoolean(
                            "daily_double_ot_active"
                        ),
                    dailyDoubleOtMinHours =
                        getBigDecimal(
                            "daily_double_ot_min_hours"
                        ),
                    dailyDoubleOtMultiplier =
                        getBigDecimal(
                            "daily_double_ot_multiplier"
                        ),

                    weeklyOtActive =
                        getBoolean(
                            "weekly_ot_active"
                        ),
                    weeklyOtMinHours =
                        getBigDecimal(
                            "weekly_ot_min_hours"
                        ),
                    weeklyOtMultiplier =
                        getBigDecimal(
                            "weekly_ot_multiplier"
                        ),

                    weeklyDoubleOtActive =
                        getBoolean(
                            "weekly_double_ot_active"
                        ),
                    weeklyDoubleOtMinHours =
                        getBigDecimal(
                            "weekly_double_ot_min_hours"
                        ),
                    weeklyDoubleOtMultiplier =
                        getBigDecimal(
                            "weekly_double_ot_multiplier"
                        ),

                    seventhDayOtActive =
                        getBoolean(
                            "seventh_day_ot_active"
                        ),
                    seventhDayOtMinHours =
                        getBigDecimal(
                            "seventh_day_ot_min_hours"
                        ),
                    seventhDayOtMultiplier =
                        getBigDecimal(
                            "seventh_day_ot_multiplier"
                        ),

                    seventhDayDoubleOtActive =
                        getBoolean(
                            "seventh_day_double_ot_active"
                        ),
                    seventhDayDoubleOtMinHours =
                        getBigDecimal(
                            "seventh_day_double_ot_min_hours"
                        ),
                    seventhDayDoubleOtMultiplier =
                        getBigDecimal(
                            "seventh_day_double_ot_multiplier"
                        ),

                    allowPyramidOvertime =
                        getBoolean(
                            "allow_pyramid_ot"
                        ),
                )
            }

        return ShiftHoursCalculationInput(
            shiftId =
                getObject(
                    "shift_id",
                    UUID::class.java,
                ),
            companyId =
                getObject(
                    "company_id",
                    UUID::class.java,
                ),
            branchId =
                getObject(
                    "branch_id",
                    UUID::class.java,
                ),
            clientId =
                getObject(
                    "client_id",
                    UUID::class.java,
                ),
            locationId =
                getObject(
                    "location_id",
                    UUID::class.java,
                ),
            employeeId =
                getObject(
                    "employee_id",
                    UUID::class.java,
                ),

            employeePayType =
                getString(
                    "employee_pay_type"
                ),
            employeeSalaryAmount =
                getBigDecimal(
                    "employee_salary_amount"
                ),
            employeePayFrequency =
                getString(
                    "employee_pay_frequency"
                ),
            employeeHourlyRate =
                getBigDecimal(
                    "employee_hourly_rate"
                ),

            locationTimezone =
                getString(
                    "location_timezone"
                ),
            locationState =
                getString(
                    "location_state"
                ),
            locationPayRate =
                getBigDecimal(
                    "pay_rate"
                ),
            locationBillRate =
                getBigDecimal(
                    "bill_rate"
                ),

            contractId =
                getObject(
                    "contract_id",
                    UUID::class.java,
                ),
            contractVersionId =
                getObject(
                    "contract_version_id",
                    UUID::class.java,
                ),
            contractVersionNumber =
                getNullableInt(
                    "contract_version_number"
                ),
            contractVersionStatus =
                getString(
                    "contract_version_status"
                ),
            contractEffectiveDate =
                getObject(
                    "contract_effective_date",
                    LocalDate::class.java,
                ),
            contractOvertimeMultiplier =
                getBigDecimal(
                    "overtime_multiplier"
                ),
            contractDoubleTimeMultiplier =
                getBigDecimal(
                    "double_time_multiplier"
                ),

            holidays =
                parseHolidays(
                    getString(
                        "holidays"
                    )
                ),

            overtimeStateId =
                getObject(
                    "overtime_state_id",
                    UUID::class.java,
                ),
            overtimeStateCode =
                getString(
                    "overtime_state_code"
                ),
            overtimeStateName =
                getString(
                    "overtime_state_name"
                ),
            overtimeRules =
                overtimeRules,

            scheduledStartLocal =
                getObject(
                    "scheduled_start_local",
                    LocalDateTime::class.java,
                ),
            scheduledEndLocal =
                getObject(
                    "scheduled_end_local",
                    LocalDateTime::class.java,
                ),

            employeeClockInUtc =
                getOffsetDateTimeInstant(
                    "employee_clock_in_utc"
                ),
            employeeClockOutUtc =
                getOffsetDateTimeInstant(
                    "employee_clock_out_utc"
                ),

            payrollClockInUtc =
                getOffsetDateTimeInstant(
                    "payroll_clock_in_utc"
                ),
            payrollClockOutUtc =
                getOffsetDateTimeInstant(
                    "payroll_clock_out_utc"
                ),

            billingClockInUtc =
                getOffsetDateTimeInstant(
                    "billing_clock_in_utc"
                ),
            billingClockOutUtc =
                getOffsetDateTimeInstant(
                    "billing_clock_out_utc"
                ),

            billableOt =
                getBoolean(
                    "billable_ot"
                ),
            billableOnly =
                getBoolean(
                    "billable_only"
                ),

            breaks =
                parseBreaks(
                    getString(
                        "breaks"
                    )
                ),

            lifecycleStatus =
                getString(
                    "lifecycle_status"
                ),
            publicationStatus =
                getString(
                    "publication_status"
                ),

            weekStartDay =
                getString(
                    "week_start_day"
                ),
            weekStartTime =
                getObject(
                    "week_start_time",
                    LocalTime::class.java,
                ),
            weekStart =
                getObject(
                    "week_start",
                    LocalDate::class.java,
                ),
            weekEnd =
                getObject(
                    "week_end",
                    LocalDate::class.java,
                ),
            weekRangeStart =
                getObject(
                    "week_range_start",
                    LocalDateTime::class.java,
                ),
            weekRangeEnd =
                getObject(
                    "week_range_end",
                    LocalDateTime::class.java,
                ),

            payrollSplitDay =
                getBoolean(
                    "payroll_split_day"
                ),
            billingSplitDay =
                getBoolean(
                    "billing_split_day"
                ),

            isTargetShift =
                getBoolean(
                    "is_target_shift"
                ),
        )
    }

    private fun ResultSet.getNullableInt(
        column: String,
    ): Int? {
        val value =
            getInt(
                column
            )

        return if (
            wasNull()
        ) {
            null
        } else {
            value
        }
    }

    private fun ResultSet.getOffsetDateTimeInstant(
        column: String,
    ) =
        getObject(
            column,
            OffsetDateTime::class.java,
        )
            ?.toInstant()

    private fun parseHolidays(
        rawJson: String?,
    ): List<ShiftHoursHolidayInput> {

        val array =
            parseArray(
                rawJson
            )

        return array.map { element ->
            val obj =
                element.jsonObject

            ShiftHoursHolidayInput(
                holidayId =
                    UUID.fromString(
                        obj.requireString(
                            "holidayId"
                        )
                    ),
                name =
                    obj.requireString(
                        "name"
                    ),
                date =
                    LocalDate.parse(
                        obj.requireString(
                            "date"
                        )
                    ),
                year =
                    obj.requireInt(
                        "year"
                    ),
                active =
                    obj.requireBoolean(
                        "active"
                    ),
                rateType =
                    obj.requireString(
                        "rateType"
                    ),
            )
        }
    }

    private fun parseBreaks(
        rawJson: String?,
    ): List<ShiftHoursBreakInput> {

        val array =
            parseArray(
                rawJson
            )

        return array.map { element ->
            val obj =
                element.jsonObject

            ShiftHoursBreakInput(
                breakId =
                    UUID.fromString(
                        obj.requireString(
                            "breakId"
                        )
                    ),
                breakTypeId =
                    UUID.fromString(
                        obj.requireString(
                            "breakTypeId"
                        )
                    ),
                breakTypeCode =
                    obj.optionalString(
                        "breakTypeCode"
                    ),
                breakTypeName =
                    obj.optionalString(
                        "breakTypeName"
                    ),
                scheduledStartLocal =
                    obj
                        .optionalString(
                            "scheduledStartLocal"
                        )
                        ?.let(
                            LocalDateTime::parse
                        ),
                scheduledEndLocal =
                    obj
                        .optionalString(
                            "scheduledEndLocal"
                        )
                        ?.let(
                            LocalDateTime::parse
                        ),
                durationMinutes =
                    obj.requireInt(
                        "durationMinutes"
                    ),
                employeeClockInUtc =
                    obj
                        .optionalString(
                            "employeeClockInUtc"
                        )
                        ?.let {
                            OffsetDateTime
                                .parse(
                                    it
                                )
                                .toInstant()
                        },
                employeeClockOutUtc =
                    obj
                        .optionalString(
                            "employeeClockOutUtc"
                        )
                        ?.let {
                            OffsetDateTime
                                .parse(
                                    it
                                )
                                .toInstant()
                        },
                payrollTreatment =
                    obj.requireString(
                        "payrollTreatment"
                    ),
                billingTreatment =
                    obj.requireString(
                        "billingTreatment"
                    ),
            )
        }
    }

    private fun parseArray(
        rawJson: String?,
    ): JsonArray {

        if (
            rawJson.isNullOrBlank()
        ) {
            return JsonArray(
                emptyList()
            )
        }

        val element =
            json.parseToJsonElement(
                rawJson
            )

        return element as? JsonArray
            ?: error(
                "Expected JSON array but received '$rawJson'."
            )
    }

    private fun JsonObject.requireString(
        key: String,
    ): String =
        optionalString(
            key
        )
            ?: error(
                "Missing required JSON property '$key'."
            )

    private fun JsonObject.optionalString(
        key: String,
    ): String? {

        val element =
            this[key]
                ?: return null

        if (
            element is JsonNull
        ) {
            return null
        }

        return element
            .jsonPrimitive
            .contentOrNull
    }

    private fun JsonObject.requireInt(
        key: String,
    ): Int =
        this[key]
            ?.jsonPrimitive
            ?.intOrNull
            ?: error(
                "Missing or invalid integer JSON property '$key'."
            )

    private fun JsonObject.requireBoolean(
        key: String,
    ): Boolean =
        this[key]
            ?.jsonPrimitive
            ?.booleanOrNull
            ?: error(
                "Missing or invalid boolean JSON property '$key'."
            )
}
