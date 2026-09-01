package com.modules.schedule.shift.hours_calculation

import com.database.dbQuery
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursBreakInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursOperationalWeekInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursOvertimeRulesInput
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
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
 * Repository responsible only for retrieving the raw data required by
 * the Shift Hours Calculation engine.
 *
 * Repository encargado únicamente de obtener los datos crudos necesarios
 * para el motor de Shift Hours Calculation.
 *
 * This repository does not calculate:
 *
 * Este repository no calcula:
 *
 * - Regular hours
 * - Daily Overtime
 * - Double Overtime
 * - Weekly Overtime
 * - Seventh Day
 * - Break deductions
 *
 * PostgreSQL resolves timezone-sensitive calendar boundaries and returns
 * them as UTC TIMESTAMPTZ values.
 *
 * PostgreSQL resuelve las fronteras de calendario sensibles al timezone y
 * las devuelve como valores UTC TIMESTAMPTZ.
 *
 * Kotlin normalizes every TIMESTAMPTZ value to Instant.
 *
 * Kotlin normaliza todos los valores TIMESTAMPTZ a Instant.
 */
class ShiftHoursCalculationRepository {

    private val json =
        Json {
            ignoreUnknownKeys = true
        }

    /**
     * Loads the target Shift and every related Shift that may affect
     * accumulated hours inside the operational week.
     *
     * Carga el Shift objetivo y todos los Shifts relacionados que pueden
     * afectar las horas acumuladas dentro de la semana operacional.
     */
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
                    FROM get_shifts_to_calculate(
                        ?,
                        ?,
                        ?,
                        ?
                    )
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
                                            .toCalculationInput()
                                    )
                                }
                            }
                        }
                }
        }

    /**
     * Converts one PostgreSQL row into the clean calculation input
     * consumed by the Kotlin engine.
     *
     * Convierte una fila de PostgreSQL al input limpio de cálculo
     * consumido por el motor Kotlin.
     */
    private fun ResultSet.toCalculationInput():
            ShiftHoursCalculationInput {

        return ShiftHoursCalculationInput(

            /*
             * ------------------------------------------------
             * Identity
             * ------------------------------------------------
             *
             * Identidad.
             * ------------------------------------------------
             */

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

            /*
             * ------------------------------------------------
             * Location
             * ------------------------------------------------
             *
             * Location.
             * ------------------------------------------------
             */

            locationTimezone =
                getString(
                    "location_timezone"
                ),

            locationState =
                getString(
                    "location_state"
                ),

            /*
             * ------------------------------------------------
             * Scheduled timeline
             * ------------------------------------------------
             *
             * Timeline Scheduled.
             * ------------------------------------------------
             *
             * PostgreSQL already converted the local Scheduled values
             * into absolute UTC timestamps.
             *
             * PostgreSQL ya convirtió los valores Scheduled locales a
             * timestamps UTC absolutos.
             */

            scheduledStartUtc =
                requireInstant(
                    "scheduled_start_utc"
                ),

            scheduledEndUtc =
                requireInstant(
                    "scheduled_end_utc"
                ),

            scheduledDayStartUtc =
                requireInstant(
                    "scheduled_day_start_utc"
                ),

            scheduledDayEndUtc =
                requireInstant(
                    "scheduled_day_end_utc"
                ),

            scheduledDayBoundariesUtc =
                parseInstantArray(
                    getString(
                        "scheduled_day_boundaries_utc"
                    )
                ),

            /*
             * ------------------------------------------------
             * Attendance timeline
             * ------------------------------------------------
             *
             * Timeline de Attendance.
             * ------------------------------------------------
             */

            employeeClockInUtc =
                getInstant(
                    "employee_clock_in_utc"
                ),

            employeeClockOutUtc =
                getInstant(
                    "employee_clock_out_utc"
                ),

            /*
             * ------------------------------------------------
             * Payroll timeline
             * ------------------------------------------------
             *
             * Timeline de Payroll.
             * ------------------------------------------------
             */

            payrollClockInUtc =
                getInstant(
                    "payroll_clock_in_utc"
                ),

            payrollClockOutUtc =
                getInstant(
                    "payroll_clock_out_utc"
                ),

            payrollDayStartUtc =
                getInstant(
                    "payroll_day_start_utc"
                ),

            payrollDayEndUtc =
                getInstant(
                    "payroll_day_end_utc"
                ),

            payrollDayBoundariesUtc =
                parseInstantArray(
                    getString(
                        "payroll_day_boundaries_utc"
                    )
                ),

            /*
             * ------------------------------------------------
             * Billing timeline
             * ------------------------------------------------
             *
             * Timeline de Billing.
             * ------------------------------------------------
             *
             * Billing is intentionally independent from both Scheduled
             * and Payroll.
             *
             * Billing es intencionalmente independiente tanto de
             * Scheduled como de Payroll.
             */

            billingClockInUtc =
                getInstant(
                    "billing_clock_in_utc"
                ),

            billingClockOutUtc =
                getInstant(
                    "billing_clock_out_utc"
                ),

            billingDayStartUtc =
                getInstant(
                    "billing_day_start_utc"
                ),

            billingDayEndUtc =
                getInstant(
                    "billing_day_end_utc"
                ),

            billingDayBoundariesUtc =
                parseInstantArray(
                    getString(
                        "billing_day_boundaries_utc"
                    )
                ),

            /*
             * ------------------------------------------------
             * Breaks
             * ------------------------------------------------
             *
             * Breaks.
             * ------------------------------------------------
             */

            breaks =
                parseBreaks(
                    getString(
                        "breaks"
                    )
                ),

            /*
             * ------------------------------------------------
             * Overtime rules
             * ------------------------------------------------
             *
             * Reglas de Overtime.
             * ------------------------------------------------
             */

            overtimeRules =
                readOvertimeRules(),

            /*
             * ------------------------------------------------
             * Operational week
             * ------------------------------------------------
             *
             * Semana operacional.
             * ------------------------------------------------
             *
             * PostgreSQL resolves the operational-week boundaries.
             * Kotlin consumes only the resulting UTC Instants.
             *
             * PostgreSQL resuelve las fronteras de la semana operacional.
             * Kotlin consume únicamente los Instants UTC resultantes.
             */

            operationalWeek =
                ShiftHoursOperationalWeekInput(

                    startDay =
                        getString(
                            "week_start_day"
                        ),

                    startDate =
                        getObject(
                            "week_start",
                            LocalDate::class.java,
                        ),

                    endDate =
                        getObject(
                            "week_end",
                            LocalDate::class.java,
                        ),

                    rangeStartUtc =
                        requireInstant(
                            "week_range_start_utc"
                        ),

                    rangeEndUtc =
                        requireInstant(
                            "week_range_end_utc"
                        ),
                ),

            /*
             * ------------------------------------------------
             * Daily splitting configuration
             * ------------------------------------------------
             *
             * Configuración de división diaria.
             * ------------------------------------------------
             */

            payrollSplitDay =
                getBoolean(
                    "payroll_split_day"
                ),

            billingSplitDay =
                getBoolean(
                    "billing_split_day"
                ),

            /*
             * ------------------------------------------------
             * State
             * ------------------------------------------------
             *
             * Estado.
             * ------------------------------------------------
             */

            lifecycleStatus =
                getString(
                    "lifecycle_status"
                ),

            publicationStatus =
                getString(
                    "publication_status"
                ),

            /*
             * ------------------------------------------------
             * Target marker
             * ------------------------------------------------
             *
             * Marcador de Shift objetivo.
             * ------------------------------------------------
             */

            isTargetShift =
                getBoolean(
                    "is_target_shift"
                ),
        )
    }

    /**
     * Reads the overtime rules associated with the Shift Location's
     * jurisdiction.
     *
     * Lee las reglas de overtime asociadas con la jurisdicción de la
     * Location del Shift.
     *
     * When no overtime configuration exists for the State, null is
     * returned.
     *
     * Cuando no existe configuración de overtime para el State, se
     * devuelve null.
     */
    private fun ResultSet.readOvertimeRules():
            ShiftHoursOvertimeRulesInput? {

        val overtimeStateId =
            getObject(
                "overtime_state_id"
            )

        if (
            overtimeStateId == null
        ) {
            return null
        }

        return ShiftHoursOvertimeRulesInput(

            dailyOtActive =
                getBoolean(
                    "daily_ot_active"
                ),

            dailyOtMinHours =
                getBigDecimal(
                    "daily_ot_min_hours"
                ),

            dailyDoubleOtActive =
                getBoolean(
                    "daily_double_ot_active"
                ),

            dailyDoubleOtMinHours =
                getBigDecimal(
                    "daily_double_ot_min_hours"
                ),

            weeklyOtActive =
                getBoolean(
                    "weekly_ot_active"
                ),

            weeklyOtMinHours =
                getBigDecimal(
                    "weekly_ot_min_hours"
                ),

            weeklyDoubleOtActive =
                getBoolean(
                    "weekly_double_ot_active"
                ),

            weeklyDoubleOtMinHours =
                getBigDecimal(
                    "weekly_double_ot_min_hours"
                ),

            seventhDayOtActive =
                getBoolean(
                    "seventh_day_ot_active"
                ),

            seventhDayOtMinHours =
                getBigDecimal(
                    "seventh_day_ot_min_hours"
                ),

            seventhDayDoubleOtActive =
                getBoolean(
                    "seventh_day_double_ot_active"
                ),

            seventhDayDoubleOtMinHours =
                getBigDecimal(
                    "seventh_day_double_ot_min_hours"
                ),

            allowPyramidOt =
                getBoolean(
                    "allow_pyramid_ot"
                ),
        )
    }

    /**
     * Converts the Breaks JSONB returned by PostgreSQL into Kotlin
     * models.
     *
     * Convierte el JSONB de Breaks retornado por PostgreSQL en modelos
     * Kotlin.
     *
     * Scheduled Break timestamps are already UTC values.
     *
     * Los timestamps Scheduled de los Breaks ya son valores UTC.
     */
    private fun parseBreaks(
        rawJson: String?,
    ): List<ShiftHoursBreakInput> {

        val array =
            parseJsonArray(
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
                    obj.requireString(
                        "breakTypeCode"
                    ),

                breakTypeName =
                    obj.requireString(
                        "breakTypeName"
                    ),

                scheduledStartUtc =
                    obj
                        .optionalInstant(
                            "scheduledStartUtc"
                        ),

                scheduledEndUtc =
                    obj
                        .optionalInstant(
                            "scheduledEndUtc"
                        ),

                durationMinutes =
                    obj.optionalInt(
                        "durationMinutes"
                    ),

                employeeClockInUtc =
                    obj
                        .optionalInstant(
                            "employeeClockInUtc"
                        ),

                employeeClockOutUtc =
                    obj
                        .optionalInstant(
                            "employeeClockOutUtc"
                        ),

                payrollTreatment =
                    obj.optionalString(
                        "payrollTreatment"
                    ),

                billingTreatment =
                    obj.optionalString(
                        "billingTreatment"
                    ),
            )
        }
    }

    /**
     * Reads a nullable TIMESTAMPTZ column and normalizes it to Instant.
     *
     * Lee una columna TIMESTAMPTZ nullable y la normaliza a Instant.
     *
     * PostgreSQL/JDBC may expose a session offset, but the resulting
     * Instant represents the same absolute moment in time.
     *
     * PostgreSQL/JDBC puede exponer un offset de sesión, pero el Instant
     * resultante representa el mismo momento absoluto.
     */
    private fun ResultSet.getInstant(
        column: String,
    ): Instant? =
        getObject(
            column,
            OffsetDateTime::class.java,
        )
            ?.toInstant()

    /**
     * Reads a required TIMESTAMPTZ column.
     *
     * Lee una columna TIMESTAMPTZ requerida.
     */
    private fun ResultSet.requireInstant(
        column: String,
    ): Instant =
        getInstant(
            column
        )
            ?: error(
                "Required TIMESTAMPTZ column '$column' was NULL."
            )

    /**
     * Converts a JSONB array of PostgreSQL-resolved UTC timestamps into
     * Instants.
     *
     * Convierte un arreglo JSONB de timestamps UTC resueltos por
     * PostgreSQL en Instants.
     *
     * PostgreSQL remains responsible for resolving local calendar
     * boundaries. This repository only normalizes the returned absolute
     * timestamps.
     *
     * PostgreSQL continúa siendo responsable de resolver las fronteras
     * locales de calendario. Este repository únicamente normaliza los
     * timestamps absolutos retornados.
     */
    private fun parseInstantArray(
        rawJson: String?,
    ): List<Instant> {

        val array =
            parseJsonArray(
                rawJson
            )

        return array.map { element ->

            val value =
                element
                    .jsonPrimitive
                    .contentOrNull
                    ?: error(
                        "Expected UTC timestamp in Shift Hours Calculation day boundaries."
                    )

            try {

                OffsetDateTime
                    .parse(
                        value
                    )
                    .toInstant()

            } catch (
                exception: Exception
            ) {

                throw IllegalArgumentException(
                    "Invalid UTC timestamp '$value' in Shift Hours Calculation day boundaries.",
                    exception,
                )
            }
        }
    }

    /**
     * Converts nullable JSON into JsonArray.
     *
     * Convierte JSON nullable en JsonArray.
     */
    private fun parseJsonArray(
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
                "Expected JSON array for Shift Hours Calculation."
            )
    }

    /**
     * Reads a required String JSON property.
     *
     * Lee una propiedad JSON String requerida.
     */
    private fun JsonObject.requireString(
        key: String,
    ): String =
        optionalString(
            key
        )
            ?: error(
                "Missing required JSON property '$key'."
            )

    /**
     * Reads a nullable String JSON property.
     *
     * Lee una propiedad JSON String nullable.
     */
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

    /**
     * Reads a nullable Int JSON property.
     *
     * Lee una propiedad JSON Int nullable.
     */
    private fun JsonObject.optionalInt(
        key: String,
    ): Int? {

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
            .intOrNull
    }

    /**
     * Reads a nullable UTC timestamp from JSON.
     *
     * Lee un timestamp UTC nullable desde JSON.
     *
     * PostgreSQL JSON serializes TIMESTAMPTZ values with an offset,
     * therefore OffsetDateTime is used only at the input boundary and
     * immediately normalized to Instant.
     *
     * PostgreSQL serializa TIMESTAMPTZ en JSON con un offset, por lo que
     * OffsetDateTime se utiliza únicamente en la frontera de entrada y se
     * normaliza inmediatamente a Instant.
     */
    private fun JsonObject.optionalInstant(
        key: String,
    ): Instant? =
        optionalString(
            key
        )
            ?.let {
                OffsetDateTime
                    .parse(
                        it
                    )
                    .toInstant()
            }
}