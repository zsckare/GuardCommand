package com.modules.schedule.shift.hours_calculation.model

import java.time.Instant
import java.util.UUID

/**
 * Raw Break information required by Shift Hours Calculation.
 *
 * Información raw de Break requerida por Shift Hours Calculation.
 *
 * Scheduled Break boundaries are already resolved to UTC by PostgreSQL.
 *
 * Las fronteras programadas del Break ya son resueltas a UTC por
 * PostgreSQL.
 */
data class ShiftHoursBreakInput(
    val breakId: UUID,
    val breakTypeId: UUID,
    val breakTypeCode: String,
    val breakTypeName: String,

    /**
     * Scheduled Break timeline in UTC.
     *
     * Timeline programado del Break en UTC.
     */
    val scheduledStartUtc: Instant?,
    val scheduledEndUtc: Instant?,

    /**
     * Configured Break duration.
     *
     * Duración configurada del Break.
     */
    val durationMinutes: Int?,

    /**
     * Actual Employee Break attendance timestamps.
     *
     * Timestamps reales de asistencia del Employee durante el Break.
     */
    val employeeClockInUtc: Instant?,
    val employeeClockOutUtc: Instant?,

    /**
     * Determines how this Break affects Payroll calculations.
     *
     * Determina cómo afecta este Break los cálculos de Payroll.
     */
    val payrollTreatment: String?,

    /**
     * Determines how this Break affects Billing calculations.
     *
     * Determina cómo afecta este Break los cálculos de Billing.
     */
    val billingTreatment: String?,
)