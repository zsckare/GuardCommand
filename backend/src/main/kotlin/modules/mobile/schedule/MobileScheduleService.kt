package com.modules.mobile.schedule

import com.common.ValidationException
import com.modules.client.ClientRepository
import com.modules.location.LocationRepository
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
 */
class MobileScheduleService(
    private val shiftRepository: ShiftRepository,
    private val shiftBreakRepository: ShiftBreakRepository,
    private val clientRepository: ClientRepository,
    private val locationRepository: LocationRepository,
    private val siteRepository: SiteRepository,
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
        val shift = shiftRepository
            .findPublishedByIdAndEmployee(
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )
            ?: throw ValidationException(
                message = "Shift not found.",
                details = mapOf("shiftId" to "not_found"),
            )

        val breaks = shiftBreakRepository.findAllByShift(shift.id)

        return toMobileResponse(
            companyId = companyId,
            shift = shift,
            breaks = breaks,
        )
    }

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
            breaks = breaks.map {
                MobileShiftBreakResponse(
                    id = it.id.toString(),
                    startLocalDateTime = it.startLocalDateTime?.toString(),
                    endLocalDateTime = it.endLocalDateTime?.toString(),
                    durationMinutes = it.durationMinutes,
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

        // Avoid accidentally exposing an unbounded schedule query from mobile.
        if (from.plusDays(93).isBefore(to)) {
            throw ValidationException(
                message = "Schedule range cannot exceed 93 days.",
                details = mapOf("range" to "too_large"),
            )
        }
    }
}
