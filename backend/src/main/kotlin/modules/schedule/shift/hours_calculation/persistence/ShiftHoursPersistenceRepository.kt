package com.modules.schedule.shift.hours_calculation.persistence

import com.database.dbQuery
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Persists the complete affected Shift Hours Calculation set.
 *
 * Persiste el set completo afectado de Shift Hours Calculation.
 *
 * Replacement rules:
 *
 * Reglas de reemplazo:
 *
 * 1. If an existing Shift/timeline calculation has NO processed periods, the
 *    complete calculation is deleted and recreated from scratch.
 *
 *    Si un cálculo Shift/timeline existente NO tiene períodos procesados, el
 *    cálculo completo se elimina y se crea nuevamente desde cero.
 *
 * 2. If an existing calculation has processed periods, those periods are
 *    immutable. Only its unprocessed periods are deleted/replaced.
 *
 *    Si un cálculo existente tiene períodos procesados, esos períodos son
 *    inmutables. Solamente sus períodos no procesados se eliminan/reemplazan.
 *
 * 3. The caller provides the complete affected Shift set. Therefore, when a
 *    Shift no longer produces a Payroll or Billing calculation, an old
 *    unprocessed calculation can still be removed even though there is no new
 *    result to insert.
 *
 *    El caller proporciona el set completo de Shifts afectados. Por ello,
 *    cuando un Shift deja de producir un cálculo Payroll o Billing, un cálculo
 *    anterior no procesado puede eliminarse aunque no exista un nuevo resultado
 *    que insertar.
 */
class ShiftHoursPersistenceRepository {

    /**
     * Replaces the complete persisted Payroll/Billing state for the affected
     * Shift set in one transaction.
     *
     * Reemplaza el estado persistido completo de Payroll/Billing para el set de
     * Shifts afectados dentro de una sola transacción.
     *
     * `affectedShiftIds` MUST contain every Shift whose persisted calculation
     * may have changed, including Shifts that no longer produce a calculation.
     * `timelines` defines exactly which independent timelines are being replaced.
     *
     * `affectedShiftIds` DEBE contener todos los Shifts cuyo cálculo persistido
     * pudo cambiar, incluyendo Shifts que ya no producen un cálculo.
     * `timelines` define exactamente qué timelines independientes se reemplazan.
     */
    suspend fun persistAffectedSet(
        affectedShiftIds: Set<UUID>,
        timelines: Set<ShiftHoursCalculationTimeline>,
        calculations: List<ShiftHoursPersistedCalculation>,
    ) {
        if (affectedShiftIds.isEmpty() || timelines.isEmpty()) {
            require(calculations.isEmpty()) {
                "Calculations cannot be persisted without affected Shifts and timelines."
            }
            return
        }

        validateBatch(
            affectedShiftIds = affectedShiftIds,
            timelines = timelines,
            calculations = calculations,
        )

        dbQuery {
            val connection =
                TransactionManager.current()
                    .connection
                    .connection as Connection

            replaceAffectedSet(
                connection = connection,
                affectedShiftIds = affectedShiftIds,
                timelines = timelines,
                calculations = calculations,
            )
        }
    }

    /**
     * Convenience overload for callers that know every affected Shift still
     * has an incoming calculation.
     *
     * Sobrecarga de conveniencia para callers que saben que cada Shift afectado
     * todavía tiene un cálculo entrante.
     *
     * Prefer persistAffectedSet(affectedShiftIds, calculations) for the real
     * recalculation flow because it can remove stale Payroll/Billing records.
     *
     * Prefiere persistAffectedSet(affectedShiftIds, calculations) para el flujo
     * real de recalculación porque puede eliminar registros Payroll/Billing
     * obsoletos.
     */
    suspend fun persistAll(
        calculations: List<ShiftHoursPersistedCalculation>,
    ) {
        persistAffectedSet(
            affectedShiftIds =
                calculations
                    .mapTo(linkedSetOf()) {
                        it.shiftId
                    },
            timelines =
                calculations
                    .mapTo(linkedSetOf()) {
                        it.timeline
                    },
            calculations = calculations,
        )
    }

    private fun validateBatch(
        affectedShiftIds: Set<UUID>,
        timelines: Set<ShiftHoursCalculationTimeline>,
        calculations: List<ShiftHoursPersistedCalculation>,
    ) {
        require(ShiftHoursCalculationTimeline.SCHEDULED !in timelines) {
            "Scheduled Shift Hours calculations cannot be persisted."
        }

        calculations.forEach { calculation ->
            require(
                calculation.timeline !=
                        ShiftHoursCalculationTimeline.SCHEDULED
            ) {
                "Scheduled Shift Hours calculations cannot be persisted."
            }

            require(calculation.timeline in timelines) {
                "Calculation ${calculation.shiftId}/${calculation.timeline} is outside the requested persistence timelines."
            }

            require(
                calculation.shiftId in affectedShiftIds
            ) {
                "Calculation ${calculation.shiftId}/${calculation.timeline} is not part of the affected Shift set."
            }

            require(
                calculation.periods
                    .map { it.sequence }
                    .distinct()
                    .size ==
                        calculation.periods.size
            ) {
                "Calculation ${calculation.shiftId}/${calculation.timeline} contains duplicate period sequences."
            }
        }

        val duplicatedKeys =
            calculations
                .groupBy {
                    CalculationKey(
                        shiftId = it.shiftId,
                        timeline = it.timeline,
                    )
                }
                .filterValues {
                    it.size > 1
                }
                .keys

        require(duplicatedKeys.isEmpty()) {
            "The persistence batch contains duplicate Shift/timeline calculations: $duplicatedKeys"
        }
    }

    private fun replaceAffectedSet(
        connection: Connection,
        affectedShiftIds: Set<UUID>,
        timelines: Set<ShiftHoursCalculationTimeline>,
        calculations: List<ShiftHoursPersistedCalculation>,
    ) {
        val incomingByKey =
            calculations.associateBy {
                CalculationKey(
                    shiftId = it.shiftId,
                    timeline = it.timeline,
                )
            }

        val existing =
            findExistingCalculations(
                connection = connection,
                affectedShiftIds = affectedShiftIds,
                timelines = timelines,
            )

        val handledIncomingKeys =
            mutableSetOf<CalculationKey>()

        existing.forEach { persisted ->
            val incoming =
                incomingByKey[persisted.key]

            if (!persisted.hasProcessedPeriods) {
                /*
                 * No immutable history exists. Delete the complete calculation
                 * and let ON DELETE CASCADE remove periods/hours/subtypes.
                 *
                 * No existe historial inmutable. Eliminamos el cálculo completo
                 * y dejamos que ON DELETE CASCADE elimine periods/hours/subtypes.
                 */
                deleteCalculation(
                    connection = connection,
                    calculationId = persisted.id,
                )

                if (incoming != null) {
                    insertCompleteCalculation(
                        connection = connection,
                        calculation = incoming,
                    )

                    handledIncomingKeys += persisted.key
                }

                /*
                 * If incoming == null the old calculation intentionally remains
                 * deleted. This is how a Shift can stop participating in
                 * Payroll or Billing.
                 *
                 * Si incoming == null el cálculo anterior permanece eliminado
                 * intencionalmente. Así un Shift puede dejar de participar en
                 * Payroll o Billing.
                 */
                return@forEach
            }

            /*
             * Processed history exists. The header and processed periods must
             * remain. Any old unprocessed tail is removed first.
             *
             * Existe historial procesado. El header y los períodos procesados
             * deben permanecer. Primero eliminamos cualquier cola no procesada.
             */
            val processedPeriods =
                findProcessedPeriods(
                    connection = connection,
                    calculationId = persisted.id,
                )

            if (incoming != null) {
                validateProcessedPeriods(
                    calculation = incoming,
                    processedPeriods = processedPeriods,
                )

                updateCalculationMetadata(
                    connection = connection,
                    calculationId = persisted.id,
                    calculation = incoming,
                )
            }

            deleteUnprocessedPeriods(
                connection = connection,
                calculationId = persisted.id,
            )

            if (incoming != null) {
                incoming.periods
                    .filterNot { period ->
                        period.sequence in processedPeriods
                    }
                    .forEach { period ->
                        insertPeriod(
                            connection = connection,
                            calculationId = persisted.id,
                            period = period,
                        )
                    }

                handledIncomingKeys += persisted.key
            }

            /*
             * Even when there is no incoming calculation, processed history is
             * preserved and totals are reduced to exactly that frozen history.
             *
             * Incluso cuando no existe cálculo entrante, el historial procesado
             * se conserva y los totales se reducen exactamente a ese historial
             * congelado.
             */
            refreshCalculationTotals(
                connection = connection,
                calculationId = persisted.id,
                calculatedAt =
                    incoming?.calculatedAt
                        ?: Instant.now(),
            )
        }

        /*
         * Any incoming key not handled above has no existing persisted header.
         * Insert it from scratch.
         *
         * Cualquier key entrante no manejada arriba no tiene un header
         * persistido existente. Se inserta desde cero.
         */
        incomingByKey.forEach { (key, calculation) ->
            if (key !in handledIncomingKeys) {
                insertCompleteCalculation(
                    connection = connection,
                    calculation = calculation,
                )
            }
        }
    }

    private fun findExistingCalculations(
        connection: Connection,
        affectedShiftIds: Set<UUID>,
        timelines: Set<ShiftHoursCalculationTimeline>,
    ): List<ExistingCalculation> {
        if (affectedShiftIds.isEmpty() || timelines.isEmpty()) {
            return emptyList()
        }

        val shiftPlaceholders =
            affectedShiftIds.joinToString(",") { "?" }
        val timelinePlaceholders =
            timelines.joinToString(",") { "?" }

        val sql =
            """
            SELECT
                c.id,
                c.shift_id,
                c.timeline,
                EXISTS (
                    SELECT 1
                    FROM shift_hours_calculation_period p
                    WHERE p.calculation_id = c.id
                      AND p.is_processed = TRUE
                ) AS has_processed_periods
            FROM shift_hours_calculation c
            WHERE c.shift_id IN ($shiftPlaceholders)
              AND c.timeline IN ($timelinePlaceholders)
            """.trimIndent()

        connection
            .prepareStatement(sql)
            .use { statement ->
                var parameterIndex = 1

                affectedShiftIds.forEach { shiftId ->
                    statement.setObject(parameterIndex++, shiftId)
                }

                timelines.forEach { timeline ->
                    statement.setString(parameterIndex++, timeline.name)
                }

                statement.executeQuery().use { resultSet ->
                    val result =
                        mutableListOf<ExistingCalculation>()

                    while (resultSet.next()) {
                        val timeline =
                            ShiftHoursCalculationTimeline.valueOf(
                                resultSet.getString("timeline")
                            )

                        result +=
                            ExistingCalculation(
                                id =
                                    resultSet.getObject(
                                        "id",
                                        UUID::class.java,
                                    ),
                                key =
                                    CalculationKey(
                                        shiftId =
                                            resultSet.getObject(
                                                "shift_id",
                                                UUID::class.java,
                                            ),
                                        timeline = timeline,
                                    ),
                                hasProcessedPeriods =
                                    resultSet.getBoolean(
                                        "has_processed_periods"
                                    ),
                            )
                    }

                    return result
                }
            }
    }

    private fun deleteCalculation(
        connection: Connection,
        calculationId: UUID,
    ) {
        connection
            .prepareStatement(
                """
                DELETE FROM shift_hours_calculation
                WHERE id = ?
                """.trimIndent()
            )
            .use { statement ->
                statement.setObject(
                    1,
                    calculationId,
                )
                statement.executeUpdate()
            }
    }

    private fun insertCompleteCalculation(
        connection: Connection,
        calculation: ShiftHoursPersistedCalculation,
    ) {
        val sql =
            """
            INSERT INTO shift_hours_calculation (
                id,
                company_id,
                shift_id,
                employee_id,
                timeline,
                worked_hours,
                projected_hours,
                duration_hours,
                calculated_at,
                created_at,
                updated_at
            )
            VALUES (?, ?, ?, ?, ?, 0, 0, 0, ?, NOW(), NOW())
            """.trimIndent()

        connection
            .prepareStatement(sql)
            .use { statement ->
                statement.setObject(1, calculation.id)
                statement.setObject(2, calculation.companyId)
                statement.setObject(3, calculation.shiftId)
                statement.setObject(4, calculation.employeeId)
                statement.setString(5, calculation.timeline.name)
                statement.setObject(
                    6,
                    calculation.calculatedAt.toUtcOffsetDateTime(),
                )
                statement.executeUpdate()
            }

        calculation.periods.forEach { period ->
            insertPeriod(
                connection = connection,
                calculationId = calculation.id,
                period = period,
            )
        }

        refreshCalculationTotals(
            connection = connection,
            calculationId = calculation.id,
            calculatedAt = calculation.calculatedAt,
        )
    }

    private fun updateCalculationMetadata(
        connection: Connection,
        calculationId: UUID,
        calculation: ShiftHoursPersistedCalculation,
    ) {
        connection
            .prepareStatement(
                """
                UPDATE shift_hours_calculation
                SET
                    company_id = ?,
                    employee_id = ?,
                    calculated_at = ?,
                    updated_at = NOW()
                WHERE id = ?
                """.trimIndent()
            )
            .use { statement ->
                statement.setObject(1, calculation.companyId)
                statement.setObject(2, calculation.employeeId)
                statement.setObject(
                    3,
                    calculation.calculatedAt.toUtcOffsetDateTime(),
                )
                statement.setObject(4, calculationId)
                statement.executeUpdate()
            }
    }

    private fun findProcessedPeriods(
        connection: Connection,
        calculationId: UUID,
    ): Map<Int, ProcessedPeriodGeometry> {
        val sql =
            """
            SELECT
                sequence,
                calculation_day_start_utc,
                operational_week_start_utc,
                start_utc,
                end_utc
            FROM shift_hours_calculation_period
            WHERE calculation_id = ?
              AND is_processed = TRUE
            ORDER BY sequence
            """.trimIndent()

        connection
            .prepareStatement(sql)
            .use { statement ->
                statement.setObject(1, calculationId)

                statement.executeQuery().use { resultSet ->
                    val periods =
                        linkedMapOf<Int, ProcessedPeriodGeometry>()

                    while (resultSet.next()) {
                        val sequence =
                            resultSet.getInt("sequence")

                        periods[sequence] =
                            ProcessedPeriodGeometry(
                                calculationDayStartUtc =
                                    resultSet
                                        .getObject(
                                            "calculation_day_start_utc",
                                            OffsetDateTime::class.java,
                                        )
                                        .toInstant(),

                                operationalWeekStartUtc =
                                    resultSet
                                        .getObject(
                                            "operational_week_start_utc",
                                            OffsetDateTime::class.java,
                                        )
                                        .toInstant(),

                                startUtc =
                                    resultSet
                                        .getObject(
                                            "start_utc",
                                            OffsetDateTime::class.java,
                                        )
                                        .toInstant(),

                                endUtc =
                                    resultSet
                                        .getObject(
                                            "end_utc",
                                            OffsetDateTime::class.java,
                                        )
                                        .toInstant(),
                            )
                    }

                    return periods
                }
            }
    }

    private fun validateProcessedPeriods(
        calculation: ShiftHoursPersistedCalculation,
        processedPeriods: Map<Int, ProcessedPeriodGeometry>,
    ) {
        val incomingBySequence =
            calculation.periods.associateBy {
                it.sequence
            }

        processedPeriods.forEach { (sequence, processed) ->
            val incoming =
                incomingBySequence[sequence]
                    ?: return@forEach

            check(
                incoming.calculationDayStartUtc ==
                        processed.calculationDayStartUtc &&
                        incoming.operationalWeekStartUtc ==
                        processed.operationalWeekStartUtc &&
                        incoming.startUtc ==
                        processed.startUtc &&
                        incoming.endUtc ==
                        processed.endUtc
            ) {
                "Processed Shift Hours period geometry changed for " +
                        "Shift ${calculation.shiftId}, timeline ${calculation.timeline}, " +
                        "sequence $sequence. Processed periods cannot be replaced."
            }
        }
    }

    private fun deleteUnprocessedPeriods(
        connection: Connection,
        calculationId: UUID,
    ) {
        connection
            .prepareStatement(
                """
                DELETE FROM shift_hours_calculation_period
                WHERE calculation_id = ?
                  AND is_processed = FALSE
                """.trimIndent()
            )
            .use { statement ->
                statement.setObject(
                    1,
                    calculationId,
                )
                statement.executeUpdate()
            }
    }

    private fun insertPeriod(
        connection: Connection,
        calculationId: UUID,
        period: ShiftHoursPersistedPeriod,
    ) {
        val sql =
            """
            INSERT INTO shift_hours_calculation_period (
                id,
                calculation_id,
                sequence,
                calculation_day_start_utc,
                operational_week_start_utc,
                start_utc,
                end_utc,
                worked_hours,
                projected_hours,
                duration_hours,
                previous_daily_worked_hours,
                previous_daily_projected_hours,
                previous_weekly_worked_hours,
                previous_weekly_projected_hours,
                resulting_daily_worked_hours,
                resulting_daily_projected_hours,
                resulting_weekly_worked_hours,
                resulting_weekly_projected_hours,
                is_processed,
                created_at,
                updated_at
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, ?, ?,
                FALSE,
                NOW(),
                NOW()
            )
            """.trimIndent()

        connection
            .prepareStatement(sql)
            .use { statement ->
                statement.setObject(1, period.id)
                statement.setObject(2, calculationId)
                statement.setInt(3, period.sequence)
                statement.setObject(
                    4,
                    period.calculationDayStartUtc.toUtcOffsetDateTime(),
                )
                statement.setObject(
                    5,
                    period.operationalWeekStartUtc.toUtcOffsetDateTime(),
                )
                statement.setObject(
                    6,
                    period.startUtc.toUtcOffsetDateTime(),
                )
                statement.setObject(
                    7,
                    period.endUtc.toUtcOffsetDateTime(),
                )
                statement.setBigDecimal(8, period.workedHours)
                statement.setBigDecimal(9, period.projectedHours)
                statement.setBigDecimal(10, period.durationHours)
                statement.setBigDecimal(
                    11,
                    period.previousDailyWorkedHours,
                )
                statement.setBigDecimal(
                    12,
                    period.previousDailyProjectedHours,
                )
                statement.setBigDecimal(
                    13,
                    period.previousWeeklyWorkedHours,
                )
                statement.setBigDecimal(
                    14,
                    period.previousWeeklyProjectedHours,
                )
                statement.setBigDecimal(
                    15,
                    period.resultingDailyWorkedHours,
                )
                statement.setBigDecimal(
                    16,
                    period.resultingDailyProjectedHours,
                )
                statement.setBigDecimal(
                    17,
                    period.resultingWeeklyWorkedHours,
                )
                statement.setBigDecimal(
                    18,
                    period.resultingWeeklyProjectedHours,
                )

                statement.executeUpdate()
            }

        period.hours.forEach { hours ->
            insertPeriodHours(
                connection = connection,
                periodId = period.id,
                hours = hours,
            )
        }
    }

    private fun insertPeriodHours(
        connection: Connection,
        periodId: UUID,
        hours: ShiftHoursPersistedHours,
    ) {
        connection
            .prepareStatement(
                """
                INSERT INTO shift_hours_calculation_period_hours (
                    id,
                    period_id,
                    type,
                    hours,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, ?, NOW(), NOW())
                """.trimIndent()
            )
            .use { statement ->
                statement.setObject(1, hours.id)
                statement.setObject(2, periodId)
                statement.setString(3, hours.type.name)
                statement.setBigDecimal(
                    4,
                    hours.hours,
                )
                statement.executeUpdate()
            }

        hours.subtypes.forEach { subtype ->
            insertPeriodHoursSubtype(
                connection = connection,
                periodHoursId = hours.id,
                subtype = subtype,
            )
        }
    }

    private fun insertPeriodHoursSubtype(
        connection: Connection,
        periodHoursId: UUID,
        subtype: ShiftHoursPersistedHoursSubtype,
    ) {
        connection
            .prepareStatement(
                """
                INSERT INTO shift_hours_calculation_period_hours_subtype (
                    id,
                    period_hours_id,
                    subtype,
                    hours,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, ?, NOW(), NOW())
                """.trimIndent()
            )
            .use { statement ->
                statement.setObject(1, subtype.id)
                statement.setObject(2, periodHoursId)
                statement.setString(
                    3,
                    subtype.subtype.name,
                )
                statement.setBigDecimal(
                    4,
                    subtype.hours,
                )
                statement.executeUpdate()
            }
    }

    private fun refreshCalculationTotals(
        connection: Connection,
        calculationId: UUID,
        calculatedAt: Instant,
    ) {
        connection
            .prepareStatement(
                """
                UPDATE shift_hours_calculation c
                SET
                    worked_hours =
                        COALESCE((
                            SELECT SUM(p.worked_hours)
                            FROM shift_hours_calculation_period p
                            WHERE p.calculation_id = c.id
                        ), 0),
                    projected_hours =
                        COALESCE((
                            SELECT SUM(p.projected_hours)
                            FROM shift_hours_calculation_period p
                            WHERE p.calculation_id = c.id
                        ), 0),
                    duration_hours =
                        COALESCE((
                            SELECT SUM(p.duration_hours)
                            FROM shift_hours_calculation_period p
                            WHERE p.calculation_id = c.id
                        ), 0),
                    calculated_at = ?,
                    updated_at = NOW()
                WHERE c.id = ?
                """.trimIndent()
            )
            .use { statement ->
                statement.setObject(
                    1,
                    calculatedAt.toUtcOffsetDateTime(),
                )
                statement.setObject(
                    2,
                    calculationId,
                )
                statement.executeUpdate()
            }
    }

    private fun Instant.toUtcOffsetDateTime(): OffsetDateTime =
        atOffset(ZoneOffset.UTC)

    private data class CalculationKey(
        val shiftId: UUID,
        val timeline: ShiftHoursCalculationTimeline,
    )

    private data class ExistingCalculation(
        val id: UUID,
        val key: CalculationKey,
        val hasProcessedPeriods: Boolean,
    )

    private data class ProcessedPeriodGeometry(
        val calculationDayStartUtc: Instant,
        val operationalWeekStartUtc: Instant,
        val startUtc: Instant,
        val endUtc: Instant,
    )
}
