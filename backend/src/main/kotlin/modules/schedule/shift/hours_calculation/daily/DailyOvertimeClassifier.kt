package com.modules.schedule.shift.hours_calculation.daily

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant

/**
 * Classifies one Shift using the number of hours the employee already
 * accumulated earlier during the same calculation day.
 *
 * Clasifica un Shift utilizando el número de horas que el empleado ya
 * acumuló anteriormente durante el mismo día de cálculo.
 *
 * The classifier works exclusively with UTC Instants.
 *
 * El classifier trabaja exclusivamente con Instants UTC.
 *
 * PostgreSQL is responsible for resolving timezone-sensitive calendar
 * boundaries before the calculation reaches this class.
 *
 * PostgreSQL es responsable de resolver las fronteras de calendario
 * sensibles al timezone antes de que el cálculo llegue a esta clase.
 *
 * Example:
 *
 * Ejemplo:
 *
 * Daily OT threshold = 8h
 *
 * Shift A = 5h
 *
 * Shift B = 5h
 *
 * Before Shift B the employee already accumulated 5h, therefore:
 *
 * Antes del Shift B el empleado ya acumuló 5h, por lo tanto:
 *
 * Shift B:
 * 3h REGULAR
 * 2h DAILY_OVERTIME
 */
class DailyOvertimeClassifier {

    /**
     * Classifies a single Shift against the current daily accumulator.
     *
     * Clasifica un solo Shift contra el acumulador diario actual.
     */
    fun classify(
        shift: ShiftHoursCalculationInput,
        accumulatedSecondsBeforeShift: Long,
    ): ShiftHoursCalculationResult {

        require(
            shift.scheduledEndUtc >
                    shift.scheduledStartUtc
        ) {
            "Shift ${shift.shiftId} must end after it starts."
        }

        require(
            accumulatedSecondsBeforeShift >= 0L
        ) {
            "Accumulated daily seconds cannot be negative."
        }

        val rules =
            shift.overtimeRules

        /*
         * Without overtime configuration there is nothing to classify.
         * The complete Shift remains Regular.
         *
         * Sin configuración de Overtime no existe nada que clasificar.
         * El Shift completo permanece como Regular.
         */
        if (rules == null) {
            return regularOnly(
                shift = shift,
            )
        }

        /*
         * Only active thresholds participate in classification.
         *
         * Solamente los thresholds activos participan en la
         * clasificación.
         */
        val dailyOtThresholdSeconds =
            if (rules.dailyOtActive) {
                rules.dailyOtMinHours
                    ?.toSeconds()
            } else {
                null
            }

        val dailyDoubleOtThresholdSeconds =
            if (rules.dailyDoubleOtActive) {
                rules.dailyDoubleOtMinHours
                    ?.toSeconds()
            } else {
                null
            }

        if (
            dailyOtThresholdSeconds == null &&
            dailyDoubleOtThresholdSeconds == null
        ) {
            return regularOnly(
                shift = shift,
            )
        }

        val segments =
            buildSegments(
                start =
                    shift.scheduledStartUtc,
                end =
                    shift.scheduledEndUtc,
                accumulatedSecondsBeforeShift =
                    accumulatedSecondsBeforeShift,
                dailyOtThresholdSeconds =
                    dailyOtThresholdSeconds,
                dailyDoubleOtThresholdSeconds =
                    dailyDoubleOtThresholdSeconds,
            )

        return ShiftHoursCalculationResult(
            shiftId =
                shift.shiftId,
            segments =
                segments,
        )
    }

    /**
     * Splits the Shift whenever the employee crosses one of the
     * configured daily thresholds.
     *
     * Divide el Shift cada vez que el empleado cruza uno de los
     * thresholds diarios configurados.
     *
     * Thresholds are evaluated against accumulated DAILY time instead of
     * being recalculated independently from the beginning of every Shift.
     *
     * Los thresholds se evalúan contra el tiempo DIARIO acumulado en lugar
     * de recalcularse independientemente desde el inicio de cada Shift.
     *
     * The interval is represented as [start, end).
     *
     * El intervalo se representa como [start, end).
     */
    private fun buildSegments(
        start: Instant,
        end: Instant,
        accumulatedSecondsBeforeShift: Long,
        dailyOtThresholdSeconds: Long?,
        dailyDoubleOtThresholdSeconds: Long?,
    ): List<ShiftHoursSegment> {

        val segments =
            mutableListOf<ShiftHoursSegment>()

        var cursor =
            start

        var dailySeconds =
            accumulatedSecondsBeforeShift

        /*
         * Process the Shift sequentially.
         *
         * Each loop iteration determines the classification at the
         * current accumulated daily time and finds the next threshold
         * that could change that classification.
         *
         * Procesamos el Shift secuencialmente.
         *
         * Cada iteración determina la clasificación correspondiente
         * al tiempo diario acumulado actual y encuentra el siguiente
         * threshold que podría cambiar dicha clasificación.
         */
        while (cursor < end) {

            val type =
                resolveType(
                    accumulatedDailySeconds =
                        dailySeconds,
                    dailyOtThresholdSeconds =
                        dailyOtThresholdSeconds,
                    dailyDoubleOtThresholdSeconds =
                        dailyDoubleOtThresholdSeconds,
                )

            val nextThreshold =
                findNextThreshold(
                    accumulatedDailySeconds =
                        dailySeconds,
                    dailyOtThresholdSeconds =
                        dailyOtThresholdSeconds,
                    dailyDoubleOtThresholdSeconds =
                        dailyDoubleOtThresholdSeconds,
                )

            val remainingShiftSeconds =
                Duration.between(
                    cursor,
                    end,
                ).seconds

            /*
             * If another threshold exists, consume only the amount of
             * time required to reach it.
             *
             * If there are no remaining thresholds, consume the rest
             * of the Shift using the current classification.
             *
             * Si existe otro threshold, consumimos solamente el tiempo
             * necesario para alcanzarlo.
             *
             * Si ya no existen thresholds pendientes, consumimos el
             * resto del Shift utilizando la clasificación actual.
             */
            val segmentSeconds =
                if (nextThreshold != null) {

                    val secondsUntilThreshold =
                        nextThreshold -
                                dailySeconds

                    minOf(
                        remainingShiftSeconds,
                        secondsUntilThreshold,
                    )
                } else {
                    remainingShiftSeconds
                }

            /*
             * Defensive fallback against invalid threshold configuration.
             *
             * Protección defensiva contra una configuración inválida de
             * thresholds.
             */
            if (segmentSeconds <= 0L) {
                throw IllegalStateException(
                    "Unable to advance Shift Hours calculation " +
                            "for interval $cursor -> $end."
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

            dailySeconds +=
                segmentSeconds
        }

        return segments
    }

    /**
     * Determines the classification corresponding to the accumulated
     * daily time at the current cursor position.
     *
     * Determina la clasificación correspondiente al tiempo diario
     * acumulado en la posición actual del cursor.
     *
     * Double Overtime has the highest daily precedence.
     *
     * Daily Double Overtime tiene la mayor precedencia diaria.
     */
    private fun resolveType(
        accumulatedDailySeconds: Long,
        dailyOtThresholdSeconds: Long?,
        dailyDoubleOtThresholdSeconds: Long?,
    ): ShiftHoursType {

        if (
            dailyDoubleOtThresholdSeconds != null &&
            accumulatedDailySeconds >=
            dailyDoubleOtThresholdSeconds
        ) {
            return ShiftHoursType
                .DAILY_DOUBLE_OVERTIME
        }

        if (
            dailyOtThresholdSeconds != null &&
            accumulatedDailySeconds >=
            dailyOtThresholdSeconds
        ) {
            return ShiftHoursType
                .DAILY_OVERTIME
        }

        return ShiftHoursType.REGULAR
    }

    /**
     * Finds the nearest active daily threshold that has not yet been
     * reached.
     *
     * Encuentra el threshold diario activo más cercano que todavía no
     * ha sido alcanzado.
     */
    private fun findNextThreshold(
        accumulatedDailySeconds: Long,
        dailyOtThresholdSeconds: Long?,
        dailyDoubleOtThresholdSeconds: Long?,
    ): Long? =
        listOfNotNull(
            dailyOtThresholdSeconds,
            dailyDoubleOtThresholdSeconds,
        )
            .filter {
                it > accumulatedDailySeconds
            }
            .minOrNull()

    /**
     * Creates a result where the complete Shift is Regular.
     *
     * Crea un resultado donde el Shift completo es Regular.
     */
    private fun regularOnly(
        shift: ShiftHoursCalculationInput,
    ): ShiftHoursCalculationResult =
        ShiftHoursCalculationResult(
            shiftId =
                shift.shiftId,
            segments =
                listOf(
                    ShiftHoursSegment(
                        start =
                            shift.scheduledStartUtc,
                        end =
                            shift.scheduledEndUtc,
                        type =
                            ShiftHoursType.REGULAR,
                    )
                ),
        )

    /**
     * Converts a configured threshold from hours to seconds.
     *
     * Convierte un threshold configurado de horas a segundos.
     *
     * Example / Ejemplo:
     *
     * 8.5h * 3600 = 30600 seconds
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