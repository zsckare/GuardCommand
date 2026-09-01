package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculatedShift
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationContext
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import java.util.UUID

/**
 * Coordinates loading Shift Hours Calculation inputs and executing
 * the hours calculation engine.
 *
 * Coordina la carga de los inputs de Shift Hours Calculation y
 * la ejecución del motor de cálculo de horas.
 *
 * This service does not persist calculation results.
 *
 * Este servicio no persiste los resultados del cálculo.
 */
class ShiftHoursCalculationService(
    private val repository: ShiftHoursCalculationRepository,
    private val engine: ShiftHoursCalculationEngine,
) {

    /**
     * Calculates the Shift that triggered the recalculation using the
     * complete set of affected Shifts returned by PostgreSQL.
     *
     * Calcula el Shift que originó la recalculación utilizando el
     * conjunto completo de Shifts afectados retornados por PostgreSQL.
     *
     * The complete list is sent to the calculation engine because
     * Daily Overtime can depend on hours accumulated in previous Shifts.
     *
     * La lista completa se envía al motor de cálculo porque Daily
     * Overtime puede depender de horas acumuladas en Shifts anteriores.
     *
     * The service still returns only the Target Shift because the
     * current development Runner and Console Logger are focused on
     * validating the Shift that triggered the recalculation.
     *
     * El servicio todavía retorna solamente el Target Shift porque
     * el Runner y Console Logger actuales están enfocados en validar
     * el Shift que originó la recalculación.
     */
    suspend fun calculateTargetShift(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID? = null,
        currentEmployeeId: UUID? = null,
    ): ShiftHoursCalculatedShift {

        val shifts =
            repository.findShiftsToCalculate(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                previousEmployeeId =
                    previousEmployeeId,
                currentEmployeeId =
                    currentEmployeeId,
            )

        /*
         * Validate the Target Shift before starting the calculation.
         *
         * Validamos el Target Shift antes de iniciar el cálculo.
         */
        val targetShift =
            findTargetShift(
                shifts =
                    shifts,
                expectedShiftId =
                    shiftId,
            )

        /*
         * Calculate every Shift returned by PostgreSQL.
         *
         * This allows the engine to maintain Daily Overtime
         * accumulation between multiple Shifts.
         *
         * Calculamos todos los Shifts retornados por PostgreSQL.
         *
         * Esto permite que el motor mantenga la acumulación de
         * Daily Overtime entre múltiples Shifts.
         */
        val results =
            engine.calculate(
                shifts =
                    shifts,
                context =
                    ShiftHoursCalculationContext(
                        timeline =
                            ShiftHoursCalculationTimeline.SCHEDULED,
                    ),
            )

        /*
         * Find the calculation result corresponding to the Target
         * Shift requested by the caller.
         *
         * Buscamos el resultado de cálculo correspondiente al Target
         * Shift solicitado por el caller.
         */
        val targetResult =
            findTargetResult(
                results =
                    results,
                expectedShiftId =
                    targetShift.shiftId,
            )

        return ShiftHoursCalculatedShift(
            input =
                targetShift,
            result =
                targetResult,
        )
    }

    /**
     * Finds and validates the Target Shift returned by PostgreSQL.
     *
     * Busca y valida el Target Shift retornado por PostgreSQL.
     */
    private fun findTargetShift(
        shifts: List<ShiftHoursCalculationInput>,
        expectedShiftId: UUID,
    ): ShiftHoursCalculationInput {

        val targetShifts =
            shifts.filter {
                it.isTargetShift
            }

        /*
         * We expect exactly one Target Shift.
         *
         * Esperamos exactamente un Target Shift.
         */
        require(
            targetShifts.size == 1
        ) {
            buildString {
                append(
                    "Expected exactly one target Shift for "
                )
                append(
                    expectedShiftId
                )
                append(
                    ", but found "
                )
                append(
                    targetShifts.size
                )
                append(
                    "."
                )
            }
        }

        val targetShift =
            targetShifts.single()

        /*
         * Defensive validation:
         * the target marker and requested Shift ID must agree.
         *
         * Validación defensiva:
         * el target marker y el Shift ID solicitado deben coincidir.
         */
        require(
            targetShift.shiftId ==
                    expectedShiftId
        ) {
            buildString {
                append(
                    "Target Shift mismatch. Expected "
                )
                append(
                    expectedShiftId
                )
                append(
                    " but PostgreSQL returned "
                )
                append(
                    targetShift.shiftId
                )
                append(
                    "."
                )
            }
        }

        return targetShift
    }

    /**
     * Finds and validates the calculation result for the Target Shift.
     *
     * Busca y valida el resultado de cálculo correspondiente al
     * Target Shift.
     */
    private fun findTargetResult(
        results: List<ShiftHoursCalculationResult>,
        expectedShiftId: UUID,
    ): ShiftHoursCalculationResult {

        val targetResults =
            results.filter {
                it.shiftId ==
                        expectedShiftId
            }

        /*
         * Each Shift must produce exactly one calculation result.
         *
         * Cada Shift debe producir exactamente un resultado de cálculo.
         */
        require(
            targetResults.size == 1
        ) {
            buildString {
                append(
                    "Expected exactly one calculation result for "
                )
                append(
                    expectedShiftId
                )
                append(
                    ", but found "
                )
                append(
                    targetResults.size
                )
                append(
                    "."
                )
            }
        }

        return targetResults.single()
    }
}