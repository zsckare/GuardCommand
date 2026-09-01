package com.modules.schedule.shift.hours_calculation.daily

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import java.time.Instant

/**
 * Represents the effective calculation intervals that belong to one
 * PostgreSQL-resolved calculation day.
 *
 * Representa los intervalos efectivos de cálculo que pertenecen a un día
 * de cálculo resuelto por PostgreSQL.
 *
 * calculationDayStartUtc is used as the stable Daily accumulator key.
 *
 * calculationDayStartUtc se utiliza como key estable del acumulador Daily.
 *
 * Kotlin does not infer LocalDate, midnight or timezone information.
 *
 * Kotlin no infiere LocalDate, medianoche ni información de timezone.
 */
data class ShiftHoursDailySlice(

    /**
     * UTC start of the calculation day.
     *
     * Inicio UTC del día de cálculo.
     *
     * This value always comes from PostgreSQL:
     *
     * Este valor siempre proviene de PostgreSQL:
     *
     * - scheduledDayStartUtc for the first day
     * - scheduledDayBoundariesUtc for following days
     */
    val calculationDayStartUtc: Instant,

    /**
     * Effective Shift intervals that belong to this calculation day.
     *
     * Intervalos efectivos del Shift que pertenecen a este día de
     * cálculo.
     *
     * Break gaps are intentionally absent.
     *
     * Los huecos correspondientes a Breaks están ausentes
     * intencionalmente.
     */
    val intervals: List<ShiftHoursAccumulationInterval>,
) {

    init {

        require(
            intervals.isNotEmpty()
        ) {
            "Daily slice must contain at least one effective interval."
        }

        var previousEndUtc:
                Instant? =
            null

        intervals.forEach { interval ->

            require(
                interval.startUtc >=
                        calculationDayStartUtc
            ) {
                "Daily slice interval cannot start before its calculation day."
            }

            val previousEnd =
                previousEndUtc

            if (
                previousEnd != null
            ) {
                require(
                    interval.startUtc >=
                            previousEnd
                ) {
                    "Daily slice intervals must be ordered and must not overlap."
                }
            }

            previousEndUtc =
                interval.endUtc
        }
    }

    /**
     * Total effective seconds contained in this calculation day.
     *
     * Total de segundos efectivos contenidos en este día de cálculo.
     */
    val totalSeconds: Long
        get() =
            intervals.sumOf {
                it.durationSeconds
            }
}