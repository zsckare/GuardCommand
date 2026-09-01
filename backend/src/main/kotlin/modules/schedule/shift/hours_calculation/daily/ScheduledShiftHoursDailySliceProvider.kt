package com.modules.schedule.shift.hours_calculation.daily

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import java.time.Instant

/**
 * Resolves Scheduled effective intervals into Daily calculation slices.
 *
 * Resuelve los intervalos efectivos Scheduled en slices de cálculo Daily.
 *
 * PostgreSQL determines every calendar boundary.
 *
 * PostgreSQL determina cada frontera de calendario.
 *
 * Kotlin only:
 *
 * Kotlin únicamente:
 *
 * 1. Splits effective intervals at the received UTC boundaries.
 * 2. Assigns every resulting interval to a calculation-day key.
 *
 * 1. Divide los intervalos efectivos utilizando las fronteras UTC
 *    recibidas.
 * 2. Asigna cada intervalo resultante a una key de día de cálculo.
 *
 * No ZoneId, LocalDate or midnight calculation is allowed here.
 *
 * No se permite calcular ZoneId, LocalDate ni medianoche aquí.
 */
class ScheduledShiftHoursDailySliceProvider(
    private val dayBoundarySplitter:
    ShiftHoursDayBoundarySplitter =
        ShiftHoursDayBoundarySplitter(),
) {

    /**
     * Resolves effective Scheduled intervals into chronological Daily
     * slices.
     *
     * Resuelve los intervalos efectivos Scheduled en slices Daily
     * cronológicos.
     */
    fun resolve(
        shift: ShiftHoursCalculationInput,
        intervals: List<ShiftHoursAccumulationInterval>,
    ): List<ShiftHoursDailySlice> {

        if (
            intervals.isEmpty()
        ) {
            return emptyList()
        }

        validateShiftDayMetadata(
            shift =
                shift,
        )

        validateEffectiveIntervals(
            shift =
                shift,
            intervals =
                intervals,
        )

        /*
         * Split only existing effective intervals.
         *
         * Dividimos únicamente intervalos efectivos existentes.
         *
         * Break gaps therefore remain excluded.
         *
         * Por lo tanto, los huecos de Break permanecen excluidos.
         */
        val splitIntervals =
            dayBoundarySplitter.split(
                intervals =
                    intervals,
                boundariesUtc =
                    shift.scheduledDayBoundariesUtc,
            )

        /*
         * Every calculation-day start is already supplied by PostgreSQL.
         *
         * Cada inicio de día de cálculo ya fue proporcionado por
         * PostgreSQL.
         *
         * The first key is scheduledDayStartUtc.
         *
         * La primera key es scheduledDayStartUtc.
         *
         * Every internal midnight becomes the next calculation-day key.
         *
         * Cada medianoche interna se convierte en la key del siguiente
         * día de cálculo.
         */
        val calculationDayStarts =
            buildList {

                add(
                    shift.scheduledDayStartUtc
                )

                addAll(
                    shift.scheduledDayBoundariesUtc
                )
            }

        /*
         * Group each already-split interval by the latest calculation-day
         * start not after the interval start.
         *
         * Agrupamos cada intervalo ya dividido por el último inicio de día
         * de cálculo que no sea posterior al inicio del intervalo.
         */
        val intervalsByDay =
            linkedMapOf<
                    Instant,
                    MutableList<ShiftHoursAccumulationInterval>
                    >()

        splitIntervals.forEach { interval ->

            val calculationDayStart =
                resolveCalculationDayStart(
                    intervalStartUtc =
                        interval.startUtc,
                    calculationDayStarts =
                        calculationDayStarts,
                )

            intervalsByDay
                .getOrPut(
                    calculationDayStart
                ) {
                    mutableListOf()
                }
                .add(
                    interval
                )
        }

        return intervalsByDay.map {
                (
                    calculationDayStart,
                    dayIntervals,
                ),
            ->

            ShiftHoursDailySlice(
                calculationDayStartUtc =
                    calculationDayStart,
                intervals =
                    dayIntervals,
            )
        }
    }

    /**
     * Finds the PostgreSQL-resolved calculation-day start that owns the
     * supplied interval.
     *
     * Encuentra el inicio de día de cálculo resuelto por PostgreSQL al que
     * pertenece el intervalo recibido.
     */
    private fun resolveCalculationDayStart(
        intervalStartUtc: Instant,
        calculationDayStarts: List<Instant>,
    ): Instant {

        /*
         * calculationDayStarts is chronological.
         *
         * calculationDayStarts está ordenado cronológicamente.
         *
         * Because intervals were already split at every day boundary, an
         * interval can never cross into the next key.
         *
         * Debido a que los intervalos ya fueron divididos en todas las
         * fronteras de día, un intervalo nunca puede cruzar hacia la
         * siguiente key.
         */
        return calculationDayStarts
            .lastOrNull { dayStartUtc ->

                dayStartUtc <=
                        intervalStartUtc
            }
            ?: error(
                "Could not resolve calculation day for interval starting " +
                        "at '$intervalStartUtc'."
            )
    }

    /**
     * Validates Scheduled day metadata supplied by PostgreSQL.
     *
     * Valida los metadatos Scheduled de día proporcionados por
     * PostgreSQL.
     */
    private fun validateShiftDayMetadata(
        shift: ShiftHoursCalculationInput,
    ) {

        require(
            shift.scheduledDayEndUtc >
                    shift.scheduledDayStartUtc
        ) {
            "Scheduled calculation day end must be after its start."
        }

        require(
            shift.scheduledStartUtc >=
                    shift.scheduledDayStartUtc
        ) {
            "Scheduled Shift cannot start before scheduledDayStartUtc."
        }

        /*
         * PostgreSQL returns boundaries strictly inside the Shift
         * interval.
         *
         * PostgreSQL devuelve fronteras estrictamente dentro del intervalo
         * del Shift.
         */
        var previousBoundary:
                Instant? =
            null

        shift.scheduledDayBoundariesUtc
            .forEach { boundary ->

                require(
                    boundary >
                            shift.scheduledStartUtc &&
                            boundary <
                            shift.scheduledEndUtc
                ) {
                    "Scheduled day boundary '$boundary' must be strictly " +
                            "inside the Scheduled Shift interval."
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
                        "Scheduled day boundaries must be unique and " +
                                "strictly ordered."
                    }
                }

                previousBoundary =
                    boundary
            }
    }

    /**
     * Validates that the effective intervals still belong to the
     * Scheduled Shift.
     *
     * Valida que los intervalos efectivos continúen perteneciendo al
     * Shift Scheduled.
     */
    private fun validateEffectiveIntervals(
        shift: ShiftHoursCalculationInput,
        intervals: List<ShiftHoursAccumulationInterval>,
    ) {

        var previousEndUtc:
                Instant? =
            null

        intervals.forEach { interval ->

            require(
                interval.startUtc >=
                        shift.scheduledStartUtc
            ) {
                "Effective interval cannot start before the Scheduled Shift."
            }

            require(
                interval.endUtc <=
                        shift.scheduledEndUtc
            ) {
                "Effective interval cannot end after the Scheduled Shift."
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
                    "Effective intervals must be ordered and must not overlap."
                }
            }

            previousEndUtc =
                interval.endUtc
        }
    }
}