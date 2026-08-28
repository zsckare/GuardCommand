package com.modules.mobile.schedule

import com.common.ConflictException
import com.common.ValidationException
import com.modules.client.ClientRepository
import com.modules.location.LocationRepository
import com.modules.schedule.breaktype.BreakTypeRepository
import com.modules.schedule.realtime.ScheduleRealtimeEvent
import com.modules.schedule.realtime.ScheduleRealtimeHub
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftBreak
import com.modules.schedule.shift.ShiftBreakRepository
import com.modules.schedule.shift.ShiftRepository
import com.modules.site.SiteRepository
import java.time.LocalDateTime
import java.util.UUID

/**
 * Employee self-service schedule use cases for the mobile application.
 *
 * Security boundary:
 * employeeId and companyId always come from the authenticated JWT. They are
 * never accepted from request query/body fields.
 *
 * Attendance rule:
 * scheduled time and attendance state are separate concepts. A Shift becomes
 * operationally active only after employeeClockInUtc is recorded.
 */
class MobileScheduleService(
    private val shiftRepository: ShiftRepository,
    private val shiftBreakRepository: ShiftBreakRepository,
    private val breakTypeRepository: BreakTypeRepository,
    private val clientRepository: ClientRepository,
    private val locationRepository: LocationRepository,
    private val siteRepository: SiteRepository,
    private val realtimeHub: ScheduleRealtimeHub,
) {

    suspend fun findMyShifts(
        companyId: UUID,
        employeeId: UUID,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<MobileShiftResponse> {
        validateRange(from, to)

        val shifts = shiftRepository
            .findPublishedByEmployeeRange(
                companyId = companyId,
                employeeId = employeeId,
                from = from,
                to = to,
            )
            .sortedBy { it.startLocalDateTime }

        if (shifts.isEmpty()) return emptyList()

        val breaksByShift = shiftBreakRepository
            .findAllByShiftIds(shifts.map { it.id })
            .groupBy { it.shiftId }

        return shifts.map { shift ->
            toMobileResponse(
                companyId = companyId,
                shift = shift,
                breaks = breaksByShift[shift.id].orEmpty(),
            )
        }
    }

    suspend fun findMyShiftById(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): MobileShiftResponse {
        val shift = findOwnedPublishedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        return toMobileResponse(
            companyId = companyId,
            shift = shift,
            breaks = shiftBreakRepository.findAllByShift(shift.id),
        )
    }

    /**
     * Confirms the exact current published revision of one assigned Shift.
     */
    suspend fun confirmShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): MobileShiftResponse {
        val existing = findOwnedPublishedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        if (
            existing.lifecycleStatus.name != "ACTIVE" ||
            existing.employeeClockInUtc != null ||
            existing.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code = "SHIFT_CONFIRMATION_NOT_AVAILABLE",
                message = "This shift can no longer be confirmed.",
            )
        }

        /*
         * Idempotent: confirming an already-confirmed current revision simply
         * returns the existing Shift.
         */
        if (
            existing.employeeConfirmedAt != null &&
            existing.employeeConfirmedVersion == existing.version
        ) {
            return toMobileResponse(
                companyId = companyId,
                shift = existing,
                breaks =
                    shiftBreakRepository.findAllByShift(existing.id),
            )
        }

        val updated =
            shiftRepository.confirmPublishedEmployeeShift(
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )
                ?: throw ConflictException(
                    code = "SHIFT_CONFIRMATION_STATE_CHANGED",
                    message =
                        "The shift changed before it could be confirmed. Refresh and try again.",
                )

        realtimeHub.publish(
            companyId = companyId,
            branchId = updated.branchId,
            event =
                ScheduleRealtimeEvent.shiftConfirmationUpdated(
                    branchId = updated.branchId,
                    shiftId = updated.id,
                    actorEmployeeId = employeeId,
                ),
        )

        return toMobileResponse(
            companyId = companyId,
            shift = updated,
            breaks =
                shiftBreakRepository.findAllByShift(updated.id),
        )
    }

    /**
     * Records the signed-in guard's actual Clock In.
     *
     * The timestamp is generated by the server. The phone cannot choose an
     * arbitrary attendance timestamp.
     */
    suspend fun clockIn(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): MobileShiftResponse {
        val existing = findOwnedPublishedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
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

        val updated = shiftRepository
            .clockInPublishedEmployeeShift(
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )
            ?: throw ConflictException(
                code = "SHIFT_CLOCK_STATE_CHANGED",
                message =
                    "The shift clock state changed. Refresh and try again.",
            )

        // Admin schedule clients already understand SHIFT_UPDATED. Publishing
        // the standard event makes Clock In visible on the web panel without
        // adding a second realtime protocol just for attendance.
        realtimeHub.publish(
            companyId = companyId,
            branchId = updated.branchId,
            event = ScheduleRealtimeEvent.shiftUpdated(
                branchId = updated.branchId,
                shiftId = updated.id,
                actorEmployeeId = employeeId,
            ),
        )

        return toMobileResponse(
            companyId = companyId,
            shift = updated,
            breaks = shiftBreakRepository.findAllByShift(updated.id),
        )
    }

    /** Records the signed-in guard's actual Clock Out. */
    suspend fun clockOut(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): MobileShiftResponse {
        val existing = findOwnedPublishedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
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
                message = "End your active break before clocking out of the shift.",
            )
        }

        val updated = shiftRepository
            .clockOutPublishedEmployeeShift(
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )
            ?: throw ConflictException(
                code = "SHIFT_CLOCK_STATE_CHANGED",
                message =
                    "The shift clock state changed. Refresh and try again.",
            )

        realtimeHub.publish(
            companyId = companyId,
            branchId = updated.branchId,
            event = ScheduleRealtimeEvent.shiftUpdated(
                branchId = updated.branchId,
                shiftId = updated.id,
                actorEmployeeId = employeeId,
            ),
        )

        return toMobileResponse(
            companyId = companyId,
            shift = updated,
            breaks = shiftBreakRepository.findAllByShift(updated.id),
        )
    }


    /**
     * Starts one scheduled break.
     *
     * Rules:
     * - The employee must own the Shift.
     * - The Shift must already be clocked in / IN_PROGRESS.
     * - Only one break may be active at a time.
     * - Server UTC is authoritative.
     */
    suspend fun clockInBreak(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        breakId: UUID,
    ): MobileShiftResponse {
        val shift = findOwnedPublishedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        if (
            shift.lifecycleStatus.name != "IN_PROGRESS" ||
            shift.employeeClockInUtc == null ||
            shift.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code = "SHIFT_NOT_IN_PROGRESS",
                message = "Clock in to the shift before starting a break.",
            )
        }

        val breaks = shiftBreakRepository.findAllByShift(shift.id)
        val targetBreak = breaks.firstOrNull { it.id == breakId }
            ?: throw ValidationException(
                message = "Break not found.",
                details = mapOf("breakId" to "not_found"),
            )

        if (targetBreak.employeeClockOutUtc != null) {
            throw ConflictException(
                code = "BREAK_ALREADY_COMPLETED",
                message = "This break has already been completed.",
            )
        }

        if (targetBreak.employeeClockInUtc != null) {
            throw ConflictException(
                code = "BREAK_ALREADY_CLOCKED_IN",
                message = "This break is already in progress.",
            )
        }

        val anotherBreakIsActive =
            breaks.any {
                it.id != breakId &&
                        it.employeeClockInUtc != null &&
                        it.employeeClockOutUtc == null
            }

        if (anotherBreakIsActive) {
            throw ConflictException(
                code = "ANOTHER_BREAK_IN_PROGRESS",
                message = "End the active break before starting another one.",
            )
        }

        shiftBreakRepository.clockIn(
            shiftId = shift.id,
            breakId = breakId,
        ) ?: throw ConflictException(
            code = "BREAK_CLOCK_STATE_CHANGED",
            message = "The break clock state changed. Refresh and try again.",
        )

        realtimeHub.publish(
            companyId = companyId,
            branchId = shift.branchId,
            event = ScheduleRealtimeEvent.shiftBreakUpdated(
                branchId = shift.branchId,
                shiftId = shift.id,
                actorEmployeeId = employeeId,
            ),
        )

        return toMobileResponse(
            companyId = companyId,
            shift = shift,
            breaks = shiftBreakRepository.findAllByShift(shift.id),
        )
    }

    /** Ends one active break using authoritative server UTC. */
    suspend fun clockOutBreak(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        breakId: UUID,
    ): MobileShiftResponse {
        val shift = findOwnedPublishedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        if (
            shift.employeeClockInUtc == null ||
            shift.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code = "SHIFT_NOT_IN_PROGRESS",
                message = "The shift must be in progress to end a break.",
            )
        }

        val targetBreak =
            shiftBreakRepository.findById(
                shiftId = shift.id,
                breakId = breakId,
            )
                ?: throw ValidationException(
                    message = "Break not found.",
                    details = mapOf("breakId" to "not_found"),
                )

        if (targetBreak.employeeClockInUtc == null) {
            throw ConflictException(
                code = "BREAK_CLOCK_IN_REQUIRED",
                message = "Start the break before ending it.",
            )
        }

        if (targetBreak.employeeClockOutUtc != null) {
            throw ConflictException(
                code = "BREAK_ALREADY_CLOCKED_OUT",
                message = "This break has already ended.",
            )
        }

        shiftBreakRepository.clockOut(
            shiftId = shift.id,
            breakId = breakId,
        ) ?: throw ConflictException(
            code = "BREAK_CLOCK_STATE_CHANGED",
            message = "The break clock state changed. Refresh and try again.",
        )

        realtimeHub.publish(
            companyId = companyId,
            branchId = shift.branchId,
            event = ScheduleRealtimeEvent.shiftBreakUpdated(
                branchId = shift.branchId,
                shiftId = shift.id,
                actorEmployeeId = employeeId,
            ),
        )

        return toMobileResponse(
            companyId = companyId,
            shift = shift,
            breaks = shiftBreakRepository.findAllByShift(shift.id),
        )
    }

    private suspend fun findOwnedPublishedShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository
            .findPublishedByIdAndEmployee(
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )
            ?: throw ValidationException(
                message = "Shift not found.",
                details = mapOf("shiftId" to "not_found"),
            )

    private suspend fun toMobileResponse(
        companyId: UUID,
        shift: Shift,
        breaks: List<ShiftBreak>,
    ): MobileShiftResponse {
        val client = clientRepository
            .findByIdAndCompany(shift.clientId, companyId)
            ?: throw ValidationException(
                message = "Shift client not found.",
                details = mapOf("clientId" to "not_found"),
            )

        val location = locationRepository
            .findByIdAndCompany(shift.locationId, companyId)
            ?: throw ValidationException(
                message = "Shift location not found.",
                details = mapOf("locationId" to "not_found"),
            )

        val site = shift.siteId?.let { siteId ->
            siteRepository.findByIdAndCompany(siteId, companyId)
        }

        return MobileShiftResponse(
            id = shift.id.toString(),
            version = shift.version,
            startLocalDateTime = shift.startLocalDateTime.toString(),
            endLocalDateTime = shift.endLocalDateTime.toString(),
            employeeClockInUtc = shift.employeeClockInUtc?.toString(),
            employeeClockOutUtc = shift.employeeClockOutUtc?.toString(),
            employeeConfirmedAt =
                shift.employeeConfirmedAt?.toString(),
            employeeConfirmedVersion =
                shift.employeeConfirmedVersion,
            publicationStatus = shift.publicationStatus.name,
            lifecycleStatus = shift.lifecycleStatus.name,
            notes = shift.notes,
            client = MobileShiftClientResponse(
                id = client.id.toString(),
                name = client.name,
            ),
            location = MobileShiftLocationResponse(
                id = location.id.toString(),
                name = location.name,
                addressLine1 = location.addressLine1,
                addressLine2 = location.addressLine2,
                city = location.city,
                state = location.state,
                postalCode = location.postalCode,
                country = location.country,
                timezone = location.timezone,
            ),
            site = site?.let {
                MobileShiftSiteResponse(
                    id = it.id.toString(),
                    name = it.name,
                )
            },
            breaks = breaks.map { breakItem ->
                val breakType =
                    breakTypeRepository.findById(
                        companyId = companyId,
                        id = breakItem.breakTypeId,
                    )
                        ?: throw ValidationException(
                            message = "Break type not found.",
                            details = mapOf("breakTypeId" to "not_found"),
                        )

                MobileShiftBreakResponse(
                    id = breakItem.id.toString(),
                    breakTypeName = breakType.name,
                    payrollTreatment = breakType.payrollTreatment.name,
                    startLocalDateTime =
                        breakItem.startLocalDateTime?.toString(),
                    endLocalDateTime =
                        breakItem.endLocalDateTime?.toString(),
                    durationMinutes =
                        breakItem.durationMinutes,
                    employeeClockInUtc =
                        breakItem.employeeClockInUtc?.toString(),
                    employeeClockOutUtc =
                        breakItem.employeeClockOutUtc?.toString(),
                )
            },
        )
    }

    private fun validateRange(
        from: LocalDateTime,
        to: LocalDateTime,
    ) {
        if (!from.isBefore(to)) {
            throw ValidationException(
                message = "Invalid schedule range.",
                details = mapOf("range" to "from_must_be_before_to"),
            )
        }

        if (from.plusDays(93).isBefore(to)) {
            throw ValidationException(
                message = "Schedule range cannot exceed 93 days.",
                details = mapOf("range" to "too_large"),
            )
        }
    }
}
