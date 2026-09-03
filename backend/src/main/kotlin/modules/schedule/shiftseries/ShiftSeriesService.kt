package com.modules.schedule.shiftseries

import com.common.ValidationException
import com.database.dbQuery
import com.modules.branch.BranchRepository
import com.modules.client.ClientRepository
import com.modules.employee.EmployeeRepository
import com.modules.employeeavailability.EmployeeAvailabilityService
import com.modules.location.LocationRepository
import com.modules.schedule.breaktype.BreakTypeRepository
import com.modules.schedule.breaktype.BreakTypeStatus
import com.modules.schedule.shift.ShiftBreakRepository
import com.modules.schedule.shift.ShiftDetails
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftRepository
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import com.modules.schedule.shift.toResponse
import com.modules.schedule.week.ScheduleWeekStateService
import com.modules.site.SiteRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException
import java.util.UUID

class ShiftSeriesService(
    private val seriesRepository:
    ShiftSeriesRepository,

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

    private val availabilityService:
    EmployeeAvailabilityService,

    private val weekStateService:
    ScheduleWeekStateService,

    private val shiftHoursCalculationService:
    ShiftHoursCalculationService,
) {

    suspend fun get(
        companyId: UUID,
        seriesId: UUID,
    ): ShiftSeriesResponse {

        val series =
            seriesRepository
                .findById(
                    companyId =
                        companyId,

                    id =
                        seriesId,
                )
                ?: throw ValidationException(
                    message =
                        "Shift Series not found.",

                    details =
                        mapOf(
                            "shiftSeriesId" to
                                    "not_found",
                        ),
                )

        return series.toResponse()
    }

    suspend fun preview(
        companyId: UUID,
        request: CreateShiftSeriesRequest,
    ): ShiftSeriesPreviewResponse {

        val input =
            parseAndValidate(
                companyId = companyId,
                request = request,
            )

        val warnings =
            findWarnings(
                companyId = companyId,
                input = input,
            )

        return ShiftSeriesPreviewResponse(
            occurrenceCount =
                input.occurrences.size,

            warnings =
                warnings,
        )
    }

    suspend fun create(
        companyId: UUID,
        createdByEmployeeId: UUID,
        request: CreateShiftSeriesRequest,
    ): CreateShiftSeriesResult {

        val input =
            parseAndValidate(
                companyId = companyId,
                request = request,
            )

        val warnings =
            findWarnings(
                companyId = companyId,
                input = input,
            )

        if (
            warnings.isNotEmpty() &&
            !request.allowWarnings
        ) {
            throw ValidationException(
                message =
                    "Shift Series has occurrence warnings. Preview the series and confirm before creating it.",

                details =
                    mapOf(
                        "warnings" to
                                "confirmation_required",

                        "warningCount" to
                                warnings.size
                                    .toString(),
                    ),
            )
        }

        /*
         * Publication status is resolved before
         * opening the creation transaction because
         * ScheduleWeekStateService owns its DB
         * boundary.
         */
        val publicationStatuses =
            input.occurrences
                .associateWith {
                        occurrence ->

                    val published =
                        weekStateService
                            .isPublished(
                                companyId =
                                    companyId,

                                branchId =
                                    input.branchId,

                                localDateTime =
                                    occurrence.start,
                            )

                    if (published) {
                        ShiftPublicationStatus
                            .PUBLISHED
                    } else {
                        ShiftPublicationStatus
                            .DRAFT
                    }
                }

        val result = dbQuery {

            /*
             * Re-check schedule conflicts inside the
             * same transaction when warnings were
             * not explicitly accepted.
             */
            if (
                input.employeeId != null &&
                !request.allowWarnings
            ) {
                for (
                occurrence in
                input.occurrences
                ) {
                    val conflict =
                        shiftRepository
                            .findEmployeeOverlapInTransaction(
                                companyId =
                                    companyId,

                                employeeId =
                                    input.employeeId,

                                locationId =
                                    input.locationId,

                                startLocalDateTime =
                                    occurrence.start,

                                endLocalDateTime =
                                    occurrence.end,

                                excludeShiftId =
                                    null,
                            )

                    if (conflict != null) {
                        throw ValidationException(
                            message =
                                "Employee already has an overlapping shift.",

                            details =
                                mapOf(
                                    "employeeId" to
                                            "schedule_conflict",

                                    "conflictingShiftId" to
                                            conflict.id
                                                .toString(),
                                ),
                        )
                    }
                }
            }

            val series =
                seriesRepository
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

                        startDate =
                            input.startDate,

                        endDate =
                            input.endDate,

                        startTime =
                            input.startTime,

                        endTime =
                            input.endTime,

                        daysOfWeek =
                            input.daysOfWeek,

                        billableOt =
                            request.billableOt,

                        billableOnly =
                            request.billableOnly,

                        notes =
                            request.notes
                                ?.trim()
                                ?.takeIf {
                                    it.isNotEmpty()
                                },

                        createdByEmployeeId =
                            createdByEmployeeId,
                    )

            val shiftDetails =
                input.occurrences
                    .map {
                            occurrence ->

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

                                    shiftSeriesId =
                                        series.id,

                                    startLocalDateTime =
                                        occurrence.start,

                                    endLocalDateTime =
                                        occurrence.end,

                                    publicationStatus =
                                        publicationStatuses
                                            .getValue(
                                                occurrence,
                                            ),

                                    lifecycleStatus =
                                        ShiftLifecycleStatus
                                            .ACTIVE,

                                    billableOt =
                                        request.billableOt,

                                    billableOnly =
                                        request.billableOnly,

                                    notes =
                                        request.notes
                                            ?.trim()
                                            ?.takeIf {
                                                it.isNotEmpty()
                                            },

                                    createdByEmployeeId =
                                        createdByEmployeeId,
                                )

                        val breaks =
                            input.breaks.map {
                                    breakInput ->

                                val breakStart =
                                    resolveBreakStart(
                                        occurrence =
                                            occurrence,

                                        breakTime =
                                            breakInput
                                                .startTime,
                                    )

                                shiftBreakRepository
                                    .createInTransaction(
                                        shiftId =
                                            shift.id,

                                        breakTypeId =
                                            breakInput
                                                .breakTypeId,

                                        startLocalDateTime =
                                            breakStart,

                                        endLocalDateTime =
                                            breakStart
                                                .plusMinutes(
                                                    breakInput
                                                        .durationMinutes
                                                        .toLong(),
                                                ),

                                        durationMinutes =
                                            breakInput
                                                .durationMinutes,
                                    )
                            }

                        ShiftDetails(
                            shift = shift,
                            breaks = breaks,
                        )
                    }

            CreateShiftSeriesResult(
                series = series,
                shifts = shiftDetails,
                warnings = warnings,
            )
        }

        shiftHoursCalculationService
            .recalculateSeriesMutation(
                companyId = companyId,
                createdEmployeeIdsByShiftId =
                    result.shifts.associate { details ->
                        details.shift.id to
                                details.shift.employeeId
                    },
            )

        return result
    }


    suspend fun previewFuture(
        companyId: UUID,
        seriesId: UUID,
        request: UpdateFutureShiftSeriesRequest,
    ): ShiftSeriesPreviewResponse {

        val context =
            resolveFutureContext(
                companyId = companyId,
                seriesId = seriesId,
                request = request,
            )

        val input =
            parseAndValidate(
                companyId = companyId,
                request =
                    request.toCreateRequest(
                        startDate =
                            context.effectiveDate,
                    ),
            )

        val warnings =
            findWarnings(
                companyId = companyId,
                input = input,
                excludeShiftSeriesId =
                    seriesId,
            )

        return ShiftSeriesPreviewResponse(
            occurrenceCount =
                input.occurrences.size,

            warnings =
                warnings,
        )
    }

    suspend fun updateFuture(
        companyId: UUID,
        updatedByEmployeeId: UUID,
        seriesId: UUID,
        request: UpdateFutureShiftSeriesRequest,
    ): UpdateFutureShiftSeriesResult {

        val context =
            resolveFutureContext(
                companyId = companyId,
                seriesId = seriesId,
                request = request,
            )

        val createRequest =
            request.toCreateRequest(
                startDate =
                    context.effectiveDate,
            )

        val input =
            parseAndValidate(
                companyId = companyId,
                request = createRequest,
            )

        val warnings =
            findWarnings(
                companyId = companyId,
                input = input,
                excludeShiftSeriesId =
                    seriesId,
            )

        if (
            warnings.isNotEmpty() &&
            !request.allowWarnings
        ) {
            throw ValidationException(
                message =
                    "Updated Shift Series has occurrence warnings. Preview and confirm before applying changes.",

                details =
                    mapOf(
                        "warnings" to
                                "confirmation_required",

                        "warningCount" to
                                warnings.size
                                    .toString(),
                    ),
            )
        }

        val publicationStatuses =
            input.occurrences
                .associateWith {
                        occurrence ->

                    val published =
                        weekStateService
                            .isPublished(
                                companyId =
                                    companyId,

                                branchId =
                                    input.branchId,

                                localDateTime =
                                    occurrence.start,
                            )

                    if (published) {
                        ShiftPublicationStatus
                            .PUBLISHED
                    } else {
                        ShiftPublicationStatus
                            .DRAFT
                    }
                }

        /*
         * Capture the old Employee/week scopes BEFORE the future Shifts are
         * cancelled. Cancelled Shifts are intentionally excluded from the hours
         * calculation query and therefore cannot be used as targets afterward.
         *
         * Captura los scopes Employee/semana anteriores ANTES de cancelar los
         * Shifts futuros. Los Shifts cancelados se excluyen del query de cálculo
         * y ya no pueden usarse como targets después.
         */
        val shiftsBeforeMutation =
            shiftRepository.findActiveBySeriesFrom(
                companyId = companyId,
                shiftSeriesId = seriesId,
                from = context.effectiveDate.atStartOfDay(),
            )

        val previousScopes =
            shiftHoursCalculationService
                .capturePreviousScopes(
                    companyId = companyId,
                    employeeIdsByShiftId =
                        shiftsBeforeMutation.associate {
                                shift ->
                            shift.id to shift.employeeId
                        },
                )

        val result = dbQuery {

            val selectedShift =
                shiftRepository
                    .findByIdInTransaction(
                        companyId =
                            companyId,

                        id =
                            context.selectedShift.id,
                    )
                    ?: throw ValidationException(
                        message =
                            "Selected Shift not found.",

                        details =
                            mapOf(
                                "selectedShiftId" to
                                        "not_found",
                            ),
                    )

            if (
                selectedShift.version !=
                request.selectedShiftVersion
            ) {
                throw ValidationException(
                    message =
                        "Selected Shift was changed by another operation.",

                    details =
                        mapOf(
                            "selectedShiftVersion" to
                                    "stale_version",
                        ),
                )
            }

            if (
                selectedShift.shiftSeriesId !=
                seriesId
            ) {
                throw ValidationException(
                    message =
                        "Selected Shift does not belong to this Shift Series.",

                    details =
                        mapOf(
                            "selectedShiftId" to
                                    "series_mismatch",
                        ),
                )
            }

            val affectedShifts =
                shiftRepository
                    .findActiveBySeriesFromInTransaction(
                        companyId =
                            companyId,

                        shiftSeriesId =
                            seriesId,

                        from =
                            context.effectiveDate
                                .atStartOfDay(),
                    )

            if (
                affectedShifts.any {
                        shift ->
                    shift.employeeClockInUtc !=
                            null ||
                            shift.employeeClockOutUtc !=
                            null ||
                            shift.payrollClockInUtc !=
                            null ||
                            shift.payrollClockOutUtc !=
                            null ||
                            shift.billingClockInUtc !=
                            null ||
                            shift.billingClockOutUtc !=
                            null
                }
            ) {
                throw ValidationException(
                    message =
                        "This and future shifts cannot be replaced because at least one affected Shift already has timekeeping, payroll, or billing clocks.",

                    details =
                        mapOf(
                            "shiftSeriesId" to
                                    "affected_shift_has_clocks",
                        ),
                )
            }

            if (
                input.employeeId != null &&
                !request.allowWarnings
            ) {
                for (
                occurrence in
                input.occurrences
                ) {
                    val conflict =
                        shiftRepository
                            .findEmployeeOverlapExcludingSeriesInTransaction(
                                companyId =
                                    companyId,

                                employeeId =
                                    input.employeeId,

                                locationId =
                                    input.locationId,

                                startLocalDateTime =
                                    occurrence.start,

                                endLocalDateTime =
                                    occurrence.end,

                                excludeShiftSeriesId =
                                    seriesId,
                            )

                    if (conflict != null) {
                        throw ValidationException(
                            message =
                                "Employee already has an overlapping shift.",

                            details =
                                mapOf(
                                    "employeeId" to
                                            "schedule_conflict",

                                    "conflictingShiftId" to
                                            conflict.id
                                                .toString(),
                                ),
                        )
                    }
                }
            }

            val cancelled =
                affectedShifts.map {
                        shift ->

                    shiftRepository
                        .cancelInTransaction(
                            companyId =
                                companyId,

                            id =
                                shift.id,

                            expectedVersion =
                                shift.version,

                            updatedByEmployeeId =
                                updatedByEmployeeId,
                        )
                        ?: error(
                            "Failed to cancel future Shift while splitting Shift Series."
                        )
                }

            val previousSeries =
                seriesRepository
                    .closeBeforeInTransaction(
                        companyId =
                            companyId,

                        id =
                            seriesId,

                        splitDate =
                            context.effectiveDate,

                        updatedByEmployeeId =
                            updatedByEmployeeId,
                    )

            val newSeries =
                seriesRepository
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

                        startDate =
                            input.startDate,

                        endDate =
                            input.endDate,

                        startTime =
                            input.startTime,

                        endTime =
                            input.endTime,

                        daysOfWeek =
                            input.daysOfWeek,

                        billableOt =
                            request.billableOt,

                        billableOnly =
                            request.billableOnly,

                        notes =
                            request.notes
                                ?.trim()
                                ?.takeIf {
                                    it.isNotEmpty()
                                },

                        createdByEmployeeId =
                            updatedByEmployeeId,
                    )

            val created =
                input.occurrences
                    .map {
                            occurrence ->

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

                                    shiftSeriesId =
                                        newSeries.id,

                                    startLocalDateTime =
                                        occurrence.start,

                                    endLocalDateTime =
                                        occurrence.end,

                                    publicationStatus =
                                        publicationStatuses
                                            .getValue(
                                                occurrence,
                                            ),

                                    lifecycleStatus =
                                        ShiftLifecycleStatus
                                            .ACTIVE,

                                    billableOt =
                                        request.billableOt,

                                    billableOnly =
                                        request.billableOnly,

                                    notes =
                                        request.notes
                                            ?.trim()
                                            ?.takeIf {
                                                it.isNotEmpty()
                                            },

                                    createdByEmployeeId =
                                        updatedByEmployeeId,
                                )

                        val breaks =
                            input.breaks.map {
                                    breakInput ->

                                val breakStart =
                                    resolveBreakStart(
                                        occurrence =
                                            occurrence,

                                        breakTime =
                                            breakInput
                                                .startTime,
                                    )

                                shiftBreakRepository
                                    .createInTransaction(
                                        shiftId =
                                            shift.id,

                                        breakTypeId =
                                            breakInput
                                                .breakTypeId,

                                        startLocalDateTime =
                                            breakStart,

                                        endLocalDateTime =
                                            breakStart
                                                .plusMinutes(
                                                    breakInput
                                                        .durationMinutes
                                                        .toLong(),
                                                ),

                                        durationMinutes =
                                            breakInput
                                                .durationMinutes,
                                    )
                            }

                        ShiftDetails(
                            shift = shift,
                            breaks = breaks,
                        )
                    }

            UpdateFutureShiftSeriesResult(
                previousSeries =
                    previousSeries,

                newSeries =
                    newSeries,

                cancelledShifts =
                    cancelled,

                shifts =
                    created,

                warnings =
                    warnings,
            )
        }

        shiftHoursCalculationService
            .recalculateSeriesMutation(
                companyId = companyId,
                cancelledShiftIds =
                    result.cancelledShifts
                        .mapTo(linkedSetOf()) {
                            it.id
                        },
                createdEmployeeIdsByShiftId =
                    result.shifts.associate { details ->
                        details.shift.id to
                                details.shift.employeeId
                    },
                previousScopes = previousScopes,
            )

        return result
    }

    private suspend fun resolveFutureContext(
        companyId: UUID,
        seriesId: UUID,
        request: UpdateFutureShiftSeriesRequest,
    ): FutureContext {

        val series =
            seriesRepository
                .findById(
                    companyId =
                        companyId,

                    id =
                        seriesId,
                )
                ?: throw ValidationException(
                    message =
                        "Shift Series not found.",

                    details =
                        mapOf(
                            "shiftSeriesId" to
                                    "not_found",
                        ),
                )

        if (
            series.status !=
            ShiftSeriesStatus.ACTIVE
        ) {
            throw ValidationException(
                message =
                    "Only an active Shift Series can be edited.",

                details =
                    mapOf(
                        "shiftSeriesId" to
                                "not_active",
                    ),
            )
        }

        val selectedShiftId =
            request.selectedShiftId
                .toUuid(
                    "selectedShiftId",
                )

        val selectedShift =
            shiftRepository
                .findById(
                    companyId =
                        companyId,

                    id =
                        selectedShiftId,
                )
                ?: throw ValidationException(
                    message =
                        "Selected Shift not found.",

                    details =
                        mapOf(
                            "selectedShiftId" to
                                    "not_found",
                        ),
                )

        if (
            selectedShift.shiftSeriesId !=
            seriesId
        ) {
            throw ValidationException(
                message =
                    "Selected Shift does not belong to this Shift Series.",

                details =
                    mapOf(
                        "selectedShiftId" to
                                "series_mismatch",
                    ),
            )
        }

        if (
            selectedShift.lifecycleStatus !=
            ShiftLifecycleStatus.ACTIVE
        ) {
            throw ValidationException(
                message =
                    "Selected Shift is not active.",

                details =
                    mapOf(
                        "selectedShiftId" to
                                "not_active",
                    ),
            )
        }

        if (
            selectedShift.version !=
            request.selectedShiftVersion
        ) {
            throw ValidationException(
                message =
                    "Selected Shift was changed by another operation.",

                details =
                    mapOf(
                        "selectedShiftVersion" to
                                "stale_version",
                    ),
            )
        }

        return FutureContext(
            series =
                series,

            selectedShift =
                selectedShift,

            effectiveDate =
                selectedShift
                    .startLocalDateTime
                    .toLocalDate(),
        )
    }

    private suspend fun parseAndValidate(
        companyId: UUID,
        request: CreateShiftSeriesRequest,
    ): ValidatedInput {

        val branchId =
            request.branchId
                .toUuid(
                    "branchId",
                )

        val clientId =
            request.clientId
                .toUuid(
                    "clientId",
                )

        val locationId =
            request.locationId
                .toUuid(
                    "locationId",
                )

        val siteId =
            request.siteId
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.toUuid(
                    "siteId",
                )

        val employeeId =
            request.employeeId
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.toUuid(
                    "employeeId",
                )

        val startDate =
            request.startDate
                .toLocalDate(
                    "startDate",
                )

        val endDate =
            request.endDate
                .toLocalDate(
                    "endDate",
                )

        if (
            endDate.isBefore(
                startDate,
            )
        ) {
            invalid(
                field = "endDate",
                code = "must_be_on_or_after_start_date",
            )
        }

        /*
         * Guard against accidentally creating an
         * unbounded amount of schedule data.
         */
        if (
            endDate.isAfter(
                startDate.plusYears(
                    1,
                )
            )
        ) {
            invalid(
                field = "endDate",
                code = "maximum_series_length_is_one_year",
            )
        }

        val startTime =
            request.startTime
                .toLocalTime(
                    "startTime",
                )

        val endTime =
            request.endTime
                .toLocalTime(
                    "endTime",
                )

        val daysOfWeek =
            request.daysOfWeek
                .map {
                        value ->
                    try {
                        DayOfWeek.valueOf(
                            value.trim()
                                .uppercase(),
                        )
                    } catch (
                        _: IllegalArgumentException
                    ) {
                        invalid(
                            field =
                                "daysOfWeek",

                            code =
                                "invalid_day_of_week",
                        )
                    }
                }
                .toSet()

        if (
            daysOfWeek.isEmpty()
        ) {
            invalid(
                field = "daysOfWeek",
                code = "required",
            )
        }

        requireExists(
            branchRepository
                .findByIdAndCompany(
                    id = branchId,
                    companyId = companyId,
                ) != null,
            "branchId",
        )

        requireExists(
            clientRepository
                .findByIdAndCompany(
                    id = clientId,
                    companyId = companyId,
                ) != null,
            "clientId",
        )

        requireExists(
            locationRepository
                .findByIdAndCompany(
                    id = locationId,
                    companyId = companyId,
                ) != null,
            "locationId",
        )

        if (siteId != null) {
            requireExists(
                siteRepository
                    .findByIdAndCompany(
                        id = siteId,
                        companyId = companyId,
                    ) != null,
                "siteId",
            )
        }

        if (employeeId != null) {
            requireExists(
                employeeRepository
                    .findByIdAndCompany(
                        id = employeeId,
                        companyId = companyId,
                    ) != null,
                "employeeId",
            )
        }

        val parsedBreaks =
            request.breaks
                .map {
                        breakRequest ->

                    if (
                        breakRequest
                            .durationMinutes <=
                        0
                    ) {
                        invalid(
                            field = "breaks",
                            code = "duration_must_be_greater_than_zero",
                        )
                    }

                    val breakTypeId =
                        breakRequest
                            .breakTypeId
                            .toUuid(
                                "breakTypeId",
                            )

                    val breakType =
                        breakTypeRepository
                            .findById(
                                companyId =
                                    companyId,

                                id =
                                    breakTypeId,
                            )

                    if (
                        breakType == null ||
                        breakType.status !=
                        BreakTypeStatus.ACTIVE
                    ) {
                        invalid(
                            field =
                                "breakTypeId",

                            code =
                                "not_found_or_inactive",
                        )
                    }

                    ValidatedBreak(
                        breakTypeId =
                            breakTypeId,

                        startTime =
                            breakRequest
                                .startTime
                                .toLocalTime(
                                    "breakStartTime",
                                ),

                        durationMinutes =
                            breakRequest
                                .durationMinutes,
                    )
                }

        val occurrences =
            buildOccurrences(
                startDate = startDate,
                endDate = endDate,
                startTime = startTime,
                endTime = endTime,
                daysOfWeek = daysOfWeek,
            )

        if (
            occurrences.isEmpty()
        ) {
            invalid(
                field = "daysOfWeek",
                code = "no_occurrences_in_date_range",
            )
        }

        for (
        occurrence in occurrences
        ) {
            for (
            breakInput in parsedBreaks
            ) {
                val breakStart =
                    resolveBreakStart(
                        occurrence =
                            occurrence,

                        breakTime =
                            breakInput
                                .startTime,
                    )

                val breakEnd =
                    breakStart
                        .plusMinutes(
                            breakInput
                                .durationMinutes
                                .toLong(),
                        )

                if (
                    breakStart.isBefore(
                        occurrence.start,
                    ) ||
                    breakEnd.isAfter(
                        occurrence.end,
                    )
                ) {
                    invalid(
                        field = "breaks",
                        code = "break_must_be_inside_shift",
                    )
                }
            }
        }

        return ValidatedInput(
            branchId = branchId,
            clientId = clientId,
            locationId = locationId,
            siteId = siteId,
            employeeId = employeeId,
            startDate = startDate,
            endDate = endDate,
            startTime = startTime,
            endTime = endTime,
            daysOfWeek = daysOfWeek,
            breaks = parsedBreaks,
            occurrences = occurrences,
        )
    }

    private suspend fun findWarnings(
        companyId: UUID,
        input: ValidatedInput,
        excludeShiftSeriesId: UUID? = null,
    ): List<
            ShiftSeriesOccurrenceWarningResponse
            > {

        val employeeId =
            input.employeeId
                ?: return emptyList()

        return input.occurrences
            .mapNotNull {
                    occurrence ->

                val available =
                    availabilityService
                        .isAvailable(
                            companyId =
                                companyId,

                            employeeId =
                                employeeId,

                            startLocalDateTime =
                                occurrence.start,

                            endLocalDateTime =
                                occurrence.end,
                        )

                val conflict =
                    if (
                        excludeShiftSeriesId !=
                        null
                    ) {
                        shiftRepository
                            .findEmployeeOverlapExcludingSeries(
                                companyId =
                                    companyId,

                                employeeId =
                                    employeeId,

                                locationId =
                                    input.locationId,

                                startLocalDateTime =
                                    occurrence.start,

                                endLocalDateTime =
                                    occurrence.end,

                                excludeShiftSeriesId =
                                    excludeShiftSeriesId,
                            )
                    } else {
                        shiftRepository
                            .findEmployeeOverlap(
                                companyId =
                                    companyId,

                                employeeId =
                                    employeeId,

                                locationId =
                                    input.locationId,

                                startLocalDateTime =
                                    occurrence.start,

                                endLocalDateTime =
                                    occurrence.end,

                                excludeShiftId =
                                    null,
                            )
                    }

                if (
                    available &&
                    conflict == null
                ) {
                    null
                } else {
                    ShiftSeriesOccurrenceWarningResponse(
                        date =
                            occurrence.date
                                .toString(),

                        startLocalDateTime =
                            occurrence.start
                                .toString(),

                        endLocalDateTime =
                            occurrence.end
                                .toString(),

                        unavailable =
                            !available,

                        scheduleConflict =
                            conflict != null,

                        conflictingShiftId =
                            conflict?.id
                                ?.toString(),
                    )
                }
            }
    }

    private fun buildOccurrences(
        startDate: LocalDate,
        endDate: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        daysOfWeek: Set<DayOfWeek>,
    ): List<Occurrence> {

        val result =
            mutableListOf<
                    Occurrence
                    >()

        var date =
            startDate

        while (
            !date.isAfter(
                endDate,
            )
        ) {
            if (
                date.dayOfWeek in
                daysOfWeek
            ) {
                val start =
                    LocalDateTime.of(
                        date,
                        startTime,
                    )

                var end =
                    LocalDateTime.of(
                        date,
                        endTime,
                    )

                /*
                 * Equal or earlier end time means
                 * an overnight Shift, matching the
                 * existing single-Shift behavior.
                 */
                if (
                    !end.isAfter(
                        start,
                    )
                ) {
                    end =
                        end.plusDays(
                            1,
                        )
                }

                result +=
                    Occurrence(
                        date = date,
                        start = start,
                        end = end,
                    )
            }

            date =
                date.plusDays(
                    1,
                )
        }

        return result
    }

    private fun resolveBreakStart(
        occurrence: Occurrence,
        breakTime: LocalTime,
    ): LocalDateTime {

        var result =
            LocalDateTime.of(
                occurrence.date,
                breakTime,
            )

        /*
         * For overnight Shifts, a break whose clock
         * time is before Shift start belongs to the
         * following calendar day.
         */
        if (
            result.isBefore(
                occurrence.start,
            ) &&
            occurrence.end
                .toLocalDate() !=
            occurrence.start
                .toLocalDate()
        ) {
            result =
                result.plusDays(
                    1,
                )
        }

        return result
    }

    private fun String.toUuid(
        field: String,
    ): UUID =
        try {
            UUID.fromString(
                this,
            )
        } catch (
            _: IllegalArgumentException
        ) {
            invalid(
                field = field,
                code = "invalid_uuid",
            )
        }

    private fun String.toLocalDate(
        field: String,
    ): LocalDate =
        try {
            LocalDate.parse(
                this,
            )
        } catch (
            _: DateTimeParseException
        ) {
            invalid(
                field = field,
                code = "invalid_date",
            )
        }

    private fun String.toLocalTime(
        field: String,
    ): LocalTime =
        try {
            LocalTime.parse(
                this,
            )
        } catch (
            _: DateTimeParseException
        ) {
            invalid(
                field = field,
                code = "invalid_time",
            )
        }

    private fun requireExists(
        exists: Boolean,
        field: String,
    ) {
        if (!exists) {
            invalid(
                field = field,
                code = "not_found",
            )
        }
    }

    private fun invalid(
        field: String,
        code: String,
    ): Nothing =
        throw ValidationException(
            message =
                "Invalid Shift Series.",

            details =
                mapOf(
                    field to code,
                ),
        )


    private fun UpdateFutureShiftSeriesRequest
            .toCreateRequest(
        startDate: LocalDate,
    ) =
        CreateShiftSeriesRequest(
            branchId =
                branchId,

            clientId =
                clientId,

            locationId =
                locationId,

            siteId =
                siteId,

            employeeId =
                employeeId,

            startDate =
                startDate.toString(),

            endDate =
                endDate,

            startTime =
                startTime,

            endTime =
                endTime,

            daysOfWeek =
                daysOfWeek,

            billableOt =
                billableOt,

            billableOnly =
                billableOnly,

            notes =
                notes,

            breaks =
                breaks,

            allowWarnings =
                allowWarnings,
        )

    private data class FutureContext(
        val series:
        ShiftSeries,

        val selectedShift:
        com.modules.schedule.shift.Shift,

        val effectiveDate:
        LocalDate,
    )

    private data class ValidatedInput(
        val branchId: UUID,
        val clientId: UUID,
        val locationId: UUID,
        val siteId: UUID?,
        val employeeId: UUID?,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val startTime: LocalTime,
        val endTime: LocalTime,
        val daysOfWeek: Set<DayOfWeek>,
        val breaks: List<ValidatedBreak>,
        val occurrences: List<Occurrence>,
    )

    private data class ValidatedBreak(
        val breakTypeId: UUID,
        val startTime: LocalTime,
        val durationMinutes: Int,
    )

    private data class Occurrence(
        val date: LocalDate,
        val start: LocalDateTime,
        val end: LocalDateTime,
    )
}

data class CreateShiftSeriesResult(
    val series: ShiftSeries,
    val shifts: List<ShiftDetails>,
    val warnings:
    List<ShiftSeriesOccurrenceWarningResponse>,
)

fun CreateShiftSeriesResult.toResponse() =
    CreateShiftSeriesResponse(
        series =
            series.toResponse(),

        occurrenceCount =
            shifts.size,

        shifts =
            shifts.map {
                it.toResponse()
            },

        warnings =
            warnings,
    )


data class UpdateFutureShiftSeriesResult(
    val previousSeries: ShiftSeries,
    val newSeries: ShiftSeries,

    val cancelledShifts:
    List<com.modules.schedule.shift.Shift>,

    val shifts:
    List<ShiftDetails>,

    val warnings:
    List<ShiftSeriesOccurrenceWarningResponse>,
)

fun UpdateFutureShiftSeriesResult.toResponse() =
    UpdateFutureShiftSeriesResponse(
        previousSeries =
            previousSeries.toResponse(),

        newSeries =
            newSeries.toResponse(),

        cancelledShiftIds =
            cancelledShifts.map {
                it.id.toString()
            },

        shifts =
            shifts.map {
                it.toResponse()
            },

        warnings =
            warnings,
    )
