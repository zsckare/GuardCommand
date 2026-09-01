package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculatedShift
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationContext
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import java.util.UUID

/**
 * Loads affected Shifts and executes one explicit calculation timeline.
 *
 * Carga los Shifts afectados y ejecuta un timeline de cálculo explícito.
 */
class ShiftHoursCalculationService(
    private val repository: ShiftHoursCalculationRepository,
    private val engine: ShiftHoursCalculationEngine,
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

        val targetResult = findTargetResult(
            results = results,
            expectedShiftId = targetShift.shiftId,
        )

        return ShiftHoursCalculatedShift(
            input = targetShift,
            result = targetResult,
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
