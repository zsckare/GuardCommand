package com.modules.schedule.shift.hours_calculation

import java.time.LocalDateTime
import java.util.UUID

/**
 * Orchestrates Shift Hours Calculation.
 *
 * This Service prepares the independent workloads used later by:
 *
 * - Payroll calculation.
 * - Billing calculation.
 *
 * IMPORTANT:
 *
 * Payroll and Billing intentionally use different accumulation scopes.
 *
 * Payroll:
 * Employee + Operational Week
 *
 * Billing:
 * Employee + Client + Operational Week
 *
 * No overtime formulas are implemented in this class.
 */
class ShiftHoursCalculationService(
    private val repository:
    ShiftHoursCalculationRepository,
) {

    /**
     * Loads every Shift affected by a Shift mutation and prepares the
     * Payroll and Billing calculation workloads.
     *
     * Reassignment can affect both:
     *
     * - The previous Employee, who may lose accumulated hours.
     * - The current Employee, who may gain accumulated hours.
     */
    suspend fun prepareCalculation(
        companyId: UUID,
        shiftId: UUID,
        previousEmployeeId: UUID? = null,
        currentEmployeeId: UUID? = null,
    ): ShiftHoursCalculationBatch {

        val shifts =
            repository
                .findShiftsToCalculate(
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
         * Exactly one row must identify the Shift that triggered the
         * recalculation.
         */
        val targetShift =
            shifts
                .singleOrNull {
                    it.isTargetShift
                }
                ?: error(
                    "Shift Hours Calculation target Shift " +
                            "'$shiftId' was not returned."
                )

        /*
         * PostgreSQL already enforces tenant isolation.
         *
         * Keep this invariant here as additional protection for the
         * calculation engine.
         */
        require(
            targetShift.companyId ==
                    companyId
        ) {
            "Shift Hours Calculation target Shift belongs to another Company."
        }

        val payrollEmployeeWeeks =
            buildPayrollEmployeeWeeks(
                shifts =
                    shifts,
            )

        val billingEmployeeClientWeeks =
            buildBillingEmployeeClientWeeks(
                shifts =
                    shifts,
            )

        /*
         * Unassigned Shifts cannot participate in Employee OT
         * accumulation because there is no Employee yet.
         *
         * They can still require projected Billing calculation.
         */
        val unassignedBillingShifts =
            shifts
                .filter {
                    it.employeeId == null
                }
                .map {
                    createBillingShift(
                        shift =
                            it,
                    )
                }
                .sortedWith(
                    compareBy<
                            ShiftHoursCalculationBillingShift
                            > {
                        it.input
                            .scheduledStartLocal
                    }.thenBy {
                        it.input
                            .shiftId
                            .toString()
                    }
                )

        return ShiftHoursCalculationBatch(
            companyId =
                companyId,

            targetShiftId =
                shiftId,

            targetShift =
                targetShift,

            payrollEmployeeWeeks =
                payrollEmployeeWeeks,

            billingEmployeeClientWeeks =
                billingEmployeeClientWeeks,

            unassignedBillingShifts =
                unassignedBillingShifts,
        )
    }

    /**
     * Builds Payroll workloads.
     *
     * Payroll accumulation is based on the Employee's complete operational
     * week regardless of Client.
     *
     * billableOnly Shifts are completely excluded from Payroll.
     */
    private fun buildPayrollEmployeeWeeks(
        shifts: List<ShiftHoursCalculationInput>,
    ): List<ShiftHoursCalculationPayrollEmployeeWeek> {

        val payrollShifts =
            shifts
                .filter {
                    /*
                     * Payroll requires an assigned Employee.
                     */
                    it.employeeId != null
                }
                .filter {
                    /*
                     * Billing-only Shifts must never participate in Payroll.
                     *
                     * They are not merely excluded from OT accumulation;
                     * Payroll calculation itself does not apply.
                     */
                    !it.billableOnly
                }

        return payrollShifts
            .groupBy {
                requireNotNull(
                    it.employeeId
                )
            }
            .map { (employeeId, employeeShifts) ->

                createPayrollEmployeeWeek(
                    employeeId =
                        employeeId,

                    shifts =
                        employeeShifts,
                )
            }
            .sortedWith(
                compareBy<
                        ShiftHoursCalculationPayrollEmployeeWeek
                        > {
                    it.weekRangeStart
                }.thenBy {
                    it.employeeId
                        .toString()
                }
            )
    }

    /**
     * Creates one Payroll workload for one Employee.
     *
     * Every Client worked by the Employee remains inside the same Payroll
     * accumulation scope.
     */
    private fun createPayrollEmployeeWeek(
        employeeId: UUID,
        shifts: List<ShiftHoursCalculationInput>,
    ): ShiftHoursCalculationPayrollEmployeeWeek {

        require(
            shifts.isNotEmpty()
        ) {
            "Cannot create a Payroll Employee week without Shifts."
        }

        val orderedInputs =
            shifts.sortedWith(
                compareBy<
                        ShiftHoursCalculationInput
                        > {
                    it.scheduledStartLocal
                }.thenBy {
                    it.shiftId
                        .toString()
                }
            )

        val first =
            orderedInputs.first()

        require(
            orderedInputs.all {
                it.employeeId ==
                        employeeId
            }
        ) {
            "Payroll calculation workload contains multiple Employees."
        }

        requireSameOperationalWeek(
            shifts =
                orderedInputs,

            first =
                first,

            workloadName =
                "Payroll",
        )

        val payrollShifts =
            orderedInputs
                .map {
                    createPayrollShift(
                        shift =
                            it,
                    )
                }

        return ShiftHoursCalculationPayrollEmployeeWeek(
            employeeId =
                employeeId,

            weekRangeStart =
                first.weekRangeStart,

            weekRangeEnd =
                first.weekRangeEnd,

            shifts =
                payrollShifts,
        )
    }

    /**
     * Creates the Payroll calculation metadata for one Shift.
     *
     * Calculating a Shift and allowing it to accumulate OT are separate
     * concerns.
     *
     * A Shift may require Payroll hours calculation while still being
     * excluded from the Employee's OT accumulator.
     */
    private fun createPayrollShift(
        shift: ShiftHoursCalculationInput,
    ): ShiftHoursCalculationPayrollShift {

        val worked =
            isWorked(
                shift
            )

        /*
         * Only actually worked Shifts contribute to Payroll OT
         * accumulation.
         *
         * Examples:
         *
         * Worked Shift:
         * calculate = true
         * accumulatesOvertime = true
         *
         * Past but not worked Shift:
         * calculate = true
         * accumulatesOvertime = false
         *
         * Future/DRAFT projection:
         * calculate = true
         * accumulatesOvertime = false
         *
         * billableOnly was already excluded before reaching this method.
         */
        return ShiftHoursCalculationPayrollShift(
            input =
                shift,

            worked =
                worked,

            accumulatesOvertime =
                worked,
        )
    }

    /**
     * Builds Billing workloads.
     *
     * Billing OT accumulation is isolated by:
     *
     * Employee + Client + Operational Week.
     *
     * This prevents hours worked by the Employee for another Client from
     * incorrectly producing overtime charges for this Client.
     */
    private fun buildBillingEmployeeClientWeeks(
        shifts: List<ShiftHoursCalculationInput>,
    ): List<ShiftHoursCalculationBillingEmployeeClientWeek> {

        val assignedShifts =
            shifts.filter {
                it.employeeId != null
            }

        return assignedShifts
            .groupBy { shift ->

                ShiftHoursCalculationBillingGroupKey(
                    employeeId =
                        requireNotNull(
                            shift.employeeId
                        ),

                    clientId =
                        shift.clientId,

                    weekRangeStart =
                        shift.weekRangeStart,

                    weekRangeEnd =
                        shift.weekRangeEnd,
                )
            }
            .map { (key, clientShifts) ->

                createBillingEmployeeClientWeek(
                    key =
                        key,

                    shifts =
                        clientShifts,
                )
            }
            .sortedWith(
                compareBy<
                        ShiftHoursCalculationBillingEmployeeClientWeek
                        > {
                    it.weekRangeStart
                }.thenBy {
                    it.employeeId
                        .toString()
                }.thenBy {
                    it.clientId
                        .toString()
                }
            )
    }

    /**
     * Creates one Billing workload for one Employee working for one Client
     * inside one operational week.
     */
    private fun createBillingEmployeeClientWeek(
        key: ShiftHoursCalculationBillingGroupKey,
        shifts: List<ShiftHoursCalculationInput>,
    ): ShiftHoursCalculationBillingEmployeeClientWeek {

        require(
            shifts.isNotEmpty()
        ) {
            "Cannot create a Billing Employee/Client week without Shifts."
        }

        val orderedInputs =
            shifts.sortedWith(
                compareBy<
                        ShiftHoursCalculationInput
                        > {
                    it.scheduledStartLocal
                }.thenBy {
                    it.shiftId
                        .toString()
                }
            )

        require(
            orderedInputs.all {
                it.employeeId ==
                        key.employeeId
            }
        ) {
            "Billing calculation workload contains multiple Employees."
        }

        require(
            orderedInputs.all {
                it.clientId ==
                        key.clientId
            }
        ) {
            "Billing calculation workload contains multiple Clients."
        }

        val first =
            orderedInputs.first()

        requireSameOperationalWeek(
            shifts =
                orderedInputs,

            first =
                first,

            workloadName =
                "Billing",
        )

        val billingShifts =
            orderedInputs
                .map {
                    createBillingShift(
                        shift =
                            it,
                    )
                }

        return ShiftHoursCalculationBillingEmployeeClientWeek(
            employeeId =
                key.employeeId,

            clientId =
                key.clientId,

            weekRangeStart =
                key.weekRangeStart,

            weekRangeEnd =
                key.weekRangeEnd,

            shifts =
                billingShifts,
        )
    }

    /**
     * Creates Billing calculation metadata for one Shift.
     *
     * billableOt determines whether Billing overtime rules may classify
     * this Shift as OT / Double OT.
     *
     * It does not determine whether the Shift should be billed at all.
     */
    private fun createBillingShift(
        shift: ShiftHoursCalculationInput,
    ): ShiftHoursCalculationBillingShift {

        val worked =
            isWorked(
                shift
            )

        return ShiftHoursCalculationBillingShift(
            input =
                shift,

            worked =
                worked,

            overtimeEligible =
                shift.billableOt,
        )
    }

    /**
     * Determines whether Attendance confirms that the Shift was actually
     * worked.
     *
     * Attendance answers:
     *
     * "Did the Employee work this Shift?"
     *
     * Payroll clocks answer:
     *
     * "What interval should Payroll use?"
     *
     * Billing clocks answer:
     *
     * "What interval should Billing use?"
     *
     * These concepts intentionally remain independent.
     */
    private fun isWorked(
        shift: ShiftHoursCalculationInput,
    ): Boolean =
        shift.employeeClockInUtc != null &&
                shift.employeeClockOutUtc != null

    /**
     * Ensures a workload never crosses operational-week boundaries.
     *
     * Weekly and seventh-day accumulators must never accidentally carry
     * values into another operational week.
     */
    private fun requireSameOperationalWeek(
        shifts: List<ShiftHoursCalculationInput>,
        first: ShiftHoursCalculationInput,
        workloadName: String,
    ) {

        require(
            shifts.all {
                it.weekRangeStart ==
                        first.weekRangeStart &&
                        it.weekRangeEnd ==
                        first.weekRangeEnd
            }
        ) {
            "$workloadName Shift Hours Calculation workload contains " +
                    "multiple operational weeks."
        }
    }
}

/**
 * Complete calculation workload generated by one Shift mutation.
 *
 * Payroll and Billing are intentionally separated because they follow
 * different accumulation scopes and business rules.
 */
data class ShiftHoursCalculationBatch(

    val companyId: UUID,

    /**
     * Shift that triggered recalculation.
     */
    val targetShiftId: UUID,

    /**
     * Raw calculation input for the triggering Shift.
     */
    val targetShift:
    ShiftHoursCalculationInput,

    /**
     * Payroll workloads.
     *
     * Scope:
     *
     * Employee + Operational Week.
     */
    val payrollEmployeeWeeks:
    List<ShiftHoursCalculationPayrollEmployeeWeek>,

    /**
     * Billing workloads.
     *
     * Scope:
     *
     * Employee + Client + Operational Week.
     */
    val billingEmployeeClientWeeks:
    List<ShiftHoursCalculationBillingEmployeeClientWeek>,

    /**
     * Unassigned Shifts cannot participate in Employee-based OT
     * accumulation.
     *
     * They can still require projected Billing calculation.
     */
    val unassignedBillingShifts:
    List<ShiftHoursCalculationBillingShift>,
)

/**
 * Complete Payroll workload for one Employee during one operational week.
 *
 * Shifts from every Client remain together here because Payroll OT belongs
 * to the Employee rather than to a Client.
 */
data class ShiftHoursCalculationPayrollEmployeeWeek(

    val employeeId: UUID,

    /**
     * Inclusive operational-week boundary.
     */
    val weekRangeStart:
    LocalDateTime,

    /**
     * Exclusive operational-week boundary.
     */
    val weekRangeEnd:
    LocalDateTime,

    /**
     * Chronologically ordered Payroll Shifts.
     */
    val shifts:
    List<ShiftHoursCalculationPayrollShift>,
)

/**
 * Payroll calculation metadata for one Shift.
 */
data class ShiftHoursCalculationPayrollShift(

    /**
     * Raw PostgreSQL calculation input.
     */
    val input:
    ShiftHoursCalculationInput,

    /**
     * true when complete Attendance Clock In / Clock Out exists.
     */
    val worked:
    Boolean,

    /**
     * Determines whether this Shift contributes minutes to Payroll OT
     * accumulators.
     *
     * A Shift can still be calculated when this is false.
     */
    val accumulatesOvertime:
    Boolean,
)

/**
 * Complete Billing workload for one Employee working for one Client during
 * one operational week.
 *
 * Hours worked for another Client cannot affect this Billing accumulator.
 */
data class ShiftHoursCalculationBillingEmployeeClientWeek(

    val employeeId: UUID,

    val clientId: UUID,

    /**
     * Inclusive operational-week boundary.
     */
    val weekRangeStart:
    LocalDateTime,

    /**
     * Exclusive operational-week boundary.
     */
    val weekRangeEnd:
    LocalDateTime,

    /**
     * Chronologically ordered Billing Shifts for this Employee/Client pair.
     */
    val shifts:
    List<ShiftHoursCalculationBillingShift>,
)

/**
 * Billing calculation metadata for one Shift.
 */
data class ShiftHoursCalculationBillingShift(

    /**
     * Raw PostgreSQL calculation input.
     */
    val input:
    ShiftHoursCalculationInput,

    /**
     * Attendance state.
     *
     * Billing can still be projected for an unworked Shift.
     */
    val worked:
    Boolean,

    /**
     * Determines whether Billing OT classification is allowed.
     *
     * false:
     * the Shift may still be billed, but its Billing hours must not be
     * classified as OT / Double OT.
     *
     * true:
     * Billing overtime rules may apply.
     */
    val overtimeEligible:
    Boolean,
)

/**
 * Internal grouping key used while preparing Billing workloads.
 */
private data class ShiftHoursCalculationBillingGroupKey(

    val employeeId: UUID,

    val clientId: UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,
)