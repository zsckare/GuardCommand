package com.modules.schedule.shift.hours_calculation.model

/**
 * Defines the independent time timeline being calculated.
 *
 * Define el timeline temporal independiente que se está calculando.
 *
 * A timeline determines which temporal boundaries are used by the
 * calculation. It does not determine whether those intervals are
 * WORKED or PROJECTED.
 *
 * Un timeline determina qué fronteras temporales utiliza el cálculo.
 * No determina si esos intervalos son WORKED o PROJECTED.
 *
 * Timeline and accumulation basis are intentionally separate concepts.
 *
 * Timeline y accumulation basis son conceptos intencionalmente
 * separados.
 */
enum class ShiftHoursCalculationTimeline {

    /**
     * Scheduled Shift timeline.
     *
     * Timeline programado del Shift.
     *
     * Uses the scheduled temporal boundaries supplied by PostgreSQL.
     *
     * Utiliza las fronteras temporales scheduled proporcionadas por
     * PostgreSQL.
     */
    SCHEDULED,

    /**
     * Payroll calculation timeline.
     *
     * Timeline de cálculo de Payroll.
     *
     * Uses Payroll-specific temporal boundaries and rules.
     *
     * Utiliza fronteras temporales y reglas específicas de Payroll.
     */
    PAYROLL,

    /**
     * Billing calculation timeline.
     *
     * Timeline de cálculo de Billing.
     *
     * Uses Billing-specific temporal boundaries and rules.
     *
     * Utiliza fronteras temporales y reglas específicas de Billing.
     */
    BILLING,
}