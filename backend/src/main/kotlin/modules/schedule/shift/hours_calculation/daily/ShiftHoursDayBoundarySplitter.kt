package com.modules.schedule.shift.hours_calculation.daily

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import java.time.Instant

/**
 * Splits effective calculation intervals at UTC day boundaries already
 * resolved by PostgreSQL.
 *
 * Divide los intervalos efectivos de cálculo utilizando fronteras UTC de
 * día que ya fueron resueltas por PostgreSQL.
 *
 * This component performs no timezone, LocalDate or midnight calculation.
 *
 * Este componente no realiza cálculos de timezone, LocalDate ni
 * medianoche.
 *
 * PostgreSQL remains the source of truth for calendar boundaries.
 *
 * PostgreSQL continúa siendo la fuente de verdad para las fronteras de
 * calendario.
 */
class ShiftHoursDayBoundarySplitter {

    /**
     * Splits the supplied effective intervals at every boundary that falls
     * strictly inside an interval.
     *
     * Divide los intervalos efectivos recibidos en cada frontera que caiga
     * estrictamente dentro de un intervalo.
     *
     * Break gaps remain gaps because only existing effective intervals are
     * split.
     *
     * Los huecos producidos por Breaks permanecen como huecos porque
     * solamente dividimos intervalos efectivos existentes.
     */
    fun split(
        intervals: List<ShiftHoursAccumulationInterval>,
        boundariesUtc: List<Instant>,
    ): List<ShiftHoursAccumulationInterval> {

        if (
            intervals.isEmpty()
        ) {
            return emptyList()
        }

        validateIntervals(
            intervals =
                intervals,
        )

        val orderedBoundaries =
            boundariesUtc
                .distinct()
                .sorted()

        if (
            orderedBoundaries.isEmpty()
        ) {
            return intervals
        }

        return intervals.flatMap { interval ->

            splitInterval(
                interval =
                    interval,
                orderedBoundaries =
                    orderedBoundaries,
            )
        }
    }

    /**
     * Splits one effective interval.
     *
     * Divide un intervalo efectivo.
     */
    private fun splitInterval(
        interval: ShiftHoursAccumulationInterval,
        orderedBoundaries: List<Instant>,
    ): List<ShiftHoursAccumulationInterval> {

        /*
         * Only boundaries strictly inside [start, end) can split this
         * interval.
         *
         * Solamente las fronteras estrictamente dentro de [start, end)
         * pueden dividir este intervalo.
         */
        val applicableBoundaries =
            orderedBoundaries.filter { boundary ->

                boundary >
                        interval.startUtc &&
                        boundary <
                        interval.endUtc
            }

        if (
            applicableBoundaries.isEmpty()
        ) {
            return listOf(
                interval
            )
        }

        val result =
            mutableListOf<
                    ShiftHoursAccumulationInterval
                    >()

        var cursor =
            interval.startUtc

        applicableBoundaries.forEach { boundary ->

            result +=
                ShiftHoursAccumulationInterval(
                    startUtc =
                        cursor,
                    endUtc =
                        boundary,
                    basis =
                        interval.basis,
                )

            cursor =
                boundary
        }

        /*
         * Add the final piece after the last boundary.
         *
         * Agregamos la última pieza después de la última frontera.
         */
        result +=
            ShiftHoursAccumulationInterval(
                startUtc =
                    cursor,
                endUtc =
                    interval.endUtc,
                basis =
                    interval.basis,
            )

        return result
    }

    /**
     * Ensures effective intervals are ordered and do not overlap.
     *
     * Garantiza que los intervalos efectivos estén ordenados y no se
     * traslapen.
     *
     * Gaps are valid because they can represent excluded Breaks.
     *
     * Los huecos son válidos porque pueden representar Breaks excluidos.
     */
    private fun validateIntervals(
        intervals: List<ShiftHoursAccumulationInterval>,
    ) {

        var previousEndUtc:
                Instant? =
            null

        intervals.forEach { interval ->

            val previousEnd =
                previousEndUtc

            if (
                previousEnd != null
            ) {
                require(
                    interval.startUtc >=
                            previousEnd
                ) {
                    "Effective calculation intervals must be ordered " +
                            "and must not overlap."
                }
            }

            previousEndUtc =
                interval.endUtc
        }
    }
}