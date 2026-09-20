package com.modules.schedule.week

import com.common.ValidationException
import com.database.dbQuery
import com.modules.schedule.shift.ShiftBreakRepository
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftRepository
import com.modules.selfservice.EmployeeShiftEligibilityService
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

class SchedulingV2Service(
    private val weekStateService: ScheduleWeekStateService,
    private val shiftRepository: ShiftRepository,
    private val shiftBreakRepository: ShiftBreakRepository,
    private val eligibilityService: EmployeeShiftEligibilityService,
) {
    suspend fun preflight(companyId: UUID, branchId: UUID, localDateTime: LocalDateTime): SchedulePreflightResponse {
        val weekStart = weekStateService.resolveWeekStart(companyId, localDateTime)
        val rangeStart =
            LocalDateTime.of(weekStart, localDateTime.toLocalTime()).withHour(0).withMinute(0).withSecond(0).withNano(0)
        // Use a broad calendar-day range for discovery; operational-week shifts are filtered below by resolved week.
        val candidates =
            shiftRepository.findByRange(companyId, listOf(branchId), rangeStart.minusDays(1), rangeStart.plusDays(8))
                .filter {
                    weekStateService.resolveWeekStart(
                        companyId,
                        it.startLocalDateTime
                    ) == weekStart && it.lifecycleStatus != ShiftLifecycleStatus.CANCELLED
                }
        val issues = mutableListOf<SchedulePreflightIssue>()
        for (shift in candidates) {
            val employeeId = shift.employeeId
            if (employeeId == null) {
                issues += SchedulePreflightIssue(
                    shift.id.toString(),
                    "BLOCKING",
                    "UNASSIGNED_SHIFT",
                    "Shift is unassigned."
                )
                continue
            }
            val eligibility = eligibilityService.evaluate(
                companyId, employeeId, shift.locationId, shift.siteId,
                shift.startLocalDateTime, shift.endLocalDateTime, shift.id,
            )
            eligibility.reasons.forEach { reason ->
                issues += SchedulePreflightIssue(
                    shift.id.toString(),
                    if (reason.blocking) "BLOCKING" else "WARNING",
                    reason.code,
                    reason.message,
                )
            }
        }
        val blocking = issues.count { it.severity == "BLOCKING" }
        val warnings = issues.count { it.severity == "WARNING" }
        val actualRangeStart = candidates.minOfOrNull { it.startLocalDateTime } ?: localDateTime
        return SchedulePreflightResponse(
            branchId.toString(),
            weekStart.toString(),
            actualRangeStart.toString(),
            actualRangeStart.plusWeeks(1).toString(),
            candidates.size,
            candidates.count { it.publicationStatus == ShiftPublicationStatus.DRAFT },
            blocking,
            warnings,
            blocking == 0,
            issues,
        )
    }

    suspend fun copyWeek(
        companyId: UUID,
        branchId: UUID,
        sourceLocalDateTime: LocalDateTime,
        destinationLocalDateTime: LocalDateTime,
        actorEmployeeId: UUID,
    ): CopyScheduleWeekResponse {
        val sourceWeekStart = weekStateService.resolveWeekStart(companyId, sourceLocalDateTime)
        val destinationWeekStart = weekStateService.resolveWeekStart(companyId, destinationLocalDateTime)
        if (sourceWeekStart == destinationWeekStart) throw ValidationException(message = "Source and destination weeks must be different.")
        if (weekStateService.isPublished(companyId, branchId, destinationLocalDateTime)) {
            throw ValidationException(message = "A published destination week cannot be overwritten by Copy Week.")
        }
        val deltaDays = Duration.between(sourceWeekStart.atStartOfDay(), destinationWeekStart.atStartOfDay()).toDays()
        val source = shiftRepository.findByRange(
            companyId,
            listOf(branchId),
            sourceWeekStart.atStartOfDay().minusDays(1),
            sourceWeekStart.plusDays(8).atStartOfDay()
        ).filter {
            weekStateService.resolveWeekStart(
                companyId,
                it.startLocalDateTime
            ) == sourceWeekStart && it.lifecycleStatus != ShiftLifecycleStatus.CANCELLED
        }
        var preserved = 0
        var removed = 0
        val warnings = mutableListOf<String>()
        var copied = 0
        for (shift in source) {
            val newStart = shift.startLocalDateTime.plusDays(deltaDays)
            val newEnd = shift.endLocalDateTime.plusDays(deltaDays)
            var employeeId = shift.employeeId
            if (employeeId != null) {
                val eligibility = eligibilityService.evaluate(
                    companyId,
                    employeeId,
                    shift.locationId,
                    shift.siteId,
                    newStart,
                    newEnd,
                    null
                )
                if (!eligibility.eligible) {
                    warnings += "${shift.id}: assignment removed (${
                        eligibility.reasons.filter { it.blocking }.joinToString { it.code }
                    })."
                    employeeId = null
                    removed++
                } else preserved++
            }
            val sourceBreaks = shiftBreakRepository.findAllByShift(shift.id)
            dbQuery {
                val created = shiftRepository.createInTransaction(
                    companyId = companyId, branchId = branchId, clientId = shift.clientId,
                    locationId = shift.locationId, siteId = shift.siteId, employeeId = employeeId,
                    startLocalDateTime = newStart, endLocalDateTime = newEnd,
                    publicationStatus = ShiftPublicationStatus.DRAFT,
                    billableOt = shift.billableOt, billableOnly = shift.billableOnly,
                    notes = shift.notes, createdByEmployeeId = actorEmployeeId,
                )
                sourceBreaks.forEach { b ->
                    shiftBreakRepository.createInTransaction(
                        shiftId = created.id, breakTypeId = b.breakTypeId,
                        startLocalDateTime = b.startLocalDateTime?.plusDays(deltaDays),
                        endLocalDateTime = b.endLocalDateTime?.plusDays(deltaDays),
                        durationMinutes = b.durationMinutes,
                    )
                }
            }
            copied++
        }
        return CopyScheduleWeekResponse(
            sourceWeekStart.toString(),
            destinationWeekStart.toString(),
            source.size,
            copied,
            preserved,
            removed,
            warnings
        )
    }
}
