package com.modules.schedule.shift.hours_calculation.persistence

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * Main persisted hour type for a calculation period.
 *
 * Tipo principal de horas persistido para un período de cálculo.
 *
 * Daily, Weekly and Seventh-Day are intentionally not main types. They are
 * persisted as OT/DBL subtypes.
 *
 * Daily, Weekly y Seventh-Day intencionalmente no son tipos principales. Se
 * persisten como subtipos de OT/DBL.
 */
enum class ShiftHoursPersistedType {
    REGULAR,
    BASE,
    OT,
    DBL,
    HOLIDAY,
}

/**
 * Rule that originated an OT or DBL classification.
 *
 * Regla que originó una clasificación OT o DBL.
 */
enum class ShiftHoursPersistedSubtype {
    DAILY,
    WEEKLY,
    SEVENTH_DAY,
}

/**
 * Complete persistable calculation for one Shift and one timeline.
 *
 * Cálculo persistible completo para un Shift y un timeline.
 */
data class ShiftHoursPersistedCalculation(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val employeeId: UUID?,
    val timeline: ShiftHoursCalculationTimeline,
    val workedHours: BigDecimal,
    val projectedHours: BigDecimal,
    val durationHours: BigDecimal,
    val periods: List<ShiftHoursPersistedPeriod>,
    val calculatedAt: Instant,
)

/**
 * Persistable calculation period. isProcessed is always false for a newly
 * calculated period; the repository/database owns preservation of existing
 * processed periods.
 *
 * Período de cálculo persistible. isProcessed siempre es false para un período
 * recién calculado; el repository/database controla la preservación de los
 * períodos procesados existentes.
 */
data class ShiftHoursPersistedPeriod(
    val id: UUID,
    val sequence: Int,
    val calculationDayStartUtc: Instant,
    val operationalWeekStartUtc: Instant,
    val startUtc: Instant,
    val endUtc: Instant,
    val workedHours: BigDecimal,
    val projectedHours: BigDecimal,
    val durationHours: BigDecimal,
    val previousDailyWorkedHours: BigDecimal,
    val previousDailyProjectedHours: BigDecimal,
    val previousWeeklyWorkedHours: BigDecimal,
    val previousWeeklyProjectedHours: BigDecimal,
    val resultingDailyWorkedHours: BigDecimal,
    val resultingDailyProjectedHours: BigDecimal,
    val resultingWeeklyWorkedHours: BigDecimal,
    val resultingWeeklyProjectedHours: BigDecimal,
    val isProcessed: Boolean = false,
    val hours: List<ShiftHoursPersistedHours>,
)

/**
 * One physical/main classification row for a period.
 *
 * Una fila de clasificación física/principal para un período.
 */
data class ShiftHoursPersistedHours(
    val id: UUID,
    val type: ShiftHoursPersistedType,
    val hours: BigDecimal,
    val subtypes: List<ShiftHoursPersistedHoursSubtype> = emptyList(),
)

/**
 * OT/DBL rule classification. Subtype totals may overlap when Pyramid OT is
 * enabled and therefore are not required to sum to the parent hours.
 *
 * Clasificación de regla OT/DBL. Los totales de subtipos pueden superponerse
 * cuando Pyramid OT está activo y por ello no tienen que sumar las horas padre.
 */
data class ShiftHoursPersistedHoursSubtype(
    val id: UUID,
    val subtype: ShiftHoursPersistedSubtype,
    val hours: BigDecimal,
)
