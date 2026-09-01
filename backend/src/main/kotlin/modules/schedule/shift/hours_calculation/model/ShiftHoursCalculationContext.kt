package com.modules.schedule.shift.hours_calculation.model

/**
 * Defines the explicit context for one Shift Hours calculation.
 *
 * Define el contexto explícito para un cálculo de Shift Hours.
 *
 * The context tells the calculation engine which independent timeline
 * is being evaluated.
 *
 * El contexto indica al motor de cálculo qué timeline independiente
 * está siendo evaluado.
 *
 * The context must not infer the timeline from Shift lifecycle status,
 * clock values, or any other Shift property.
 *
 * El contexto no debe inferir el timeline a partir del lifecycle status
 * del Shift, valores de clock ni ninguna otra propiedad del Shift.
 *
 * Accumulation basis is intentionally not part of this context.
 * WORKED and PROJECTED are properties of accumulation intervals and a
 * single calculation may eventually contain both.
 *
 * El accumulation basis intencionalmente no forma parte de este
 * contexto. WORKED y PROJECTED son propiedades de los intervalos de
 * acumulación y un mismo cálculo eventualmente puede contener ambos.
 */
data class ShiftHoursCalculationContext(
    val timeline: ShiftHoursCalculationTimeline,
)