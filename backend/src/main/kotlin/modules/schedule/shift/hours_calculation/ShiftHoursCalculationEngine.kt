package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.accumulator.ShiftHoursWorkedProjectedAccumulator
import com.modules.schedule.shift.hours_calculation.daily.DailyOvertimeClassifier
import com.modules.schedule.shift.hours_calculation.daily.ScheduledShiftHoursDailySliceProvider
import com.modules.schedule.shift.hours_calculation.daily.ShiftHoursDailySlice
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationSnapshot
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationContext
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursDailyAccumulationSnapshot
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.seventhday.SeventhDayAccumulator
import com.modules.schedule.shift.hours_calculation.seventhday.SeventhDayContext
import com.modules.schedule.shift.hours_calculation.seventhday.SeventhDayHoursClassifier
import com.modules.schedule.shift.hours_calculation.timeline.ScheduledShiftHoursIntervalProvider
import com.modules.schedule.shift.hours_calculation.weekly.WeeklyOvertimeClassifier
import java.time.Instant
import java.util.UUID

/**
 * Main orchestration engine for Shift Hours classification.
 *
 * Motor principal de orquestación para la clasificación de horas de los
 * Shifts.
 *
 * The engine does not preserve state between executions. All accumulators
 * exist only inside the current calculation batch.
 *
 * El motor no conserva estado entre ejecuciones. Todos los acumuladores
 * existen únicamente dentro del lote de cálculo actual.
 *
 * Scheduled calculation pipeline:
 *
 * Pipeline de cálculo Scheduled:
 *
 * Scheduled Shift
 *      ↓
 * Break-aware effective intervals
 *      ↓
 * PostgreSQL-resolved Daily slices
 *      ↓
 * Daily OT / Double OT per calculation day
 *      ↓
 * Weekly OT over the chronological Daily result
 *      ↓
 * Seventh Day classification per calculation day
 *      ↓
 * Final Shift result
 *
 * Calendar boundaries are never calculated by Kotlin.
 *
 * Las fronteras de calendario nunca son calculadas por Kotlin.
 */
class ShiftHoursCalculationEngine(
    private val dailyOvertimeClassifier:
    DailyOvertimeClassifier =
        DailyOvertimeClassifier(),

    private val weeklyOvertimeClassifier:
    WeeklyOvertimeClassifier =
        WeeklyOvertimeClassifier(),

    private val seventhDayHoursClassifier:
    SeventhDayHoursClassifier =
        SeventhDayHoursClassifier(),

    private val scheduledIntervalProvider:
    ScheduledShiftHoursIntervalProvider =
        ScheduledShiftHoursIntervalProvider(),

    private val scheduledDailySliceProvider:
    ScheduledShiftHoursDailySliceProvider =
        ScheduledShiftHoursDailySliceProvider(),
) {

    /**
     * Calculates one isolated Shift.
     *
     * Calcula un Shift aislado.
     *
     * Daily accumulation resets independently for every PostgreSQL-resolved
     * calculation day touched by the Shift.
     *
     * La acumulación Daily se reinicia independientemente para cada día de
     * cálculo resuelto por PostgreSQL que toque el Shift.
     *
     * Weekly accumulation starts at zero because no previous batch context
     * exists.
     *
     * Weekly comienza en cero porque no existe contexto anterior del lote.
     *
     * Seventh Day is intentionally not evaluated for an isolated Shift.
     *
     * Seventh Day no se evalúa intencionalmente para un Shift aislado.
     */
    fun calculate(
        shift: ShiftHoursCalculationInput,
        context: ShiftHoursCalculationContext,
    ): ShiftHoursCalculationResult {

        requireSupportedTimeline(
            context =
                context,
        )

        /*
         * Resolve effective Scheduled intervals first.
         *
         * Resolvemos primero los intervalos efectivos Scheduled.
         *
         * Break time excluded by the Scheduled strategy is already absent
         * from this collection.
         *
         * El tiempo de Break excluido por la estrategia Scheduled ya está
         * ausente de esta colección.
         */
        val accumulationIntervals =
            scheduledIntervalProvider.resolve(
                shift =
                    shift,
            )

        /*
         * Divide those effective intervals using only PostgreSQL-resolved
         * UTC day boundaries.
         *
         * Dividimos esos intervalos efectivos utilizando únicamente las
         * fronteras UTC de día resueltas por PostgreSQL.
         */
        val dailySlices =
            scheduledDailySliceProvider.resolve(
                shift =
                    shift,
                intervals =
                    accumulationIntervals,
            )

        val dailySegments =
            mutableListOf<ShiftHoursSegment>()

        val dailyAccumulations =
            mutableListOf<
                    ShiftHoursDailyAccumulationSnapshot
                    >()

        /*
         * An isolated Shift can still cross multiple calculation days.
         *
         * Un Shift aislado puede cruzar varios días de cálculo.
         *
         * Each day therefore receives an independent Daily accumulator.
         *
         * Cada día recibe por lo tanto un acumulador Daily independiente.
         */
        dailySlices.forEach { slice ->

            val dailyAccumulator =
                ShiftHoursWorkedProjectedAccumulator()

            val before =
                dailyAccumulator.snapshot()

            val dailyResult =
                dailyOvertimeClassifier.classify(
                    shift =
                        shift,
                    intervals =
                        slice.intervals,
                    accumulatedSecondsBeforeShift =
                        dailyAccumulator
                            .accumulatedSeconds,
                )

            dailySegments +=
                dailyResult.segments

            addIntervals(
                accumulator =
                    dailyAccumulator,
                slice =
                    slice,
            )

            val after =
                dailyAccumulator.snapshot()

            dailyAccumulations +=
                ShiftHoursDailyAccumulationSnapshot(
                    calculationDayStartUtc =
                        slice.calculationDayStartUtc,
                    before =
                        before,
                    after =
                        after,
                )
        }

        /*
         * Build one chronological Daily result for Weekly processing.
         *
         * Construimos un único resultado Daily cronológico para el
         * procesamiento Weekly.
         */
        val mergedDailyResult =
            ShiftHoursCalculationResult(
                shiftId =
                    shift.shiftId,
                segments =
                    dailySegments
                        .sortedBy {
                            it.start
                        },
                dailyAccumulations =
                    dailyAccumulations,
            )

        val weeklyAccumulator =
            ShiftHoursWorkedProjectedAccumulator()

        val weeklyAccumulationBefore =
            weeklyAccumulator.snapshot()

        val weeklyResult =
            weeklyOvertimeClassifier.classify(
                shift =
                    shift,
                dailyResult =
                    mergedDailyResult,
                accumulatedSecondsBeforeShift =
                    weeklyAccumulator
                        .accumulatedSeconds,
            )

        accumulationIntervals.forEach { interval ->

            weeklyAccumulator.add(
                basis =
                    interval.basis,
                seconds =
                    interval.durationSeconds,
            )
        }

        val weeklyAccumulationAfter =
            weeklyAccumulator.snapshot()

        /*
         * Legacy singular Daily snapshots remain meaningful only when the
         * Shift belongs to exactly one calculation day.
         *
         * Los snapshots Daily singulares legacy solamente son significativos
         * cuando el Shift pertenece exactamente a un día de cálculo.
         */
        val legacyDailyBefore =
            dailyAccumulations
                .singleOrNull()
                ?.before
                ?: ShiftHoursAccumulationSnapshot.EMPTY

        val legacyDailyAfter =
            dailyAccumulations
                .singleOrNull()
                ?.after
                ?: ShiftHoursAccumulationSnapshot.EMPTY

        return weeklyResult.copy(
            dailyAccumulations =
                dailyAccumulations,
            dailyAccumulationBefore =
                legacyDailyBefore,
            dailyAccumulationAfter =
                legacyDailyAfter,
            weeklyAccumulationBefore =
                weeklyAccumulationBefore,
            weeklyAccumulationAfter =
                weeklyAccumulationAfter,
        )
    }

    /**
     * Calculates multiple Shifts while maintaining independent Daily,
     * Weekly and Seventh Day state for each Employee.
     *
     * Calcula múltiples Shifts manteniendo estado Daily, Weekly y Seventh
     * Day independiente para cada Employee.
     */
    fun calculate(
        shifts: List<ShiftHoursCalculationInput>,
        context: ShiftHoursCalculationContext,
    ): List<ShiftHoursCalculationResult> {

        requireSupportedTimeline(
            context =
                context,
        )

        if (
            shifts.isEmpty()
        ) {
            return emptyList()
        }

        /*
         * Chronological order is mandatory because all accumulators depend
         * on previously processed time.
         *
         * El orden cronológico es obligatorio porque todos los acumuladores
         * dependen del tiempo procesado anteriormente.
         */
        val orderedShifts =
            shifts.sortedWith(
                compareBy<ShiftHoursCalculationInput>(
                    {
                        it.scheduledStartUtc
                    },
                    {
                        it.shiftId.toString()
                    },
                )
            )

        /*
         * Daily identity requires only:
         *
         * Identidad Daily requiere únicamente:
         *
         * Employee + PostgreSQL-resolved calculationDayStartUtc.
         */
        val dailyAccumulators =
            mutableMapOf<
                    DailyAccumulatorKey,
                    ShiftHoursWorkedProjectedAccumulator
                    >()

        /*
         * Weekly state remains scoped by Employee + operational week.
         *
         * Weekly continúa scoped por Employee + semana operacional.
         */
        val weeklyAccumulators =
            mutableMapOf<
                    WeeklyAccumulatorKey,
                    ShiftHoursWorkedProjectedAccumulator
                    >()

        /*
         * Seventh Day uses the same operational-week scope as Weekly.
         *
         * Seventh Day utiliza el mismo scope de semana operacional que
         * Weekly.
         */
        val seventhDayAccumulators =
            mutableMapOf<
                    WeeklyAccumulatorKey,
                    SeventhDayAccumulator
                    >()

        return orderedShifts.map { shift ->

            val employeeId =
                shift.employeeId

            /*
             * Unassigned Shifts cannot participate in Employee-level Daily,
             * Weekly or Seventh Day accumulation.
             *
             * Los Shifts sin Employee no pueden participar en acumulación
             * Daily, Weekly ni Seventh Day a nivel Employee.
             */
            if (
                employeeId == null
            ) {
                return@map calculate(
                    shift =
                        shift,
                    context =
                        context,
                )
            }

            /*
             * Resolve Break-aware Scheduled intervals before any
             * classification.
             *
             * Resolvemos los intervalos Scheduled Break-aware antes de
             * cualquier clasificación.
             */
            val accumulationIntervals =
                scheduledIntervalProvider.resolve(
                    shift =
                        shift,
                )

            /*
             * Split the effective intervals into calculation days.
             *
             * Dividimos los intervalos efectivos entre días de cálculo.
             */
            val dailySlices =
                scheduledDailySliceProvider.resolve(
                    shift =
                        shift,
                    intervals =
                        accumulationIntervals,
                )

            val weeklyKey =
                WeeklyAccumulatorKey(
                    employeeId =
                        employeeId,
                    rangeStartUtc =
                        shift.operationalWeek
                            .rangeStartUtc,
                    rangeEndUtc =
                        shift.operationalWeek
                            .rangeEndUtc,
                )

            val weeklyAccumulator =
                weeklyAccumulators
                    .getOrPut(
                        weeklyKey
                    ) {
                        ShiftHoursWorkedProjectedAccumulator()
                    }

            val seventhDayAccumulator =
                seventhDayAccumulators
                    .getOrPut(
                        weeklyKey
                    ) {
                        SeventhDayAccumulator()
                    }

            val weeklyAccumulationBefore =
                weeklyAccumulator.snapshot()

            /*
             * -------------------------------------------------------------
             * Phase 1: Daily
             * -------------------------------------------------------------
             *
             * Fase 1: Daily.
             * -------------------------------------------------------------
             */

            val dailySegments =
                mutableListOf<ShiftHoursSegment>()

            val dailyAccumulations =
                mutableListOf<
                        ShiftHoursDailyAccumulationSnapshot
                        >()

            dailySlices.forEach { slice ->

                val dailyKey =
                    DailyAccumulatorKey(
                        employeeId =
                            employeeId,
                        calculationDayStartUtc =
                            slice.calculationDayStartUtc,
                    )

                val dailyAccumulator =
                    dailyAccumulators
                        .getOrPut(
                            dailyKey
                        ) {
                            ShiftHoursWorkedProjectedAccumulator()
                        }

                val before =
                    dailyAccumulator.snapshot()

                /*
                 * Daily classifier sees only the intervals belonging to
                 * this calculation day.
                 *
                 * El classifier Daily solamente ve los intervalos
                 * pertenecientes a este día de cálculo.
                 */
                val sliceDailyResult =
                    dailyOvertimeClassifier.classify(
                        shift =
                            shift,
                        intervals =
                            slice.intervals,
                        accumulatedSecondsBeforeShift =
                            dailyAccumulator
                                .accumulatedSeconds,
                    )

                dailySegments +=
                    sliceDailyResult.segments

                /*
                 * The exact same intervals classified above are the ones
                 * accumulated.
                 *
                 * Los mismos intervalos exactos clasificados arriba son los
                 * que se acumulan.
                 */
                addIntervals(
                    accumulator =
                        dailyAccumulator,
                    slice =
                        slice,
                )

                val after =
                    dailyAccumulator.snapshot()

                dailyAccumulations +=
                    ShiftHoursDailyAccumulationSnapshot(
                        calculationDayStartUtc =
                            slice.calculationDayStartUtc,
                        before =
                            before,
                        after =
                            after,
                    )
            }

            val mergedDailyResult =
                ShiftHoursCalculationResult(
                    shiftId =
                        shift.shiftId,
                    segments =
                        dailySegments
                            .sortedBy {
                                it.start
                            },
                    dailyAccumulations =
                        dailyAccumulations,
                )

            /*
             * -------------------------------------------------------------
             * Phase 2: Weekly
             * -------------------------------------------------------------
             *
             * Fase 2: Weekly.
             * -------------------------------------------------------------
             *
             * Weekly sees one complete chronological Shift result even when
             * Daily reset one or more times inside the Shift.
             *
             * Weekly recibe un resultado cronológico completo del Shift
             * aunque Daily se haya reiniciado una o más veces dentro del
             * Shift.
             */
            val weeklyResult =
                weeklyOvertimeClassifier.classify(
                    shift =
                        shift,
                    dailyResult =
                        mergedDailyResult,
                    accumulatedSecondsBeforeShift =
                        weeklyAccumulator
                            .accumulatedSeconds,
                )

            /*
             * -------------------------------------------------------------
             * Phase 3: Seventh Day
             * -------------------------------------------------------------
             *
             * Fase 3: Seventh Day.
             * -------------------------------------------------------------
             *
             * Seventh Day must also be evaluated independently for every
             * calculation day touched by the Shift.
             *
             * Seventh Day también debe evaluarse independientemente para
             * cada día de cálculo tocado por el Shift.
             */
            val seventhDaySegments =
                mutableListOf<ShiftHoursSegment>()

            dailySlices.forEach { slice ->

                val dailySnapshot =
                    dailyAccumulations
                        .single {
                            it.calculationDayStartUtc ==
                                    slice.calculationDayStartUtc
                        }

                val seventhDayContext =
                    SeventhDayContext(
                        accumulatedDayCountBefore =
                            seventhDayAccumulator
                                .accumulatedDayCount,
                        isSeventhDay =
                            seventhDayAccumulator
                                .isSeventhDay(
                                    dayStartUtc =
                                        slice.calculationDayStartUtc,
                                ),
                    )

                println(
                    "Seventh Day Context: " +
                            "dayStartUtc=" +
                            slice.calculationDayStartUtc +
                            ", daysBefore=" +
                            seventhDayContext
                                .accumulatedDayCountBefore +
                            ", isSeventhDay=" +
                            seventhDayContext
                                .isSeventhDay
                )

                /*
                 * Weekly may have split Daily segments again. Select every
                 * Weekly segment geometrically contained by this Daily
                 * slice.
                 *
                 * Weekly puede haber vuelto a dividir segmentos Daily.
                 * Seleccionamos cada segmento Weekly contenido
                 * geométricamente dentro de este Daily slice.
                 */
                val sliceWeeklySegments =
                    weeklyResult.segments
                        .filter { segment ->

                            belongsToSlice(
                                segment =
                                    segment,
                                slice =
                                    slice,
                            )
                        }

                val sliceWeeklyResult =
                    weeklyResult.copy(
                        segments =
                            sliceWeeklySegments,
                    )

                /*
                 * Seventh Day thresholds use accumulation from the current
                 * calculation day only.
                 *
                 * Los thresholds Seventh Day utilizan únicamente la
                 * acumulación del día de cálculo actual.
                 */
                val sliceSeventhDayResult =
                    seventhDayHoursClassifier.classify(
                        shift =
                            shift,
                        inputResult =
                            sliceWeeklyResult,
                        context =
                            seventhDayContext,
                        accumulatedSecondsBeforeShift =
                            dailySnapshot
                                .before
                                .accumulatedSeconds,
                    )

                seventhDaySegments +=
                    sliceSeventhDayResult.segments

                /*
                 * Register the calculation day only after it actually
                 * contributed effective time.
                 *
                 * Registramos el día de cálculo solamente después de que
                 * realmente haya contribuido tiempo efectivo.
                 */
                if (
                    slice.intervals.isNotEmpty()
                ) {
                    seventhDayAccumulator.add(
                        dayStartUtc =
                            slice.calculationDayStartUtc,
                    )
                }
            }

            /*
             * Weekly accumulation is continuous across Daily boundaries.
             *
             * La acumulación Weekly es continua a través de las fronteras
             * Daily.
             */
            accumulationIntervals.forEach { interval ->

                weeklyAccumulator.add(
                    basis =
                        interval.basis,
                    seconds =
                        interval.durationSeconds,
                )
            }

            val weeklyAccumulationAfter =
                weeklyAccumulator.snapshot()

            /*
             * Keep legacy singular Daily snapshots only for true single-day
             * Shifts.
             *
             * Conservamos los snapshots Daily singulares legacy únicamente
             * para Shifts verdaderamente de un solo día.
             */
            val legacyDailyBefore =
                dailyAccumulations
                    .singleOrNull()
                    ?.before
                    ?: ShiftHoursAccumulationSnapshot.EMPTY

            val legacyDailyAfter =
                dailyAccumulations
                    .singleOrNull()
                    ?.after
                    ?: ShiftHoursAccumulationSnapshot.EMPTY

            /*
             * If no effective intervals exist, Seventh Day produces no
             * segments. Preserve the Weekly result in that edge case.
             *
             * Si no existen intervalos efectivos, Seventh Day no produce
             * segmentos. Conservamos el resultado Weekly en ese caso.
             */
            val finalSegments =
                if (
                    dailySlices.isEmpty()
                ) {
                    weeklyResult.segments
                } else {
                    seventhDaySegments
                        .sortedBy {
                            it.start
                        }
                }

            weeklyResult.copy(
                segments =
                    finalSegments,
                dailyAccumulations =
                    dailyAccumulations,
                dailyAccumulationBefore =
                    legacyDailyBefore,
                dailyAccumulationAfter =
                    legacyDailyAfter,
                weeklyAccumulationBefore =
                    weeklyAccumulationBefore,
                weeklyAccumulationAfter =
                    weeklyAccumulationAfter,
            )
        }
    }

    /**
     * Adds all intervals belonging to one Daily slice to its Daily
     * accumulator.
     *
     * Agrega todos los intervalos pertenecientes a un Daily slice a su
     * acumulador Daily.
     */
    private fun addIntervals(
        accumulator: ShiftHoursWorkedProjectedAccumulator,
        slice: ShiftHoursDailySlice,
    ) {

        slice.intervals.forEach { interval ->

            accumulator.add(
                basis =
                    interval.basis,
                seconds =
                    interval.durationSeconds,
            )
        }
    }

    /**
     * Determines whether one classified segment belongs completely to one
     * Daily slice.
     *
     * Determina si un segmento clasificado pertenece completamente a un
     * Daily slice.
     *
     * Because Daily boundaries were applied before classification, Weekly
     * may split an interval further but must never create a segment crossing
     * a Daily slice boundary.
     *
     * Debido a que las fronteras Daily fueron aplicadas antes de la
     * clasificación, Weekly puede dividir aún más un intervalo pero nunca
     * debe crear un segmento que cruce una frontera Daily.
     */
    private fun belongsToSlice(
        segment: ShiftHoursSegment,
        slice: ShiftHoursDailySlice,
    ): Boolean =
        slice.intervals.any { interval ->

            segment.start >=
                    interval.startUtc &&
                    segment.end <=
                    interval.endUtc
        }

    /**
     * Ensures that the requested timeline is explicitly supported.
     *
     * Garantiza que el timeline solicitado sea soportado explícitamente.
     */
    private fun requireSupportedTimeline(
        context: ShiftHoursCalculationContext,
    ) {

        when (
            context.timeline
        ) {

            ShiftHoursCalculationTimeline.SCHEDULED ->
                Unit

            ShiftHoursCalculationTimeline.PAYROLL ->
                throw UnsupportedOperationException(
                    "Payroll Shift Hours calculation is not implemented yet."
                )

            ShiftHoursCalculationTimeline.BILLING ->
                throw UnsupportedOperationException(
                    "Billing Shift Hours calculation is not implemented yet."
                )
        }
    }

    /**
     * Identifies one Employee's accumulator for one PostgreSQL-resolved
     * calculation day.
     *
     * Identifica el acumulador de un Employee para un día de cálculo
     * resuelto por PostgreSQL.
     *
     * calculationDayStartUtc alone is sufficient to identify the calendar
     * day. Kotlin does not require or invent a corresponding day end.
     *
     * calculationDayStartUtc es suficiente para identificar el día de
     * calendario. Kotlin no requiere ni inventa un final correspondiente.
     */
    private data class DailyAccumulatorKey(
        val employeeId: UUID,
        val calculationDayStartUtc: Instant,
    )

    /**
     * Identifies one Employee accumulator inside one operational week.
     *
     * Identifica un acumulador de Employee dentro de una semana
     * operacional.
     */
    private data class WeeklyAccumulatorKey(
        val employeeId: UUID,
        val rangeStartUtc: Instant,
        val rangeEndUtc: Instant,
    )
}