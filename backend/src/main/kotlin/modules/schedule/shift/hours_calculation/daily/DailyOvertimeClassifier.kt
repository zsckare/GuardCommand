package com.modules.schedule.shift.hours_calculation.daily

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant

/**
 * Applies Daily Overtime classification to one Shift.
 *
 * Aplica la clasificación Daily Overtime a un Shift.
 *
 * Daily thresholds are evaluated against accumulated calculation time,
 * not against wall-clock distance from the Shift start.
 *
 * Los thresholds Daily se evalúan contra tiempo de cálculo acumulado,
 * no contra la distancia de reloj desde el inicio del Shift.
 *
 * This distinction is important when Breaks create gaps inside the Shift.
 *
 * Esta distinción es importante cuando los Breaks crean huecos dentro
 * del Shift.
 *
 * Example:
 *
 * Ejemplo:
 *
 * Shift:
 * 07:00 -> 16:00
 *
 * Break:
 * 11:00 -> 11:30
 *
 * Daily OT:
 * 8h
 *
 * Effective worked/projected time reaches 8h at 15:30, not at 15:00.
 *
 * El tiempo efectivo trabajado/proyectado alcanza las 8h a las 15:30,
 * no a las 15:00.
 */
class DailyOvertimeClassifier {

    /**
     * Legacy/convenience overload for one continuous Scheduled Shift.
     *
     * Overload de compatibilidad/conveniencia para un Shift Scheduled
     * continuo.
     *
     * This method remains available while callers are migrated to effective
     * calculation intervals.
     *
     * Este método permanece disponible mientras los callers son migrados a
     * intervalos efectivos de cálculo.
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

        val interval =
            ShiftHoursAccumulationInterval(
                startUtc =
                    shift.scheduledStartUtc,
                endUtc =
                    shift.scheduledEndUtc,
                basis =
                    com.modules.schedule.shift.hours_calculation.model
                        .ShiftHoursAccumulationBasis.PROJECTED,
            )

        return classify(
            shift =
                shift,
            intervals =
                listOf(
                    interval
                ),
            accumulatedSecondsBeforeShift =
                accumulatedSecondsBeforeShift,
        )
    }

    /**
     * Classifies the effective calculation intervals for one Shift.
     *
     * Clasifica los intervalos efectivos de cálculo de un Shift.
     *
     * The intervals may contain gaps.
     *
     * Los intervalos pueden contener huecos.
     *
     * A gap represents time that does not participate in accumulation,
     * such as an excluded Scheduled Break.
     *
     * Un hueco representa tiempo que no participa en acumulación,
     * como un Break Scheduled excluido.
     */
    fun classify(
        shift: ShiftHoursCalculationInput,
        intervals: List<ShiftHoursAccumulationInterval>,
        accumulatedSecondsBeforeShift: Long,
    ): ShiftHoursCalculationResult {

        require(
            accumulatedSecondsBeforeShift >= 0L
        ) {
            "Accumulated daily seconds cannot be negative."
        }

        /*
         * Effective intervals must be ordered and non-overlapping.
         *
         * Los intervalos efectivos deben estar ordenados y no deben
         * superponerse.
         */
        validateIntervals(
            shift =
                shift,
            intervals =
                intervals,
        )

        /*
         * No effective intervals means this Shift contributes no Scheduled
         * calculation time.
         *
         * Si no existen intervalos efectivos, este Shift no contribuye
         * tiempo al cálculo Scheduled.
         */
        if (
            intervals.isEmpty()
        ) {
            return ShiftHoursCalculationResult(
                shiftId =
                    shift.shiftId,
                segments =
                    emptyList(),
            )
        }

        val rules =
            shift.overtimeRules

        /*
         * Without overtime rules every effective interval remains Regular.
         *
         * Sin reglas de overtime todos los intervalos efectivos permanecen
         * como Regular.
         */
        if (
            rules == null
        ) {
            return regularOnly(
                shift =
                    shift,
                intervals =
                    intervals,
            )
        }

        val dailyOtThresholdSeconds =
            if (
                rules.dailyOtActive
            ) {
                rules.dailyOtMinHours
                    ?.toSeconds()
            } else {
                null
            }

        val dailyDoubleOtThresholdSeconds =
            if (
                rules.dailyDoubleOtActive
            ) {
                rules.dailyDoubleOtMinHours
                    ?.toSeconds()
            } else {
                null
            }

        /*
         * No active thresholds means every effective interval is Regular.
         *
         * Si no existen thresholds activos, todos los intervalos efectivos
         * son Regular.
         */
        if (
            dailyOtThresholdSeconds == null &&
            dailyDoubleOtThresholdSeconds == null
        ) {
            return regularOnly(
                shift =
                    shift,
                intervals =
                    intervals,
            )
        }

        /*
         * Daily accumulation advances only through effective calculation
         * intervals.
         *
         * La acumulación Daily avanza únicamente a través de intervalos
         * efectivos de cálculo.
         *
         * Break gaps therefore consume zero accumulated seconds.
         *
         * Por lo tanto, los huecos de Break consumen cero segundos
         * acumulados.
         */
        var accumulatedDailySeconds =
            accumulatedSecondsBeforeShift

        val outputSegments =
            mutableListOf<ShiftHoursSegment>()

        intervals.forEach { interval ->

            val intervalSegments =
                buildSegments(
                    start =
                        interval.startUtc,
                    end =
                        interval.endUtc,
                    accumulatedSecondsBeforeInterval =
                        accumulatedDailySeconds,
                    dailyOtThresholdSeconds =
                        dailyOtThresholdSeconds,
                    dailyDoubleOtThresholdSeconds =
                        dailyDoubleOtThresholdSeconds,
                )

            outputSegments.addAll(
                intervalSegments
            )

            accumulatedDailySeconds +=
                interval.durationSeconds
        }

        return ShiftHoursCalculationResult(
            shiftId =
                shift.shiftId,
            segments =
                outputSegments,
        )
    }

    /**
     * Classifies one continuous effective interval.
     *
     * Clasifica un intervalo efectivo continuo.
     *
     * The interval can be split whenever an active Daily threshold is crossed.
     *
     * El intervalo puede dividirse cuando se cruza un threshold Daily activo.
     */
    private fun buildSegments(
        start: Instant,
        end: Instant,
        accumulatedSecondsBeforeInterval: Long,
        dailyOtThresholdSeconds: Long?,
        dailyDoubleOtThresholdSeconds: Long?,
    ): List<ShiftHoursSegment> {

        require(
            end >
                    start
        ) {
            "Daily calculation interval must end after start."
        }

        var cursor =
            start

        var dailySeconds =
            accumulatedSecondsBeforeInterval

        val segments =
            mutableListOf<ShiftHoursSegment>()

        while (
            cursor <
            end
        ) {

            /*
             * Determine the classification at the current accumulated
             * position.
             *
             * Determinamos la clasificación en la posición acumulada
             * actual.
             */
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

            val remainingIntervalSeconds =
                Duration
                    .between(
                        cursor,
                        end,
                    )
                    .seconds

            /*
             * If another threshold exists, calculate how much effective
             * duration remains before reaching it.
             *
             * Si existe otro threshold, calculamos cuánto tiempo efectivo
             * falta para alcanzarlo.
             */
            val secondsUntilThreshold =
                nextThreshold
                    ?.minus(
                        dailySeconds
                    )

            val segmentSeconds =
                if (
                    secondsUntilThreshold != null
                ) {
                    minOf(
                        remainingIntervalSeconds,
                        secondsUntilThreshold,
                    )
                } else {
                    remainingIntervalSeconds
                }

            require(
                segmentSeconds >
                        0L
            ) {
                "Unable to advance Daily Shift Hours calculation " +
                        "for interval $cursor -> $end."
            }

            val segmentEnd =
                cursor.plusSeconds(
                    segmentSeconds
                )

            segments.add(
                ShiftHoursSegment(
                    start =
                        cursor,
                    end =
                        segmentEnd,
                    type =
                        type,
                )
            )

            cursor =
                segmentEnd

            dailySeconds +=
                segmentSeconds
        }

        return segments
    }

    /**
     * Determines the Daily classification at one accumulated position.
     *
     * Determina la clasificación Daily en una posición acumulada.
     *
     * Daily Double Overtime has the highest precedence.
     *
     * Daily Double Overtime tiene la mayor precedencia.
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
     * Finds the nearest active threshold that has not yet been reached.
     *
     * Encuentra el threshold activo más cercano que todavía no ha sido
     * alcanzado.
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
                it >
                        accumulatedDailySeconds
            }
            .minOrNull()

    /**
     * Creates Regular segments for every effective calculation interval.
     *
     * Crea segmentos Regular para cada intervalo efectivo de cálculo.
     */
    private fun regularOnly(
        shift: ShiftHoursCalculationInput,
        intervals: List<ShiftHoursAccumulationInterval>,
    ): ShiftHoursCalculationResult =
        ShiftHoursCalculationResult(
            shiftId =
                shift.shiftId,
            segments =
                intervals.map { interval ->
                    ShiftHoursSegment(
                        start =
                            interval.startUtc,
                        end =
                            interval.endUtc,
                        type =
                            ShiftHoursType.REGULAR,
                    )
                },
        )

    /**
     * Validates interval ordering and containment.
     *
     * Valida el orden y contención de los intervalos.
     *
     * Gaps are allowed because a Break intentionally creates a gap.
     *
     * Los huecos están permitidos porque un Break crea intencionalmente
     * un hueco.
     */
    private fun validateIntervals(
        shift: ShiftHoursCalculationInput,
        intervals: List<ShiftHoursAccumulationInterval>,
    ) {

        intervals.forEach { interval ->

            require(
                interval.startUtc >=
                        shift.scheduledStartUtc
            ) {
                "Calculation interval starts before Shift '${shift.shiftId}'."
            }

            require(
                interval.endUtc <=
                        shift.scheduledEndUtc
            ) {
                "Calculation interval ends after Shift '${shift.shiftId}'."
            }
        }

        for (
        index in
        1 until intervals.size
        ) {
            val previous =
                intervals[index - 1]

            val current =
                intervals[index]

            require(
                previous.endUtc <=
                        current.startUtc
            ) {
                "Calculation intervals overlap for Shift '${shift.shiftId}'."
            }
        }
    }

    /**
     * Converts decimal hours into seconds.
     *
     * Convierte horas decimales a segundos.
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