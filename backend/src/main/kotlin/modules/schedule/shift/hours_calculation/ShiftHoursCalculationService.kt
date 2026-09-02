package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculatedShift
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationContext
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import com.modules.schedule.shift.hours_calculation.persistence.ShiftHoursPersistenceMapper
import com.modules.schedule.shift.hours_calculation.persistence.ShiftHoursPersistenceRepository
import java.util.UUID

/**
 * Loads affected Shifts, executes one explicit calculation timeline and,
 * for Payroll/Billing, persists the complete affected set.
 *
 * Carga los Shifts afectados, ejecuta un timeline de cálculo explícito y,
 * para Payroll/Billing, persiste el set completo afectado.
 *
 * IMPORTANT:
 *
 * IMPORTANTE:
 *
 * Processed periods are NOT excluded from the engine. Every affected Shift is
 * recalculated in memory so processed Monday/Tuesday hours can still contribute
 * to Wednesday-Friday Daily/Weekly/Seventh-Day classification. The persistence
 * repository alone decides which previously processed rows are immutable.
 *
 * Los períodos procesados NO se excluyen del motor. Cada Shift afectado se
 * recalcula en memoria para que las horas procesadas de lunes/martes continúen
 * contribuyendo a la clasificación Daily/Weekly/Seventh-Day de miércoles a
 * viernes. Solamente el repository de persistencia decide qué registros ya
 * procesados son inmutables.
 */
class ShiftHoursCalculationService(
    private val repository: ShiftHoursCalculationRepository,
    private val engine: ShiftHoursCalculationEngine,
    private val persistenceMapper: ShiftHoursPersistenceMapper =
        ShiftHoursPersistenceMapper(),
    private val persistenceRepository: ShiftHoursPersistenceRepository =
        ShiftHoursPersistenceRepository(),
) {

    suspend fun calculateTargetShift(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID? = null,
        currentEmployeeId: UUID? = null,
        timeline: ShiftHoursCalculationTimeline = ShiftHoursCalculationTimeline.SCHEDULED,
    ): ShiftHoursCalculatedShift {
        val shifts = repository.findShiftsToCalculate(
            companyId = companyId,
            shiftId = shiftId,
            previousEmployeeId = previousEmployeeId,
            currentEmployeeId = currentEmployeeId,
        )

        val targetShift = findTargetShift(
            shifts = shifts,
            expectedShiftId = shiftId,
        )

        val results = engine.calculate(
            shifts = shifts,
            context = ShiftHoursCalculationContext(
                timeline = timeline,
            ),
        )

        persistTimelineIfRequired(
            shifts = shifts,
            results = results,
            timeline = timeline,
        )

        val targetResult = findTargetResult(
            results = results,
            expectedShiftId = targetShift.shiftId,
        )

        return ShiftHoursCalculatedShift(
            input = targetShift,
            result = targetResult,
        )
    }

    /**
     * Persists only Payroll/Billing. Scheduled remains an engine-only timeline.
     *
     * Persiste solamente Payroll/Billing. Scheduled permanece como timeline
     * exclusivo del motor.
     *
     * Results with no periods are intentionally omitted from `calculations`.
     * Their Shift IDs still remain in `affectedShiftIds`, which lets the
     * repository delete a stale unprocessed Payroll/Billing calculation when
     * that Shift no longer exists on that timeline.
     *
     * Los resultados sin períodos se omiten intencionalmente de `calculations`.
     * Sus Shift IDs permanecen en `affectedShiftIds`, permitiendo que el
     * repository elimine un cálculo Payroll/Billing no procesado y obsoleto
     * cuando ese Shift deja de existir en ese timeline.
     */
    private suspend fun persistTimelineIfRequired(
        shifts: List<ShiftHoursCalculationInput>,
        results: List<ShiftHoursCalculationResult>,
        timeline: ShiftHoursCalculationTimeline,
    ) {
        if (timeline == ShiftHoursCalculationTimeline.SCHEDULED) {
            return
        }

        val shiftsById = shifts.associateBy { it.shiftId }

        val calculations =
            results
                .filter { result ->
                    result.periods.isNotEmpty()
                }
                .map { result ->
                    val input = requireNotNull(shiftsById[result.shiftId]) {
                        "Missing Shift Hours input for calculation result ${result.shiftId}."
                    }

                    persistenceMapper.map(
                        input = input,
                        timeline = timeline,
                        result = result,
                    )
                }

        persistenceRepository.persistAffectedSet(
            affectedShiftIds =
                shifts.mapTo(linkedSetOf()) {
                    it.shiftId
                },
            timelines = setOf(timeline),
            calculations = calculations,
        )
    }

    private fun findTargetShift(
        shifts: List<ShiftHoursCalculationInput>,
        expectedShiftId: UUID,
    ): ShiftHoursCalculationInput {
        val targets = shifts.filter { it.isTargetShift }
        require(targets.size == 1) {
            "Expected exactly one target Shift for $expectedShiftId, but found ${targets.size}."
        }
        return targets.single().also {
            require(it.shiftId == expectedShiftId) {
                "Target Shift mismatch. Expected $expectedShiftId but PostgreSQL returned ${it.shiftId}."
            }
        }
    }

    private fun findTargetResult(
        results: List<ShiftHoursCalculationResult>,
        expectedShiftId: UUID,
    ): ShiftHoursCalculationResult {
        val targets = results.filter { it.shiftId == expectedShiftId }
        require(targets.size == 1) {
            "Expected exactly one calculation result for $expectedShiftId, but found ${targets.size}."
        }
        return targets.single()
    }
}
