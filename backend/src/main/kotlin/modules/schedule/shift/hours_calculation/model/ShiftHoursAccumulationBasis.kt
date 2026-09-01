package com.modules.schedule.shift.hours_calculation.model

/**
 * Defines how a block of time contributes to overtime accumulation.
 *
 * Define cómo un bloque de tiempo contribuye a la acumulación
 * de overtime.
 *
 * WORKED represents actual time that has already been worked.
 *
 * WORKED representa tiempo real que ya fue trabajado.
 *
 * PROJECTED represents time that is expected to be worked but has not
 * necessarily occurred yet.
 *
 * PROJECTED representa tiempo que se espera trabajar pero que todavía
 * no necesariamente ha ocurrido.
 *
 * This concept is intentionally independent from the calculation
 * timeline.
 *
 * Este concepto es intencionalmente independiente del timeline de
 * cálculo.
 *
 * For example, a Payroll timeline may eventually contain worked time,
 * projected time, or both depending on the calculation context.
 *
 * Por ejemplo, un timeline de Payroll eventualmente puede contener
 * tiempo worked, projected o ambos dependiendo del contexto de cálculo.
 */
enum class ShiftHoursAccumulationBasis {

    /**
     * Actual time that contributes to worked accumulation.
     *
     * Tiempo real que contribuye a la acumulación worked.
     */
    WORKED,

    /**
     * Future or estimated time that contributes to projected
     * accumulation.
     *
     * Tiempo futuro o estimado que contribuye a la acumulación
     * projected.
     */
    PROJECTED,
}