package com.modules.schedule.shift.hours_calculation.persistence

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationBasis
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationPeriodResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.time.Instant
import java.util.UUID

/**
 * Maps engine results to the relational persistence model.
 *
 * Convierte resultados del motor al modelo relacional de persistencia.
 *
 * The engine remains unaware of database concepts such as OT/DBL normalization
 * and decimal-hour storage.
 *
 * El motor permanece ajeno a conceptos de base de datos como la normalización
 * OT/DBL y el almacenamiento en horas decimales.
 */
class ShiftHoursPersistenceMapper(
    private val idFactory: () -> UUID = UUID::randomUUID,
    private val now: () -> Instant = Instant::now,
) {

    fun map(
        input: ShiftHoursCalculationInput,
        timeline: ShiftHoursCalculationTimeline,
        result: ShiftHoursCalculationResult,
    ): ShiftHoursPersistedCalculation {
        require(result.shiftId == input.shiftId) {
            "Calculation result ${result.shiftId} does not belong to Shift ${input.shiftId}."
        }
        require(timeline != ShiftHoursCalculationTimeline.SCHEDULED) {
            "Scheduled calculations are not persisted. Only Payroll and Billing are persisted."
        }

        val workedSeconds = result.segments.secondsForBasis(ShiftHoursAccumulationBasis.WORKED)
        val projectedSeconds = result.segments.secondsForBasis(ShiftHoursAccumulationBasis.PROJECTED)

        return ShiftHoursPersistedCalculation(
            id = idFactory(),
            companyId = input.companyId,
            shiftId = input.shiftId,
            employeeId = input.employeeId,
            timeline = timeline,
            workedHours = hours(workedSeconds),
            projectedHours = hours(projectedSeconds),
            durationHours = hours(result.totalSeconds),
            periods = result.periods.map(::mapPeriod),
            calculatedAt = now(),
        )
    }

    private fun mapPeriod(
        period: ShiftHoursCalculationPeriodResult,
    ): ShiftHoursPersistedPeriod {
        val workedSeconds = period.segments.secondsForBasis(ShiftHoursAccumulationBasis.WORKED)
        val projectedSeconds = period.segments.secondsForBasis(ShiftHoursAccumulationBasis.PROJECTED)

        return ShiftHoursPersistedPeriod(
            id = idFactory(),
            sequence = period.sequence,
            calculationDayStartUtc = period.calculationDayStartUtc,
            operationalWeekStartUtc = period.operationalWeekStartUtc,
            startUtc = period.startUtc,
            endUtc = period.endUtc,
            workedHours = hours(workedSeconds),
            projectedHours = hours(projectedSeconds),
            durationHours = hours(period.durationSeconds),
            previousDailyWorkedHours = hours(period.dailyBefore.workedSeconds),
            previousDailyProjectedHours = hours(period.dailyBefore.projectedSeconds),
            previousWeeklyWorkedHours = hours(period.weeklyBefore.workedSeconds),
            previousWeeklyProjectedHours = hours(period.weeklyBefore.projectedSeconds),
            resultingDailyWorkedHours = hours(period.dailyAfter.workedSeconds),
            resultingDailyProjectedHours = hours(period.dailyAfter.projectedSeconds),
            resultingWeeklyWorkedHours = hours(period.weeklyAfter.workedSeconds),
            resultingWeeklyProjectedHours = hours(period.weeklyAfter.projectedSeconds),
            isProcessed = false,
            hours = mapPeriodHours(period.segments),
        )
    }

    /**
     * Produces at most one row for each persisted main type.
     *
     * Produce como máximo una fila por cada tipo principal persistido.
     *
     * OT and DBL hours are physical unions: a segment classified by multiple
     * OT rules because of Pyramid is counted only once in the parent OT row.
     * Each originating rule is still preserved independently as a subtype.
     *
     * Las horas OT y DBL son uniones físicas: un segmento clasificado por
     * múltiples reglas OT debido a Pyramid se cuenta una sola vez en el padre
     * OT. Cada regla de origen se conserva independientemente como subtipo.
     */
    private fun mapPeriodHours(
        segments: List<ShiftHoursSegment>,
    ): List<ShiftHoursPersistedHours> =
        buildList {
            addMainTypeIfPresent(
                type = ShiftHoursPersistedType.REGULAR,
                seconds = segments.secondsWithClassification(ShiftHoursType.REGULAR),
            )
            addMainTypeIfPresent(
                type = ShiftHoursPersistedType.BASE,
                seconds = segments.secondsWithClassification(ShiftHoursType.BASE),
            )

            val otSeconds = segments.sumOf { segment ->
                if (segment.hasAnyClassification(OT_CLASSIFICATIONS)) segment.durationSeconds else 0L
            }
            if (otSeconds > 0L) {
                add(
                    ShiftHoursPersistedHours(
                        id = idFactory(),
                        type = ShiftHoursPersistedType.OT,
                        hours = hours(otSeconds),
                        subtypes = mapSubtypes(
                            segments = segments,
                            definitions = OT_SUBTYPES,
                        ),
                    )
                )
            }

            val dblSeconds = segments.sumOf { segment ->
                if (segment.hasAnyClassification(DBL_CLASSIFICATIONS)) segment.durationSeconds else 0L
            }
            if (dblSeconds > 0L) {
                add(
                    ShiftHoursPersistedHours(
                        id = idFactory(),
                        type = ShiftHoursPersistedType.DBL,
                        hours = hours(dblSeconds),
                        subtypes = mapSubtypes(
                            segments = segments,
                            definitions = DBL_SUBTYPES,
                        ),
                    )
                )
            }

            addMainTypeIfPresent(
                type = ShiftHoursPersistedType.HOLIDAY,
                seconds = segments.secondsWithClassification(ShiftHoursType.HOLIDAY),
            )
        }

    private fun MutableList<ShiftHoursPersistedHours>.addMainTypeIfPresent(
        type: ShiftHoursPersistedType,
        seconds: Long,
    ) {
        if (seconds <= 0L) return

        add(
            ShiftHoursPersistedHours(
                id = idFactory(),
                type = type,
                hours = hours(seconds),
            )
        )
    }

    private fun mapSubtypes(
        segments: List<ShiftHoursSegment>,
        definitions: List<Pair<ShiftHoursPersistedSubtype, ShiftHoursType>>,
    ): List<ShiftHoursPersistedHoursSubtype> =
        definitions.mapNotNull { (subtype, classification) ->
            val seconds = segments.secondsWithClassification(classification)
            if (seconds <= 0L) {
                null
            } else {
                ShiftHoursPersistedHoursSubtype(
                    id = idFactory(),
                    subtype = subtype,
                    hours = hours(seconds),
                )
            }
        }

    private fun List<ShiftHoursSegment>.secondsForBasis(
        basis: ShiftHoursAccumulationBasis,
    ): Long =
        filter { it.basis == basis }
            .sumOf { it.durationSeconds }

    private fun List<ShiftHoursSegment>.secondsWithClassification(
        type: ShiftHoursType,
    ): Long =
        filter { type in it.classifications }
            .sumOf { it.durationSeconds }

    private fun ShiftHoursSegment.hasAnyClassification(
        types: Set<ShiftHoursType>,
    ): Boolean =
        classifications.any(types::contains)

    private fun hours(seconds: Long) =
        ShiftHoursPersistenceHoursConverter.fromSeconds(seconds)

    private companion object {
        val OT_SUBTYPES = listOf(
            ShiftHoursPersistedSubtype.DAILY to ShiftHoursType.DAILY_OVERTIME,
            ShiftHoursPersistedSubtype.WEEKLY to ShiftHoursType.WEEKLY_OVERTIME,
            ShiftHoursPersistedSubtype.SEVENTH_DAY to ShiftHoursType.SEVENTH_DAY_OVERTIME,
        )

        val DBL_SUBTYPES = listOf(
            ShiftHoursPersistedSubtype.DAILY to ShiftHoursType.DAILY_DOUBLE_OVERTIME,
            ShiftHoursPersistedSubtype.WEEKLY to ShiftHoursType.WEEKLY_DOUBLE_OVERTIME,
            ShiftHoursPersistedSubtype.SEVENTH_DAY to ShiftHoursType.SEVENTH_DAY_DOUBLE_OVERTIME,
        )

        val OT_CLASSIFICATIONS = OT_SUBTYPES.mapTo(mutableSetOf()) { it.second }
        val DBL_CLASSIFICATIONS = DBL_SUBTYPES.mapTo(mutableSetOf()) { it.second }
    }
}
