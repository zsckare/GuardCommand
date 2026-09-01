package com.modules.schedule.shift.hours_calculation.seventhday

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.math.BigDecimal

/**
 * Applies Seventh Day overtime classification to an already classified
 * Shift result.
 *
 * Aplica la clasificación de overtime de Seventh Day a un resultado de
 * Shift que ya fue clasificado previamente.
 *
 * This classifier runs after Daily and Weekly classification.
 *
 * Este classifier se ejecuta después de la clasificación Daily y
 * Weekly.
 *
 * When Seventh Day rules are active and the current calculation day is
 * the seventh accumulated day, Seventh Day classification can override
 * the previous non-pyramid classification.
 *
 * Cuando las reglas de Seventh Day están activas y el día de cálculo
 * actual es el séptimo día acumulado, Seventh Day puede reemplazar la
 * clasificación non-pyramid previa.
 *
 * IMPORTANT:
 *
 * IMPORTANTE:
 *
 * Seventh Day thresholds are daily thresholds. Therefore this classifier
 * must receive the accumulated duration that existed in the calculation
 * day BEFORE the current Shift.
 *
 * Los thresholds de Seventh Day son thresholds diarios. Por lo tanto,
 * este classifier debe recibir la duración acumulada que existía en el
 * día de cálculo ANTES del Shift actual.
 *
 * The classifier must not read that value from
 * ShiftHoursCalculationResult.dailyAccumulationBefore because the Engine
 * attaches accumulation snapshots only after all classifiers have run.
 *
 * El classifier no debe leer ese valor desde
 * ShiftHoursCalculationResult.dailyAccumulationBefore porque el Engine
 * agrega los snapshots de acumulación solamente después de ejecutar todos
 * los classifiers.
 */
class SeventhDayHoursClassifier {

    /**
     * Applies Seventh Day rules to the current Shift result.
     *
     * Aplica las reglas Seventh Day al resultado del Shift actual.
     *
     * @param shift
     * Raw Shift calculation input containing the applicable overtime rules.
     *
     * Input original del Shift que contiene las reglas de overtime
     * aplicables.
     *
     * @param inputResult
     * Result already classified by previous stages, normally Daily and
     * Weekly.
     *
     * Resultado previamente clasificado por las etapas anteriores,
     * normalmente Daily y Weekly.
     *
     * @param context
     * Seventh Day qualification context for the current calculation day.
     *
     * Contexto de calificación Seventh Day para el día de cálculo actual.
     *
     * @param accumulatedSecondsBeforeShift
     * Total accumulated seconds in the same calculation day before this
     * Shift begins.
     *
     * Total de segundos acumulados dentro del mismo día de cálculo antes
     * de que comience este Shift.
     */
    fun classify(
        shift: ShiftHoursCalculationInput,
        inputResult: ShiftHoursCalculationResult,
        context: SeventhDayContext,
        accumulatedSecondsBeforeShift: Long,
    ): ShiftHoursCalculationResult {

        require(
            accumulatedSecondsBeforeShift >= 0L
        ) {
            "Accumulated seconds before Shift cannot be negative."
        }

        /*
         * If this calculation day is not the seventh day, Seventh Day rules
         * do not participate at all.
         *
         * Si este día de cálculo no es el séptimo día, las reglas Seventh
         * Day no participan en absoluto.
         */
        if (
            !context.isSeventhDay
        ) {
            return inputResult
        }

        val rules =
            shift.overtimeRules
                ?: return inputResult

        /*
         * Pyramid behavior is intentionally unsupported for now.
         *
         * El comportamiento pyramid se mantiene intencionalmente sin
         * soporte por ahora.
         *
         * The current segment model stores one primary classification per
         * temporal interval. Supporting pyramid premiums requires a
         * different representation.
         *
         * El modelo actual de segmentos almacena una clasificación principal
         * por intervalo temporal. Soportar premiums pyramid requiere una
         * representación diferente.
         */
        if (
            rules.allowPyramidOt
        ) {
            throw UnsupportedOperationException(
                "Pyramid Seventh Day Overtime is not implemented yet."
            )
        }

        val seventhDayOtActive =
            rules.seventhDayOtActive

        val seventhDayDoubleActive =
            rules.seventhDayDoubleOtActive

        /*
         * If neither Seventh Day rule is enabled, preserve the classification
         * produced by the previous stages.
         *
         * Si ninguna regla Seventh Day está habilitada, conservamos la
         * clasificación producida por las etapas anteriores.
         */
        if (
            !seventhDayOtActive &&
            !seventhDayDoubleActive
        ) {
            return inputResult
        }

        val overtimeThresholdSeconds =
            if (
                seventhDayOtActive
            ) {
                hoursToSeconds(
                    hours =
                        rules.seventhDayOtMinHours,
                )
            } else {
                null
            }

        val doubleOvertimeThresholdSeconds =
            if (
                seventhDayDoubleActive
            ) {
                hoursToSeconds(
                    hours =
                        rules.seventhDayDoubleOtMinHours,
                )
            } else {
                null
            }

        /*
         * Begin at the actual accumulation that existed in this calculation
         * day before the current Shift.
         *
         * Comenzamos con la acumulación real que existía en este día de
         * cálculo antes del Shift actual.
         *
         * Example:
         *
         * Ejemplo:
         *
         * First Seventh-Day Shift:
         *   07:00 -> 19:00 = 12h
         *
         * Second Seventh-Day Shift:
         *   Daily accumulation before = 12h
         *
         * With Double OT at 8h, the second Shift must immediately begin as
         * SEVENTH_DAY_DOUBLE_OVERTIME.
         *
         * Con Double OT a las 8h, el segundo Shift debe comenzar
         * inmediatamente como SEVENTH_DAY_DOUBLE_OVERTIME.
         */
        var accumulatedSeconds =
            accumulatedSecondsBeforeShift

        val outputSegments =
            mutableListOf<ShiftHoursSegment>()

        /*
         * Previous Daily / Weekly classifications may already contain
         * multiple segments.
         *
         * Las clasificaciones Daily / Weekly anteriores pueden contener ya
         * múltiples segmentos.
         *
         * We process every segment independently while keeping one continuous
         * Daily accumulation counter.
         *
         * Procesamos cada segmento independientemente manteniendo un único
         * contador continuo de acumulación Daily.
         */
        inputResult.segments.forEach { segment ->

            val segmentDuration =
                segment.durationSeconds

            val segmentStartAccumulated =
                accumulatedSeconds

            val segmentEndAccumulated =
                accumulatedSeconds +
                        segmentDuration

            /*
             * A previous segment may cross either Seventh Day threshold.
             *
             * Un segmento anterior puede cruzar cualquiera de los thresholds
             * de Seventh Day.
             *
             * Collect every threshold strictly inside this segment. Thresholds
             * exactly at the segment start do not require a split because the
             * complete segment already belongs to the new classification.
             *
             * Recolectamos cada threshold que esté estrictamente dentro del
             * segmento. Un threshold exactamente al inicio no requiere split
             * porque el segmento completo ya pertenece a la nueva
             * clasificación.
             */
            val splitPoints =
                mutableListOf<Long>()

            if (
                overtimeThresholdSeconds != null &&
                overtimeThresholdSeconds >
                segmentStartAccumulated &&
                overtimeThresholdSeconds <
                segmentEndAccumulated
            ) {
                splitPoints.add(
                    overtimeThresholdSeconds
                )
            }

            if (
                doubleOvertimeThresholdSeconds != null &&
                doubleOvertimeThresholdSeconds >
                segmentStartAccumulated &&
                doubleOvertimeThresholdSeconds <
                segmentEndAccumulated
            ) {
                splitPoints.add(
                    doubleOvertimeThresholdSeconds
                )
            }

            val orderedSplitPoints =
                splitPoints
                    .distinct()
                    .sorted()

            var cursorUtc =
                segment.start

            var cursorAccumulated =
                segmentStartAccumulated

            /*
             * Split the source segment at each applicable Seventh Day
             * threshold.
             *
             * Dividimos el segmento original en cada threshold Seventh Day
             * aplicable.
             */
            orderedSplitPoints.forEach { splitPoint ->

                val durationToSplit =
                    splitPoint -
                            cursorAccumulated

                val splitUtc =
                    cursorUtc.plusSeconds(
                        durationToSplit
                    )

                outputSegments.add(
                    ShiftHoursSegment(
                        start =
                            cursorUtc,
                        end =
                            splitUtc,
                        type =
                            resolveType(
                                previousType =
                                    segment.type,
                                accumulatedSeconds =
                                    cursorAccumulated,
                                overtimeThresholdSeconds =
                                    overtimeThresholdSeconds,
                                doubleOvertimeThresholdSeconds =
                                    doubleOvertimeThresholdSeconds,
                            ),
                    )
                )

                cursorUtc =
                    splitUtc

                cursorAccumulated =
                    splitPoint
            }

            /*
             * Add the remaining part of the original segment.
             *
             * Agregamos la parte restante del segmento original.
             */
            if (
                cursorUtc <
                segment.end
            ) {
                outputSegments.add(
                    ShiftHoursSegment(
                        start =
                            cursorUtc,
                        end =
                            segment.end,
                        type =
                            resolveType(
                                previousType =
                                    segment.type,
                                accumulatedSeconds =
                                    cursorAccumulated,
                                overtimeThresholdSeconds =
                                    overtimeThresholdSeconds,
                                doubleOvertimeThresholdSeconds =
                                    doubleOvertimeThresholdSeconds,
                            ),
                    )
                )
            }

            /*
             * Advance the daily accumulation by the complete duration of the
             * original input segment.
             *
             * Avanzamos la acumulación diaria utilizando la duración completa
             * del segmento original.
             */
            accumulatedSeconds =
                segmentEndAccumulated
        }

        return inputResult.copy(
            segments =
                outputSegments,
        )
    }

    /**
     * Determines the final classification for one position inside the
     * Seventh Day.
     *
     * Determina la clasificación final para una posición dentro del
     * Seventh Day.
     *
     * Precedence:
     *
     * Precedencia:
     *
     * 1. Seventh Day Double Overtime
     * 2. Seventh Day Overtime
     * 3. Previous Daily / Weekly classification
     *
     * The third case is important when a Seventh Day rule uses a threshold
     * greater than zero, or when only Seventh Day Double OT is enabled.
     *
     * El tercer caso es importante cuando una regla Seventh Day utiliza un
     * threshold mayor a cero, o cuando solamente Seventh Day Double OT está
     * habilitado.
     */
    private fun resolveType(
        previousType: ShiftHoursType,
        accumulatedSeconds: Long,
        overtimeThresholdSeconds: Long?,
        doubleOvertimeThresholdSeconds: Long?,
    ): ShiftHoursType {

        /*
         * Double Overtime has the highest Seventh Day precedence.
         *
         * Double Overtime tiene la mayor precedencia dentro de Seventh Day.
         */
        if (
            doubleOvertimeThresholdSeconds != null &&
            accumulatedSeconds >=
            doubleOvertimeThresholdSeconds
        ) {
            return ShiftHoursType
                .SEVENTH_DAY_DOUBLE_OVERTIME
        }

        /*
         * Seventh Day Overtime applies once its threshold has been reached.
         *
         * Seventh Day Overtime aplica una vez alcanzado su threshold.
         */
        if (
            overtimeThresholdSeconds != null &&
            accumulatedSeconds >=
            overtimeThresholdSeconds
        ) {
            return ShiftHoursType
                .SEVENTH_DAY_OVERTIME
        }

        /*
         * Seventh Day does not apply to this portion yet.
         *
         * Seventh Day todavía no aplica a esta porción.
         *
         * Preserve whatever classification Daily / Weekly previously
         * produced instead of incorrectly converting it back to REGULAR.
         *
         * Conservamos la clasificación que Daily / Weekly haya producido
         * previamente en lugar de convertirla incorrectamente a REGULAR.
         */
        return previousType
    }

    /**
     * Converts decimal hours into seconds.
     *
     * Convierte horas decimales a segundos.
     */
    private fun hoursToSeconds(
        hours: BigDecimal?,
    ): Long? {

        if (
            hours == null
        ) {
            return null
        }

        return hours
            .multiply(
                BigDecimal.valueOf(
                    3600L
                )
            )
            .toLong()
    }
}