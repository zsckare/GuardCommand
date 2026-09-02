package com.modules.attendance

import com.common.ConflictException
import com.common.ValidationException
import com.modules.employee.EmployeeRepository
import com.modules.location.LocationRepository
import com.modules.schedule.realtime.ScheduleRealtimeEvent
import com.modules.schedule.realtime.ScheduleRealtimeHub
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftBreakRepository
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftRepository
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

/**
 * Central attendance use cases shared by Mobile, Schedule and other
 * GuardCommand operational surfaces.
 *
 * Normal Clock In / Clock Out use authoritative server UTC. Historical
 * confirmation is different: the scheduled local Shift times become the
 * effective attendance clocks, while the real confirmation time remains in
 * the audit event as recordedAt.
 */
class AttendanceService(
    private val attendanceRepository: AttendanceRepository,
    private val shiftRepository: ShiftRepository,
    private val shiftBreakRepository: ShiftBreakRepository,
    private val locationRepository: LocationRepository,
    private val employeeRepository: EmployeeRepository,
    private val realtimeHub: ScheduleRealtimeHub,
    private val shiftHoursCalculationService: ShiftHoursCalculationService,
) {


    /**
     * Returns the immutable Attendance audit for a Shift, enriched with the
     * Employee who performed each action.
     *
     * The Shift lookup is intentionally company-scoped before reading the
     * events so callers cannot probe Attendance data from another Company.
     */
    suspend fun findShiftAttendanceHistory(
        companyId: UUID,
        shiftId: UUID,
    ): List<AttendanceEventDetails> {
        shiftRepository.findById(
            companyId = companyId,
            id = shiftId,
        )
            ?: throw ValidationException(
                message = "Shift not found.",
                details =
                    mapOf(
                        "shiftId" to "not_found",
                    ),
            )

        val events =
            attendanceRepository.findByShift(
                companyId = companyId,
                shiftId = shiftId,
            )

        if (events.isEmpty()) {
            return emptyList()
        }

        val performers =
            events
                .map { it.performedByEmployeeId }
                .distinct()
                .associateWith { employeeId ->
                    employeeRepository
                        .findById(employeeId)
                        ?.takeIf { employee ->
                            employee.companyId == companyId
                        }
                }

        return events.map { event ->
            val performer =
                performers[event.performedByEmployeeId]

            AttendanceEventDetails(
                event = event,
                performedByEmployeeNumber =
                    performer?.employeeNumber,
                performedByName =
                    performer
                        ?.let {
                            "${it.firstName} ${it.lastName}"
                                .trim()
                        }
                        ?.takeIf { it.isNotBlank() },
            )
        }
    }

    suspend fun clockIn(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        performedByEmployeeId: UUID,
        source: AttendanceActionSource,
    ): Shift {
        val existing =
            findAssignedPublishedShift(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
            )

        if (existing.employeeClockOutUtc != null) {
            throw ConflictException(
                code = "SHIFT_ALREADY_COMPLETED",
                message = "This shift has already been clocked out.",
            )
        }

        if (existing.employeeClockInUtc != null) {
            throw ConflictException(
                code = "SHIFT_ALREADY_CLOCKED_IN",
                message = "You are already clocked in to this shift.",
            )
        }

        val changed =
            attendanceRepository.clockIn(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                performedByEmployeeId = performedByEmployeeId,
                source = source,
            )

        if (!changed) {
            throw ConflictException(
                code = "SHIFT_CLOCK_STATE_CHANGED",
                message =
                    "The shift clock state changed. Refresh and try again.",
            )
        }

        return findUpdatedAndPublish(
            companyId = companyId,
            shiftId = shiftId,
            actorEmployeeId = performedByEmployeeId,
            operation = "Clock In",
            recalculateHours = false,
        )
    }

    suspend fun clockOut(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        performedByEmployeeId: UUID,
        source: AttendanceActionSource,
    ): Shift {
        val existing =
            findAssignedPublishedShift(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
            )

        if (existing.employeeClockOutUtc != null) {
            throw ConflictException(
                code = "SHIFT_ALREADY_CLOCKED_OUT",
                message = "You are already clocked out of this shift.",
            )
        }

        if (existing.employeeClockInUtc == null) {
            throw ConflictException(
                code = "SHIFT_CLOCK_IN_REQUIRED",
                message = "Clock in before clocking out of this shift.",
            )
        }

        val hasActiveBreak =
            shiftBreakRepository
                .findAllByShift(existing.id)
                .any {
                    it.employeeClockInUtc != null &&
                            it.employeeClockOutUtc == null
                }

        if (hasActiveBreak) {
            throw ConflictException(
                code = "ACTIVE_BREAK_MUST_END",
                message =
                    "End your active break before clocking out of the shift.",
            )
        }

        val changed =
            attendanceRepository.clockOut(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                performedByEmployeeId = performedByEmployeeId,
                source = source,
            )

        if (!changed) {
            throw ConflictException(
                code = "SHIFT_CLOCK_STATE_CHANGED",
                message =
                    "The shift clock state changed. Refresh and try again.",
            )
        }

        return findUpdatedAndPublish(
            companyId = companyId,
            shiftId = shiftId,
            actorEmployeeId = performedByEmployeeId,
            operation = "Clock Out",
            recalculateHours = true,
        )
    }

    /**
     * Confirms a past, untouched Shift using its scheduled Location-local start
     * and end as the effective Clock In / Clock Out timestamps.
     *
     * This is intentionally not implemented as clockIn() followed by
     * clockOut(). Confirm Shift must persist both clocks and both audit events
     * atomically, and its effective times are historical rather than "now".
     */
    suspend fun confirmShift(
        companyId: UUID,
        shiftId: UUID,
        performedByEmployeeId: UUID,
    ): Shift {
        val existing =
            shiftRepository.findById(
                companyId = companyId,
                id = shiftId,
            )
                ?: throw ValidationException(
                    message = "Shift not found.",
                    details =
                        mapOf(
                            "shiftId" to "not_found",
                        ),
                )

        val employeeId =
            existing.employeeId
                ?: throw ValidationException(
                    message = "Shift must be assigned before it can be confirmed.",
                    details =
                        mapOf(
                            "employeeId" to "required",
                        ),
                )

        if (
            existing.publicationStatus != ShiftPublicationStatus.PUBLISHED ||
            existing.lifecycleStatus == ShiftLifecycleStatus.CANCELLED
        ) {
            throw ConflictException(
                code = "SHIFT_CONFIRMATION_NOT_AVAILABLE",
                message = "Only published, non-cancelled shifts can be confirmed.",
            )
        }

        if (
            existing.employeeClockInUtc != null ||
            existing.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code = "SHIFT_ALREADY_HAS_ATTENDANCE",
                message =
                    "Confirm Shift is only available when no attendance has been recorded.",
            )
        }

        if (existing.lifecycleStatus != ShiftLifecycleStatus.ACTIVE) {
            throw ConflictException(
                code = "SHIFT_CONFIRMATION_NOT_AVAILABLE",
                message = "This shift cannot be confirmed in its current state.",
            )
        }

        val location =
            locationRepository.findByIdAndCompany(
                id = existing.locationId,
                companyId = companyId,
            )
                ?: throw ValidationException(
                    message = "Shift location not found.",
                    details =
                        mapOf(
                            "locationId" to "not_found",
                        ),
                )

        val zoneId =
            resolveLocationZone(
                timezone = location.timezone,
            )

        val effectiveClockInInstant =
            existing.startLocalDateTime
                .atZone(zoneId)
                .toInstant()

        val effectiveClockOutInstant =
            existing.endLocalDateTime
                .atZone(zoneId)
                .toInstant()

        val recordedAt =
            Instant.now()

        if (effectiveClockOutInstant.isAfter(recordedAt)) {
            throw ConflictException(
                code = "SHIFT_NOT_ENDED",
                message =
                    "Confirm Shift is only available after the scheduled shift has ended.",
            )
        }

        val changed =
            attendanceRepository.confirmShift(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                performedByEmployeeId = performedByEmployeeId,
                effectiveClockInAt =
                    effectiveClockInInstant.atOffset(
                        ZoneOffset.UTC,
                    ),
                effectiveClockOutAt =
                    effectiveClockOutInstant.atOffset(
                        ZoneOffset.UTC,
                    ),
                recordedAt =
                    recordedAt.atOffset(
                        ZoneOffset.UTC,
                    ),
            )

        if (!changed) {
            throw ConflictException(
                code = "SHIFT_CLOCK_STATE_CHANGED",
                message =
                    "The shift clock state changed. Refresh and try again.",
            )
        }

        return findUpdatedAndPublish(
            companyId = companyId,
            shiftId = shiftId,
            actorEmployeeId = performedByEmployeeId,
            operation = "Confirm Shift",
            recalculateHours = true,
        )
    }

    /**
     * Verifies that the requested Employee is still the assigned Employee on a
     * published, non-cancelled Shift before attempting a live attendance action.
     */
    private suspend fun findAssignedPublishedShift(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
    ): Shift {
        val shift =
            shiftRepository.findById(
                companyId = companyId,
                id = shiftId,
            )
                ?: throw ValidationException(
                    message = "Shift not found.",
                    details =
                        mapOf(
                            "shiftId" to "not_found",
                        ),
                )

        if (shift.employeeId != employeeId) {
            throw ValidationException(
                message = "Shift is not assigned to this employee.",
                details =
                    mapOf(
                        "employeeId" to "not_assigned_to_shift",
                    ),
            )
        }

        if (
            shift.publicationStatus != ShiftPublicationStatus.PUBLISHED ||
            shift.lifecycleStatus == ShiftLifecycleStatus.CANCELLED
        ) {
            throw ConflictException(
                code = "SHIFT_ATTENDANCE_NOT_AVAILABLE",
                message = "Attendance is not available for this shift.",
            )
        }

        return shift
    }

    private fun resolveLocationZone(
        timezone: String?,
    ): ZoneId {
        if (timezone.isNullOrBlank()) {
            return ZoneOffset.UTC
        }

        return try {
            ZoneId.of(timezone)
        } catch (_: DateTimeException) {
            throw ValidationException(
                message = "Location timezone is invalid.",
                details =
                    mapOf(
                        "timezone" to "invalid",
                    ),
            )
        }
    }

    private suspend fun findUpdatedAndPublish(
        companyId: UUID,
        shiftId: UUID,
        actorEmployeeId: UUID,
        operation: String,
        recalculateHours: Boolean,
    ): Shift {
        val updated =
            shiftRepository.findById(
                companyId = companyId,
                id = shiftId,
            )
                ?: throw IllegalStateException(
                    "Shift disappeared after $operation: $shiftId",
                )

        // Clock In must never trigger hours calculation because the employee
        // timeline is still open. Recalculation is performed only when the
        // Shift has a closed attendance interval (Clock Out / Confirm Shift).
        //
        // Clock In nunca debe disparar el cálculo de horas porque la timeline
        // del empleado todavía está abierta. El recálculo se realiza únicamente
        // cuando el Shift tiene un intervalo de asistencia cerrado
        // (Clock Out / Confirm Shift).
        if (recalculateHours) {
            shiftHoursCalculationService
                .recalculatePayrollAndBilling(
                    companyId = companyId,
                    shiftId = updated.id,
                    currentEmployeeId =
                        updated.employeeId,
                )
        }

        publishShiftUpdated(
            shift = updated,
            actorEmployeeId = actorEmployeeId,
        )

        return updated
    }

    private suspend fun publishShiftUpdated(
        shift: Shift,
        actorEmployeeId: UUID,
    ) {
        realtimeHub.publish(
            companyId = shift.companyId,
            branchId = shift.branchId,
            event =
                ScheduleRealtimeEvent.shiftUpdated(
                    branchId = shift.branchId,
                    shiftId = shift.id,
                    actorEmployeeId = actorEmployeeId,
                ),
        )
    }
}
