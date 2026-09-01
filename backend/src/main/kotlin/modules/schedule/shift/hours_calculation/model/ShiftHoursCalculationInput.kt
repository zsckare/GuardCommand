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
 *
 * Kotlin must never reconstruct calendar boundaries from
 * locationTimezone.
 *
 * Kotlin nunca debe reconstruir fronteras de calendario a partir de
 * locationTimezone.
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
     * The timezone remains available as contextual/debug information.
     *
     * El timezone permanece disponible como información contextual y
     * de debugging.
     *
     * Temporal boundaries must already have been resolved by PostgreSQL.
     *
     * Las fronteras temporales ya deben haber sido resueltas por
     * PostgreSQL.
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
     * Absolute exclusive end of the Scheduled interval.
     *
     * Fin absoluto exclusivo del intervalo Scheduled.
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

    /**
     * Local-calendar midnight boundaries strictly inside the Scheduled
     * interval, already resolved to UTC by PostgreSQL.
     *
     * Fronteras de medianoche del calendario local estrictamente dentro
     * del intervalo Scheduled, ya convertidas a UTC por PostgreSQL.
     *
     * Example:
     *
     * Scheduled:
     *   22:00Z -> 08:00Z
     *
     * PostgreSQL-resolved local midnight:
     *   05:00Z
     *
     * Result:
     *   [05:00Z]
     *
     * These boundaries are used to split one Shift across multiple Daily
     * calculation buckets without performing timezone calculations in
     * Kotlin.
     *
     * Estas fronteras permiten dividir un Shift entre varios buckets de
     * cálculo Daily sin realizar cálculos de timezone en Kotlin.
     */
    val scheduledDayBoundariesUtc: List<Instant>,

    /*
     * -------------------------------------------------------------
     * Attendance timeline
     * -------------------------------------------------------------
     *
     * Timeline de Attendance.
     * -------------------------------------------------------------
     *
     * Attendance describes when the Employee actually worked.
     *
     * Attendance describe cuándo trabajó realmente el Employee.
     *
     * It is independent from Scheduled, Payroll and Billing.
     *
     * Es independiente de Scheduled, Payroll y Billing.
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
     * Null when the Payroll timeline does not have a Clock In.
     *
     * Null cuando el timeline de Payroll no tiene Clock In.
     */
    val payrollDayStartUtc: Instant?,

    /**
     * Exclusive UTC end of the local calendar day containing
     * payrollClockInUtc.
     *
     * Fin UTC exclusivo del día calendario local que contiene
     * payrollClockInUtc.
     *
     * Null when the Payroll timeline does not have a Clock In.
     *
     * Null cuando el timeline de Payroll no tiene Clock In.
     */
    val payrollDayEndUtc: Instant?,

    /**
     * Local-calendar midnight boundaries strictly inside the Payroll
     * interval, already resolved to UTC by PostgreSQL.
     *
     * Fronteras de medianoche del calendario local estrictamente dentro
     * del intervalo Payroll, ya convertidas a UTC por PostgreSQL.
     *
     * The list can exist independently from payrollSplitDay.
     *
     * La lista puede existir independientemente de payrollSplitDay.
     *
     * The configuration flag determines whether the Payroll calculation
     * actually applies these boundaries.
     *
     * El flag de configuración determina si el cálculo Payroll aplica
     * realmente estas fronteras.
     */
    val payrollDayBoundariesUtc: List<Instant>,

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
     * Null when the Billing timeline does not have a Clock In.
     *
     * Null cuando el timeline de Billing no tiene Clock In.
     */
    val billingDayStartUtc: Instant?,

    /**
     * Exclusive UTC end of the local calendar day containing
     * billingClockInUtc.
     *
     * Fin UTC exclusivo del día calendario local que contiene
     * billingClockInUtc.
     *
     * Null when the Billing timeline does not have a Clock In.
     *
     * Null cuando el timeline de Billing no tiene Clock In.
     */
    val billingDayEndUtc: Instant?,

    /**
     * Local-calendar midnight boundaries strictly inside the Billing
     * interval, already resolved to UTC by PostgreSQL.
     *
     * Fronteras de medianoche del calendario local estrictamente dentro
     * del intervalo Billing, ya convertidas a UTC por PostgreSQL.
     *
     * The list can exist independently from billingSplitDay.
     *
     * La lista puede existir independientemente de billingSplitDay.
     *
     * The configuration flag determines whether the Billing calculation
     * actually applies these boundaries.
     *
     * El flag de configuración determina si el cálculo Billing aplica
     * realmente estas fronteras.
     */
    val billingDayBoundariesUtc: List<Instant>,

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
     *
     * Scheduled always follows its PostgreSQL-resolved calculation-day
     * boundaries for Daily overtime classification.
     *
     * Scheduled siempre sigue sus fronteras de día de cálculo resueltas
     * por PostgreSQL para la clasificación de Daily overtime.
     *
     * Payroll and Billing have explicit configuration flags because their
     * business timelines may intentionally continue through midnight.
     *
     * Payroll y Billing tienen flags explícitos porque sus timelines de
     * negocio pueden continuar intencionalmente después de medianoche.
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
) {

    init {

        /*
         * Scheduled is required and must always represent a valid
         * half-open interval.
         *
         * Scheduled es requerido y siempre debe representar un intervalo
         * semiabierto válido.
         */
        require(
            scheduledEndUtc >
                    scheduledStartUtc
        ) {
            "Scheduled end must be after Scheduled start."
        }

        require(
            scheduledDayEndUtc >
                    scheduledDayStartUtc
        ) {
            "Scheduled day end must be after Scheduled day start."
        }

        validateBoundaries(
            timelineName =
                "Scheduled",
            startUtc =
                scheduledStartUtc,
            endUtc =
                scheduledEndUtc,
            boundariesUtc =
                scheduledDayBoundariesUtc,
        )

        /*
         * Payroll day metadata must be complete or completely absent.
         *
         * Los metadatos de día Payroll deben estar completos o
         * completamente ausentes.
         */
        require(
            (payrollDayStartUtc == null) ==
                    (payrollDayEndUtc == null)
        ) {
            "Payroll day start and end must both be present or both be null."
        }

        if (
            payrollDayStartUtc != null &&
            payrollDayEndUtc != null
        ) {
            require(
                payrollDayEndUtc >
                        payrollDayStartUtc
            ) {
                "Payroll day end must be after Payroll day start."
            }
        }

        validateOptionalTimeline(
            timelineName =
                "Payroll",
            startUtc =
                payrollClockInUtc,
            endUtc =
                payrollClockOutUtc,
            boundariesUtc =
                payrollDayBoundariesUtc,
        )

        /*
         * Billing day metadata must be complete or completely absent.
         *
         * Los metadatos de día Billing deben estar completos o
         * completamente ausentes.
         */
        require(
            (billingDayStartUtc == null) ==
                    (billingDayEndUtc == null)
        ) {
            "Billing day start and end must both be present or both be null."
        }

        if (
            billingDayStartUtc != null &&
            billingDayEndUtc != null
        ) {
            require(
                billingDayEndUtc >
                        billingDayStartUtc
            ) {
                "Billing day end must be after Billing day start."
            }
        }

        validateOptionalTimeline(
            timelineName =
                "Billing",
            startUtc =
                billingClockInUtc,
            endUtc =
                billingClockOutUtc,
            boundariesUtc =
                billingDayBoundariesUtc,
        )
    }

    /**
     * Validates one optional timeline and its internal day boundaries.
     *
     * Valida un timeline opcional y sus fronteras internas de día.
     */
    private fun validateOptionalTimeline(
        timelineName: String,
        startUtc: Instant?,
        endUtc: Instant?,
        boundariesUtc: List<Instant>,
    ) {

        /*
         * An incomplete timeline cannot safely participate in interval
         * calculations.
         *
         * Un timeline incompleto no puede participar de forma segura en
         * cálculos de intervalos.
         */
        if (
            startUtc == null ||
            endUtc == null
        ) {
            require(
                boundariesUtc.isEmpty()
            ) {
                "$timelineName day boundaries must be empty when the " +
                        "$timelineName interval is incomplete."
            }

            return
        }

        require(
            endUtc >
                    startUtc
        ) {
            "$timelineName end must be after $timelineName start."
        }

        validateBoundaries(
            timelineName =
                timelineName,
            startUtc =
                startUtc,
            endUtc =
                endUtc,
            boundariesUtc =
                boundariesUtc,
        )
    }

    /**
     * Ensures boundaries are unique, ordered and strictly inside the
     * corresponding half-open interval.
     *
     * Garantiza que las fronteras sean únicas, estén ordenadas y se
     * encuentren estrictamente dentro del intervalo semiabierto
     * correspondiente.
     */
    private fun validateBoundaries(
        timelineName: String,
        startUtc: Instant,
        endUtc: Instant,
        boundariesUtc: List<Instant>,
    ) {

        var previousBoundary:
                Instant? =
            null

        boundariesUtc.forEach { boundary ->

            require(
                boundary >
                        startUtc &&
                        boundary <
                        endUtc
            ) {
                "$timelineName day boundary '$boundary' must be strictly " +
                        "inside [$startUtc, $endUtc)."
            }

            val previous =
                previousBoundary

            if (
                previous != null
            ) {
                require(
                    boundary >
                            previous
                ) {
                    "$timelineName day boundaries must be unique and " +
                            "strictly ordered."
                }
            }

            previousBoundary =
                boundary
        }
    }
}