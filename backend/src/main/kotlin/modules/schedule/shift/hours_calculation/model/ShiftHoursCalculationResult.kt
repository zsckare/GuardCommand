package com.modules.schedule.shift.hours_calculation.model

import java.util.UUID

/**
 * Final hours result for one Shift.
 *
 * Resultado final de horas para un Shift.
 */
data class ShiftHoursCalculationResult(
    val shiftId: UUID,
    val segments: List<ShiftHoursSegment>,
    val periods: List<ShiftHoursCalculationPeriodResult> = emptyList(),
    val dailyAccumulations: List<ShiftHoursDailyAccumulationSnapshot> = emptyList(),
    val weeklyAccumulations: List<ShiftHoursWeeklyAccumulationSnapshot> = emptyList(),
    val dailyAccumulationBefore: ShiftHoursAccumulationSnapshot = ShiftHoursAccumulationSnapshot.EMPTY,
    val dailyAccumulationAfter: ShiftHoursAccumulationSnapshot = ShiftHoursAccumulationSnapshot.EMPTY,
    val weeklyAccumulationBefore: ShiftHoursAccumulationSnapshot = ShiftHoursAccumulationSnapshot.EMPTY,
    val weeklyAccumulationAfter: ShiftHoursAccumulationSnapshot = ShiftHoursAccumulationSnapshot.EMPTY,
) {
    val regularSeconds: Long get() = secondsFor(ShiftHoursType.REGULAR)
    val baseSeconds: Long get() = secondsFor(ShiftHoursType.BASE)
    val dailyOvertimeSeconds: Long get() = secondsFor(ShiftHoursType.DAILY_OVERTIME)
    val dailyDoubleOvertimeSeconds: Long get() = secondsFor(ShiftHoursType.DAILY_DOUBLE_OVERTIME)
    val weeklyOvertimeSeconds: Long get() = secondsFor(ShiftHoursType.WEEKLY_OVERTIME)
    val weeklyDoubleOvertimeSeconds: Long get() = secondsFor(ShiftHoursType.WEEKLY_DOUBLE_OVERTIME)
    val seventhDayOvertimeSeconds: Long get() = secondsFor(ShiftHoursType.SEVENTH_DAY_OVERTIME)
    val seventhDayDoubleOvertimeSeconds: Long get() = secondsFor(ShiftHoursType.SEVENTH_DAY_DOUBLE_OVERTIME)
    val holidaySeconds: Long get() = secondsFor(ShiftHoursType.HOLIDAY)

    /**
     * Physical elapsed/included time. In Pyramid mode category totals can
     * intentionally exceed this value because classifications overlap.
     *
     * Tiempo físico transcurrido/incluido. En Pyramid los totales por
     * categoría pueden exceder este valor porque las clasificaciones se solapan.
     */
    val totalSeconds: Long
        get() = segments.sumOf { it.durationSeconds }

    private fun secondsFor(type: ShiftHoursType): Long =
        segments
            .filter { type in it.classifications }
            .sumOf { it.durationSeconds }
}
