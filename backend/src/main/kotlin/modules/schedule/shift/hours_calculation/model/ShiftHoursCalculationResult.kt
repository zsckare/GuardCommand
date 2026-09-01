package com.modules.schedule.shift.hours_calculation.model

import java.util.UUID

/**
 * Final temporal classification result for one Shift.
 *
 * Resultado final de clasificación temporal para un Shift.
 *
 * Monetary calculations are intentionally outside this model.
 *
 * Los cálculos monetarios están intencionalmente fuera de este modelo.
 */
data class ShiftHoursCalculationResult(

    val shiftId: UUID,

    /**
     * Chronological classified effective intervals.
     *
     * Intervalos efectivos clasificados en orden cronológico.
     *
     * Break gaps and other excluded Scheduled time are not represented as
     * working segments.
     *
     * Los huecos de Break y otro tiempo Scheduled excluido no se
     * representan como segmentos de trabajo.
     */
    val segments: List<ShiftHoursSegment>,

    /**
     * Daily accumulation snapshots for every calculation day touched by
     * this Shift.
     *
     * Snapshots de acumulación Daily para cada día de cálculo tocado por
     * este Shift.
     *
     * This collection is the authoritative Daily accumulation metadata
     * for cross-midnight Shifts.
     *
     * Esta colección es la metadata autoritativa de acumulación Daily para
     * Shifts que cruzan medianoche.
     *
     * A normal single-day Shift contains one entry.
     *
     * Un Shift normal de un solo día contiene una entrada.
     *
     * A Shift crossing midnight can contain two or more entries.
     *
     * Un Shift que cruza medianoche puede contener dos o más entradas.
     */
    val dailyAccumulations:
    List<ShiftHoursDailyAccumulationSnapshot> =
        emptyList(),

    /*
     * -----------------------------------------------------------------
     * Legacy single-day Daily snapshots
     * -----------------------------------------------------------------
     *
     * Snapshots Daily legacy para un solo día.
     * -----------------------------------------------------------------
     *
     * These fields remain temporarily for compatibility with the current
     * Engine and console logger.
     *
     * Estos campos permanecen temporalmente por compatibilidad con el
     * Engine y console logger actuales.
     *
     * New cross-midnight logic must use dailyAccumulations instead.
     *
     * La nueva lógica cross-midnight debe utilizar dailyAccumulations.
     *
     * They can be removed once all consumers have migrated to the
     * per-day collection.
     *
     * Podrán eliminarse cuando todos los consumers hayan migrado a la
     * colección por día.
     */

    val dailyAccumulationBefore:
    ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot.EMPTY,

    val dailyAccumulationAfter:
    ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot.EMPTY,

    /**
     * Weekly accumulation immediately before this Shift contributes time.
     *
     * Acumulación Weekly inmediatamente antes de que este Shift contribuya
     * tiempo.
     */
    val weeklyAccumulationBefore:
    ShiftHoursAccumulationSnapshot =
        ShiftHoursAccumulationSnapshot.EMPTY,

    /**
     * Weekly accumulation immediately after this Shift contributes time.
     *
     * Acumulación Weekly inmediatamente después de que este Shift
     * contribuya tiempo.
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
     * Total effective classified seconds.
     *
     * Total de segundos efectivos clasificados.
     */
    val totalSeconds: Long
        get() =
            segments.sumOf {
                it.durationSeconds
            }

    /**
     * Returns the total duration classified with the requested type.
     *
     * Devuelve la duración total clasificada con el tipo solicitado.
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