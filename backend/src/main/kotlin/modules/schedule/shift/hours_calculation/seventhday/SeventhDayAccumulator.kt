package com.modules.schedule.shift.hours_calculation.seventhday

import java.time.Instant

/**
 * Tracks the distinct calculation days accumulated by one Employee inside
 * one operational week.
 *
 * Rastrea los días de cálculo distintos acumulados por un Employee dentro
 * de una semana operacional.
 *
 * Calculation-day identity is represented exclusively by the UTC day start
 * resolved by PostgreSQL.
 *
 * La identidad del día de cálculo se representa exclusivamente mediante
 * el inicio UTC del día resuelto por PostgreSQL.
 *
 * Kotlin must never calculate or infer the corresponding day end.
 *
 * Kotlin nunca debe calcular ni inferir el final correspondiente del día.
 *
 * This is important for DST because a local calendar day can represent
 * 23, 24 or 25 hours in UTC.
 *
 * Esto es importante para DST porque un día calendario local puede
 * representar 23, 24 o 25 horas en UTC.
 */
class SeventhDayAccumulator {

    /**
     * Distinct PostgreSQL-resolved calculation-day starts already
     * accumulated.
     *
     * Inicios de días de cálculo distintos resueltos por PostgreSQL que ya
     * fueron acumulados.
     */
    private val accumulatedDayStartsUtc =
        linkedSetOf<Instant>()

    /**
     * Number of distinct calculation days accumulated so far.
     *
     * Número de días de cálculo distintos acumulados hasta el momento.
     */
    val accumulatedDayCount: Int
        get() =
            accumulatedDayStartsUtc.size

    /**
     * Determines whether the supplied calculation day must be treated as
     * the Employee's seventh accumulated day.
     *
     * Determina si el día de cálculo recibido debe tratarse como el séptimo
     * día acumulado del Employee.
     *
     * If the same day was already registered, its existing Seventh Day
     * state remains stable for additional Shifts on that day.
     *
     * Si el mismo día ya fue registrado, su estado Seventh Day permanece
     * estable para Shifts adicionales en ese mismo día.
     */
    fun isSeventhDay(
        dayStartUtc: Instant,
    ): Boolean {

        /*
         * Once a registered day is the seventh distinct day, subsequent
         * Shifts on that same day must also remain Seventh Day.
         *
         * Una vez que un día registrado es el séptimo día distinto, los
         * Shifts posteriores del mismo día también deben continuar siendo
         * Seventh Day.
         */
        if (
            dayStartUtc in
            accumulatedDayStartsUtc
        ) {
            val dayIndex =
                accumulatedDayStartsUtc
                    .indexOf(
                        dayStartUtc
                    )

            return dayIndex >=
                    SIX_PREVIOUS_DAYS
        }

        /*
         * A new day is Seventh Day when six distinct calculation days have
         * already been accumulated before it.
         *
         * Un día nuevo es Seventh Day cuando ya se acumularon seis días de
         * cálculo distintos antes de él.
         */
        return accumulatedDayCount >=
                SIX_PREVIOUS_DAYS
    }

    /**
     * Registers one calculation day.
     *
     * Registra un día de cálculo.
     *
     * Registering the same day multiple times is idempotent.
     *
     * Registrar el mismo día varias veces es idempotente.
     */
    fun add(
        dayStartUtc: Instant,
    ) {

        accumulatedDayStartsUtc +=
            dayStartUtc
    }

    /**
     * Returns whether a calculation day has already been registered.
     *
     * Devuelve si un día de cálculo ya fue registrado.
     */
    fun contains(
        dayStartUtc: Instant,
    ): Boolean =
        dayStartUtc in
                accumulatedDayStartsUtc

    companion object {

        /**
         * Six accumulated days must exist before the next distinct day can
         * become Seventh Day.
         *
         * Deben existir seis días acumulados antes de que el siguiente día
         * distinto pueda convertirse en Seventh Day.
         */
        private const val SIX_PREVIOUS_DAYS =
            6
    }
}