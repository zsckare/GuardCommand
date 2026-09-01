package com.modules.schedule.shift.hours_calculation.timeline

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationBasis
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput

/**
 * Produces accumulation intervals for the Scheduled calculation
 * timeline.
 *
 * Produce intervalos de acumulación para el timeline de cálculo
 * Scheduled.
 *
 * This provider is intentionally specific to Scheduled calculations.
 * It does not define a global relationship between Scheduled and
 * PROJECTED.
 *
 * Este provider es intencionalmente específico para cálculos Scheduled.
 * No define una relación global entre Scheduled y PROJECTED.
 *
 * In the current Scheduled calculation, the complete scheduled Shift
 * interval contributes as PROJECTED time.
 *
 * En el cálculo Scheduled actual, el intervalo programado completo del
 * Shift contribuye como tiempo PROJECTED.
 *
 * Future calculation contexts may represent Scheduled intervals
 * differently without changing the semantics of Payroll or Billing.
 *
 * Futuros contextos de cálculo pueden representar los intervalos
 * Scheduled de manera diferente sin cambiar la semántica de Payroll
 * o Billing.
 */
class ScheduledShiftHoursIntervalProvider {

    /**
     * Builds the accumulation intervals for one Scheduled Shift.
     *
     * Construye los intervalos de acumulación para un Shift Scheduled.
     *
     * PostgreSQL already provides the temporal boundaries in UTC.
     * This provider must not reconstruct local dates, timezones, or
     * calendar boundaries.
     *
     * PostgreSQL ya proporciona las fronteras temporales en UTC.
     * Este provider no debe reconstruir fechas locales, timezones ni
     * fronteras de calendario.
     */
    fun resolve(
        shift: ShiftHoursCalculationInput,
    ): List<ShiftHoursAccumulationInterval> {

        require(
            shift.scheduledEndUtc >
                    shift.scheduledStartUtc
        ) {
            "Scheduled Shift end must be after start."
        }

        return listOf(
            ShiftHoursAccumulationInterval(
                startUtc =
                    shift.scheduledStartUtc,
                endUtc =
                    shift.scheduledEndUtc,
                basis =
                    ShiftHoursAccumulationBasis.PROJECTED,
            )
        )
    }
}