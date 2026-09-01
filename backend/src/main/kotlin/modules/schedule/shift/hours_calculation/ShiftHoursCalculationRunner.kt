package com.modules.schedule.shift.hours_calculation

import java.util.UUID

/**
 * Temporary development entry point for Shift Hours Calculation.
 *
 * Punto de entrada temporal de desarrollo para
 * Shift Hours Calculation.
 *
 * No calculation results are persisted yet.
 *
 * Todavía no se persiste ningún resultado del cálculo.
 */
class ShiftHoursCalculationRunner(
    private val service: ShiftHoursCalculationService,
    private val consoleLogger: ShiftHoursCalculationConsoleLogger,
) {

    /**
     * Calculates and logs the Target Shift.
     *
     * Calcula e imprime el Target Shift.
     */
    suspend fun run(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID? = null,
        currentEmployeeId: UUID? = null,
    ) {

        val calculated =
            service.calculateTargetShift(
                companyId = companyId,
                shiftId = shiftId,
                previousEmployeeId =
                    previousEmployeeId,
                currentEmployeeId =
                    currentEmployeeId,
            )

        consoleLogger.log(
            shift = calculated.input,
            result = calculated.result,
        )
    }
}