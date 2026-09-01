package com.modules.schedule.shift.hours_calculation.timeline

import com.modules.schedule.shift.hours_calculation.breaks.ScheduledShiftHoursBreakProvider
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationBasis
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput

/**
 * Resolves the accumulation intervals for the Scheduled calculation
 * timeline.
 *
 * Resuelve los intervalos de acumulación para el timeline de cálculo
 * Scheduled.
 *
 * Scheduled calculation represents planned time.
 *
 * El cálculo Scheduled representa tiempo planificado.
 *
 * Therefore:
 *
 * Por lo tanto:
 *
 * - scheduled working intervals contribute as PROJECTED,
 * - scheduled Break intervals do not contribute to Scheduled hours,
 * - Payroll/Billing Break treatment is intentionally ignored here.
 *
 * - los intervalos programados de trabajo contribuyen como PROJECTED,
 * - los Breaks programados no contribuyen a las horas Scheduled,
 * - el tratamiento Payroll/Billing del Break se ignora intencionalmente
 *   aquí.
 *
 * IMPORTANT:
 *
 * IMPORTANTE:
 *
 * This provider works exclusively with UTC Instants.
 *
 * Este provider trabaja exclusivamente con Instants UTC.
 *
 * PostgreSQL remains responsible for resolving calendar/timezone
 * boundaries before the data reaches this engine.
 *
 * PostgreSQL continúa siendo responsable de resolver las fronteras de
 * calendario/timezone antes de que los datos lleguen a este motor.
 */
class ScheduledShiftHoursIntervalProvider(
    private val breakProvider:
    ScheduledShiftHoursBreakProvider =
        ScheduledShiftHoursBreakProvider(),
) {

    /**
     * Returns every Scheduled interval that contributes to hours
     * accumulation.
     *
     * Retorna cada intervalo Scheduled que contribuye a la acumulación
     * de horas.
     *
     * Example:
     *
     * Ejemplo:
     *
     * Shift:
     *
     * 07:00 ----------------------------- 15:00
     *
     * Break:
     *
     *              09:00 ---- 09:30
     *
     * Result:
     *
     * 07:00 -> 09:00 PROJECTED
     * 09:30 -> 15:00 PROJECTED
     *
     * The Break itself is not returned because it does not contribute to
     * Scheduled accumulated hours.
     *
     * El Break no se retorna porque no contribuye a las horas acumuladas
     * Scheduled.
     */
    fun resolve(
        shift: ShiftHoursCalculationInput,
    ): List<ShiftHoursAccumulationInterval> {

        require(
            shift.scheduledEndUtc >
                    shift.scheduledStartUtc
        ) {
            "Scheduled Shift end must be after start."
        }

        /*
         * Resolve only Break geometry here.
         *
         * Resolvemos únicamente la geometría temporal de los Breaks aquí.
         *
         * ScheduledShiftHoursBreakProvider already:
         *
         * ScheduledShiftHoursBreakProvider ya:
         *
         * - clips Breaks to the Shift,
         * - orders them,
         * - rejects overlapping Breaks.
         *
         * - recorta los Breaks al Shift,
         * - los ordena,
         * - rechaza Breaks superpuestos.
         */
        val breaks =
            breakProvider.resolve(
                shift =
                    shift,
            )

        /*
         * Fast path when the Shift does not contain positioned scheduled
         * Breaks.
         *
         * Camino directo cuando el Shift no contiene Breaks programados
         * posicionados.
         */
        if (
            breaks.isEmpty()
        ) {
            return listOf(
                projectedInterval(
                    startUtc =
                        shift.scheduledStartUtc,
                    endUtc =
                        shift.scheduledEndUtc,
                )
            )
        }

        val intervals =
            mutableListOf<ShiftHoursAccumulationInterval>()

        var cursorUtc =
            shift.scheduledStartUtc

        breaks.forEach { breakInterval ->

            /*
             * Any duration before this Break remains Scheduled work.
             *
             * Cualquier duración antes de este Break continúa siendo trabajo
             * Scheduled.
             */
            if (
                cursorUtc <
                breakInterval.startUtc
            ) {
                intervals.add(
                    projectedInterval(
                        startUtc =
                            cursorUtc,
                        endUtc =
                            breakInterval.startUtc,
                    )
                )
            }

            /*
             * Move the cursor to the end of the Break.
             *
             * Movemos el cursor al final del Break.
             *
             * The interval occupied by the Break is intentionally skipped.
             *
             * El intervalo ocupado por el Break se omite intencionalmente.
             */
            cursorUtc =
                maxOf(
                    cursorUtc,
                    breakInterval.endUtc,
                )
        }

        /*
         * Add any remaining Scheduled work after the final Break.
         *
         * Agregamos cualquier trabajo Scheduled restante después del último
         * Break.
         */
        if (
            cursorUtc <
            shift.scheduledEndUtc
        ) {
            intervals.add(
                projectedInterval(
                    startUtc =
                        cursorUtc,
                    endUtc =
                        shift.scheduledEndUtc,
                )
            )
        }

        return intervals
    }

    /**
     * Creates one PROJECTED Scheduled accumulation interval.
     *
     * Crea un intervalo de acumulación Scheduled PROJECTED.
     */
    private fun projectedInterval(
        startUtc: java.time.Instant,
        endUtc: java.time.Instant,
    ): ShiftHoursAccumulationInterval =
        ShiftHoursAccumulationInterval(
            startUtc =
                startUtc,
            endUtc =
                endUtc,
            basis =
                ShiftHoursAccumulationBasis.PROJECTED,
        )
}