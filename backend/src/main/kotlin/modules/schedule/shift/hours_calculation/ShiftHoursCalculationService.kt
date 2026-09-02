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
/**
 * Snapshot of one previous Employee/week scope used after a Shift update.
 *
 * Snapshot de un scope anterior Employee/semana usado después de actualizar
 * un Shift.
 *
 * `anchorShiftId` is another Shift that remains inside the old scope after the
 * edited Shift moves or is reassigned.
 *
 * `anchorShiftId` es otro Shift que permanece dentro del scope anterior después
 * de que el Shift editado se mueva o sea reasignado.
 */
data class ShiftHoursPreviousCalculationScope(
    val anchorShiftId: UUID,
    val employeeId: UUID,
)

class ShiftHoursCalculationService(
    private val repository: ShiftHoursCalculationRepository,
    private val engine: ShiftHoursCalculationEngine,
    private val persistenceMapper: ShiftHoursPersistenceMapper =
        ShiftHoursPersistenceMapper(),
    private val persistenceRepository: ShiftHoursPersistenceRepository =
        ShiftHoursPersistenceRepository(),
) {

    /**
     * Captures another Shift from the current Employee/week before a mutation.
     *
     * Captura otro Shift del Employee/semana actual antes de una mutación.
     *
     * This lets an update recalculate the old scope after the target Shift has
     * moved to another week or Employee.
     *
     * Esto permite que un update recalcule el scope anterior después de que el
     * Shift objetivo cambie de semana o Employee.
     */
    suspend fun capturePreviousScope(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID?,
    ): ShiftHoursPreviousCalculationScope? {
        if (employeeId == null) {
            return null
        }

        val affected =
            repository.findShiftsToCalculate(
                companyId = companyId,
                shiftId = shiftId,
                previousEmployeeId = employeeId,
                currentEmployeeId = employeeId,
            )

        val anchor =
            affected.firstOrNull {
                it.shiftId != shiftId &&
                        it.employeeId == employeeId
            }
                ?: return null

        return ShiftHoursPreviousCalculationScope(
            anchorShiftId = anchor.shiftId,
            employeeId = employeeId,
        )
    }

    /**
     * Captures surviving anchors for every Employee/week scope that will lose one
     * or more Shifts during a bulk mutation such as Shift Series replacement.
     *
     * Captura anchors sobrevivientes para cada scope Employee/semana que perderá
     * uno o más Shifts durante una mutación masiva como reemplazar una Shift Series.
     *
     * Anchors that are themselves part of the removal set are intentionally
     * ignored because they will no longer be valid calculation targets afterward.
     *
     * Los anchors que también forman parte del set eliminado se ignoran porque
     * dejarán de ser targets válidos después de la mutación.
     */
    suspend fun capturePreviousScopes(
        companyId: UUID,
        employeeIdsByShiftId: Map<UUID, UUID?>,
    ): List<ShiftHoursPreviousCalculationScope> {
        if (employeeIdsByShiftId.isEmpty()) {
            return emptyList()
        }

        val removedShiftIds =
            employeeIdsByShiftId.keys

        val scopes =
            linkedMapOf<UUID, ShiftHoursPreviousCalculationScope>()

        for ((shiftId, employeeId) in employeeIdsByShiftId) {
            if (employeeId == null) {
                continue
            }

            val affected =
                repository.findShiftsToCalculate(
                    companyId = companyId,
                    shiftId = shiftId,
                    previousEmployeeId = employeeId,
                    currentEmployeeId = employeeId,
                )

            val anchor =
                affected.firstOrNull {
                    it.shiftId !in removedShiftIds &&
                            it.employeeId == employeeId
                }
                    ?: continue

            scopes.putIfAbsent(
                anchor.shiftId,
                ShiftHoursPreviousCalculationScope(
                    anchorShiftId = anchor.shiftId,
                    employeeId = employeeId,
                ),
            )
        }

        return scopes.values.toList()
    }

    /**
     * Recalculates a Shift Series creation/replacement after the Schedule
     * transaction has committed.
     *
     * Recalcula una creación/reemplazo de Shift Series después de que la
     * transacción de Schedule haya terminado.
     *
     * Cancelled Shifts are excluded by the calculation query, so their stale
     * unprocessed Payroll/Billing persistence must be explicitly removed first.
     * Processed periods remain protected by the persistence repository/DB rules.
     *
     * Los Shifts cancelados son excluidos por el query de cálculo, por lo que su
     * persistencia Payroll/Billing no procesada debe limpiarse explícitamente.
     * Los períodos procesados siguen protegidos por repository/DB.
     */
    suspend fun recalculateSeriesMutation(
        companyId: UUID,
        cancelledShiftIds: Set<UUID> = emptySet(),
        createdEmployeeIdsByShiftId: Map<UUID, UUID?> = emptyMap(),
        previousScopes: List<ShiftHoursPreviousCalculationScope> = emptyList(),
    ) {
        if (cancelledShiftIds.isNotEmpty()) {
            persistenceRepository.persistAffectedSet(
                affectedShiftIds = cancelledShiftIds,
                timelines = setOf(
                    ShiftHoursCalculationTimeline.PAYROLL,
                    ShiftHoursCalculationTimeline.BILLING,
                ),
                calculations = emptyList(),
            )
        }

        previousScopes
            .distinctBy { it.anchorShiftId }
            .forEach { scope ->
                recalculatePayrollAndBilling(
                    companyId = companyId,
                    shiftId = scope.anchorShiftId,
                    previousEmployeeId = scope.employeeId,
                    currentEmployeeId = scope.employeeId,
                )
            }

        createdEmployeeIdsByShiftId
            .forEach { (shiftId, employeeId) ->
                recalculatePayrollAndBilling(
                    companyId = companyId,
                    shiftId = shiftId,
                    previousEmployeeId = employeeId,
                    currentEmployeeId = employeeId,
                )
            }
    }

    /**
     * Handles one Shift cancellation after the Schedule transaction commits.
     *
     * Maneja la cancelación de un Shift después de que la transacción de
     * Schedule haya terminado.
     *
     * The cancelled Shift no longer participates in calculation, so its stale
     * unprocessed Payroll/Billing persistence is removed explicitly. If another
     * Shift remains in the old Employee/week scope, that anchor is recalculated
     * so accumulated Daily/Weekly/Seventh-Day hours are corrected.
     *
     * El Shift cancelado deja de participar en el cálculo, por lo que su
     * persistencia Payroll/Billing no procesada se elimina explícitamente. Si
     * queda otro Shift en el scope Employee/semana anterior, ese anchor se
     * recalcula para corregir acumulados Daily/Weekly/Seventh-Day.
     */
    suspend fun recalculateCancellation(
        companyId: UUID,
        cancelledShiftId: UUID,
        previousScope: ShiftHoursPreviousCalculationScope?,
    ) {
        persistenceRepository.persistAffectedSet(
            affectedShiftIds = setOf(cancelledShiftId),
            timelines = setOf(
                ShiftHoursCalculationTimeline.PAYROLL,
                ShiftHoursCalculationTimeline.BILLING,
            ),
            calculations = emptyList(),
        )

        if (previousScope != null) {
            recalculatePayrollAndBilling(
                companyId = companyId,
                shiftId = previousScope.anchorShiftId,
                previousEmployeeId = previousScope.employeeId,
                currentEmployeeId = previousScope.employeeId,
            )
        }
    }

    /**
     * Recalculates and persists Payroll and Billing for one Shift mutation.
     *
     * Recalcula y persiste Payroll y Billing para una mutación de Shift.
     *
     * `previousScope` is optional and is used by Shift updates so the Employee's
     * previous week is recalculated after moves/reassignments.
     *
     * `previousScope` es opcional y se usa en updates para recalcular la semana
     * anterior del Employee después de movimientos/reasignaciones.
     */
    suspend fun recalculatePayrollAndBilling(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID? = null,
        currentEmployeeId: UUID? = null,
        previousScope: ShiftHoursPreviousCalculationScope? = null,
    ) {
        calculateTargetShift(
            companyId = companyId,
            shiftId = shiftId,
            previousEmployeeId = previousEmployeeId,
            currentEmployeeId = currentEmployeeId,
            timeline = ShiftHoursCalculationTimeline.PAYROLL,
        )

        calculateTargetShift(
            companyId = companyId,
            shiftId = shiftId,
            previousEmployeeId = previousEmployeeId,
            currentEmployeeId = currentEmployeeId,
            timeline = ShiftHoursCalculationTimeline.BILLING,
        )

        if (
            previousScope != null &&
            previousScope.anchorShiftId != shiftId
        ) {
            calculateTargetShift(
                companyId = companyId,
                shiftId = previousScope.anchorShiftId,
                previousEmployeeId = previousScope.employeeId,
                currentEmployeeId = previousScope.employeeId,
                timeline = ShiftHoursCalculationTimeline.PAYROLL,
            )

            calculateTargetShift(
                companyId = companyId,
                shiftId = previousScope.anchorShiftId,
                previousEmployeeId = previousScope.employeeId,
                currentEmployeeId = previousScope.employeeId,
                timeline = ShiftHoursCalculationTimeline.BILLING,
            )
        }
    }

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
