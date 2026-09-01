package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.accumulator.ShiftHoursWorkedProjectedAccumulator
import com.modules.schedule.shift.hours_calculation.daily.DailyOvertimeClassifier
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationContext
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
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
 * Motor principal de orquestación para la clasificación de horas
 * de los Shifts.
 *
 * The engine itself does not preserve state between executions.
 * All calculation accumulators exist only inside the current batch.
 *
 * El motor no conserva estado entre ejecuciones.
 * Todos los acumuladores existen solamente dentro del lote actual.
 *
 * Currently supported:
 *
 * Actualmente soportado:
 *
 * - Scheduled timeline
 * - Regular
 * - Daily Overtime
 * - Daily Double Overtime
 * - Daily accumulation across multiple Shifts
 * - Weekly Overtime
 * - Weekly Double Overtime
 * - Non-pyramid Daily / Weekly precedence
 * - Daily Worked / Projected accumulation
 * - Weekly Worked / Projected accumulation
 * - Daily and Weekly accumulation snapshots
 * - Seventh Day detection
 * - Seventh Day classification
 * - Scheduled Break exclusion
 *
 * - Timeline Scheduled
 * - Regular
 * - Daily Overtime
 * - Daily Double Overtime
 * - Acumulación diaria entre múltiples Shifts
 * - Weekly Overtime
 * - Weekly Double Overtime
 * - Precedencia Daily / Weekly sin pyramid
 * - Acumulación Daily Worked / Projected
 * - Acumulación Weekly Worked / Projected
 * - Snapshots de acumulación Daily y Weekly
 * - Detección Seventh Day
 * - Clasificación Seventh Day
 * - Exclusión de Breaks Scheduled
 *
 * Still pending:
 *
 * Todavía pendiente:
 *
 * - Payroll timeline
 * - Billing timeline
 * - Pyramid Overtime
 * - Payroll/Billing Break treatment
 * - Payroll Split Day
 * - Billing Split Day
 * - Shifts crossing calculation-day boundaries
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
) {

    /**
     * Calculates one isolated Shift using an explicit calculation
     * context.
     *
     * Calcula un Shift de manera aislada utilizando un contexto de
     * cálculo explícito.
     *
     * There is no previous accumulation context for an isolated Shift,
     * so Daily and Weekly accumulated time both start at zero.
     *
     * No existe contexto de acumulación previo para un Shift aislado,
     * por lo que el tiempo acumulado Daily y Weekly comienza en cero.
     *
     * Seventh Day is intentionally not evaluated here because an
     * isolated Shift does not contain the previous six calculation
     * days required to determine Seventh Day correctly.
     *
     * Seventh Day intencionalmente no se evalúa aquí porque un Shift
     * aislado no contiene los seis días de cálculo anteriores necesarios
     * para determinar Seventh Day correctamente.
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
         * Resolve effective Scheduled intervals before classification.
         *
         * Resolvemos los intervalos Scheduled efectivos antes de la
         * clasificación.
         *
         * Scheduled Breaks have already been removed from these intervals.
         *
         * Los Breaks Scheduled ya fueron eliminados de estos intervalos.
         */
        val accumulationIntervals =
            scheduledIntervalProvider.resolve(
                shift =
                    shift,
            )

        /*
         * Phase 1:
         * Daily classification.
         *
         * Fase 1:
         * Clasificación Daily.
         *
         * Daily classification receives the effective intervals instead of
         * assuming the complete Shift is one continuous accumulation window.
         *
         * Daily recibe los intervalos efectivos en lugar de asumir que todo
         * el Shift es una sola ventana continua de acumulación.
         */
        val dailyResult =
            dailyOvertimeClassifier
                .classify(
                    shift =
                        shift,
                    intervals =
                        accumulationIntervals,
                    accumulatedSecondsBeforeShift =
                        0L,
                )

        /*
         * Phase 2:
         * Weekly classification.
         *
         * Fase 2:
         * Clasificación Weekly.
         */
        val finalResult =
            weeklyOvertimeClassifier
                .classify(
                    shift =
                        shift,
                    dailyResult =
                        dailyResult,
                    accumulatedSecondsBeforeShift =
                        0L,
                )

        /*
         * Isolated calculation still creates accumulation snapshots so the
         * returned result accurately describes its contribution.
         *
         * El cálculo aislado también crea snapshots de acumulación para que
         * el resultado describa correctamente su contribución.
         */
        val dailyAccumulator =
            ShiftHoursWorkedProjectedAccumulator()

        val weeklyAccumulator =
            ShiftHoursWorkedProjectedAccumulator()

        val dailyAccumulationBefore =
            dailyAccumulator.snapshot()

        val weeklyAccumulationBefore =
            weeklyAccumulator.snapshot()

        /*
         * Daily and Weekly accumulation advance through exactly the same
         * effective intervals used by Daily classification.
         *
         * Daily y Weekly avanzan utilizando exactamente los mismos
         * intervalos efectivos utilizados por la clasificación Daily.
         */
        accumulationIntervals.forEach { interval ->

            dailyAccumulator.add(
                basis =
                    interval.basis,
                seconds =
                    interval.durationSeconds,
            )

            weeklyAccumulator.add(
                basis =
                    interval.basis,
                seconds =
                    interval.durationSeconds,
            )
        }

        val dailyAccumulationAfter =
            dailyAccumulator.snapshot()

        val weeklyAccumulationAfter =
            weeklyAccumulator.snapshot()

        return finalResult.copy(
            dailyAccumulationBefore =
                dailyAccumulationBefore,
            dailyAccumulationAfter =
                dailyAccumulationAfter,
            weeklyAccumulationBefore =
                weeklyAccumulationBefore,
            weeklyAccumulationAfter =
                weeklyAccumulationAfter,
        )
    }

    /**
     * Calculates multiple Shifts while maintaining Daily, Weekly and
     * Seventh Day accumulation independently for every employee.
     *
     * Calcula múltiples Shifts manteniendo acumulación Daily, Weekly y
     * Seventh Day independientemente para cada empleado.
     *
     * The calculation timeline is explicit and shared by the complete
     * batch.
     *
     * El timeline de cálculo es explícito y es compartido por todo el
     * lote.
     */
    fun calculate(
        shifts: List<ShiftHoursCalculationInput>,
        context: ShiftHoursCalculationContext,
    ): List<ShiftHoursCalculationResult> {

        /*
         * Validate the requested timeline before performing any
         * calculation.
         *
         * Validamos el timeline solicitado antes de realizar cualquier
         * cálculo.
         */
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
         * Calculation order matters because Daily, Weekly and Seventh
         * Day calculations depend on previously accumulated time.
         *
         * El orden del cálculo importa porque Daily, Weekly y Seventh
         * Day dependen del tiempo acumulado previamente.
         */
        val orderedShifts =
            shifts.sortedWith(
                compareBy<ShiftHoursCalculationInput>(
                    { it.scheduledStartUtc },
                    { it.shiftId.toString() },
                )
            )

        /*
         * Daily accumulation keeps WORKED and PROJECTED time separated.
         *
         * La acumulación Daily mantiene separado el tiempo WORKED y
         * PROJECTED.
         */
        val dailyAccumulators =
            mutableMapOf<
                    DailyAccumulatorKey,
                    ShiftHoursWorkedProjectedAccumulator
                    >()

        /*
         * Weekly accumulation keeps WORKED and PROJECTED time separated.
         *
         * La acumulación Weekly mantiene separado el tiempo WORKED y
         * PROJECTED.
         */
        val weeklyAccumulators =
            mutableMapOf<
                    WeeklyAccumulatorKey,
                    ShiftHoursWorkedProjectedAccumulator
                    >()

        /*
         * Seventh Day accumulation tracks distinct calculation days for
         * each employee inside each operational week.
         *
         * La acumulación Seventh Day rastrea los días de cálculo
         * distintos de cada empleado dentro de cada semana operacional.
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
             * Unassigned Shifts cannot participate in employee-level
             * accumulation.
             *
             * Los Shifts sin empleado asignado no pueden participar en
             * acumulación a nivel empleado.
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
             * Daily grouping uses the complete calculation-day range
             * already resolved by PostgreSQL.
             *
             * El agrupamiento Daily utiliza el rango completo del día de
             * cálculo ya resuelto por PostgreSQL.
             */
            val dailyKey =
                DailyAccumulatorKey(
                    employeeId =
                        employeeId,
                    rangeStartUtc =
                        shift.scheduledDayStartUtc,
                    rangeEndUtc =
                        shift.scheduledDayEndUtc,
                )

            /*
             * Weekly grouping uses the operational-week UTC range already
             * resolved by PostgreSQL.
             *
             * El agrupamiento Weekly utiliza el rango UTC de la semana
             * operacional ya resuelto por PostgreSQL.
             */
            val weeklyKey =
                WeeklyAccumulatorKey(
                    employeeId =
                        employeeId,
                    rangeStartUtc =
                        shift.operationalWeek.rangeStartUtc,
                    rangeEndUtc =
                        shift.operationalWeek.rangeEndUtc,
                )

            val dailyAccumulator =
                dailyAccumulators
                    .getOrPut(
                        dailyKey,
                    ) {
                        ShiftHoursWorkedProjectedAccumulator()
                    }

            val weeklyAccumulator =
                weeklyAccumulators
                    .getOrPut(
                        weeklyKey,
                    ) {
                        ShiftHoursWorkedProjectedAccumulator()
                    }

            /*
             * Seventh Day uses the same employee + operational week
             * scope as Weekly accumulation.
             *
             * Seventh Day utiliza el mismo scope de empleado + semana
             * operacional que la acumulación Weekly.
             */
            val seventhDayAccumulator =
                seventhDayAccumulators
                    .getOrPut(
                        weeklyKey,
                    ) {
                        SeventhDayAccumulator()
                    }

            /*
             * Determine the employee's position inside the operational
             * week before registering the current calculation day.
             *
             * Determinamos la posición del empleado dentro de la semana
             * operacional antes de registrar el día de cálculo actual.
             */
            val seventhDayContext =
                SeventhDayContext(
                    accumulatedDayCountBefore =
                        seventhDayAccumulator
                            .accumulatedDayCount,
                    isSeventhDay =
                        seventhDayAccumulator
                            .isSeventhDay(
                                dayStartUtc =
                                    shift.scheduledDayStartUtc,
                                dayEndUtc =
                                    shift.scheduledDayEndUtc,
                            ),
                )

            /*
             * Temporary development output.
             *
             * Salida temporal de desarrollo.
             */
            println(
                "Seventh Day Context: " +
                        "daysBefore=" +
                        seventhDayContext.accumulatedDayCountBefore +
                        ", isSeventhDay=" +
                        seventhDayContext.isSeventhDay
            )

            /*
             * Capture the accumulator states before the current Shift
             * contributes any effective time.
             *
             * Capturamos los estados de acumulación antes de que el Shift
             * actual contribuya tiempo efectivo.
             */
            val dailyAccumulationBefore =
                dailyAccumulator.snapshot()

            val weeklyAccumulationBefore =
                weeklyAccumulator.snapshot()

            /*
             * Resolve effective Scheduled intervals BEFORE any overtime
             * classification.
             *
             * Resolvemos los intervalos Scheduled efectivos ANTES de
             * cualquier clasificación de overtime.
             *
             * Scheduled Breaks are removed here, therefore every later
             * classifier sees only time that participates in Scheduled
             * accumulation.
             *
             * Los Breaks Scheduled son eliminados aquí, por lo tanto todos
             * los classifiers posteriores reciben únicamente tiempo que
             * participa en la acumulación Scheduled.
             */
            val accumulationIntervals =
                scheduledIntervalProvider.resolve(
                    shift =
                        shift,
                )

            /*
             * Phase 1:
             * Daily classification.
             *
             * Fase 1:
             * Clasificación Daily.
             *
             * Daily thresholds advance only through effective intervals.
             * Break gaps do not consume Daily accumulated seconds.
             *
             * Los thresholds Daily avanzan únicamente a través de los
             * intervalos efectivos. Los huecos de Break no consumen
             * segundos acumulados Daily.
             */
            val dailyResult =
                dailyOvertimeClassifier
                    .classify(
                        shift =
                            shift,
                        intervals =
                            accumulationIntervals,
                        accumulatedSecondsBeforeShift =
                            dailyAccumulator
                                .accumulatedSeconds,
                    )

            /*
             * Phase 2:
             * Weekly classification.
             *
             * Fase 2:
             * Clasificación Weekly.
             *
             * Weekly receives the already Break-aware Daily segments.
             *
             * Weekly recibe los segmentos Daily que ya consideran los
             * Breaks.
             */
            val weeklyResult =
                weeklyOvertimeClassifier
                    .classify(
                        shift =
                            shift,
                        dailyResult =
                            dailyResult,
                        accumulatedSecondsBeforeShift =
                            weeklyAccumulator
                                .accumulatedSeconds,
                    )

            /*
             * Phase 3:
             * Seventh Day classification.
             *
             * Fase 3:
             * Clasificación Seventh Day.
             *
             * Seventh Day is evaluated after Daily and Weekly
             * classification and may replace the previous non-pyramid
             * classification when the current calculation day is the
             * employee's seventh accumulated day.
             *
             * Seventh Day se evalúa después de las clasificaciones Daily
             * y Weekly y puede reemplazar la clasificación non-pyramid
             * previa cuando el día de cálculo actual es el séptimo día
             * acumulado del empleado.
             *
             * The accumulated Daily seconds passed here are still the value
             * from BEFORE the current Shift.
             *
             * Los segundos Daily acumulados enviados aquí continúan siendo
             * el valor ANTERIOR al Shift actual.
             */
            val seventhDayResult =
                seventhDayHoursClassifier
                    .classify(
                        shift =
                            shift,
                        inputResult =
                            weeklyResult,
                        context =
                            seventhDayContext,
                        accumulatedSecondsBeforeShift =
                            dailyAccumulator
                                .accumulatedSeconds,
                    )

            /*
             * Apply exactly the same effective interval contributions to
             * Daily and Weekly scopes.
             *
             * Aplicamos exactamente las mismas contribuciones de intervalos
             * efectivos a los scopes Daily y Weekly.
             *
             * This guarantees classification and accumulation use the same
             * amount of time.
             *
             * Esto garantiza que clasificación y acumulación utilicen la
             * misma cantidad de tiempo.
             */
            accumulationIntervals.forEach { interval ->

                dailyAccumulator.add(
                    basis =
                        interval.basis,
                    seconds =
                        interval.durationSeconds,
                )

                weeklyAccumulator.add(
                    basis =
                        interval.basis,
                    seconds =
                        interval.durationSeconds,
                )
            }

            /*
             * Register the current calculation day only when the Shift
             * actually contributes effective accumulation time.
             *
             * Registramos el día de cálculo actual solamente cuando el Shift
             * realmente contribuye tiempo efectivo de acumulación.
             *
             * Registering another Shift on the same calculation day does
             * not increase the distinct-day count.
             *
             * Registrar otro Shift en el mismo día de cálculo no incrementa
             * el contador de días distintos.
             */
            if (
                accumulationIntervals.isNotEmpty()
            ) {
                seventhDayAccumulator.add(
                    dayStartUtc =
                        shift.scheduledDayStartUtc,
                    dayEndUtc =
                        shift.scheduledDayEndUtc,
                )
            }

            /*
             * Capture accumulator states after the current Shift contributes
             * its effective intervals.
             *
             * Capturamos los estados de acumulación después de que el Shift
             * actual contribuya sus intervalos efectivos.
             */
            val dailyAccumulationAfter =
                dailyAccumulator.snapshot()

            val weeklyAccumulationAfter =
                weeklyAccumulator.snapshot()

            /*
             * Classification and accumulation metadata remain separate.
             *
             * La clasificación y la metadata de acumulación permanecen
             * separadas.
             *
             * The classifiers only classify temporal segments. The Engine
             * attaches accumulation context to the final result.
             *
             * Los classifiers solamente clasifican segmentos temporales.
             * El Engine agrega el contexto de acumulación al resultado
             * final.
             */
            seventhDayResult.copy(
                dailyAccumulationBefore =
                    dailyAccumulationBefore,
                dailyAccumulationAfter =
                    dailyAccumulationAfter,
                weeklyAccumulationBefore =
                    weeklyAccumulationBefore,
                weeklyAccumulationAfter =
                    weeklyAccumulationAfter,
            )
        }
    }

    /**
     * Ensures that the requested calculation timeline is currently
     * supported by the engine.
     *
     * Garantiza que el timeline de cálculo solicitado sea soportado
     * actualmente por el motor.
     *
     * Unsupported timelines fail explicitly instead of silently
     * falling back to Scheduled calculation.
     *
     * Los timelines no soportados fallan explícitamente en lugar de
     * hacer fallback silencioso al cálculo Scheduled.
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
     * Identifies one employee's accumulation inside one calculation
     * day.
     *
     * Identifica la acumulación de un empleado dentro de un día de
     * cálculo.
     */
    private data class DailyAccumulatorKey(
        val employeeId: UUID,
        val rangeStartUtc: Instant,
        val rangeEndUtc: Instant,
    )

    /**
     * Identifies one employee accumulation inside one operational
     * work week.
     *
     * Identifica la acumulación de un empleado dentro de una semana
     * operacional.
     */
    private data class WeeklyAccumulatorKey(
        val employeeId: UUID,
        val rangeStartUtc: Instant,
        val rangeEndUtc: Instant,
    )
}