package com.modules.schedule.shift.hours_calculation.model

import java.math.BigDecimal

/**
 * Reglas de Overtime que necesita el motor de horas.
 *
 * Solo almacenamos:
 *
 * - si la regla está activa
 * - threshold de horas
 *
 * Los multipliers monetarios no participan en esta
 * primera versión.
 */
data class ShiftHoursOvertimeRulesInput(

    /*
     * ------------------------------------------------
     * Daily OT
     * ------------------------------------------------
     */

    val dailyOtActive: Boolean,

    val dailyOtMinHours: BigDecimal?,

    /*
     * ------------------------------------------------
     * Daily Double OT
     * ------------------------------------------------
     */

    val dailyDoubleOtActive: Boolean,

    val dailyDoubleOtMinHours: BigDecimal?,

    /*
     * ------------------------------------------------
     * Weekly OT
     * ------------------------------------------------
     */

    val weeklyOtActive: Boolean,

    val weeklyOtMinHours: BigDecimal?,

    /*
     * ------------------------------------------------
     * Weekly Double OT
     * ------------------------------------------------
     */

    val weeklyDoubleOtActive: Boolean,

    val weeklyDoubleOtMinHours: BigDecimal?,

    /*
     * ------------------------------------------------
     * Seventh Day OT
     * ------------------------------------------------
     */

    val seventhDayOtActive: Boolean,

    val seventhDayOtMinHours: BigDecimal?,

    /*
     * ------------------------------------------------
     * Seventh Day Double OT
     * ------------------------------------------------
     */

    val seventhDayDoubleOtActive: Boolean,

    val seventhDayDoubleOtMinHours: BigDecimal?,

    /*
     * ------------------------------------------------
     * Pyramid
     * ------------------------------------------------
     */

    val allowPyramidOt: Boolean,
)