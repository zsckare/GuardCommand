package com.modules.schedule.shift.hours_calculation.model

/**
 * Immutable snapshot of accumulated WORKED and PROJECTED time.
 *
 * Snapshot inmutable del tiempo acumulado WORKED y PROJECTED.
 *
 * This model represents the state of an accumulator at a specific
 * moment during the Shift Hours calculation.
 *
 * Este modelo representa el estado de un acumulador en un momento
 * específico durante el cálculo de Shift Hours.
 *
 * It intentionally keeps WORKED and PROJECTED separated while also
 * exposing their combined total.
 *
 * Intencionalmente mantiene WORKED y PROJECTED separados, además de
 * exponer su total combinado.
 */
data class ShiftHoursAccumulationSnapshot(
    val workedSeconds: Long,
    val projectedSeconds: Long,
) {

    init {
        require(workedSeconds >= 0L) {
            "Worked seconds cannot be negative."
        }

        require(projectedSeconds >= 0L) {
            "Projected seconds cannot be negative."
        }
    }

    /**
     * Combined amount of WORKED and PROJECTED accumulated time.
     *
     * Cantidad combinada de tiempo acumulado WORKED y PROJECTED.
     */
    val accumulatedSeconds: Long
        get() =
            workedSeconds +
                    projectedSeconds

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