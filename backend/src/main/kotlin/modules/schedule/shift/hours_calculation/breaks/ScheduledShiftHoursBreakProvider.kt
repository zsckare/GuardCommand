package com.modules.schedule.shift.hours_calculation.breaks

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursBreakInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput

/**
 * Resolves the positioned Break intervals for the Scheduled timeline.
 *
 * Resuelve los intervalos posicionados de Break para el timeline Scheduled.
 *
 * IMPORTANT:
 *
 * IMPORTANTE:
 *
 * This provider works exclusively with UTC Instants already received from
 * PostgreSQL.
 *
 * Este provider trabaja exclusivamente con Instants UTC recibidos desde
 * PostgreSQL.
 *
 * It does not:
 *
 * No realiza:
 *
 * - timezone conversion,
 * - LocalDate calculations,
 * - Payroll treatment decisions,
 * - Billing treatment decisions,
 * - overtime classification.
 *
 * - conversión de timezone,
 * - cálculos con LocalDate,
 * - decisiones de tratamiento Payroll,
 * - decisiones de tratamiento Billing,
 * - clasificación de overtime.
 */
class ScheduledShiftHoursBreakProvider {

    /**
     * Resolves every scheduled Break that overlaps the current Shift.
     *
     * Resuelve cada Break programado que tenga intersección con el Shift
     * actual.
     *
     * The returned Breaks are clipped to the Shift interval so a malformed
     * or partially overlapping Break can never produce time outside the
     * Shift.
     *
     * Los Breaks retornados se recortan al intervalo del Shift para que un
     * Break parcialmente fuera del rango nunca produzca tiempo fuera del
     * Shift.
     */
    fun resolve(
        shift: ShiftHoursCalculationInput,
    ): List<ShiftHoursResolvedBreak> {

        if (
            shift.breaks.isEmpty()
        ) {
            return emptyList()
        }

        val resolved =
            shift.breaks
                .mapNotNull { breakInput ->

                    resolveBreak(
                        shift =
                            shift,
                        breakInput =
                            breakInput,
                    )
                }
                .sortedWith(
                    compareBy<ShiftHoursResolvedBreak>(
                        { it.startUtc },
                        { it.endUtc },
                        { it.breakId.toString() },
                    )
                )

        validateNoOverlappingBreaks(
            breaks =
                resolved,
        )

        return resolved
    }

    /**
     * Resolves one scheduled Break.
     *
     * Resuelve un Break programado.
     */
    private fun resolveBreak(
        shift: ShiftHoursCalculationInput,
        breakInput: ShiftHoursBreakInput,
    ): ShiftHoursResolvedBreak? {

        /*
         * Scheduled calculation only uses the scheduled Break position.
         *
         * El cálculo Scheduled utiliza únicamente la posición programada
         * del Break.
         */
        val scheduledStartUtc =
            breakInput.scheduledStartUtc
                ?: return null

        /*
         * Prefer the explicit scheduled end received from PostgreSQL.
         *
         * Preferimos el scheduled end explícito recibido desde PostgreSQL.
         *
         * If it is unavailable, durationMinutes can safely determine the end
         * because adding a duration to an Instant does not require timezone
         * interpretation.
         *
         * Si no está disponible, durationMinutes puede determinar el final
         * de forma segura porque sumar una duración a un Instant no requiere
         * interpretación de timezone.
         */
        val scheduledEndUtc =
            breakInput.scheduledEndUtc
                ?: breakInput
                    .durationMinutes
                    ?.let { durationMinutes ->
                        scheduledStartUtc.plusSeconds(
                            durationMinutes.toLong() *
                                    SECONDS_PER_MINUTE
                        )
                    }
                ?: return null

        require(
            scheduledEndUtc >
                    scheduledStartUtc
        ) {
            "Break '${breakInput.breakId}' end must be after start."
        }

        /*
         * Clip the Break to the Shift.
         *
         * Recortamos el Break al intervalo del Shift.
         */
        val clippedStartUtc =
            maxOf(
                shift.scheduledStartUtc,
                scheduledStartUtc,
            )

        val clippedEndUtc =
            minOf(
                shift.scheduledEndUtc,
                scheduledEndUtc,
            )

        /*
         * The Break does not overlap this Shift.
         *
         * El Break no tiene intersección con este Shift.
         */
        if (
            clippedEndUtc <=
            clippedStartUtc
        ) {
            return null
        }

        return ShiftHoursResolvedBreak(
            breakId =
                breakInput.breakId,
            breakTypeId =
                breakInput.breakTypeId,
            startUtc =
                clippedStartUtc,
            endUtc =
                clippedEndUtc,
        )
    }

    /**
     * Break intervals must not overlap.
     *
     * Los intervalos de Break no deben superponerse.
     *
     * Overlapping Breaks would make later accumulation ambiguous because the
     * same second could otherwise be removed or classified twice.
     *
     * Breaks superpuestos harían ambigua la acumulación posterior porque el
     * mismo segundo podría eliminarse o clasificarse dos veces.
     */
    private fun validateNoOverlappingBreaks(
        breaks: List<ShiftHoursResolvedBreak>,
    ) {

        for (
        index in
        1 until breaks.size
        ) {
            val previous =
                breaks[index - 1]

            val current =
                breaks[index]

            require(
                previous.endUtc <=
                        current.startUtc
            ) {
                "Break '${previous.breakId}' overlaps Break '${current.breakId}'."
            }
        }
    }

    private companion object {

        /**
         * Number of seconds in one minute.
         *
         * Número de segundos en un minuto.
         */
        const val SECONDS_PER_MINUTE =
            60L
    }
}