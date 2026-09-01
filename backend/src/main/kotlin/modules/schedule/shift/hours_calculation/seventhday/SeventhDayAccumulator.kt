package com.modules.schedule.shift.hours_calculation.seventhday

import java.time.Instant

/**
 * Tracks calculation days that already contain accumulated time for one
 * employee inside one operational week.
 *
 * Rastrea los días de cálculo que ya contienen tiempo acumulado para un
 * empleado dentro de una semana operacional.
 *
 * Day identity is represented exclusively by the UTC boundaries already
 * resolved by PostgreSQL.
 *
 * La identidad del día se representa exclusivamente mediante las
 * fronteras UTC ya resueltas por PostgreSQL.
 *
 * Kotlin must not reconstruct local dates or timezone boundaries.
 *
 * Kotlin no debe reconstruir fechas locales ni fronteras de timezone.
 */
class SeventhDayAccumulator {

    private val accumulatedDays =
        linkedSetOf<CalculationDayKey>()

    /**
     * Number of distinct calculation days that currently contain time.
     *
     * Número de días de cálculo distintos que actualmente contienen
     * tiempo.
     */
    val accumulatedDayCount: Int
        get() =
            accumulatedDays.size

    /**
     * Returns true when the supplied calculation day already contains
     * accumulated time.
     *
     * Retorna true cuando el día de cálculo proporcionado ya contiene
     * tiempo acumulado.
     */
    fun contains(
        dayStartUtc: Instant,
        dayEndUtc: Instant,
    ): Boolean {

        validateDayRange(
            dayStartUtc =
                dayStartUtc,
            dayEndUtc =
                dayEndUtc,
        )

        return accumulatedDays.contains(
            CalculationDayKey(
                startUtc =
                    dayStartUtc,
                endUtc =
                    dayEndUtc,
            )
        )
    }

    /**
     * Registers one calculation day as containing accumulated time.
     *
     * Registra un día de cálculo como un día que contiene tiempo
     * acumulado.
     *
     * Registering the same day more than once does not increase the day
     * count.
     *
     * Registrar el mismo día más de una vez no incrementa el contador de
     * días.
     */
    fun add(
        dayStartUtc: Instant,
        dayEndUtc: Instant,
    ) {

        validateDayRange(
            dayStartUtc =
                dayStartUtc,
            dayEndUtc =
                dayEndUtc,
        )

        accumulatedDays.add(
            CalculationDayKey(
                startUtc =
                    dayStartUtc,
                endUtc =
                    dayEndUtc,
            )
        )
    }

    /**
     * Determines whether the supplied day would become the seventh
     * distinct accumulated day in the current operational week.
     *
     * Determina si el día proporcionado se convertiría en el séptimo día
     * distinto con acumulación dentro de la semana operacional actual.
     *
     * If the current day was already registered, it remains the same
     * accumulated day and does not advance the count.
     *
     * Si el día actual ya fue registrado, continúa siendo el mismo día
     * acumulado y no incrementa el contador.
     */
    fun isSeventhDay(
        dayStartUtc: Instant,
        dayEndUtc: Instant,
    ): Boolean {

        validateDayRange(
            dayStartUtc =
                dayStartUtc,
            dayEndUtc =
                dayEndUtc,
        )

        val day =
            CalculationDayKey(
                startUtc =
                    dayStartUtc,
                endUtc =
                    dayEndUtc,
            )

        if (
            accumulatedDays.contains(
                day
            )
        ) {
            /*
             * If this day is already registered and six previous unique
             * days also exist, this Shift still belongs to the seventh
             * accumulated day.
             *
             * Si este día ya está registrado y también existen seis días
             * únicos anteriores, este Shift continúa perteneciendo al
             * séptimo día acumulado.
             */
            return accumulatedDays
                .toList()
                .indexOf(
                    day
                ) == 6
        }

        return accumulatedDays.size == 6
    }

    /**
     * Validates a calculation-day half-open range [start, end).
     *
     * Valida un rango de día de cálculo semiabierto [start, end).
     */
    private fun validateDayRange(
        dayStartUtc: Instant,
        dayEndUtc: Instant,
    ) {
        require(
            dayEndUtc >
                    dayStartUtc
        ) {
            "Calculation day end must be after start."
        }
    }

    /**
     * Identifies one calculation day using PostgreSQL-resolved UTC
     * boundaries.
     *
     * Identifica un día de cálculo utilizando las fronteras UTC resueltas
     * por PostgreSQL.
     */
    private data class CalculationDayKey(
        val startUtc: Instant,
        val endUtc: Instant,
    )
}