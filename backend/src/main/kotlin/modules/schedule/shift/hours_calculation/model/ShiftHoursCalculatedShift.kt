package com.modules.schedule.shift.hours_calculation.model

/**
 * Combines the original calculation input with its calculated result.
 *
 * Combina el input original del cálculo con su resultado calculado.
 *
 * This is useful while the engine is being developed because logs
 * need both the raw Shift information and the generated segments.
 *
 * Esto es útil mientras desarrollamos el engine porque los logs
 * necesitan tanto la información original del Shift como los
 * segmentos generados.
 */
data class ShiftHoursCalculatedShift(
    val input: ShiftHoursCalculationInput,
    val result: ShiftHoursCalculationResult,
)