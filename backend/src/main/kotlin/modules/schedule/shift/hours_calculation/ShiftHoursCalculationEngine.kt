package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.daily.DailyHoursAccumulator
import com.modules.schedule.shift.hours_calculation.daily.DailyOvertimeClassifier
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.weekly.WeeklyHoursAccumulator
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
 * - Regular
 * - Daily Overtime
 * - Daily Double Overtime
 * - Daily accumulation across multiple Shifts
 * - Weekly Overtime
 * - Weekly Double Overtime
 * - Non-pyramid Daily / Weekly precedence
 *
 * - Regular
 * - Daily Overtime
 * - Daily Double Overtime
 * - Acumulación diaria entre múltiples Shifts
 * - Weekly Overtime
 * - Weekly Double Overtime
 * - Precedencia Daily / Weekly sin pyramid
 *
 * Still pending:
 *
 * Todavía pendiente:
 *
 * - Pyramid Overtime
 * - Worked vs Projected accumulators
 * - Seventh Day
 * - Breaks
 * - Payroll Split Day
 * - Shifts crossing calculation-day boundaries
 */
class ShiftHoursCalculationEngine(
    private val dailyOvertimeClassifier:
    DailyOvertimeClassifier =
        DailyOvertimeClassifier(),

    private val weeklyOvertimeClassifier:
    WeeklyOvertimeClassifier =
        WeeklyOvertimeClassifier(),
) {

    /**
     * Calculates one isolated Shift.
     *
     * Calcula un Shift de manera aislada.
     *
     * Both Daily and Weekly accumulators start at zero because no
     * previous calculation context exists.
     *
     * Los acumuladores Daily y Weekly comienzan en cero porque no
     * existe contexto de cálculo anterior.
     */
    fun calculate(
        shift: ShiftHoursCalculationInput,
    ): ShiftHoursCalculationResult {

        val dailyResult =
            dailyOvertimeClassifier
                .classify(
                    shift =
                        shift,
                    accumulatedSecondsBeforeShift =
                        0L,
                )

        return weeklyOvertimeClassifier
            .classify(
                shift =
                    shift,
                dailyResult =
                    dailyResult,
                accumulatedSecondsBeforeShift =
                    0L,
            )
    }

    /**
     * Calculates multiple Shifts while maintaining Daily and Weekly
     * accumulation independently for every employee.
     *
     * Calcula múltiples Shifts manteniendo acumulación Daily y Weekly
     * independientemente para cada empleado.
     */
    fun calculate(
        shifts: List<ShiftHoursCalculationInput>,
    ): List<ShiftHoursCalculationResult> {

        if (
            shifts.isEmpty()
        ) {
            return emptyList()
        }

        /*
         * Calculation order matters because both Daily and Weekly
         * thresholds depend on hours accumulated before each Shift.
         *
         * El orden del cálculo importa porque los thresholds Daily y
         * Weekly dependen de las horas acumuladas antes de cada Shift.
         */
        val orderedShifts =
            shifts.sortedWith(
                compareBy<ShiftHoursCalculationInput>(
                    { it.scheduledStartUtc },
                    { it.shiftId.toString() },
                )
            )

        /*
         * Daily accumulators are keyed by the UTC boundaries of the
         * calendar day already resolved by PostgreSQL.
         *
         * Los acumuladores Daily se identifican mediante las fronteras
         * UTC del día calendario ya resueltas por PostgreSQL.
         *
         * Multiple Shifts belonging to the same local calendar day
         * therefore share the same accumulator even when their UTC
         * timestamps fall on different UTC dates.
         *
         * Múltiples Shifts pertenecientes al mismo día calendario local
         * comparten el mismo acumulador aunque sus timestamps UTC caigan
         * en fechas UTC diferentes.
         */
        val dailyAccumulators =
            mutableMapOf<
                    DailyAccumulatorKey,
                    DailyHoursAccumulator
                    >()

        /*
         * Weekly accumulators are keyed by the operational-week UTC
         * boundaries resolved by PostgreSQL.
         *
         * Los acumuladores Weekly se identifican mediante las fronteras
         * UTC de la semana operacional resueltas por PostgreSQL.
         */
        val weeklyAccumulators =
            mutableMapOf<
                    WeeklyAccumulatorKey,
                    WeeklyHoursAccumulator
                    >()

        return orderedShifts.map { shift ->

            /*
             * Unassigned Shifts currently calculate independently.
             *
             * Los Shifts sin empleado asignado actualmente se calculan
             * de forma independiente.
             *
             * They cannot participate in employee accumulators because
             * there is no employee identity to associate them with.
             *
             * No pueden participar en acumuladores de empleado porque
             * no existe una identidad de empleado a la cual asociarlos.
             */
            val employeeId =
                shift.employeeId

            if (
                employeeId == null
            ) {
                return@map calculate(
                    shift =
                        shift,
                )
            }

            /*
             * IMPORTANT:
             *
             * The daily key must use the complete calculation-day range,
             * not the Shift start/end range.
             *
             * IMPORTANTE:
             *
             * El key diario debe utilizar el rango completo del día de
             * cálculo, no el rango start/end del Shift.
             *
             * PostgreSQL guarantees that Shifts belonging to the same
             * local calendar day receive identical UTC day boundaries.
             *
             * PostgreSQL garantiza que los Shifts pertenecientes al mismo
             * día calendario local reciben fronteras UTC idénticas.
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
             * Use the operational week already resolved by PostgreSQL.
             *
             * Utilizamos la semana operacional ya resuelta por
             * PostgreSQL.
             *
             * The Kotlin engine must not independently recalculate
             * company week boundaries.
             *
             * El motor Kotlin no debe recalcular independientemente
             * los límites de semana de la compañía.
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
                        dailyKey
                    ) {
                        DailyHoursAccumulator()
                    }

            val weeklyAccumulator =
                weeklyAccumulators
                    .getOrPut(
                        weeklyKey
                    ) {
                        WeeklyHoursAccumulator()
                    }

            /*
             * Phase 1:
             * Daily classification.
             *
             * Fase 1:
             * Clasificación Daily.
             */
            val dailyResult =
                dailyOvertimeClassifier
                    .classify(
                        shift =
                            shift,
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
             * Weekly rules receive the already classified Daily
             * segments so Daily premium classifications can be
             * preserved when pyramiding is disabled.
             *
             * Las reglas Weekly reciben los segmentos ya clasificados
             * por Daily para poder conservar los premiums diarios
             * cuando pyramiding está deshabilitado.
             */
            val finalResult =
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
             * Daily and Weekly accumulators both advance using the
             * complete Shift duration.
             *
             * Los acumuladores Daily y Weekly avanzan utilizando la
             * duración completa del Shift.
             *
             * Classification does not change the number of accumulated
             * hours.
             *
             * La clasificación no cambia el número de horas
             * acumuladas.
             */
            dailyAccumulator.add(
                seconds =
                    finalResult.totalSeconds,
            )

            weeklyAccumulator.add(
                seconds =
                    finalResult.totalSeconds,
            )

            finalResult
        }
    }

    /**
     * Identifies one employee's accumulation inside one calculation day.
     *
     * Identifica la acumulación de un empleado dentro de un día de
     * cálculo.
     *
     * The day boundaries are calculated by PostgreSQL using the Location
     * timezone and transported to Kotlin as UTC Instants.
     *
     * Las fronteras del día son calculadas por PostgreSQL utilizando el
     * timezone de la Location y transportadas a Kotlin como Instants UTC.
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