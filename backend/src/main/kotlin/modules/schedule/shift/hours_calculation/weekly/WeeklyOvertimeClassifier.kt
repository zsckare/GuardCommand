package com.modules.schedule.shift.hours_calculation.weekly

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Applies Weekly Overtime classification after Daily Overtime has
 * already been calculated.
 *
 * Aplica la clasificación de Weekly Overtime después de que Daily
 * Overtime ya fue calculado.
 *
 * Weekly accumulation includes every hour processed during the week,
 * including hours already classified as Daily Overtime.
 *
 * La acumulación semanal incluye cada hora procesada durante la
 * semana, incluyendo las horas ya clasificadas como Daily Overtime.
 *
 * When pyramiding is disabled, Daily premium segments keep their
 * existing classification and Weekly Overtime only replaces REGULAR
 * segments.
 *
 * Cuando pyramiding está deshabilitado, los segmentos con premium
 * diario conservan su clasificación existente y Weekly Overtime
 * solamente reemplaza segmentos REGULAR.
 */
class WeeklyOvertimeClassifier {

    /**
     * Applies weekly rules to a Shift that has already passed through
     * Daily Overtime classification.
     *
     * Aplica las reglas semanales a un Shift que ya pasó por la
     * clasificación de Daily Overtime.
     */
    fun classify(
        shift: ShiftHoursCalculationInput,
        dailyResult: ShiftHoursCalculationResult,
        accumulatedSecondsBeforeShift: Long,
    ): ShiftHoursCalculationResult {

        require(
            accumulatedSecondsBeforeShift >= 0L
        ) {
            "Accumulated weekly seconds cannot be negative."
        }

        val rules =
            shift.overtimeRules
                ?: return dailyResult

        /*
         * Pyramid OT requires representing multiple simultaneous
         * classifications for the same time interval.
         *
         * Pyramid OT requiere representar múltiples clasificaciones
         * simultáneas para el mismo intervalo de tiempo.
         *
         * The current segment model intentionally stores one
         * classification per interval, therefore pyramid calculations
         * are not supported yet.
         *
         * El modelo actual de segmentos almacena intencionalmente una
         * clasificación por intervalo, por lo tanto los cálculos con
         * pyramid todavía no están soportados.
         */
        if (
            rules.allowPyramidOt &&
            (
                    rules.weeklyOtActive ||
                            rules.weeklyDoubleOtActive
                    )
        ) {
            throw UnsupportedOperationException(
                "Pyramid Overtime is not supported yet by " +
                        "ShiftHoursCalculationEngine."
            )
        }

        val weeklyOtThresholdSeconds =
            if (rules.weeklyOtActive) {
                rules.weeklyOtMinHours
                    ?.toSeconds()
            } else {
                null
            }

        val weeklyDoubleOtThresholdSeconds =
            if (rules.weeklyDoubleOtActive) {
                rules.weeklyDoubleOtMinHours
                    ?.toSeconds()
            } else {
                null
            }

        /*
         * Without active weekly thresholds, the Daily result can be
         * returned unchanged.
         *
         * Sin thresholds semanales activos, el resultado Daily puede
         * retornarse sin cambios.
         */
        if (
            weeklyOtThresholdSeconds == null &&
            weeklyDoubleOtThresholdSeconds == null
        ) {
            return dailyResult
        }

        val segments =
            mutableListOf<ShiftHoursSegment>()

        var weeklySeconds =
            accumulatedSecondsBeforeShift

        /*
         * Daily classification has already split the Shift into
         * chronological segments.
         *
         * La clasificación Daily ya dividió el Shift en segmentos
         * cronológicos.
         */
        dailyResult.segments.forEach { segment ->

            /*
             * Daily premium time participates in the weekly hour
             * accumulator, but with pyramiding disabled its
             * classification must not be overwritten.
             *
             * El tiempo con premium Daily participa en el acumulador
             * semanal, pero con pyramiding deshabilitado su
             * clasificación no debe ser reemplazada.
             */
            if (
                segment.type !=
                ShiftHoursType.REGULAR
            ) {
                segments +=
                    segment

                weeklySeconds +=
                    segment.durationSeconds

                return@forEach
            }

            val weeklySegments =
                classifyRegularSegment(
                    segment =
                        segment,
                    accumulatedWeeklySeconds =
                        weeklySeconds,
                    weeklyOtThresholdSeconds =
                        weeklyOtThresholdSeconds,
                    weeklyDoubleOtThresholdSeconds =
                        weeklyDoubleOtThresholdSeconds,
                )

            segments +=
                weeklySegments

            weeklySeconds +=
                segment.durationSeconds
        }

        return ShiftHoursCalculationResult(
            shiftId =
                dailyResult.shiftId,
            segments =
                segments,
        )
    }

    /**
     * Applies Weekly Overtime thresholds to a segment that is still
     * classified as REGULAR after Daily processing.
     *
     * Aplica los thresholds de Weekly Overtime a un segmento que
     * todavía está clasificado como REGULAR después del procesamiento
     * Daily.
     */
    private fun classifyRegularSegment(
        segment: ShiftHoursSegment,
        accumulatedWeeklySeconds: Long,
        weeklyOtThresholdSeconds: Long?,
        weeklyDoubleOtThresholdSeconds: Long?,
    ): List<ShiftHoursSegment> {

        val segments =
            mutableListOf<ShiftHoursSegment>()

        var cursor =
            segment.start

        var weeklySeconds =
            accumulatedWeeklySeconds

        while (
            cursor <
            segment.end
        ) {

            val type =
                resolveType(
                    accumulatedWeeklySeconds =
                        weeklySeconds,
                    weeklyOtThresholdSeconds =
                        weeklyOtThresholdSeconds,
                    weeklyDoubleOtThresholdSeconds =
                        weeklyDoubleOtThresholdSeconds,
                )

            val nextThreshold =
                findNextThreshold(
                    accumulatedWeeklySeconds =
                        weeklySeconds,
                    weeklyOtThresholdSeconds =
                        weeklyOtThresholdSeconds,
                    weeklyDoubleOtThresholdSeconds =
                        weeklyDoubleOtThresholdSeconds,
                )

            val remainingSeconds =
                java.time.Duration
                    .between(
                        cursor,
                        segment.end,
                    )
                    .seconds

            val segmentSeconds =
                if (nextThreshold != null) {

                    val secondsUntilThreshold =
                        nextThreshold -
                                weeklySeconds

                    minOf(
                        remainingSeconds,
                        secondsUntilThreshold,
                    )
                } else {
                    remainingSeconds
                }

            if (
                segmentSeconds <= 0L
            ) {
                throw IllegalStateException(
                    "Unable to advance Weekly Overtime calculation " +
                            "for interval $cursor -> ${segment.end}."
                )
            }

            val segmentEnd =
                cursor.plusSeconds(
                    segmentSeconds
                )

            segments +=
                ShiftHoursSegment(
                    start =
                        cursor,
                    end =
                        segmentEnd,
                    type =
                        type,
                )

            cursor =
                segmentEnd

            weeklySeconds +=
                segmentSeconds
        }

        return segments
    }

    /**
     * Resolves the weekly classification for the current accumulated
     * weekly time.
     *
     * Resuelve la clasificación semanal correspondiente al tiempo
     * semanal acumulado actual.
     *
     * Weekly Double Overtime has precedence over Weekly Overtime.
     *
     * Weekly Double Overtime tiene precedencia sobre Weekly Overtime.
     */
    private fun resolveType(
        accumulatedWeeklySeconds: Long,
        weeklyOtThresholdSeconds: Long?,
        weeklyDoubleOtThresholdSeconds: Long?,
    ): ShiftHoursType {

        if (
            weeklyDoubleOtThresholdSeconds != null &&
            accumulatedWeeklySeconds >=
            weeklyDoubleOtThresholdSeconds
        ) {
            return ShiftHoursType
                .WEEKLY_DOUBLE_OVERTIME
        }

        if (
            weeklyOtThresholdSeconds != null &&
            accumulatedWeeklySeconds >=
            weeklyOtThresholdSeconds
        ) {
            return ShiftHoursType
                .WEEKLY_OVERTIME
        }

        return ShiftHoursType.REGULAR
    }

    /**
     * Finds the nearest active weekly threshold that has not yet been
     * reached.
     *
     * Encuentra el threshold semanal activo más cercano que todavía
     * no ha sido alcanzado.
     */
    private fun findNextThreshold(
        accumulatedWeeklySeconds: Long,
        weeklyOtThresholdSeconds: Long?,
        weeklyDoubleOtThresholdSeconds: Long?,
    ): Long? =
        listOfNotNull(
            weeklyOtThresholdSeconds,
            weeklyDoubleOtThresholdSeconds,
        )
            .filter {
                it >
                        accumulatedWeeklySeconds
            }
            .minOrNull()

    /**
     * Converts a configured hour threshold into seconds.
     *
     * Convierte un threshold configurado en horas a segundos.
     */
    private fun BigDecimal.toSeconds(): Long =
        multiply(
            BigDecimal.valueOf(
                3600L
            )
        )
            .setScale(
                0,
                RoundingMode.HALF_UP,
            )
            .longValueExact()
}