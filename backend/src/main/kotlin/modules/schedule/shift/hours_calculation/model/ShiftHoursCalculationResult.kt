package com.modules.schedule.shift.hours_calculation.model

import java.util.UUID

/**
 * Contains the calculated hour segments for one Shift.
 *
 * Contiene los segmentos de horas calculados para un Shift.
 *
 * The result preserves the classification reason for every segment
 * while also exposing convenient aggregate totals.
 *
 * El resultado conserva la razón de clasificación de cada segmento
 * y también expone totales agregados convenientes.
 *
 * Accumulation snapshots are attached by the calculation engine after
 * Daily and Weekly classification has completed.
 *
 * Los snapshots de acumulación son agregados por el motor de cálculo
 * después de completar la clasificación Daily y Weekly.
 */
data class ShiftHoursCalculationResult(
    val shiftId: UUID,
    val segments: List<ShiftHoursSegment>,

    /**
     * Daily accumulation immediately before this Shift contributes
     * its time.
     *
     * Acumulación Daily inmediatamente antes de que este Shift
     * contribuya su tiempo.
     */
    val dailyAccumulationBefore:
    ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot.EMPTY,

    /**
     * Daily accumulation immediately after this Shift contributes
     * its time.
     *
     * Acumulación Daily inmediatamente después de que este Shift
     * contribuya su tiempo.
     */
    val dailyAccumulationAfter:
    ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot.EMPTY,

    /**
     * Weekly accumulation immediately before this Shift contributes
     * its time.
     *
     * Acumulación Weekly inmediatamente antes de que este Shift
     * contribuya su tiempo.
     */
    val weeklyAccumulationBefore:
    ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot.EMPTY,

    /**
     * Weekly accumulation immediately after this Shift contributes
     * its time.
     *
     * Acumulación Weekly inmediatamente después de que este Shift
     * contribuya su tiempo.
     */
    val weeklyAccumulationAfter:
    ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot.EMPTY,
) {

    /**
     * Total Regular seconds.
     *
     * Total de segundos Regular.
     */
    val regularSeconds: Long
        get() =
            secondsFor(
                ShiftHoursType.REGULAR
            )

    /**
     * Total Daily Overtime seconds.
     *
     * Total de segundos Daily Overtime.
     */
    val dailyOvertimeSeconds: Long
        get() =
            secondsFor(
                ShiftHoursType.DAILY_OVERTIME
            )

    /**
     * Total Daily Double Overtime seconds.
     *
     * Total de segundos Daily Double Overtime.
     */
    val dailyDoubleOvertimeSeconds: Long
        get() =
            secondsFor(
                ShiftHoursType.DAILY_DOUBLE_OVERTIME
            )

    /**
     * Total Weekly Overtime seconds.
     *
     * Total de segundos Weekly Overtime.
     */
    val weeklyOvertimeSeconds: Long
        get() =
            secondsFor(
                ShiftHoursType.WEEKLY_OVERTIME
            )

    /**
     * Total Weekly Double Overtime seconds.
     *
     * Total de segundos Weekly Double Overtime.
     */
    val weeklyDoubleOvertimeSeconds: Long
        get() =
            secondsFor(
                ShiftHoursType.WEEKLY_DOUBLE_OVERTIME
            )

    /**
     * Total Seventh Day Overtime seconds.
     *
     * Total de segundos Seventh Day Overtime.
     *
     * Seventh Day classification is not implemented yet, but the
     * result model already exposes its totals.
     *
     * La clasificación Seventh Day todavía no está implementada, pero
     * el modelo de resultado ya expone sus totales.
     */
    val seventhDayOvertimeSeconds: Long
        get() =
            secondsFor(
                ShiftHoursType.SEVENTH_DAY_OVERTIME
            )

    /**
     * Total Seventh Day Double Overtime seconds.
     *
     * Total de segundos Seventh Day Double Overtime.
     */
    val seventhDayDoubleOvertimeSeconds: Long
        get() =
            secondsFor(
                ShiftHoursType.SEVENTH_DAY_DOUBLE_OVERTIME
            )

    /**
     * Complete duration represented by all calculated segments.
     *
     * Duración completa representada por todos los segmentos
     * calculados.
     */
    val totalSeconds: Long
        get() =
            segments.sumOf {
                it.durationSeconds
            }

    /**
     * Returns the accumulated duration for one classification type.
     *
     * Retorna la duración acumulada para un tipo de clasificación.
     */
    private fun secondsFor(
        type: ShiftHoursType,
    ): Long =
        segments
            .filter {
                it.type ==
                        type
            }
            .sumOf {
                it.durationSeconds
            }
}