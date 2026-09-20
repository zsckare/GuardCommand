package com.modules.schedule.shift

import com.common.ValidationException
import com.database.dbQuery
import com.modules.branch.BranchRepository
import com.modules.client.ClientRepository
import com.modules.employee.EmployeeRepository
import com.modules.location.LocationRepository
import com.modules.schedule.breaktype.BreakTypeRepository
import com.modules.schedule.breaktype.BreakTypeStatus
import com.modules.schedule.week.ScheduleWeekStateService
import com.modules.schedule.week.PublishedScheduleChangeRepository
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import com.modules.site.SiteRepository
import com.modules.selfservice.EmployeeShiftEligibilityService
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.UUID
import com.modules.schedule.shift.ShiftBreakRepository
class ShiftService(
    private val shiftRepository:
    ShiftRepository,

    private val shiftBreakRepository:
    ShiftBreakRepository,

    private val breakTypeRepository:
    BreakTypeRepository,

    private val branchRepository:
    BranchRepository,

    private val clientRepository:
    ClientRepository,

    private val locationRepository:
    LocationRepository,

    private val siteRepository:
    SiteRepository,

    private val employeeRepository:
    EmployeeRepository,

    private val weekStateService:
    ScheduleWeekStateService,

    private val shiftHoursCalculationService:
    ShiftHoursCalculationService,

    private val employeeShiftEligibilityService:
    EmployeeShiftEligibilityService,

    private val publishedScheduleChangeRepository:
    PublishedScheduleChangeRepository,
) {

    /*
     * ------------------------------------------------
     * Find
     * ------------------------------------------------
     */

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): ShiftDetails {

        val shift =
            shiftRepository
                .findById(
                    companyId = companyId,
                    id = id,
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

        val breaks =
            shiftBreakRepository
                .findAllByShift(
                    shiftId = shift.id,
                )

        return ShiftDetails(
            shift = shift,
            breaks = breaks,
        )
    }

    /*
     * ------------------------------------------------
     * Range
     * ------------------------------------------------
     */

    suspend fun findByRange(
        companyId: UUID,
        branchIds: List<UUID>,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<ShiftDetails> {

        if (!from.isBefore(to)) {
            throw ValidationException(
                message =
                    "Invalid schedule range.",

                details =
                    mapOf(
                        "range" to
                                "from_must_be_before_to",
                    ),
            )
        }

        val shifts =
            shiftRepository
                .findByRange(
                    companyId = companyId,
                    branchIds = branchIds,
                    from = from,
                    to = to,
                )

        if (shifts.isEmpty()) {
            return emptyList()
        }

        val breaks =
            shiftBreakRepository
                .findAllByShiftIds(
                    shiftIds =
                        shifts.map {
                            it.id
                        },
                )

        val breaksByShift =
            breaks.groupBy {
                it.shiftId
            }

        return shifts.map { shift ->

            ShiftDetails(
                shift = shift,

                breaks =
                    breaksByShift[
                        shift.id
                    ]
                        ?: emptyList(),
            )
        }
    }

    suspend fun checkEmployeeScheduleConflict(
        companyId: UUID,
        employeeId: UUID,
        locationId: UUID,
        startLocalDateTime: LocalDateTime,
        endLocalDateTime: LocalDateTime,
        excludeShiftId: UUID? = null,
    ): ShiftConflictCheckResponse {

        if (!startLocalDateTime.isBefore(endLocalDateTime)) {
            throw ValidationException(
                message =
                    "Shift end date and time must be after start date and time.",
                details =
                    mapOf(
                        "endLocalDateTime" to
                                "must_be_after_start",
                    ),
            )
        }

        val conflictingShift =
            shiftRepository
                .findEmployeeOverlap(
                    companyId = companyId,
                    employeeId = employeeId,
                    locationId = locationId,
                    startLocalDateTime = startLocalDateTime,
                    endLocalDateTime = endLocalDateTime,
                    excludeShiftId = excludeShiftId,
                )

        return ShiftConflictCheckResponse(
            conflict = conflictingShift != null,
            conflictingShiftId =
                conflictingShift?.id?.toString(),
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

    /*
 * ------------------------------------------------
 * Employee Schedule Conflict
 * ------------------------------------------------
 */

    private fun validateEmployeeScheduleConflictInTransaction(
        companyId: UUID,

        employeeId:
        UUID?,

        locationId:
        UUID,

        startLocalDateTime:
        LocalDateTime,

        endLocalDateTime:
        LocalDateTime,

        excludeShiftId:
        UUID? = null,
    ) {

        /*
         * Open Shifts have no Employee assignment,
         * therefore they cannot create an Employee
         * schedule conflict.
         */
        if (
            employeeId == null
        ) {
            return
        }

        val conflictingShift =
            shiftRepository
                .findEmployeeOverlapInTransaction(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,

                    locationId =
                        locationId,

                    startLocalDateTime =
                        startLocalDateTime,

                    endLocalDateTime =
                        endLocalDateTime,

                    excludeShiftId =
                        excludeShiftId,
                )

        if (
            conflictingShift != null
        ) {
            throw ValidationException(
                message =
                    "Employee already has an overlapping shift.",

                details =
                    mapOf(
                        "employeeId" to
                                "schedule_conflict",

                        "conflictingShiftId" to
                                conflictingShift
                                    .id
                                    .toString(),

                        "conflictingStartLocalDateTime" to
                                conflictingShift
                                    .startLocalDateTime
                                    .toString(),

                        "conflictingEndLocalDateTime" to
                                conflictingShift
                                    .endLocalDateTime
                                    .toString(),
                    ),
            )
        }
    }

    /*
     * ------------------------------------------------
     * Create
     * ------------------------------------------------
     */

    suspend fun create(
        companyId: UUID,
        createdByEmployeeId: UUID,
        request: CreateShiftRequest,
    ): ShiftDetails {

        val input =
            parseAndValidateInput(
                companyId = companyId,
                branchIdValue =
                    request.branchId,
                clientIdValue =
                    request.clientId,
                locationIdValue =
                    request.locationId,
                siteIdValue =
                    request.siteId,
                employeeIdValue =
                    request.employeeId,
                startValue =
                    request.startLocalDateTime,
                endValue =
                    request.endLocalDateTime,
                breaks =
                    request.breaks,
            )

        validateEmployeeEligibility(
            companyId = companyId,
            employeeId = input.employeeId,
            locationId = input.locationId,
            siteId = input.siteId,
            startLocalDateTime = input.startLocalDateTime,
            endLocalDateTime = input.endLocalDateTime,
            excludeShiftId = null,
        )

        /*
         * Determine whether the operational
         * week has already been published.
         */
        val weekPublished =
            weekStateService
                .isPublished(
                    companyId = companyId,
                    branchId = input.branchId,
                    localDateTime =
                        input.startLocalDateTime,
                )

        val publicationStatus =
            if (weekPublished) {
                ShiftPublicationStatus.PUBLISHED
            } else {
                ShiftPublicationStatus.DRAFT
            }

        val created =
            dbQuery {

                /*
                 * ------------------------------------------------
                 * Employee Schedule Conflict
                 * ------------------------------------------------
                 *
                 * Open Shifts are ignored automatically
                 * because employeeId may be null.
                 */
                validateEmployeeScheduleConflictInTransaction(
                    companyId =
                        companyId,

                    employeeId =
                        input.employeeId,

                    locationId =
                        input.locationId,

                    startLocalDateTime =
                        input.startLocalDateTime,

                    endLocalDateTime =
                        input.endLocalDateTime,
                )

                val shift =
                    shiftRepository
                        .createInTransaction(
                            companyId =
                                companyId,

                            branchId =
                                input.branchId,

                            clientId =
                                input.clientId,

                            locationId =
                                input.locationId,

                            siteId =
                                input.siteId,

                            employeeId =
                                input.employeeId,

                            startLocalDateTime =
                                input.startLocalDateTime,

                            endLocalDateTime =
                                input.endLocalDateTime,

                            publicationStatus =
                                publicationStatus,

                            billableOt =
                                request.billableOt,

                            billableOnly =
                                request.billableOnly,

                            notes =
                                normalizeNotes(
                                    request.notes,
                                ),

                            createdByEmployeeId =
                                createdByEmployeeId,
                        )

                val createdBreaks =
                    input.breaks.map { breakInput ->

                        shiftBreakRepository
                            .createInTransaction(
                                shiftId =
                                    shift.id,

                                breakTypeId =
                                    breakInput.breakTypeId,

                                startLocalDateTime =
                                    breakInput
                                        .startLocalDateTime,

                                endLocalDateTime =
                                    breakInput
                                        .endLocalDateTime,

                                durationMinutes =
                                    breakInput
                                        .durationMinutes,
                            )
                    }

                ShiftDetails(
                    shift =
                        shift,

                    breaks =
                        createdBreaks,
                )
            }

        shiftHoursCalculationService
            .recalculatePayrollAndBilling(
                companyId = companyId,
                shiftId = created.shift.id,
                currentEmployeeId =
                    created.shift.employeeId,
            )

        return created
    }

    /*
     * ------------------------------------------------
     * Update
     * ------------------------------------------------
     *
     * This endpoint also supports the operations
     * required by drag & drop:
     *
     * - assign Employee
     * - reassign Employee
     * - unassign Employee
     * - move date/time
     * - move Client/Location/Site
     */

    suspend fun update(
        companyId: UUID,
        id: UUID,
        updatedByEmployeeId: UUID,
        request: UpdateShiftRequest,
    ): ShiftDetails {

        if (request.version < 0) {
            throw ValidationException(
                message =
                    "Invalid Shift version.",

                details =
                    mapOf(
                        "version" to
                                "invalid",
                    ),
            )
        }

        /*
         * Read current state before calculating
         * publication behavior.
         */
        val current =
            shiftRepository
                .findById(
                    companyId = companyId,
                    id = id,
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
            current.lifecycleStatus ==
            ShiftLifecycleStatus.CANCELLED
        ) {
            throw ValidationException(
                message =
                    "Cancelled shifts cannot be modified.",

                details =
                    mapOf(
                        "shiftId" to
                                "cancelled",
                    ),
            )
        }

        val publishedChangeReason =
            if (
                current.publicationStatus ==
                ShiftPublicationStatus.PUBLISHED
            ) {
                request.changeReason
                    ?.trim()
                    ?.takeIf {
                        it.isNotEmpty()
                    }
                    ?: throw ValidationException(
                        message =
                            "A reason is required when changing a published Shift.",

                        details =
                            mapOf(
                                "changeReason" to
                                        "required",
                            ),
                    )
            } else {
                null
            }


        /*
         * ------------------------------------------------
         * Attendance / historical integrity guard
         * ------------------------------------------------
         *
         * Once attendance has started, the Shift becomes historical
         * timekeeping data. Structural Schedule edits must not be allowed
         * because changing Employee, Location, scheduled times, or replacing
         * scheduled Break rows could move worked hours to a different Employee
         * or destroy executed Break clocks.
         *
         * Cancellation is also blocked once timekeeping starts. A worked Shift
         * must remain historically stable; corrections belong to Attendance/
         * timekeeping workflows rather than Schedule cancellation.
         *
         * ------------------------------------------------
         * Protección de integridad de Attendance / historial
         * ------------------------------------------------
         *
         * Una vez iniciada Attendance, el Shift pasa a formar parte del
         * historial de timekeeping. No se permiten cambios estructurales desde
         * Schedule porque modificar Employee, Location, horarios o reemplazar
         * los Breaks programados podría mover horas trabajadas a otro Employee
         * o destruir clocks reales de Breaks ejecutados.
         *
         * Cancellation también queda bloqueado una vez iniciado timekeeping.
         * Un Shift trabajado debe permanecer históricamente estable; cualquier
         * corrección pertenece a los flujos de Attendance/timekeeping y no a la
         * cancelación desde Schedule.
         */
        if (
            current.lifecycleStatus !=
            ShiftLifecycleStatus.ACTIVE ||
            current.employeeClockInUtc != null ||
            current.employeeClockOutUtc != null ||
            current.payrollClockInUtc != null ||
            current.payrollClockOutUtc != null ||
            current.billingClockInUtc != null ||
            current.billingClockOutUtc != null
        ) {
            throw ValidationException(
                message =
                    "Shift cannot be modified after attendance or timekeeping has started.",

                details =
                    mapOf(
                        "shiftId" to
                                "timekeeping_started",
                    ),
            )
        }

        /*
         * Early version check gives the API a
         * clearer error.
         *
         * The repository checks it AGAIN during
         * UPDATE, protecting us against another
         * scheduler modifying the Shift between
         * this read and the write.
         */
        if (current.version != request.version) {
            throwConcurrencyException()
        }

        val previousCalculationScope =
            shiftHoursCalculationService
                .capturePreviousScope(
                    companyId = companyId,
                    shiftId = id,
                    employeeId = current.employeeId,
                )

        val input =
            parseAndValidateInput(
                companyId = companyId,

                branchIdValue =
                    request.branchId,

                clientIdValue =
                    request.clientId,

                locationIdValue =
                    request.locationId,

                siteIdValue =
                    request.siteId,

                employeeIdValue =
                    request.employeeId,

                startValue =
                    request.startLocalDateTime,

                endValue =
                    request.endLocalDateTime,

                breaks =
                    request.breaks,
            )

        validateEmployeeEligibility(
            companyId = companyId,
            employeeId = input.employeeId,
            locationId = input.locationId,
            siteId = input.siteId,
            startLocalDateTime = input.startLocalDateTime,
            endLocalDateTime = input.endLocalDateTime,
            excludeShiftId = current.id,
        )

        /*
         * Once PUBLISHED, always PUBLISHED.
         *
         * A published Shift never goes back to
         * DRAFT, even when dragged into an
         * unpublished week.
         */
        val publicationStatus:
                ShiftPublicationStatus

        val publishNow:
                Boolean

        if (
            current.publicationStatus ==
            ShiftPublicationStatus.PUBLISHED
        ) {
            publicationStatus =
                ShiftPublicationStatus.PUBLISHED

            publishNow =
                false
        } else {

            /*
             * Current Shift is still DRAFT.
             *
             * Check the destination operational
             * week because the Shift may have
             * been moved by drag & drop.
             */
            val destinationPublished =
                weekStateService
                    .isPublished(
                        companyId = companyId,
                        branchId =
                            input.branchId,
                        localDateTime =
                            input.startLocalDateTime,
                    )

            if (destinationPublished) {
                publicationStatus =
                    ShiftPublicationStatus.PUBLISHED

                publishNow =
                    true
            } else {
                publicationStatus =
                    ShiftPublicationStatus.DRAFT

                publishNow =
                    false
            }
        }

        val result =
            dbQuery {

                /*
                 * ------------------------------------------------
                 * Employee Schedule Conflict
                 * ------------------------------------------------
                 *
                 * Exclude this Shift so it does not
                 * conflict with itself.
                 */
                validateEmployeeScheduleConflictInTransaction(
                    companyId =
                        companyId,

                    employeeId =
                        input.employeeId,

                    locationId =
                        input.locationId,

                    startLocalDateTime =
                        input.startLocalDateTime,

                    endLocalDateTime =
                        input.endLocalDateTime,

                    excludeShiftId =
                        id,
                )

                /*
                 * Optimistic concurrency happens here.
                 *
                 * WHERE:
                 *
                 * id = ?
                 * company_id = ?
                 * version = expectedVersion
                 */
                val updated =
                    shiftRepository
                        .updateInTransaction(
                            companyId =
                                companyId,

                            id =
                                id,

                            expectedVersion =
                                request.version,

                            branchId =
                                input.branchId,

                            clientId =
                                input.clientId,

                            locationId =
                                input.locationId,

                            siteId =
                                input.siteId,

                            employeeId =
                                input.employeeId,

                            startLocalDateTime =
                                input.startLocalDateTime,

                            endLocalDateTime =
                                input.endLocalDateTime,

                            publicationStatus =
                                publicationStatus,

                            publishNow =
                                publishNow,

                            billableOt =
                                request.billableOt,

                            billableOnly =
                                request.billableOnly,

                            notes =
                                normalizeNotes(
                                    request.notes,
                                ),

                            updatedByEmployeeId =
                                updatedByEmployeeId,
                        )
                        ?: throwConcurrencyException()

                /*
                 * Replace breaks atomically.
                 */
                shiftBreakRepository
                    .deleteAllByShiftInTransaction(
                        shiftId =
                            id,
                    )

                val updatedBreaks =
                    input.breaks.map { breakInput ->

                        shiftBreakRepository
                            .createInTransaction(
                                shiftId =
                                    id,

                                breakTypeId =
                                    breakInput.breakTypeId,

                                startLocalDateTime =
                                    breakInput
                                        .startLocalDateTime,

                                endLocalDateTime =
                                    breakInput
                                        .endLocalDateTime,

                                durationMinutes =
                                    breakInput
                                        .durationMinutes,
                            )
                    }

                if (publishedChangeReason != null) {
                    publishedScheduleChangeRepository.recordInTransaction(
                        companyId = companyId,
                        before = current,
                        after = updated,
                        actorEmployeeId = updatedByEmployeeId,
                        reason = publishedChangeReason,
                    )
                }

                ShiftDetails(
                    shift =
                        updated,

                    breaks =
                        updatedBreaks,
                )
            }

        shiftHoursCalculationService
            .recalculatePayrollAndBilling(
                companyId = companyId,
                shiftId = result.shift.id,
                previousEmployeeId =
                    current.employeeId,
                currentEmployeeId =
                    result.shift.employeeId,
                previousScope =
                    previousCalculationScope,
            )

        return result
    }

    /*
     * ------------------------------------------------
     * Cancel
     * ------------------------------------------------
     */

    suspend fun cancel(
        companyId: UUID,
        id: UUID,
        updatedByEmployeeId: UUID,
        request: CancelShiftRequest,
    ): ShiftDetails {

        if (request.version < 0) {
            throw ValidationException(
                message =
                    "Invalid Shift version.",

                details =
                    mapOf(
                        "version" to
                                "invalid",
                    ),
            )
        }

        val current =
            shiftRepository
                .findById(
                    companyId = companyId,
                    id = id,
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
            current.lifecycleStatus ==
            ShiftLifecycleStatus.CANCELLED
        ) {
            throw ValidationException(
                message =
                    "Shift is already cancelled.",

                details =
                    mapOf(
                        "shiftId" to
                                "already_cancelled",
                    ),
            )
        }

        if (current.version != request.version) {
            throwConcurrencyException()
        }

        /*
         * ------------------------------------------------
         * Cancellation / timekeeping integrity guard
         * ------------------------------------------------
         *
         * ACTIVE and COMPLETED Shifts may be cancelled. Cancellation is a
         * calculation-affecting operation: recalculateCancellation() removes
         * the cancelled Shift from the hours geometry and recalculates the
         * affected periods as if the Shift had not existed.
         *
         * IN_PROGRESS is intentionally blocked because the Shift has started
         * but does not yet have a final timekeeping state. It must first be
         * resolved through Attendance before it can be cancelled.
         *
         * ------------------------------------------------
         * Protección de integridad de Cancellation / timekeeping
         * ------------------------------------------------
         *
         * Los Shifts ACTIVE y COMPLETED pueden cancelarse. La cancelación
         * afecta el cálculo: recalculateCancellation() retira el Shift
         * cancelado de la geometría de horas y recalcula los periodos
         * afectados como si el Shift no hubiera existido.
         *
         * IN_PROGRESS se bloquea intencionalmente porque el Shift ya inició,
         * pero todavía no tiene un estado final de timekeeping. Primero debe
         * resolverse mediante Attendance antes de poder cancelarse.
         */
        if (
            current.lifecycleStatus ==
            ShiftLifecycleStatus.IN_PROGRESS
        ) {
            throw ValidationException(
                message =
                    "An in-progress Shift cannot be cancelled. Complete or resolve Attendance first.",

                details =
                    mapOf(
                        "shiftId" to
                                "in_progress",
                    ),
            )
        }

        /*
         * Capture another Shift from the current Employee/week before this
         * Shift becomes CANCELLED. Cancelled Shifts are excluded from the hours
         * calculation query and therefore cannot be used as targets afterward.
         *
         * Captura otro Shift del Employee/semana actual antes de que este Shift
         * pase a CANCELLED. Los Shifts cancelados son excluidos del query de
         * cálculo y ya no pueden usarse como targets después.
         */
        val previousCalculationScope =
            shiftHoursCalculationService
                .capturePreviousScope(
                    companyId = companyId,
                    shiftId = current.id,
                    employeeId = current.employeeId,
                )

        val cancelled =
            dbQuery {
                shiftRepository
                    .cancelInTransaction(
                        companyId = companyId,
                        id = id,

                        expectedVersion =
                            request.version,

                        updatedByEmployeeId =
                            updatedByEmployeeId,
                    )
                    ?: throwConcurrencyException()
            }

        /*
         * Keep breaks for historical purposes.
         */
        val breaks =
            shiftBreakRepository
                .findAllByShift(
                    shiftId = id,
                )

        shiftHoursCalculationService
            .recalculateCancellation(
                companyId = companyId,
                cancelledShiftId = cancelled.id,
                previousScope = previousCalculationScope,
            )

        return ShiftDetails(
            shift = cancelled,
            breaks = breaks,
        )
    }

    /*
     * ------------------------------------------------
     * Input validation
     * ------------------------------------------------
     */

    private suspend fun parseAndValidateInput(
        companyId: UUID,

        branchIdValue: String,
        clientIdValue: String,
        locationIdValue: String,

        siteIdValue: String?,
        employeeIdValue: String?,

        startValue: String,
        endValue: String,

        breaks:
        List<CreateShiftBreakRequest>,
    ): ValidatedShiftInput {

        val branchId =
            parseUuid(
                value = branchIdValue,
                field = "branchId",
            )

        val clientId =
            parseUuid(
                value = clientIdValue,
                field = "clientId",
            )

        val locationId =
            parseUuid(
                value = locationIdValue,
                field = "locationId",
            )

        val siteId =
            parseOptionalUuid(
                value = siteIdValue,
                field = "siteId",
            )

        val employeeId =
            parseOptionalUuid(
                value = employeeIdValue,
                field = "employeeId",
            )

        val start =
            parseLocalDateTime(
                value = startValue,
                field =
                    "startLocalDateTime",
            )

        val end =
            parseLocalDateTime(
                value = endValue,
                field =
                    "endLocalDateTime",
            )

        if (!start.isBefore(end)) {
            throw ValidationException(
                message =
                    "Shift end time must be after start time.",

                details =
                    mapOf(
                        "endLocalDateTime" to
                                "must_be_after_start",
                    ),
            )
        }

        validateHierarchy(
            companyId = companyId,
            branchId = branchId,
            clientId = clientId,
            locationId = locationId,
            siteId = siteId,
            employeeId = employeeId,
        )

        val validatedBreaks =
            validateBreaks(
                companyId = companyId,
                shiftStart = start,
                shiftEnd = end,
                requests = breaks,
            )

        return ValidatedShiftInput(
            branchId = branchId,
            clientId = clientId,
            locationId = locationId,
            siteId = siteId,
            employeeId = employeeId,

            startLocalDateTime = start,
            endLocalDateTime = end,

            breaks = validatedBreaks,
        )
    }

    /*
     * ------------------------------------------------
     * Hierarchy validation
     * ------------------------------------------------
     */

    private suspend fun validateHierarchy(
        companyId: UUID,
        branchId: UUID,
        clientId: UUID,
        locationId: UUID,
        siteId: UUID?,
        employeeId: UUID?,
    ) {

        /*
         * Branch
         */
        branchRepository
            .findByIdAndCompany(
                id = branchId,
                companyId = companyId,
            )
            ?: throw ValidationException(
                message =
                    "Invalid branch.",

                details =
                    mapOf(
                        "branchId" to
                                "not_found",
                    ),
            )

        /*
         * Client
         */
        val client =
            clientRepository
                .findByIdAndCompany(
                    id = clientId,
                    companyId = companyId,
                )
                ?: throw ValidationException(
                    message =
                        "Invalid client.",

                    details =
                        mapOf(
                            "clientId" to
                                    "not_found",
                        ),
                )

        if (client.branchId != branchId) {
            throw ValidationException(
                message =
                    "Client does not belong to the selected branch.",

                details =
                    mapOf(
                        "clientId" to
                                "branch_mismatch",
                    ),
            )
        }

        /*
         * Location
         */
        val location =
            locationRepository
                .findByIdAndCompany(
                    id = locationId,
                    companyId = companyId,
                )
                ?: throw ValidationException(
                    message =
                        "Invalid location.",

                    details =
                        mapOf(
                            "locationId" to
                                    "not_found",
                        ),
                )

        if (location.clientId != clientId) {
            throw ValidationException(
                message =
                    "Location does not belong to the selected client.",

                details =
                    mapOf(
                        "locationId" to
                                "client_mismatch",
                    ),
            )
        }

        if (location.branchId != branchId) {
            throw ValidationException(
                message =
                    "Location does not belong to the selected branch.",

                details =
                    mapOf(
                        "locationId" to
                                "branch_mismatch",
                    ),
            )
        }

        /*
         * Site is optional.
         */
        if (siteId != null) {

            val site =
                siteRepository
                    .findByIdAndCompany(
                        id = siteId,
                        companyId = companyId,
                    )
                    ?: throw ValidationException(
                        message =
                            "Invalid site.",

                        details =
                            mapOf(
                                "siteId" to
                                        "not_found",
                            ),
                    )

            if (
                site.locationId !=
                locationId
            ) {
                throw ValidationException(
                    message =
                        "Site does not belong to the selected location.",

                    details =
                        mapOf(
                            "siteId" to
                                    "location_mismatch",
                        ),
                )
            }
        }

        /*
         * Employee is optional.
         *
         * null = Open Shift.
         */
        if (employeeId != null) {

            employeeRepository
                .findByIdAndCompany(
                    id = employeeId,
                    companyId = companyId,
                )
                ?: throw ValidationException(
                    message =
                        "Invalid employee.",

                    details =
                        mapOf(
                            "employeeId" to
                                    "not_found",
                        ),
                )
        }
    }

    /**
     * Applies the shared Eligibility Engine before Schedule assigns an Employee.
     * Open Shifts skip this check because they have no Employee yet.
     */
    private suspend fun validateEmployeeEligibility(
        companyId: UUID,
        employeeId: UUID?,
        locationId: UUID,
        siteId: UUID?,
        startLocalDateTime: LocalDateTime,
        endLocalDateTime: LocalDateTime,
        excludeShiftId: UUID?,
    ) {
        if (employeeId == null) return

        val result = employeeShiftEligibilityService.evaluate(
            companyId = companyId,
            employeeId = employeeId,
            locationId = locationId,
            siteId = siteId,
            startLocalDateTime = startLocalDateTime,
            endLocalDateTime = endLocalDateTime,
            excludeShiftId = excludeShiftId,
        )

        val blocking = result.reasons.filter { it.blocking }
        if (blocking.isNotEmpty()) {
            throw ValidationException(
                message = blocking.joinToString(" ") { it.message },
                details = blocking.associate { it.code to "ineligible" },
            )
        }
    }

    /*
     * ------------------------------------------------
     * Break validation
     * ------------------------------------------------
     */

    private suspend fun validateBreaks(
        companyId: UUID,

        shiftStart: LocalDateTime,
        shiftEnd: LocalDateTime,

        requests:
        List<CreateShiftBreakRequest>,
    ): List<ValidatedShiftBreak> {

        val result =
            mutableListOf<
                    ValidatedShiftBreak
                    >()

        requests.forEachIndexed {
                index,
                request ->

            val prefix =
                "breaks[$index]"

            val breakTypeId =
                parseUuid(
                    value =
                        request.breakTypeId,

                    field =
                        "$prefix.breakTypeId",
                )

            val breakType =
                breakTypeRepository
                    .findById(
                        companyId =
                            companyId,

                        id =
                            breakTypeId,
                    )
                    ?: throw ValidationException(
                        message =
                            "Invalid break type.",

                        details =
                            mapOf(
                                "$prefix.breakTypeId" to
                                        "not_found",
                            ),
                    )

            /*
             * Inactive Break Types cannot be
             * added to new/edited Shifts.
             *
             * Existing historical ShiftBreaks
             * remain valid.
             */
            if (
                breakType.status !=
                BreakTypeStatus.ACTIVE
            ) {
                throw ValidationException(
                    message =
                        "Inactive break types cannot be assigned.",

                    details =
                        mapOf(
                            "$prefix.breakTypeId" to
                                    "inactive",
                        ),
                )
            }

            if (
                request.durationMinutes <= 0
            ) {
                throw ValidationException(
                    message =
                        "Break duration must be greater than zero.",

                    details =
                        mapOf(
                            "$prefix.durationMinutes" to
                                    "must_be_positive",
                        ),
                )
            }

            val hasStart =
                !request
                    .startLocalDateTime
                    .isNullOrBlank()

            val hasEnd =
                !request
                    .endLocalDateTime
                    .isNullOrBlank()

            /*
             * Either both are provided or neither.
             */
            if (hasStart != hasEnd) {
                throw ValidationException(
                    message =
                        "Break start and end must both be provided.",

                    details =
                        mapOf(
                            prefix to
                                    "incomplete_datetime_range",
                        ),
                )
            }

            val breakStart =
                if (hasStart) {
                    parseLocalDateTime(
                        value =
                            request
                                .startLocalDateTime!!,

                        field =
                            "$prefix.startLocalDateTime",
                    )
                } else {
                    null
                }

            val breakEnd =
                if (hasEnd) {
                    parseLocalDateTime(
                        value =
                            request
                                .endLocalDateTime!!,

                        field =
                            "$prefix.endLocalDateTime",
                    )
                } else {
                    null
                }

            if (
                breakStart != null &&
                breakEnd != null
            ) {

                if (
                    !breakStart.isBefore(
                        breakEnd
                    )
                ) {
                    throw ValidationException(
                        message =
                            "Break end time must be after start time.",

                        details =
                            mapOf(
                                "$prefix.endLocalDateTime" to
                                        "must_be_after_start",
                            ),
                    )
                }

                /*
                 * Scheduled break must be fully
                 * contained by the Shift.
                 */
                if (
                    breakStart.isBefore(
                        shiftStart
                    ) ||
                    breakEnd.isAfter(
                        shiftEnd
                    )
                ) {
                    throw ValidationException(
                        message =
                            "Break must be inside the Shift.",

                        details =
                            mapOf(
                                prefix to
                                        "outside_shift",
                            ),
                    )
                }
            }

            result +=
                ValidatedShiftBreak(
                    breakTypeId =
                        breakTypeId,

                    startLocalDateTime =
                        breakStart,

                    endLocalDateTime =
                        breakEnd,

                    durationMinutes =
                        request
                            .durationMinutes,
                )
        }

        /*
         * Prevent scheduled Breaks from
         * overlapping each other.
         *
         * Duration-only breaks are ignored
         * because they have no position in time.
         */
        val scheduled =
            result
                .filter {
                    it.startLocalDateTime != null &&
                            it.endLocalDateTime != null
                }
                .sortedBy {
                    it.startLocalDateTime
                }

        for (
        index in
        1 until scheduled.size
        ) {
            val previous =
                scheduled[index - 1]

            val current =
                scheduled[index]

            if (
                current
                    .startLocalDateTime!!
                    .isBefore(
                        previous
                            .endLocalDateTime!!
                    )
            ) {
                throw ValidationException(
                    message =
                        "Scheduled breaks cannot overlap.",

                    details =
                        mapOf(
                            "breaks" to
                                    "overlapping",
                        ),
                )
            }
        }

        return result
    }



    /*
     * ------------------------------------------------
     * Parsing
     * ------------------------------------------------
     */

    private fun parseUuid(
        value: String,
        field: String,
    ): UUID =
        try {
            UUID.fromString(
                value.trim()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid $field.",

                details =
                    mapOf(
                        field to
                                "invalid_format",
                    ),
            )
        }

    private fun parseOptionalUuid(
        value: String?,
        field: String,
    ): UUID? {

        if (value.isNullOrBlank()) {
            return null
        }

        return parseUuid(
            value = value,
            field = field,
        )
    }

    private fun parseLocalDateTime(
        value: String,
        field: String,
    ): LocalDateTime =
        try {
            LocalDateTime.parse(
                value.trim()
            )
        } catch (
            _: DateTimeParseException
        ) {
            throw ValidationException(
                message =
                    "Invalid $field.",

                details =
                    mapOf(
                        field to
                                "invalid_datetime_format",
                    ),
            )
        }

    private fun normalizeNotes(
        value: String?,
    ): String? =
        value
            ?.trim()
            ?.takeIf {
                it.isNotEmpty()
            }

    /*
     * ------------------------------------------------
     * Concurrency
     * ------------------------------------------------
     */

    private fun throwConcurrencyException():
            Nothing =
        throw ValidationException(
            message =
                "The Shift was modified by another user. Refresh the Schedule and try again.",

            details =
                mapOf(
                    "version" to
                            "conflict",
                ),
        )
}

/*
 * ------------------------------------------------
 * Internal validated input
 * ------------------------------------------------
 */

private data class ValidatedShiftInput(
    val branchId: UUID,
    val clientId: UUID,
    val locationId: UUID,

    val siteId: UUID?,
    val employeeId: UUID?,

    val startLocalDateTime:
    LocalDateTime,

    val endLocalDateTime:
    LocalDateTime,

    val breaks:
    List<ValidatedShiftBreak>,
)

private data class ValidatedShiftBreak(
    val breakTypeId: UUID,

    val startLocalDateTime:
    LocalDateTime?,

    val endLocalDateTime:
    LocalDateTime?,

    val durationMinutes: Int,
)