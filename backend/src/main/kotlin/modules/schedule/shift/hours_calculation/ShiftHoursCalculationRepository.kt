package com.modules.schedule.shift.hours_calculation

import com.database.dbQuery
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursBreakInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursHolidayInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursOperationalWeekInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursOvertimeRulesInput
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Data-access boundary for Shift Hours Calculation.
 *
 * Frontera de acceso a datos para Shift Hours Calculation.
 *
 * PostgreSQL resolves timezone-sensitive calendar geometry. This repository
 * immediately normalizes TIMESTAMPTZ/JSON timestamps to Instant.
 *
 * PostgreSQL resuelve la geometría de calendario sensible al timezone. Este
 * repository normaliza inmediatamente TIMESTAMPTZ/JSON a Instant.
 */
class ShiftHoursCalculationRepository {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun findShiftsToCalculate(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID?,
        currentEmployeeId: UUID?,
    ): List<ShiftHoursCalculationInput> =
        dbQuery {
            val jdbcConnection =
                TransactionManager.current().connection.connection as Connection

            jdbcConnection
                .prepareStatement(
                    """
                    SELECT *
                    FROM get_shifts_to_calculate(?, ?, ?, ?)
                    """.trimIndent()
                )
                .use { statement ->
                    statement.setObject(1, companyId)
                    statement.setObject(2, shiftId)
                    statement.setObject(3, previousEmployeeId)
                    statement.setObject(4, currentEmployeeId)

                    statement.executeQuery().use { resultSet ->
                        buildList {
                            while (resultSet.next()) {
                                add(resultSet.toCalculationInput())
                            }
                        }
                    }
                }
        }

    /**
     * Normalizes one database row before it enters the calculation engine.
     *
     * Normaliza una fila de base de datos antes de entrar al motor de cálculo.
     *
     * An IN_PROGRESS Shift has an intentionally open attendance interval. Payroll
     * and Billing must therefore remain projected until the Shift is closed. Any
     * partially populated Payroll/Billing clocks produced by attendance persistence
     * are ignored here together with their derived calendar boundaries.
     *
     * Un Shift IN_PROGRESS tiene intencionalmente un intervalo de asistencia abierto.
     * Payroll y Billing deben permanecer proyectados hasta que el Shift se cierre.
     * Cualquier clock parcial de Payroll/Billing generado por attendance se ignora
     * aquí junto con sus fronteras de calendario derivadas.
     */
    private fun ResultSet.toCalculationInput(): ShiftHoursCalculationInput {
        val lifecycleStatus = getString("lifecycle_status")
        val isInProgress = lifecycleStatus == "IN_PROGRESS"

        return ShiftHoursCalculationInput(
            shiftId = getObject("shift_id", UUID::class.java),
            companyId = getObject("company_id", UUID::class.java),
            branchId = getObject("branch_id", UUID::class.java),
            clientId = getObject("client_id", UUID::class.java),
            locationId = getObject("location_id", UUID::class.java),
            employeeId = getObject("employee_id", UUID::class.java),

            locationTimezone = getString("location_timezone"),
            locationState = getString("location_state"),

            scheduledStartUtc = requireInstant("scheduled_start_utc"),
            scheduledEndUtc = requireInstant("scheduled_end_utc"),
            scheduledDayStartUtc = requireInstant("scheduled_day_start_utc"),
            scheduledDayEndUtc = requireInstant("scheduled_day_end_utc"),
            scheduledDayBoundariesUtc = parseInstantArray(getString("scheduled_day_boundaries_utc")),
            scheduledWeekBoundariesUtc = parseInstantArray(getString("scheduled_week_boundaries_utc")),

            employeeClockInUtc = getInstant("employee_clock_in_utc"),
            employeeClockOutUtc = getInstant("employee_clock_out_utc"),

            /*
             * IN_PROGRESS behaves exactly like a not-yet-worked Shift for Payroll
             * and Billing calculation: both timelines remain PROJECTED from
             * Scheduled geometry until Clock Out closes attendance.
             *
             * IN_PROGRESS se comporta exactamente como un Shift todavía no
             * trabajado para Payroll y Billing: ambos timelines permanecen
             * PROJECTED desde Scheduled hasta que Clock Out cierre attendance.
             */
            payrollClockInUtc =
                if (isInProgress) null else getInstant("payroll_clock_in_utc"),
            payrollClockOutUtc =
                if (isInProgress) null else getInstant("payroll_clock_out_utc"),
            payrollDayStartUtc =
                if (isInProgress) null else getInstant("payroll_day_start_utc"),
            payrollDayEndUtc =
                if (isInProgress) null else getInstant("payroll_day_end_utc"),
            payrollDayBoundariesUtc =
                if (isInProgress) emptyList()
                else parseInstantArray(getString("payroll_day_boundaries_utc")),
            payrollWeekBoundariesUtc =
                if (isInProgress) emptyList()
                else parseInstantArray(getString("payroll_week_boundaries_utc")),

            billingClockInUtc =
                if (isInProgress) null else getInstant("billing_clock_in_utc"),
            billingClockOutUtc =
                if (isInProgress) null else getInstant("billing_clock_out_utc"),
            billingDayStartUtc =
                if (isInProgress) null else getInstant("billing_day_start_utc"),
            billingDayEndUtc =
                if (isInProgress) null else getInstant("billing_day_end_utc"),
            billingDayBoundariesUtc =
                if (isInProgress) emptyList()
                else parseInstantArray(getString("billing_day_boundaries_utc")),
            billingWeekBoundariesUtc =
                if (isInProgress) emptyList()
                else parseInstantArray(getString("billing_week_boundaries_utc")),

            breaks = parseBreaks(getString("breaks")),
            holidays = parseHolidays(getString("holidays")),
            overtimeRules = readOvertimeRules(),

            operationalWeek = ShiftHoursOperationalWeekInput(
                startDay = getString("week_start_day"),
                startDate = getObject("week_start", LocalDate::class.java),
                endDate = getObject("week_end", LocalDate::class.java),
                rangeStartUtc = requireInstant("week_range_start_utc"),
                rangeEndUtc = requireInstant("week_range_end_utc"),
            ),

            payrollSplitDay = getBoolean("payroll_split_day"),
            billingSplitDay = getBoolean("billing_split_day"),
            lifecycleStatus = lifecycleStatus,
            publicationStatus = getString("publication_status"),
            isTargetShift = getBoolean("is_target_shift"),
        )
    }

    private fun ResultSet.readOvertimeRules(): ShiftHoursOvertimeRulesInput? {
        if (getObject("overtime_state_id") == null) return null

        return ShiftHoursOvertimeRulesInput(
            dailyOtActive = getBoolean("daily_ot_active"),
            dailyOtMinHours = getBigDecimal("daily_ot_min_hours"),
            dailyDoubleOtActive = getBoolean("daily_double_ot_active"),
            dailyDoubleOtMinHours = getBigDecimal("daily_double_ot_min_hours"),
            weeklyOtActive = getBoolean("weekly_ot_active"),
            weeklyOtMinHours = getBigDecimal("weekly_ot_min_hours"),
            weeklyDoubleOtActive = getBoolean("weekly_double_ot_active"),
            weeklyDoubleOtMinHours = getBigDecimal("weekly_double_ot_min_hours"),
            seventhDayOtActive = getBoolean("seventh_day_ot_active"),
            seventhDayOtMinHours = getBigDecimal("seventh_day_ot_min_hours"),
            seventhDayDoubleOtActive = getBoolean("seventh_day_double_ot_active"),
            seventhDayDoubleOtMinHours = getBigDecimal("seventh_day_double_ot_min_hours"),
            allowPyramidOt = getBoolean("allow_pyramid_ot"),
        )
    }

    private fun parseBreaks(rawJson: String?): List<ShiftHoursBreakInput> =
        parseJsonArray(rawJson).map { element ->
            val obj = element.jsonObject
            ShiftHoursBreakInput(
                breakId = UUID.fromString(obj.requireString("breakId")),
                breakTypeId = UUID.fromString(obj.requireString("breakTypeId")),
                breakTypeCode = obj.requireString("breakTypeCode"),
                breakTypeName = obj.requireString("breakTypeName"),
                scheduledStartUtc = obj.optionalInstant("scheduledStartUtc"),
                scheduledEndUtc = obj.optionalInstant("scheduledEndUtc"),
                durationMinutes = obj.optionalInt("durationMinutes"),
                employeeClockInUtc = obj.optionalInstant("employeeClockInUtc"),
                employeeClockOutUtc = obj.optionalInstant("employeeClockOutUtc"),
                payrollTreatment = obj.optionalString("payrollTreatment"),
                billingTreatment = obj.optionalString("billingTreatment"),
            )
        }

    private fun parseHolidays(rawJson: String?): List<ShiftHoursHolidayInput> =
        parseJsonArray(rawJson).map { element ->
            val obj = element.jsonObject
            ShiftHoursHolidayInput(
                holidayId = UUID.fromString(obj.requireString("holidayId")),
                name = obj.requireString("name"),
                date = obj.optionalString("date")?.let(LocalDate::parse),
                year = obj.optionalInt("year"),
                active = obj.optionalBoolean("active") ?: true,
                rateType = obj.optionalString("rateType"),
                startUtc = obj.optionalInstant("startUtc"),
                endUtc = obj.optionalInstant("endUtc"),
            )
        }

    private fun parseInstantArray(rawJson: String?): List<Instant> =
        parseJsonArray(rawJson)
            .mapNotNull { element ->
                if (element is JsonNull) null
                else element.jsonPrimitive.contentOrNull?.let(::parseInstant)
            }

    private fun parseInstant(value: String): Instant =
        OffsetDateTime.parse(value).toInstant()

    private fun ResultSet.getInstant(column: String): Instant? =
        getObject(column, OffsetDateTime::class.java)?.toInstant()

    private fun ResultSet.requireInstant(column: String): Instant =
        getInstant(column)
            ?: error("Required TIMESTAMPTZ column '$column' was NULL.")

    private fun parseJsonArray(rawJson: String?): JsonArray {
        if (rawJson.isNullOrBlank()) return JsonArray(emptyList())
        return json.parseToJsonElement(rawJson) as? JsonArray
            ?: error("Expected JSON array for Shift Hours Calculation.")
    }

    private fun JsonObject.requireString(key: String): String =
        optionalString(key)
            ?: error("Missing required JSON property '$key'.")

    private fun JsonObject.optionalString(key: String): String? {
        val element = this[key] ?: return null
        if (element is JsonNull) return null
        return element.jsonPrimitive.contentOrNull
    }

    private fun JsonObject.optionalInt(key: String): Int? {
        val element = this[key] ?: return null
        if (element is JsonNull) return null
        return element.jsonPrimitive.intOrNull
    }

    private fun JsonObject.optionalBoolean(key: String): Boolean? {
        val element = this[key] ?: return null
        if (element is JsonNull) return null
        return element.jsonPrimitive.booleanOrNull
    }

    private fun JsonObject.optionalInstant(key: String): Instant? =
        optionalString(key)?.let(::parseInstant)
}
