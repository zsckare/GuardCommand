package com.modules.payroll.timekeeping

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Timekeeping review and correction service.
 *
 * Attendance timestamps are never changed here. Payroll and Billing remain
 * separate financial layers with independent corrections and audit trails.
 */
class TimekeepingService(
    private val repository:
    TimekeepingRepository,

    private val shiftHoursCalculationService:
    ShiftHoursCalculationService,

    private val workflowRepository:
    TimekeepingWorkflowRepository? = null,
) {

    suspend fun findForPeriod(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        from: LocalDate,
        to: LocalDate,
        branchId: UUID? = null,
    ): TimekeepingResponse {
        require(!to.isBefore(from)) {
            "'to' cannot be before 'from'."
        }

        val records =
            repository.findForPeriod(
                companyId = companyId,
                accessibleBranchIds =
                    accessibleBranchIds,
                from =
                    from.atStartOfDay(),
                toExclusive =
                    to.plusDays(1)
                        .atStartOfDay(),
                branchId = branchId,
            )

        val rows =
            records.map(
                ::mapRow,
            )

        return TimekeepingResponse(
            from = from.toString(),
            to = to.toString(),
            branchId =
                branchId?.toString(),
            generatedAtUtc =
                Instant.now()
                    .toString(),
            summary =
                buildSummary(rows),
            shifts = rows,
        )
    }

    suspend fun correctPayrollTime(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        shiftId: UUID,
        performedByEmployeeId: UUID,
        request: CorrectPayrollTimeRequest,
    ): PayrollTimeCorrectionResponse {
        val shift =
            findCorrectableShift(
                companyId =
                    companyId,
                accessibleBranchIds =
                    accessibleBranchIds,
                shiftId =
                    shiftId,
            )

        if (
            request.expectedVersion !=
            shift.version
        ) {
            throw versionConflict()
        }

        val clockIn =
            parseInstant(
                request.payrollClockInUtc,
                "payrollClockInUtc",
            )

        val clockOut =
            parseInstant(
                request.payrollClockOutUtc,
                "payrollClockOutUtc",
            )

        validateClockRange(
            clockIn = clockIn,
            clockOut = clockOut,
        )

        val reason =
            validateReason(
                request.reason,
            )

        ensureTimelineIsNotProcessed(
            shiftId = shiftId,
            timeline = ShiftHoursCalculationTimeline.PAYROLL,
        )

        if (workflowRepository?.isShiftLocked(companyId, shiftId) == true) {
            throw ConflictException(
                code = "TIMEKEEPING_PERIOD_LOCKED",
                message = "This Timesheet belongs to a locked Timekeeping period.",
            )
        }

        if (
            shift.payrollClockInUtc == clockIn &&
            shift.payrollClockOutUtc == clockOut
        ) {
            throw ValidationException(
                message =
                    "Payroll time is unchanged.",
            )
        }

        val correction =
            repository
                .correctPayrollTime(
                    companyId = companyId,
                    shiftId = shiftId,
                    expectedVersion =
                        request.expectedVersion,
                    employeeId =
                        requireNotNull(
                            shift.employeeId,
                        ),
                    performedByEmployeeId =
                        performedByEmployeeId,
                    newClockInUtc = clockIn,
                    newClockOutUtc = clockOut,
                    reason = reason,
                )
                ?: throw versionConflict()

        shiftHoursCalculationService
            .calculateTargetShift(
                companyId = companyId,
                shiftId = shiftId,
                currentEmployeeId =
                    shift.employeeId,
                timeline =
                    ShiftHoursCalculationTimeline.PAYROLL,
            )

        return correction
    }

    suspend fun correctBillingTime(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        shiftId: UUID,
        performedByEmployeeId: UUID,
        request: CorrectBillingTimeRequest,
    ): BillingTimeCorrectionResponse {
        val shift =
            findCorrectableShift(
                companyId =
                    companyId,
                accessibleBranchIds =
                    accessibleBranchIds,
                shiftId =
                    shiftId,
            )

        if (
            request.expectedVersion !=
            shift.version
        ) {
            throw versionConflict()
        }

        val clockIn =
            parseInstant(
                request.billingClockInUtc,
                "billingClockInUtc",
            )

        val clockOut =
            parseInstant(
                request.billingClockOutUtc,
                "billingClockOutUtc",
            )

        validateClockRange(
            clockIn = clockIn,
            clockOut = clockOut,
        )

        val reason =
            validateReason(
                request.reason,
            )

        ensureTimelineIsNotProcessed(
            shiftId = shiftId,
            timeline = ShiftHoursCalculationTimeline.BILLING,
        )

        if (
            shift.billingClockInUtc == clockIn &&
            shift.billingClockOutUtc == clockOut
        ) {
            throw ValidationException(
                message =
                    "Billing time is unchanged.",
            )
        }

        val correction =
            repository
                .correctBillingTime(
                    companyId = companyId,
                    shiftId = shiftId,
                    expectedVersion =
                        request.expectedVersion,
                    employeeId =
                        requireNotNull(
                            shift.employeeId,
                        ),
                    performedByEmployeeId =
                        performedByEmployeeId,
                    newClockInUtc = clockIn,
                    newClockOutUtc = clockOut,
                    reason = reason,
                )
                ?: throw versionConflict()

        shiftHoursCalculationService
            .calculateTargetShift(
                companyId = companyId,
                shiftId = shiftId,
                currentEmployeeId =
                    shift.employeeId,
                timeline =
                    ShiftHoursCalculationTimeline.BILLING,
            )

        return correction
    }

    /**
     * Corrections are only allowed after Attendance is complete.
     *
     * This prevents a later Clock Out from overwriting Payroll values and keeps
     * financial correction workflows tied to a finished attendance record.
     */
    private suspend fun findCorrectableShift(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        shiftId: UUID,
    ): TimekeepingCorrectionShift {
        val shift =
            repository
                .findCorrectionShift(
                    companyId = companyId,
                    shiftId = shiftId,
                )
                ?: throw NotFoundException(
                    code =
                        "TIMEKEEPING_SHIFT_NOT_FOUND",
                    message =
                        "The requested Shift does not exist.",
                )

        if (
            shift.branchId !in
            accessibleBranchIds
        ) {
            /*
             * Return Not Found instead of exposing the existence of a Shift
             * outside the authenticated employee's Branch Scope.
             */
            throw NotFoundException(
                code =
                    "TIMEKEEPING_SHIFT_NOT_FOUND",
                message =
                    "The requested Shift does not exist.",
            )
        }

        if (
            shift.publicationStatus !=
            "PUBLISHED" ||
            shift.lifecycleStatus ==
            "CANCELLED"
        ) {
            throw ConflictException(
                code =
                    "TIMEKEEPING_CORRECTION_NOT_AVAILABLE",
                message =
                    "Only published, non-cancelled Shifts can be corrected.",
            )
        }

        if (shift.employeeId == null) {
            throw ConflictException(
                code =
                    "TIMEKEEPING_SHIFT_UNASSIGNED",
                message =
                    "The Shift must be assigned before time can be corrected.",
            )
        }

        if (
            shift.actualClockInUtc == null ||
            shift.actualClockOutUtc == null
        ) {
            throw ConflictException(
                code =
                    "TIMEKEEPING_ATTENDANCE_INCOMPLETE",
                message =
                    "Attendance must be complete before Payroll or Billing time can be corrected.",
            )
        }

        return shift
    }

    /**
     * Financial corrections cannot change a timeline that already contains
     * processed/frozen calculation periods. The check happens before the Shift
     * clocks and correction audit are written.
     *
     * Las correcciones financieras no pueden modificar un timeline que ya
     * contiene períodos procesados/congelados. La validación ocurre antes de
     * guardar los clocks del Shift y su auditoría de corrección.
     */
    private suspend fun ensureTimelineIsNotProcessed(
        shiftId: UUID,
        timeline: ShiftHoursCalculationTimeline,
    ) {
        if (
            repository.hasProcessedHours(
                shiftId = shiftId,
                timeline = timeline,
            )
        ) {
            throw ConflictException(
                code = "TIMEKEEPING_PERIOD_ALREADY_PROCESSED",
                message =
                    "Processed ${timeline.name.lowercase()} hours are immutable and cannot be corrected.",
            )
        }
    }

    private fun mapRow(
        record: TimekeepingShiftRecord,
    ): TimekeepingShiftRow {
        val scheduledMinutes =
            Duration.between(
                record
                    .scheduledStartLocalDateTime,
                record
                    .scheduledEndLocalDateTime,
            ).toMinutes()

        val actualMinutes =
            durationMinutes(
                record.actualClockInUtc,
                record.actualClockOutUtc,
            )

        val payrollMinutes =
            durationMinutes(
                record.payrollClockInUtc,
                record.payrollClockOutUtc,
            )

        val payrollClockInAdjustment =
            differenceMinutes(
                record.actualClockInUtc,
                record.payrollClockInUtc,
            )

        val payrollClockOutAdjustment =
            differenceMinutes(
                record.actualClockOutUtc,
                record.payrollClockOutUtc,
            )

        val billingMinutes =
            durationMinutes(
                record.billingClockInUtc,
                record.billingClockOutUtc,
            )

        val billingClockInAdjustment =
            differenceMinutes(
                record.actualClockInUtc,
                record.billingClockInUtc,
            )

        val billingClockOutAdjustment =
            differenceMinutes(
                record.actualClockOutUtc,
                record.billingClockOutUtc,
            )

        val reviewStatus =
            determinePayrollStatus(
                record = record,
                clockInAdjustmentMinutes =
                    payrollClockInAdjustment,
                clockOutAdjustmentMinutes =
                    payrollClockOutAdjustment,
            )

        val billingStatus =
            determineBillingStatus(
                record = record,
                clockInAdjustmentMinutes =
                    billingClockInAdjustment,
                clockOutAdjustmentMinutes =
                    billingClockOutAdjustment,
            )

        val exceptions =
            buildExceptions(
                record = record,
                scheduledMinutes = scheduledMinutes,
                actualMinutes = actualMinutes,
                payrollMinutes = payrollMinutes,
                billingMinutes = billingMinutes,
                payrollVsActualMinutes =
                    differenceDuration(
                        actualMinutes,
                        payrollMinutes,
                    ),
                billingVsActualMinutes =
                    differenceDuration(
                        actualMinutes,
                        billingMinutes,
                    ),
            )

        return TimekeepingShiftRow(
            shiftId =
                record.shiftId.toString(),
            version =
                record.version,
            branchId =
                record.branchId.toString(),

            employeeId =
                record.employeeId.toString(),
            employeeNumber =
                record.employeeNumber,
            employeeName =
                record.employeeName,

            clientId =
                record.clientId.toString(),
            clientName =
                record.clientName,

            locationId =
                record.locationId.toString(),
            locationName =
                record.locationName,
            locationTimeZone =
                record.locationTimeZone,

            scheduledStartLocalDateTime =
                record
                    .scheduledStartLocalDateTime
                    .toString(),
            scheduledEndLocalDateTime =
                record
                    .scheduledEndLocalDateTime
                    .toString(),
            scheduledMinutes =
                scheduledMinutes,

            actualClockInUtc =
                record.actualClockInUtc
                    ?.toString(),
            actualClockOutUtc =
                record.actualClockOutUtc
                    ?.toString(),
            actualMinutes =
                actualMinutes,

            payrollClockInUtc =
                record.payrollClockInUtc
                    ?.toString(),
            payrollClockOutUtc =
                record.payrollClockOutUtc
                    ?.toString(),
            payrollMinutes =
                payrollMinutes,

            clockInAdjustmentMinutes =
                payrollClockInAdjustment,
            clockOutAdjustmentMinutes =
                payrollClockOutAdjustment,
            payrollVsActualMinutes =
                differenceDuration(
                    actualMinutes,
                    payrollMinutes,
                ),

            billingClockInUtc =
                record.billingClockInUtc
                    ?.toString(),
            billingClockOutUtc =
                record.billingClockOutUtc
                    ?.toString(),
            billingMinutes =
                billingMinutes,

            billingClockInAdjustmentMinutes =
                billingClockInAdjustment,
            billingClockOutAdjustmentMinutes =
                billingClockOutAdjustment,
            billingVsActualMinutes =
                differenceDuration(
                    actualMinutes,
                    billingMinutes,
                ),

            reviewStatus =
                reviewStatus,
            billingStatus =
                billingStatus,
            exceptions =
                exceptions,
        )
    }

    private fun buildExceptions(
        record: TimekeepingShiftRecord,
        scheduledMinutes: Long,
        actualMinutes: Long?,
        payrollMinutes: Long?,
        billingMinutes: Long?,
        payrollVsActualMinutes: Long?,
        billingVsActualMinutes: Long?,
    ): List<TimekeepingException> =
        buildList {
            if (record.actualClockInUtc == null) {
                add(
                    TimekeepingException(
                        code = "MISSING_CLOCK_IN",
                        label = "Missing Clock In",
                        severity = "CRITICAL",
                        blocksPayroll = true,
                        blocksBilling = true,
                    ),
                )
            } else if (record.actualClockOutUtc == null) {
                add(
                    TimekeepingException(
                        code = "MISSING_CLOCK_OUT",
                        label = "Missing Clock Out",
                        severity = "CRITICAL",
                        blocksPayroll = true,
                        blocksBilling = true,
                    ),
                )
            }

            if (
                record.actualClockInUtc != null &&
                record.actualClockOutUtc != null &&
                (record.payrollClockInUtc == null ||
                        record.payrollClockOutUtc == null)
            ) {
                add(
                    TimekeepingException(
                        code = "PAYROLL_TIME_PENDING",
                        label = "Payroll Time Pending",
                        severity = "WARNING",
                        blocksPayroll = true,
                        blocksBilling = false,
                    ),
                )
            }

            if (
                record.actualClockInUtc != null &&
                record.actualClockOutUtc != null &&
                (record.billingClockInUtc == null ||
                        record.billingClockOutUtc == null)
            ) {
                add(
                    TimekeepingException(
                        code = "BILLING_TIME_PENDING",
                        label = "Billing Time Pending",
                        severity = "WARNING",
                        blocksPayroll = false,
                        blocksBilling = true,
                    ),
                )
            }

            if (
                actualMinutes != null &&
                actualMinutes > 16L * 60L
            ) {
                add(
                    TimekeepingException(
                        code = "UNUSUALLY_LONG_SHIFT",
                        label = "Unusually Long Shift",
                        severity = "WARNING",
                        blocksPayroll = false,
                        blocksBilling = false,
                    ),
                )
            }

            if (
                actualMinutes != null &&
                scheduledMinutes > 0 &&
                kotlin.math.abs(
                    actualMinutes -
                            scheduledMinutes,
                ) >= 120L
            ) {
                add(
                    TimekeepingException(
                        code = "LARGE_SCHEDULE_VARIANCE",
                        label = "Large Schedule Variance",
                        severity = "INFO",
                        blocksPayroll = false,
                        blocksBilling = false,
                    ),
                )
            }

            if (
                payrollMinutes != null &&
                payrollVsActualMinutes != null &&
                kotlin.math.abs(
                    payrollVsActualMinutes,
                ) >= 30L
            ) {
                add(
                    TimekeepingException(
                        code = "LARGE_PAYROLL_ADJUSTMENT",
                        label = "Large Payroll Adjustment",
                        severity = "WARNING",
                        blocksPayroll = false,
                        blocksBilling = false,
                    ),
                )
            }

            if (
                billingMinutes != null &&
                billingVsActualMinutes != null &&
                kotlin.math.abs(
                    billingVsActualMinutes,
                ) >= 30L
            ) {
                add(
                    TimekeepingException(
                        code = "LARGE_BILLING_ADJUSTMENT",
                        label = "Large Billing Adjustment",
                        severity = "WARNING",
                        blocksPayroll = false,
                        blocksBilling = false,
                    ),
                )
            }
        }

    private fun determinePayrollStatus(
        record: TimekeepingShiftRecord,
        clockInAdjustmentMinutes: Long?,
        clockOutAdjustmentMinutes: Long?,
    ): TimekeepingReviewStatus {
        if (
            record.actualClockInUtc == null ||
            record.actualClockOutUtc == null
        ) {
            return TimekeepingReviewStatus
                .MISSING_ATTENDANCE
        }

        if (
            record.payrollClockInUtc == null ||
            record.payrollClockOutUtc == null
        ) {
            return TimekeepingReviewStatus
                .PAYROLL_PENDING
        }

        if (
            clockInAdjustmentMinutes != 0L ||
            clockOutAdjustmentMinutes != 0L
        ) {
            return TimekeepingReviewStatus
                .ADJUSTED
        }

        return TimekeepingReviewStatus.READY
    }

    private fun determineBillingStatus(
        record: TimekeepingShiftRecord,
        clockInAdjustmentMinutes: Long?,
        clockOutAdjustmentMinutes: Long?,
    ): TimekeepingBillingStatus {
        if (
            record.billingClockInUtc == null ||
            record.billingClockOutUtc == null
        ) {
            return TimekeepingBillingStatus.PENDING
        }

        if (
            clockInAdjustmentMinutes != 0L ||
            clockOutAdjustmentMinutes != 0L
        ) {
            return TimekeepingBillingStatus.ADJUSTED
        }

        return TimekeepingBillingStatus.READY
    }

    private fun buildSummary(
        rows: List<TimekeepingShiftRow>,
    ): TimekeepingSummary =
        TimekeepingSummary(
            shifts =
                rows.size,
            scheduledMinutes =
                rows.sumOf {
                    it.scheduledMinutes
                },
            actualMinutes =
                rows.sumOf {
                    it.actualMinutes ?: 0L
                },
            payrollMinutes =
                rows.sumOf {
                    it.payrollMinutes ?: 0L
                },
            billingMinutes =
                rows.sumOf {
                    it.billingMinutes ?: 0L
                },

            missingAttendance =
                rows.count {
                    it.reviewStatus ==
                            TimekeepingReviewStatus
                                .MISSING_ATTENDANCE
                },
            payrollPending =
                rows.count {
                    it.reviewStatus ==
                            TimekeepingReviewStatus
                                .PAYROLL_PENDING
                },
            adjusted =
                rows.count {
                    it.reviewStatus ==
                            TimekeepingReviewStatus
                                .ADJUSTED
                },

            billingPending =
                rows.count {
                    it.billingStatus ==
                            TimekeepingBillingStatus
                                .PENDING
                },
            billingAdjusted =
                rows.count {
                    it.billingStatus ==
                            TimekeepingBillingStatus
                                .ADJUSTED
                },

            exceptionShifts =
                rows.count {
                    it.exceptions.isNotEmpty()
                },
            blockingPayrollExceptions =
                rows.count {
                        row ->
                    row.exceptions.any {
                        it.blocksPayroll
                    }
                },
            blockingBillingExceptions =
                rows.count {
                        row ->
                    row.exceptions.any {
                        it.blocksBilling
                    }
                },
        )

    private fun parseInstant(
        value: String,
        field: String,
    ): Instant =
        try {
            Instant.parse(
                value,
            )
        } catch (_: DateTimeParseException) {
            throw ValidationException(
                message =
                    "$field must be a valid UTC ISO-8601 timestamp.",
                details =
                    mapOf(
                        field to "invalid",
                    ),
            )
        }

    private fun validateClockRange(
        clockIn: Instant,
        clockOut: Instant,
    ) {
        if (!clockOut.isAfter(clockIn)) {
            throw ValidationException(
                message =
                    "Clock Out must be after Clock In.",
            )
        }
    }

    private fun validateReason(
        value: String,
    ): String {
        val reason =
            value.trim()

        if (reason.isBlank()) {
            throw ValidationException(
                message =
                    "A correction reason is required.",
                details =
                    mapOf(
                        "reason" to "required",
                    ),
            )
        }

        if (reason.length > 1000) {
            throw ValidationException(
                message =
                    "Correction reason must be 1000 characters or fewer.",
                details =
                    mapOf(
                        "reason" to "too_long",
                    ),
            )
        }

        return reason
    }

    private fun durationMinutes(
        start: Instant?,
        end: Instant?,
    ): Long? {
        if (
            start == null ||
            end == null
        ) {
            return null
        }

        return Duration.between(
            start,
            end,
        ).toMinutes()
    }

    private fun differenceMinutes(
        from: Instant?,
        to: Instant?,
    ): Long? {
        if (
            from == null ||
            to == null
        ) {
            return null
        }

        return Duration.between(
            from,
            to,
        ).toMinutes()
    }

    private fun differenceDuration(
        actualMinutes: Long?,
        financialMinutes: Long?,
    ): Long? =
        if (
            actualMinutes != null &&
            financialMinutes != null
        ) {
            financialMinutes -
                    actualMinutes
        } else {
            null
        }

    private fun versionConflict():
            ConflictException =
        ConflictException(
            code =
                "TIMEKEEPING_SHIFT_VERSION_CONFLICT",
            message =
                "The Shift changed since it was loaded. Refresh and try again.",
        )
}
