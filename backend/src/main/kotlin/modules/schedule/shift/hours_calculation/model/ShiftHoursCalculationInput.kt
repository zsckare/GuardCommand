package com.modules.schedule.shift.hours_calculation.model

import java.time.Instant
import java.util.UUID

/**
 * Raw input consumed by the Shift Hours Calculation engine.
 *
 * Input crudo consumido por el motor de Shift Hours Calculation.
 *
 * All calculation timestamps are represented as Instant.
 *
 * Todos los timestamps usados para cálculo se representan como Instant.
 *
 * PostgreSQL is responsible for resolving timezone-sensitive calendar
 * boundaries before the data reaches Kotlin.
 *
 * PostgreSQL es responsable de resolver las fronteras de calendario
 * sensibles al timezone antes de que los datos lleguen a Kotlin.
 */
data class ShiftHoursCalculationInput(

    /*
     * -------------------------------------------------------------
     * Identity
     * -------------------------------------------------------------
     *
     * Identidad.
     * -------------------------------------------------------------
     */

    val shiftId: UUID,

    val companyId: UUID,

    val branchId: UUID,

    val clientId: UUID,

    val locationId: UUID,

    val employeeId: UUID?,

    /*
     * -------------------------------------------------------------
     * Location context
     * -------------------------------------------------------------
     *
     * Contexto de Location.
     * -------------------------------------------------------------
     *
     * The timezone remains available as contextual information,
     * but the calculation engine must not reconstruct temporal
     * boundaries from it.
     *
     * El timezone permanece disponible como información contextual,
     * pero el motor de cálculo no debe reconstruir fronteras temporales
     * a partir de él.
     */

    val locationTimezone: String,

    val locationState: String?,

    /*
     * -------------------------------------------------------------
     * Scheduled timeline
     * -------------------------------------------------------------
     *
     * Timeline Scheduled.
     * -------------------------------------------------------------
     */

    /**
     * Absolute start of the Scheduled interval.
     *
     * Inicio absoluto del intervalo Scheduled.
     */
    val scheduledStartUtc: Instant,

    /**
     * Absolute end of the Scheduled interval.
     *
     * Fin absoluto del intervalo Scheduled.
     */
    val scheduledEndUtc: Instant,

    /**
     * UTC boundary representing the beginning of the local calendar day
     * that contains scheduledStartUtc.
     *
     * Frontera UTC que representa el inicio del día calendario local que
     * contiene scheduledStartUtc.
     */
    val scheduledDayStartUtc: Instant,

    /**
     * UTC boundary representing the exclusive end of the local calendar
     * day that contains scheduledStartUtc.
     *
     * Frontera UTC que representa el final exclusivo del día calendario
     * local que contiene scheduledStartUtc.
     */
    val scheduledDayEndUtc: Instant,

    /*
     * -------------------------------------------------------------
     * Attendance timeline
     * -------------------------------------------------------------
     *
     * Timeline de Attendance.
     * -------------------------------------------------------------
     */

    val employeeClockInUtc: Instant?,

    val employeeClockOutUtc: Instant?,

    /*
     * -------------------------------------------------------------
     * Payroll timeline
     * -------------------------------------------------------------
     *
     * Timeline de Payroll.
     * -------------------------------------------------------------
     *
     * Payroll is independent from Scheduled and Attendance.
     *
     * Payroll es independiente de Scheduled y Attendance.
     */

    val payrollClockInUtc: Instant?,

    val payrollClockOutUtc: Instant?,

    /**
     * UTC start of the local calendar day containing payrollClockInUtc.
     *
     * Inicio UTC del día calendario local que contiene payrollClockInUtc.
     *
     * Null when the Payroll timeline does not have a clock-in.
     *
     * Null cuando el timeline de Payroll no tiene clock-in.
     */
    val payrollDayStartUtc: Instant?,

    /**
     * Exclusive UTC end of the Payroll calendar day.
     *
     * Fin UTC exclusivo del día calendario de Payroll.
     */
    val payrollDayEndUtc: Instant?,

    /*
     * -------------------------------------------------------------
     * Billing timeline
     * -------------------------------------------------------------
     *
     * Timeline de Billing.
     * -------------------------------------------------------------
     *
     * Billing is independent from both Scheduled and Payroll.
     *
     * Billing es independiente tanto de Scheduled como de Payroll.
     */

    val billingClockInUtc: Instant?,

    val billingClockOutUtc: Instant?,

    /**
     * UTC start of the local calendar day containing billingClockInUtc.
     *
     * Inicio UTC del día calendario local que contiene billingClockInUtc.
     *
     * Null when the Billing timeline does not have a clock-in.
     *
     * Null cuando el timeline de Billing no tiene clock-in.
     */
    val billingDayStartUtc: Instant?,

    /**
     * Exclusive UTC end of the Billing calendar day.
     *
     * Fin UTC exclusivo del día calendario de Billing.
     */
    val billingDayEndUtc: Instant?,

    /*
     * -------------------------------------------------------------
     * Breaks
     * -------------------------------------------------------------
     *
     * Breaks.
     * -------------------------------------------------------------
     */

    val breaks: List<ShiftHoursBreakInput>,

    /*
     * -------------------------------------------------------------
     * Overtime rules
     * -------------------------------------------------------------
     *
     * Reglas de Overtime.
     * -------------------------------------------------------------
     */

    val overtimeRules: ShiftHoursOvertimeRulesInput?,

    /*
     * -------------------------------------------------------------
     * Operational week
     * -------------------------------------------------------------
     *
     * Semana operacional.
     * -------------------------------------------------------------
     */

    val operationalWeek: ShiftHoursOperationalWeekInput,

    /*
     * -------------------------------------------------------------
     * Daily splitting configuration
     * -------------------------------------------------------------
     *
     * Configuración de división diaria.
     * -------------------------------------------------------------
     */

    val payrollSplitDay: Boolean,

    val billingSplitDay: Boolean,

    /*
     * -------------------------------------------------------------
     * Shift state
     * -------------------------------------------------------------
     *
     * Estado del Shift.
     * -------------------------------------------------------------
     */

    val lifecycleStatus: String,

    val publicationStatus: String,

    /*
     * -------------------------------------------------------------
     * Target marker
     * -------------------------------------------------------------
     *
     * Marcador de Shift objetivo.
     * -------------------------------------------------------------
     */

    val isTargetShift: Boolean,
)