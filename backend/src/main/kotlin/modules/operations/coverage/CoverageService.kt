
package com.modules.operations.coverage

import com.common.ValidationException
import com.database.dbQuery
import com.modules.branch.BranchScopeService
import com.modules.employee.EmployeeRepository
import com.modules.employee.branchaccess.EmployeeBranchAccessRepository
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftRepository
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import com.modules.selfservice.EmployeeShiftEligibilityService
import java.util.UUID

/**
 * Business logic for Dispatch / Coverage.
 *
 * Coverage owns the workflow around Shifts that require assignment or
 * replacement.
 *
 * The Shift remains the source of truth for the Employee currently assigned
 * to the Shift.
 */
class CoverageService(
    private val coverageRepository: CoverageRepository,
    private val shiftRepository: ShiftRepository,
    private val employeeRepository: EmployeeRepository,
    private val employeeBranchAccessRepository:
    EmployeeBranchAccessRepository,
    private val branchScopeService: BranchScopeService,
    private val shiftHoursCalculationService:
    ShiftHoursCalculationService,
    private val employeeShiftEligibilityService:
    EmployeeShiftEligibilityService,
) {

    /**
     * Returns all currently OPEN Coverage Cases belonging to Branches visible
     * to the authenticated Employee.
     *
     * Branch filtering is delegated to CoverageRepository so inaccessible
     * Coverage Cases are never loaded from the database.
     */
    suspend fun findOpenCoverageCases(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CoverageCase> {

        if (branchIds.isEmpty()) {
            return emptyList()
        }

        return coverageRepository
            .findOpenByCompanyAndBranches(
                companyId = companyId,
                branchIds = branchIds,
            )
    }

    /**
     * Opens a new Coverage Case for a Shift.
     *
     * UNASSIGNED:
     * - Shift must currently have no Employee.
     *
     * CALL_OUT / REPLACEMENT_REQUIRED:
     * - Shift must currently have an Employee.
     *
     * Only one OPEN Coverage Case may exist for a Shift.
     */
    suspend fun openCoverageCase(
        companyId: UUID,
        shiftId: UUID,
        openedByEmployeeId: UUID,
        reason: CoverageReason,
        notes: String?,
    ): CoverageCase {

        val shift =
            shiftRepository
                .findById(
                    companyId = companyId,
                    id = shiftId,
                )
                ?: throw ValidationException(
                    message =
                        "Shift not found.",
                    details =
                        mapOf(
                            "shiftId" to
                                    "not_found",
                        ),
                )

        /**
         * Enforce Branch Scope before allowing the authenticated Employee to
         * create a Coverage workflow for this Shift.
         */
        branchScopeService
            .requireAccess(
                companyId = companyId,
                employeeId =
                    openedByEmployeeId,
                branchId =
                    shift.branchId,
            )

        /**
         * Coverage operations are only valid while the Shift is ACTIVE.
         */
        if (
            shift.lifecycleStatus !=
            ShiftLifecycleStatus.ACTIVE
        ) {
            throw ValidationException(
                message =
                    "Coverage can only be opened for an active Shift.",
                details =
                    mapOf(
                        "shiftId" to
                                "shift_not_active",
                    ),
            )
        }

        /**
         * UNASSIGNED Coverage only makes sense when the Shift has no current
         * Employee assignment.
         */
        if (
            reason ==
            CoverageReason.UNASSIGNED &&
            shift.employeeId != null
        ) {
            throw ValidationException(
                message =
                    "The Shift is already assigned to an Employee.",
                details =
                    mapOf(
                        "reason" to
                                "shift_already_assigned",
                    ),
            )
        }

        /**
         * Call Out and Replacement Required preserve the current Employee as
         * the original Employee on the Coverage Case.
         */
        if (
            (
                    reason ==
                            CoverageReason.CALL_OUT ||
                            reason ==
                            CoverageReason.REPLACEMENT_REQUIRED
                    ) &&
            shift.employeeId == null
        ) {
            throw ValidationException(
                message =
                    "The Shift does not currently have an Employee to replace.",
                details =
                    mapOf(
                        "reason" to
                                "shift_not_assigned",
                    ),
            )
        }

        return dbQuery {

            /**
             * Re-check inside the transaction so two simultaneous requests
             * cannot intentionally create duplicate OPEN workflows.
             *
             * The database partial unique index remains the final protection.
             */
            val existing =
                coverageRepository
                    .findOpenByShiftInTransaction(
                        companyId = companyId,
                        shiftId = shiftId,
                    )

            if (existing != null) {
                throw ValidationException(
                    message =
                        "The Shift already has an open Coverage Case.",
                    details =
                        mapOf(
                            "shiftId" to
                                    "coverage_already_open",
                        ),
                )
            }

            coverageRepository
                .createInTransaction(
                    companyId = companyId,
                    branchId = shift.branchId,
                    shiftId = shift.id,
                    reason = reason,
                    originalEmployeeId =
                        shift.employeeId,
                    openedByEmployeeId =
                        openedByEmployeeId,
                    notes =
                        normalizeNotes(
                            notes,
                        ),
                )
        }
    }

    /**
     * Returns ACTIVE Employees that can potentially replace the Employee
     * assigned to the specified Shift.
     *
     * Candidate eligibility is based on:
     *
     * 1. Employee belongs to the same Company.
     * 2. Employee is ACTIVE.
     * 3. Employee has explicit Branch Access to the Shift Branch.
     * 4. Employee is not the original Employee assigned to the Shift.
     * 5. Employee does not have another overlapping Shift.
     *
     * Schedule conflicts do not remove the Employee from the response.
     * Instead, the candidate is returned with available=false and the
     * conflicting Shift details so Dispatch can explain why the Employee
     * cannot currently be selected.
     *
     * The final assignment operation remains authoritative and performs
     * these validations again inside its mutation transaction.
     */
    suspend fun findReplacementCandidates(
        companyId: UUID,
        shiftId: UUID,
        requestedByEmployeeId: UUID,
    ): List<CoverageReplacementCandidateResponse> {

        /**
         * Load the Shift first so we know the Branch and scheduled period
         * used to evaluate replacement eligibility.
         */
        val shift =
            shiftRepository
                .findById(
                    companyId = companyId,
                    id = shiftId,
                )
                ?: throw ValidationException(
                    message =
                        "Shift not found.",
                    details =
                        mapOf(
                            "shiftId" to
                                    "not_found",
                        ),
                )

        /**
         * The requester must have operational access to the Shift Branch.
         */
        branchScopeService
            .requireAccess(
                companyId = companyId,
                employeeId =
                    requestedByEmployeeId,
                branchId =
                    shift.branchId,
            )

        /**
         * Replacement candidates are only meaningful for active Shifts.
         */
        if (
            shift.lifecycleStatus !=
            ShiftLifecycleStatus.ACTIVE
        ) {
            throw ValidationException(
                message =
                    "Replacement candidates can only be requested for an active Shift.",
                details =
                    mapOf(
                        "shiftId" to
                                "shift_not_active",
                    ),
            )
        }

        /**
         * Only published Shifts participate in the operational Coverage
         * workflow.
         */
        if (
            shift.publicationStatus !=
            ShiftPublicationStatus.PUBLISHED
        ) {
            throw ValidationException(
                message =
                    "Replacement candidates can only be requested for a published Shift.",
                details =
                    mapOf(
                        "shiftId" to
                                "shift_not_published",
                    ),
            )
        }

        /**
         * Find Employees that explicitly have access to the affected Branch.
         */
        val branchEmployeeIds =
            employeeBranchAccessRepository
                .findEmployeeIdsByBranches(
                    companyId = companyId,
                    branchIds =
                        listOf(
                            shift.branchId,
                        ),
                )
                .distinct()

        if (branchEmployeeIds.isEmpty()) {
            return emptyList()
        }

        /**
         * Load the Employees belonging to the Company.
         */
        val employeesById =
            employeeRepository
                .findAllByCompany(
                    companyId = companyId,
                )
                .associateBy {
                    it.id
                }

        /*
         * IMPORTANT:
         *
         * Do not use Sequence.map here.
         *
         * findEmployeeOverlap() is suspend, therefore we must use a normal
         * loop so the suspension happens inside this suspend function.
         */
        val candidates =
            mutableListOf<
                    CoverageReplacementCandidateResponse
                    >()

        for (
        employeeId in branchEmployeeIds
        ) {

            val employee =
                employeesById[
                    employeeId
                ]
                    ?: continue

            /**
             * Only ACTIVE Employees can be replacement candidates.
             */
            if (
                employee.status !=
                com.modules.employee.EmployeeStatus.ACTIVE
            ) {
                continue
            }

            /**
             * Never present the Employee currently assigned to the Shift
             * as their own replacement.
             */
            if (
                employee.id ==
                shift.employeeId
            ) {
                continue
            }

            /**
             * Reuse the shared Eligibility Engine. This keeps Staffing
             * Intelligence aligned with Schedule, Open Shifts and Shift Swaps.
             */
            val eligibility =
                employeeShiftEligibilityService.evaluate(
                    companyId = companyId,
                    employeeId = employee.id,
                    locationId = shift.locationId,
                    siteId = shift.siteId,
                    startLocalDateTime = shift.startLocalDateTime,
                    endLocalDateTime = shift.endLocalDateTime,
                    excludeShiftId = shift.id,
                )

            val conflictingShift =
                if (eligibility.reasons.any { it.code == "SCHEDULE_CONFLICT" }) {
                    shiftRepository.findEmployeeOverlap(
                        companyId = companyId,
                        employeeId = employee.id,
                        locationId = shift.locationId,
                        startLocalDateTime = shift.startLocalDateTime,
                        endLocalDateTime = shift.endLocalDateTime,
                        excludeShiftId = shift.id,
                    )
                } else {
                    null
                }

            candidates +=
                CoverageReplacementCandidateResponse(
                    employeeId =
                        employee.id.toString(),

                    employeeNumber =
                        employee.employeeNumber,

                    firstName =
                        employee.firstName,

                    lastName =
                        employee.lastName,

                    available =
                        eligibility.eligible,

                    projectedWeeklyHours =
                        eligibility.projectedWeeklyHours,

                    eligibilityReasons =
                        eligibility.reasons,

                    conflictingShiftId =
                        conflictingShift
                            ?.id
                            ?.toString(),

                    conflictingStartLocalDateTime =
                        conflictingShift
                            ?.startLocalDateTime
                            ?.toString(),

                    conflictingEndLocalDateTime =
                        conflictingShift
                            ?.endLocalDateTime
                            ?.toString(),
                )
        }

        /**
         * Available Employees appear first.
         *
         * Within each group, Employees are sorted alphabetically.
         */
        return candidates.sortedWith(
            compareBy(
                { !it.available },
                { it.eligibilityReasons.any { reason -> reason.code == "PROJECTED_OVERTIME" } },
                { it.projectedWeeklyHours?.toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO },
                {
                    it.lastName
                        .lowercase()
                },
                {
                    it.firstName
                        .lowercase()
                },
                {
                    it.employeeNumber
                },
            )
        )
    }
    /**
     * Assigns a replacement Employee to an OPEN Coverage Case.
     *
     * The Shift assignment and Coverage Case transition are performed in the
     * same database transaction.
     *
     * Therefore either both operations succeed or neither does.
     */
    suspend fun assignReplacement(
        companyId: UUID,
        coverageCaseId: UUID,
        replacementEmployeeId: UUID,
        assignedByEmployeeId: UUID,
    ): CoverageCase {

        /**
         * Load the Coverage Case before entering the assignment transaction so
         * Branch Scope can be resolved through BranchScopeService.
         *
         * The case is loaded again inside the transaction before mutation so
         * its current workflow state remains authoritative.
         */
        val coverageCaseForAccess =
            coverageRepository
                .findById(
                    companyId = companyId,
                    id = coverageCaseId,
                )
                ?: throw ValidationException(
                    message =
                        "Coverage Case not found.",
                    details =
                        mapOf(
                            "coverageCaseId" to
                                    "not_found",
                        ),
                )

        /**
         * Prevent an Employee from assigning Coverage for a Branch outside
         * their authorized Branch Scope.
         */
        branchScopeService
            .requireAccess(
                companyId = companyId,
                employeeId =
                    assignedByEmployeeId,
                branchId =
                    coverageCaseForAccess.branchId,
            )

        /**
         * Validate that the replacement Employee belongs to the same Company.
         *
         * Schedule overlap is checked again inside the assignment transaction.
         */
        employeeRepository
            .findByIdAndCompany(
                id = replacementEmployeeId,
                companyId = companyId,
            )
            ?: throw ValidationException(
                message =
                    "Replacement Employee not found.",
                details =
                    mapOf(
                        "replacementEmployeeId" to
                                "not_found",
                    ),
            )

        /**
         * Replacement eligibility is based on explicit Employee -> Branch access.
         *
         * BranchScopeService is intentionally not used here because administrative
         * full-company access represents authorization, not operational eligibility
         * to work a Shift in a specific Branch.
         */
        if (
            !employeeBranchAccessRepository
                .hasBranchAccess(
                    companyId = companyId,
                    employeeId = replacementEmployeeId,
                    branchId = coverageCaseForAccess.branchId,
                )
        ) {
            throw ValidationException(
                message =
                    "Replacement Employee is not assigned to the Shift Branch.",
                details =
                    mapOf(
                        "replacementEmployeeId" to
                                "branch_not_allowed",
                    ),
            )
        }

        /*
         * Capture the current Employee/week scope before Coverage changes the
         * Shift assignment.
         *
         * Captura el scope Employee/semana actual antes de que Coverage cambie
         * la asignación del Shift.
         */
        val shiftBeforeAssignment =
            shiftRepository
                .findById(
                    companyId = companyId,
                    id = coverageCaseForAccess.shiftId,
                )
                ?: throw ValidationException(
                    message =
                        "Shift not found.",
                    details =
                        mapOf(
                            "shiftId" to
                                    "not_found",
                        ),
                )

        val previousCalculationScope =
            shiftHoursCalculationService
                .capturePreviousScope(
                    companyId = companyId,
                    shiftId =
                        shiftBeforeAssignment.id,
                    employeeId =
                        shiftBeforeAssignment.employeeId,
                )

        val assignmentEligibility =
            employeeShiftEligibilityService.evaluate(
                companyId = companyId,
                employeeId = replacementEmployeeId,
                locationId = shiftBeforeAssignment.locationId,
                siteId = shiftBeforeAssignment.siteId,
                startLocalDateTime = shiftBeforeAssignment.startLocalDateTime,
                endLocalDateTime = shiftBeforeAssignment.endLocalDateTime,
                excludeShiftId = shiftBeforeAssignment.id,
            )

        if (!assignmentEligibility.eligible) {
            throw ValidationException(
                message = "Replacement Employee is not eligible for this Shift.",
                details = assignmentEligibility.reasons
                    .filter { it.blocking }
                    .associate { it.code to it.message },
            )
        }

        val result =
            dbQuery {

                val coverageCase =
                    coverageRepository
                        .findByIdInTransaction(
                            companyId = companyId,
                            id = coverageCaseId,
                        )
                        ?: throw ValidationException(
                            message =
                                "Coverage Case not found.",
                            details =
                                mapOf(
                                    "coverageCaseId" to
                                            "not_found",
                                ),
                        )

                if (
                    coverageCase.status !=
                    CoverageStatus.OPEN
                ) {
                    throw ValidationException(
                        message =
                            "Coverage Case is not open.",
                        details =
                            mapOf(
                                "coverageCaseId" to
                                        "not_open",
                            ),
                    )
                }

                val shift =
                    shiftRepository
                        .findByIdInTransaction(
                            companyId = companyId,
                            id = coverageCase.shiftId,
                        )
                        ?: throw ValidationException(
                            message =
                                "Shift not found.",
                            details =
                                mapOf(
                                    "shiftId" to
                                            "not_found",
                                ),
                        )

                /**
                 * Coverage assignment must never modify a Shift that has already
                 * left the ACTIVE lifecycle.
                 */
                if (
                    shift.lifecycleStatus !=
                    ShiftLifecycleStatus.ACTIVE
                ) {
                    throw ValidationException(
                        message =
                            "Replacement cannot be assigned because the Shift is no longer active.",
                        details =
                            mapOf(
                                "shiftId" to
                                        "shift_not_active",
                            ),
                    )
                }

                /**
                 * Re-check Branch eligibility inside the assignment transaction.
                 *
                 * Employee Branch Access may have changed after the initial validation.
                 */
                if (
                    !employeeBranchAccessRepository
                        .hasBranchAccessInTransaction(
                            companyId = companyId,
                            employeeId = replacementEmployeeId,
                            branchId = shift.branchId,
                        )
                ) {
                    throw ValidationException(
                        message =
                            "Replacement Employee is not assigned to the Shift Branch.",
                        details =
                            mapOf(
                                "replacementEmployeeId" to
                                        "branch_not_allowed",
                            ),
                    )
                }

                /**
                 * Assigning the original Employee again would not actually resolve
                 * a Call Out or Replacement Required workflow.
                 */
                if (
                    coverageCase.originalEmployeeId != null &&
                    coverageCase.originalEmployeeId ==
                    replacementEmployeeId
                ) {
                    throw ValidationException(
                        message =
                            "Replacement Employee must be different from the original Employee.",
                        details =
                            mapOf(
                                "replacementEmployeeId" to
                                        "same_as_original_employee",
                            ),
                    )
                }

                /**
                 * Reuse the Schedule overlap rule.
                 *
                 * This prevents Dispatch from assigning an Employee who already
                 * has another ACTIVE Shift during the same period.
                 */
                val conflictingShift =
                    shiftRepository
                        .findEmployeeOverlapInTransaction(
                            companyId = companyId,
                            employeeId =
                                replacementEmployeeId,
                            locationId =
                                shift.locationId,
                            startLocalDateTime =
                                shift.startLocalDateTime,
                            endLocalDateTime =
                                shift.endLocalDateTime,
                            excludeShiftId =
                                shift.id,
                        )

                if (conflictingShift != null) {
                    throw ValidationException(
                        message =
                            "Employee already has an overlapping Shift.",
                        details =
                            mapOf(
                                "replacementEmployeeId" to
                                        "schedule_conflict",

                                "conflictingShiftId" to
                                        conflictingShift.id
                                            .toString(),
                            ),
                    )
                }

                /**
                 * Dedicated assignment method intentionally modifies only:
                 *
                 * - Employee assignment
                 * - Employee confirmation metadata
                 * - Shift version
                 * - updatedBy / updatedAt
                 *
                 * It does not replace breaks or modify schedule hierarchy/times.
                 */
                shiftRepository
                    .assignEmployeeInTransaction(
                        companyId = companyId,
                        shiftId = shift.id,
                        expectedVersion = shift.version,
                        employeeId =
                            replacementEmployeeId,
                        updatedByEmployeeId =
                            assignedByEmployeeId,
                    )
                    ?: throw ValidationException(
                        message =
                            "The Shift changed while the replacement was being assigned.",
                        details =
                            mapOf(
                                "shiftId" to
                                        "version_conflict",
                            ),
                    )

                /**
                 * This happens in the same transaction as Shift assignment.
                 *
                 * If this update fails, the Shift assignment is rolled back.
                 */
                coverageRepository
                    .markCoveredInTransaction(
                        companyId = companyId,
                        id = coverageCase.id,
                        replacementEmployeeId =
                            replacementEmployeeId,
                        coveredByEmployeeId =
                            assignedByEmployeeId,
                    )
                    ?: throw ValidationException(
                        message =
                            "Coverage Case could not be marked as covered.",
                        details =
                            mapOf(
                                "coverageCaseId" to
                                        "coverage_state_changed",
                            ),
                    )
            }

        shiftHoursCalculationService
            .recalculatePayrollAndBilling(
                companyId = companyId,
                shiftId =
                    shiftBeforeAssignment.id,
                previousEmployeeId =
                    shiftBeforeAssignment.employeeId,
                currentEmployeeId =
                    replacementEmployeeId,
                previousScope =
                    previousCalculationScope,
            )

        return result
    }

    /**
     * Assigns an Employee directly to an implicit UNASSIGNED Shift.
     *
     * The complete operation runs in one database transaction:
     *
     * 1. Re-load and validate the Shift.
     * 2. Confirm the Shift is still unassigned.
     * 3. Confirm there is no existing OPEN Coverage Case.
     * 4. Check Employee schedule overlap.
     * 5. Create an UNASSIGNED Coverage Case.
     * 6. Assign the Employee to the Shift.
     * 7. Mark the Coverage Case as COVERED.
     *
     * If any step fails, the transaction is rolled back.
     */
    suspend fun assignUnassignedShift(
        companyId: UUID,
        shiftId: UUID,
        replacementEmployeeId: UUID,
        assignedByEmployeeId: UUID,
    ): CoverageCase {

        /**
         * Load the Shift before entering the mutation transaction so Branch
         * Scope can be validated through BranchScopeService.
         *
         * The Shift is loaded again inside the transaction before mutation.
         */
        val shiftForAccess =
            shiftRepository
                .findById(
                    companyId = companyId,
                    id = shiftId,
                )
                ?: throw ValidationException(
                    message =
                        "Shift not found.",
                    details =
                        mapOf(
                            "shiftId" to
                                    "not_found",
                        ),
                )

        /**
         * Prevent Dispatch from assigning an Open Shift outside the
         * authenticated Employee's Branch Scope.
         */
        branchScopeService
            .requireAccess(
                companyId = companyId,
                employeeId =
                    assignedByEmployeeId,
                branchId =
                    shiftForAccess.branchId,
            )

        /**
         * Validate that the replacement Employee belongs to the Company.
         *
         * Schedule overlap is checked inside the assignment transaction.
         */
        employeeRepository
            .findByIdAndCompany(
                id = replacementEmployeeId,
                companyId = companyId,
            )
            ?: throw ValidationException(
                message =
                    "Replacement Employee not found.",
                details =
                    mapOf(
                        "replacementEmployeeId" to
                                "not_found",
                    ),
            )

        val assignmentEligibility =
            employeeShiftEligibilityService.evaluate(
                companyId = companyId,
                employeeId = replacementEmployeeId,
                locationId = shiftForAccess.locationId,
                siteId = shiftForAccess.siteId,
                startLocalDateTime = shiftForAccess.startLocalDateTime,
                endLocalDateTime = shiftForAccess.endLocalDateTime,
                excludeShiftId = shiftForAccess.id,
            )

        if (!assignmentEligibility.eligible) {
            throw ValidationException(
                message = "Replacement Employee is not eligible for this Shift.",
                details = assignmentEligibility.reasons
                    .filter { it.blocking }
                    .associate { it.code to it.message },
            )
        }

        val result =
            dbQuery {

                /**
                 * Re-load the Shift inside the transaction so its assignment,
                 * lifecycle, publication state, and version are authoritative.
                 */
                val shift =
                    shiftRepository
                        .findByIdInTransaction(
                            companyId = companyId,
                            id = shiftId,
                        )
                        ?: throw ValidationException(
                            message =
                                "Shift not found.",
                            details =
                                mapOf(
                                    "shiftId" to
                                            "not_found",
                                ),
                        )

                if (
                    shift.lifecycleStatus !=
                    ShiftLifecycleStatus.ACTIVE
                ) {
                    throw ValidationException(
                        message =
                            "Coverage can only be assigned for an active Shift.",
                        details =
                            mapOf(
                                "shiftId" to
                                        "shift_not_active",
                            ),
                    )
                }

                /**
                 * Only published Open Shifts belong to the operational Coverage
                 * workflow. Draft Shifts remain Schedule planning data.
                 */
                if (
                    shift.publicationStatus !=
                    ShiftPublicationStatus.PUBLISHED
                ) {
                    throw ValidationException(
                        message =
                            "Coverage can only be assigned for a published Shift.",
                        details =
                            mapOf(
                                "shiftId" to
                                        "shift_not_published",
                            ),
                    )
                }

                /**
                 * This endpoint is exclusively for implicit UNASSIGNED Shifts.
                 *
                 * Re-checking employeeId here prevents two Dispatch users from
                 * intentionally assigning the same Open Shift concurrently.
                 */
                if (shift.employeeId != null) {
                    throw ValidationException(
                        message =
                            "The Shift is already assigned to an Employee.",
                        details =
                            mapOf(
                                "shiftId" to
                                        "shift_already_assigned",
                            ),
                    )
                }

                /**
                 * An explicit OPEN Coverage Case takes precedence over the
                 * implicit UNASSIGNED workflow.
                 */
                val existingCoverageCase =
                    coverageRepository
                        .findOpenByShiftInTransaction(
                            companyId = companyId,
                            shiftId = shift.id,
                        )

                if (existingCoverageCase != null) {
                    throw ValidationException(
                        message =
                            "The Shift already has an open Coverage Case.",
                        details =
                            mapOf(
                                "shiftId" to
                                        "coverage_already_open",
                            ),
                    )
                }

                /**
                 * Reuse the Schedule overlap rule before assigning the Employee.
                 */
                val conflictingShift =
                    shiftRepository
                        .findEmployeeOverlapInTransaction(
                            companyId = companyId,
                            employeeId =
                                replacementEmployeeId,
                            locationId =
                                shift.locationId,
                            startLocalDateTime =
                                shift.startLocalDateTime,
                            endLocalDateTime =
                                shift.endLocalDateTime,
                            excludeShiftId =
                                shift.id,
                        )

                if (conflictingShift != null) {
                    throw ValidationException(
                        message =
                            "Employee already has an overlapping Shift.",
                        details =
                            mapOf(
                                "replacementEmployeeId" to
                                        "schedule_conflict",

                                "conflictingShiftId" to
                                        conflictingShift.id
                                            .toString(),
                            ),
                    )
                }

                /**
                 * Persist the implicit UNASSIGNED workflow only when Dispatch
                 * actually assigns an Employee.
                 *
                 * The Coverage Case starts OPEN and will be marked COVERED before
                 * this transaction commits.
                 */
                val coverageCase =
                    coverageRepository
                        .createInTransaction(
                            companyId = companyId,
                            branchId = shift.branchId,
                            shiftId = shift.id,
                            reason =
                                CoverageReason.UNASSIGNED,
                            originalEmployeeId = null,
                            openedByEmployeeId =
                                assignedByEmployeeId,
                            notes = null,
                        )

                /**
                 * Optimistic locking on Shift.version protects against concurrent
                 * Schedule or Dispatch changes.
                 */
                shiftRepository
                    .assignEmployeeInTransaction(
                        companyId = companyId,
                        shiftId = shift.id,
                        expectedVersion = shift.version,
                        employeeId =
                            replacementEmployeeId,
                        updatedByEmployeeId =
                            assignedByEmployeeId,
                    )
                    ?: throw ValidationException(
                        message =
                            "The Shift changed while the Employee was being assigned.",
                        details =
                            mapOf(
                                "shiftId" to
                                        "version_conflict",
                            ),
                    )

                /**
                 * Complete the Coverage workflow in the same transaction.
                 *
                 * If this transition fails, both the Shift assignment and the
                 * Coverage Case creation are rolled back.
                 */
                coverageRepository
                    .markCoveredInTransaction(
                        companyId = companyId,
                        id = coverageCase.id,
                        replacementEmployeeId =
                            replacementEmployeeId,
                        coveredByEmployeeId =
                            assignedByEmployeeId,
                    )
                    ?: throw ValidationException(
                        message =
                            "Coverage Case could not be marked as covered.",
                        details =
                            mapOf(
                                "coverageCaseId" to
                                        "coverage_state_changed",
                            ),
                    )
            }

        shiftHoursCalculationService
            .recalculatePayrollAndBilling(
                companyId = companyId,
                shiftId = shiftId,
                previousEmployeeId = null,
                currentEmployeeId =
                    replacementEmployeeId,
            )

        return result
    }

    /**
     * Returns the enriched OPEN Coverage Cases used by the Dispatch board.
     *
     * Branch Scope must already have been resolved by the caller.
     */
    suspend fun findOpenCoverageBoard(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CoverageBoardItem> =
        coverageRepository
            .findOpenBoardByCompanyAndBranches(
                companyId = companyId,
                branchIds = branchIds,
            )

    /**
     * Returns paginated Coverage History within the supplied Branch Scope.
     *
     * Coverage History is an administrative read model over persisted Coverage
     * Cases. Unlike the active Dispatch / Coverage Board, History defaults to
     * completed workflow states such as COVERED and CANCELLED.
     *
     * Branch Scope must already have been resolved by the caller. The repository
     * applies that scope directly in SQL before pagination.
     */
    suspend fun findCoverageHistory(
        companyId: UUID,
        branchIds: List<UUID>,
        from: java.time.Instant? = null,
        to: java.time.Instant? = null,
        status: CoverageStatus? = null,
        branchId: UUID? = null,
        clientId: UUID? = null,
        locationId: UUID? = null,
        page: Int = 1,
        pageSize: Int = 25,
    ): CoverageHistoryPageResponse {

        /**
         * Keep pagination predictable and prevent invalid SQL offsets.
         */
        if (page < 1) {
            throw ValidationException(
                message =
                    "Page must be greater than or equal to 1.",
                details =
                    mapOf(
                        "page" to
                                "invalid_page",
                    ),
            )
        }

        /**
         * Keep History queries bounded.
         *
         * 100 records per request is enough for administrative browsing while
         * preventing accidental or intentionally oversized result sets.
         */
        if (
            pageSize < 1 ||
            pageSize > 100
        ) {
            throw ValidationException(
                message =
                    "Page size must be between 1 and 100.",
                details =
                    mapOf(
                        "pageSize" to
                                "invalid_page_size",
                    ),
            )
        }

        /**
         * Reject inverted date ranges instead of silently returning no results.
         */
        if (
            from != null &&
            to != null &&
            from > to
        ) {
            throw ValidationException(
                message =
                    "From date must be before or equal to To date.",
                details =
                    mapOf(
                        "from" to
                                "invalid_date_range",

                        "to" to
                                "invalid_date_range",
                    ),
            )
        }

        /**
         * An Employee without any accessible Branches cannot see Coverage
         * History for the Company.
         */
        if (branchIds.isEmpty()) {
            return CoverageHistoryPage(
                items = emptyList(),
                page = page,
                pageSize = pageSize,
                totalItems = 0L,
            ).toResponse()
        }

        /**
         * OPEN Coverage belongs to the active Dispatch / Coverage workflow.
         *
         * We still allow an explicit OPEN filter because it can be useful for
         * administrative auditing, while the repository defaults to COVERED and
         * CANCELLED when no status is supplied.
         */
        return coverageRepository
            .findHistory(
                companyId = companyId,
                accessibleBranchIds =
                    branchIds,
                from = from,
                to = to,
                status = status,
                branchId = branchId,
                clientId = clientId,
                locationId = locationId,
                page = page,
                pageSize = pageSize,
            )
            .toResponse()
    }
    /**
     * Cancels an OPEN Coverage Case.
     *
     * Cancelling Coverage does not alter the Shift Employee assignment.
     */
    suspend fun cancelCoverageCase(
        companyId: UUID,
        coverageCaseId: UUID,
        cancelledByEmployeeId: UUID,
    ): CoverageCase {

        /**
         * Resolve the Coverage Case before entering the mutation transaction
         * so Branch Scope can be validated.
         */
        val coverageCaseForAccess =
            coverageRepository
                .findById(
                    companyId = companyId,
                    id = coverageCaseId,
                )
                ?: throw ValidationException(
                    message =
                        "Coverage Case not found.",
                    details =
                        mapOf(
                            "coverageCaseId" to
                                    "not_found",
                        ),
                )

        /**
         * Prevent cancellation of Coverage workflows that belong to Branches
         * outside the authenticated Employee's scope.
         */
        branchScopeService
            .requireAccess(
                companyId = companyId,
                employeeId =
                    cancelledByEmployeeId,
                branchId =
                    coverageCaseForAccess.branchId,
            )

        return dbQuery {

            val coverageCase =
                coverageRepository
                    .findByIdInTransaction(
                        companyId = companyId,
                        id = coverageCaseId,
                    )
                    ?: throw ValidationException(
                        message =
                            "Coverage Case not found.",
                        details =
                            mapOf(
                                "coverageCaseId" to
                                        "not_found",
                            ),
                    )

            if (
                coverageCase.status !=
                CoverageStatus.OPEN
            ) {
                throw ValidationException(
                    message =
                        "Coverage Case is not open.",
                    details =
                        mapOf(
                            "coverageCaseId" to
                                    "not_open",
                        ),
                )
            }

            coverageRepository
                .cancelInTransaction(
                    companyId = companyId,
                    id = coverageCase.id,
                    cancelledByEmployeeId =
                        cancelledByEmployeeId,
                )
                ?: throw ValidationException(
                    message =
                        "Coverage Case could not be cancelled.",
                    details =
                        mapOf(
                            "coverageCaseId" to
                                    "coverage_state_changed",
                        ),
                )
        }
    }

    /**
     * Normalizes optional operational notes before persistence.
     */
    private fun normalizeNotes(
        notes: String?,
    ): String? =
        notes
            ?.trim()
            ?.takeIf {
                it.isNotEmpty()
            }
}
