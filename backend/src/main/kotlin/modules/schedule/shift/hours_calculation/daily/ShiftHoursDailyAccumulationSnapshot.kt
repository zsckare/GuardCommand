package com.modules.schedule.shift.hours_calculation.model

import java.time.Instant

/**
 * Captures Daily accumulation state for one PostgreSQL-resolved
 * calculation day while processing one Shift.
 *
 * Captura el estado de acumulación Daily para un día de cálculo resuelto
 * por PostgreSQL mientras se procesa un Shift.
 *
 * A Shift can contribute to more than one calculation day when it crosses
 * one or more calendar-day boundaries.
 *
 * Un Shift puede contribuir a más de un día de cálculo cuando cruza una o
 * más fronteras de día calendario.
 *
 * calculationDayStartUtc is the stable identity of the calculation day.
 *
 * calculationDayStartUtc es la identidad estable del día de cálculo.
 *
 * Kotlin must never reconstruct this value from timezone information.
 *
 * Kotlin nunca debe reconstruir este valor utilizando información de
 * timezone.
 */
data class ShiftHoursDailyAccumulationSnapshot(

    /**
     * PostgreSQL-resolved UTC start of the calculation day.
     *
     * Inicio UTC del día de cálculo resuelto por PostgreSQL.
     */
    val calculationDayStartUtc: Instant,

    /**
     * Accumulation before this Shift contributes its effective intervals
     * to this calculation day.
     *
     * Acumulación antes de que este Shift contribuya sus intervalos
     * efectivos a este día de cálculo.
     */
    val before: ShiftHoursAccumulationSnapshot,

    /**
     * Accumulation after this Shift contributes its effective intervals
     * to this calculation day.
     *
     * Acumulación después de que este Shift contribuya sus intervalos
     * efectivos a este día de cálculo.
     */
    val after: ShiftHoursAccumulationSnapshot,
) {

    init {

        require(
            after.workedSeconds >=
                    before.workedSeconds
        ) {
            "Daily WORKED accumulation cannot decrease."
        }

        require(
            after.projectedSeconds >=
                    before.projectedSeconds
        ) {
            "Daily PROJECTED accumulation cannot decrease."
        }
    }

    /**
     * WORKED seconds contributed by this Shift to this calculation day.
     *
     * Segundos WORKED aportados por este Shift a este día de cálculo.
     */
    val contributedWorkedSeconds: Long
        get() =
            after.workedSeconds -
                    before.workedSeconds

    /**
     * PROJECTED seconds contributed by this Shift to this calculation
     * day.
     *
     * Segundos PROJECTED aportados por este Shift a este día de cálculo.
     */
    val contributedProjectedSeconds: Long
        get() =
            after.projectedSeconds -
                    before.projectedSeconds

    /**
     * Total effective seconds contributed by this Shift to this
     * calculation day.
     *
     * Total de segundos efectivos aportados por este Shift a este día de
     * cálculo.
     */
    val contributedSeconds: Long
        get() =
            contributedWorkedSeconds +
                    contributedProjectedSeconds
}