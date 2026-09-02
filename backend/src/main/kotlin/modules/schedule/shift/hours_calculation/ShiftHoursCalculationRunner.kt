package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import java.util.UUID

/**
 * Temporary development entry point for Shift Hours Calculation.
 *
 * Punto de entrada temporal de desarrollo para Shift Hours Calculation.
 *
 * The development endpoint recalculates and persists Payroll and Billing as
 * independent timelines. Scheduled is intentionally not persisted.
 *
 * El endpoint de desarrollo recalcula y persiste Payroll y Billing como
 * timelines independientes. Scheduled intencionalmente no se persiste.
 */
class ShiftHoursCalculationRunner(
    private val service: ShiftHoursCalculationService,
    private val consoleLogger: ShiftHoursCalculationConsoleLogger,
) {

    /**
     * Recalculates Payroll and Billing for the complete affected Shift set and
     * logs the Target Shift result for each timeline.
     *
     * Recalcula Payroll y Billing para el set completo de Shifts afectados e
     * imprime el resultado del Target Shift para cada timeline.
     */
    suspend fun run(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID? = null,
        currentEmployeeId: UUID? = null,
    ) {
        runTimeline(
            companyId = companyId,
            shiftId = shiftId,
            previousEmployeeId = previousEmployeeId,
            currentEmployeeId = currentEmployeeId,
            timeline = ShiftHoursCalculationTimeline.PAYROLL,
        )

        runTimeline(
            companyId = companyId,
            shiftId = shiftId,
            previousEmployeeId = previousEmployeeId,
            currentEmployeeId = currentEmployeeId,
            timeline = ShiftHoursCalculationTimeline.BILLING,
        )
    }

    private suspend fun runTimeline(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID?,
        currentEmployeeId: UUID?,
        timeline: ShiftHoursCalculationTimeline,
    ) {
        val calculated =
            service.calculateTargetShift(
                companyId = companyId,
                shiftId = shiftId,
                previousEmployeeId = previousEmployeeId,
                currentEmployeeId = currentEmployeeId,
                timeline = timeline,
            )

        println()
        println("SHIFT HOURS TIMELINE: $timeline")

        consoleLogger.log(
            shift = calculated.input,
            result = calculated.result,
        )
    }
}
