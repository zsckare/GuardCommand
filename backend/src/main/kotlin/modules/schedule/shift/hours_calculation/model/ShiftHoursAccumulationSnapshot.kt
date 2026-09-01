package com.modules.schedule.shift.hours_calculation.model

/**
 * Immutable snapshot of Worked and Projected accumulated time.
 *
 * Snapshot inmutable del tiempo acumulado Worked y Projected.
 *
 * Worked and Projected are intentionally stored separately because
 * different calculation timelines may contribute different kinds of
 * time while overtime thresholds operate over their combined total.
 *
 * Worked y Projected se almacenan intencionalmente por separado porque
 * diferentes timelines de cálculo pueden contribuir distintos tipos de
 * tiempo, mientras que los thresholds de overtime operan sobre el total
 * combinado.
 */
data class ShiftHoursAccumulationSnapshot(
    val workedSeconds: Long,
    val projectedSeconds: Long,
) {

    init {
        require(workedSeconds >= 0L) {
            "Worked accumulated seconds cannot be negative."
        }

        require(projectedSeconds >= 0L) {
            "Projected accumulated seconds cannot be negative."
        }
    }

    /**
     * Total accumulated time participating in overtime thresholds.
     *
     * Tiempo acumulado total que participa en los thresholds de overtime.
     */
    val accumulatedSeconds: Long
        get() =
            Math.addExact(
                workedSeconds,
                projectedSeconds,
            )

    companion object {

        /**
         * Empty accumulation snapshot.
         *
         * Snapshot de acumulación vacío.
         */
        val EMPTY =
            ShiftHoursAccumulationSnapshot(
                workedSeconds = 0L,
                projectedSeconds = 0L,
            )
    }
}