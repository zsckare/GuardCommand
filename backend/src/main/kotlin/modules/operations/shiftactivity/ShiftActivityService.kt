package com.modules.operations.shiftactivity

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchScopeService
import com.modules.client.ClientRepository
import com.modules.employee.EmployeeRepository
import com.modules.incidents.IncidentSeverity
import com.modules.location.LocationRepository
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.site.SiteRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

/** Builds the administrative read model consumed by Shift Activity. */
class ShiftActivityService(
    private val repository: ShiftActivityRepository,
    private val branchScopeService: BranchScopeService,
    private val employeeRepository: EmployeeRepository,
    private val clientRepository: ClientRepository,
    private val locationRepository: LocationRepository,
    private val siteRepository: SiteRepository,
) {

    suspend fun find(
        companyId: UUID,
        requestingEmployeeId: UUID,
        from: LocalDateTime,
        to: LocalDateTime,
        branchId: UUID?,
        clientId: UUID?,
        locationId: UUID?,
        siteId: UUID?,
        employeeId: UUID?,
        lifecycleStatus: ShiftLifecycleStatus?,
        page: Int,
        pageSize: Int,
    ): ShiftActivityPage {
        validateRangeAndPage(from, to, page, pageSize)

        val accessibleBranchIds =
            branchScopeService.findAccessibleBranchIds(
                companyId = companyId,
                employeeId = requestingEmployeeId,
            )

        if (branchId != null && branchId !in accessibleBranchIds) {
            return emptyPage(page, pageSize)
        }

        val shifts = repository.find(
            companyId = companyId,
            accessibleBranchIds = accessibleBranchIds,
            from = from,
            to = to,
            branchId = branchId,
            clientId = clientId,
            locationId = locationId,
            siteId = siteId,
            employeeId = employeeId,
            lifecycleStatus = lifecycleStatus,
        )

        val total = shifts.size
        val fromIndex = ((page - 1) * pageSize).coerceAtMost(total)
        val toIndex = (fromIndex + pageSize).coerceAtMost(total)
        val pageShifts = shifts.subList(fromIndex, toIndex)

        val employees = pageShifts
            .mapNotNull { it.employeeId }
            .distinct()
            .associateWith { id -> employeeRepository.findByIdAndCompany(id, companyId) }

        val clients = pageShifts
            .map { it.clientId }
            .distinct()
            .associateWith { id -> clientRepository.findByIdAndCompany(id, companyId) }

        val locations = pageShifts
            .map { it.locationId }
            .distinct()
            .associateWith { id -> locationRepository.findByIdAndCompany(id, companyId) }

        val sites = pageShifts
            .mapNotNull { it.siteId }
            .distinct()
            .associateWith { id -> siteRepository.findByIdAndCompany(id, companyId) }

        val operationalSummaries = repository.findOperationalSummaries(
            companyId = companyId,
            shiftIds = pageShifts.map { it.id },
        )

        val items = pageShifts.map { shift ->
            val employee = shift.employeeId?.let(employees::get)
            val client = clients[shift.clientId]
            val location = locations[shift.locationId]
            val site = shift.siteId?.let(sites::get)
            val summary = operationalSummaries[shift.id]
                ?: ShiftActivityOperationalSummary()

            ShiftActivityItem(
                shiftId = shift.id.toString(),
                branchId = shift.branchId.toString(),
                clientId = shift.clientId.toString(),
                clientName = client?.name ?: "Unknown client",
                locationId = shift.locationId.toString(),
                locationName = location?.name ?: "Unknown location",
                siteId = shift.siteId?.toString(),
                siteName = site?.name,
                employeeId = shift.employeeId?.toString(),
                employeeNumber = employee?.employeeNumber,
                employeeName = employee?.let { "${it.firstName} ${it.lastName}".trim() },
                startLocalDateTime = shift.startLocalDateTime.toString(),
                endLocalDateTime = shift.endLocalDateTime.toString(),
                employeeClockInUtc = shift.employeeClockInUtc?.toString(),
                employeeClockOutUtc = shift.employeeClockOutUtc?.toString(),
                lifecycleStatus = shift.lifecycleStatus,
                taskCompletedCount = summary.taskCompletedCount,
                taskTotalCount = summary.taskTotalCount,
                requiredTaskIncompleteCount = summary.requiredTaskIncompleteCount,
                patrolCompletedCount = summary.patrolCompletedCount,
                patrolTotalCount = summary.patrolTotalCount,
                darCount = summary.darCount,
                incidentCount = summary.incidentCount,
                highestIncidentSeverity = summary.highestIncidentSeverity,
                needsAttention = needsAttention(shift.lifecycleStatus, summary),
            )
        }

        return ShiftActivityPage(
            items = items,
            page = page,
            pageSize = pageSize,
            total = total,
            totalPages = if (total == 0) 0 else (total + pageSize - 1) / pageSize,
        )
    }

    /**
     * Returns the Overview + consolidated timeline for one Shift.
     *
     * Authorization is scope-based: knowing a Shift UUID is not enough to read
     * a Shift that belongs to another inaccessible branch.
     */
    suspend fun findDetail(
        companyId: UUID,
        requestingEmployeeId: UUID,
        shiftId: UUID,
    ): ShiftActivityDetail {
        val shift = repository.findById(companyId, shiftId)
            ?: throw NotFoundException(
                code = "SHIFT_ACTIVITY_NOT_FOUND",
                message = "Shift Activity was not found.",
            )

        val accessibleBranchIds = branchScopeService.findAccessibleBranchIds(
            companyId = companyId,
            employeeId = requestingEmployeeId,
        )

        // Return 404 rather than exposing that a Shift exists outside scope.
        if (shift.branchId !in accessibleBranchIds) {
            throw NotFoundException(
                code = "SHIFT_ACTIVITY_NOT_FOUND",
                message = "Shift Activity was not found.",
            )
        }

        val employee = shift.employeeId?.let {
            employeeRepository.findByIdAndCompany(it, companyId)
        }
        val client = clientRepository.findByIdAndCompany(shift.clientId, companyId)
        val location = locationRepository.findByIdAndCompany(shift.locationId, companyId)
        val site = shift.siteId?.let {
            siteRepository.findByIdAndCompany(it, companyId)
        }

        val summary = repository.findOperationalSummaries(
            companyId = companyId,
            shiftIds = listOf(shift.id),
        )[shift.id] ?: ShiftActivityOperationalSummary()

        val projection = repository.findDetailProjection(
            companyId = companyId,
            shiftId = shift.id,
        )

        val timeline = buildList {
            shift.employeeClockInUtc?.let { clockIn ->
                add(
                    ShiftActivityTimelineRecord(
                        type = ShiftActivityTimelineType.CLOCK_IN,
                        occurredAt = clockIn,
                        title = "Clock In",
                    )
                )
            }

            addAll(projection.timelineEvents)

            shift.employeeClockOutUtc?.let { clockOut ->
                add(
                    ShiftActivityTimelineRecord(
                        type = ShiftActivityTimelineType.CLOCK_OUT,
                        occurredAt = clockOut,
                        title = "Clock Out",
                    )
                )
            }
        }
            .sortedBy { it.occurredAt }
            .map { event ->
                ShiftActivityTimelineItem(
                    type = event.type,
                    occurredAtUtc = event.occurredAt.toString(),
                    title = event.title,
                    description = event.description,
                    entityId = event.entityId,
                )
            }

        val scheduledMinutes = Duration.between(
            shift.startLocalDateTime,
            shift.endLocalDateTime,
        ).toMinutes().coerceAtLeast(0)

        val onSiteMinutes = shift.employeeClockInUtc?.let { clockIn ->
            val effectiveEnd = shift.employeeClockOutUtc ?: Instant.now()
            if (effectiveEnd.isBefore(clockIn)) 0L
            else Duration.between(clockIn, effectiveEnd).toMinutes()
        }

        val workedMinutes = onSiteMinutes?.let {
            (it - projection.breakMinutes).coerceAtLeast(0)
        }

        return ShiftActivityDetail(
            shiftId = shift.id.toString(),
            branchId = shift.branchId.toString(),
            clientId = shift.clientId.toString(),
            clientName = client?.name ?: "Unknown client",
            locationId = shift.locationId.toString(),
            locationName = location?.name ?: "Unknown location",
            siteId = shift.siteId?.toString(),
            siteName = site?.name,
            employeeId = shift.employeeId?.toString(),
            employeeNumber = employee?.employeeNumber,
            employeeName = employee?.let { "${it.firstName} ${it.lastName}".trim() },
            lifecycleStatus = shift.lifecycleStatus,
            needsAttention = needsAttention(shift.lifecycleStatus, summary),
            attendance = ShiftActivityAttendance(
                scheduledStartLocalDateTime = shift.startLocalDateTime.toString(),
                scheduledEndLocalDateTime = shift.endLocalDateTime.toString(),
                actualClockInUtc = shift.employeeClockInUtc?.toString(),
                actualClockOutUtc = shift.employeeClockOutUtc?.toString(),
                scheduledMinutes = scheduledMinutes,
                onSiteMinutes = onSiteMinutes,
                breakMinutes = projection.breakMinutes,
                workedMinutes = workedMinutes,
            ),
            taskCompletedCount = summary.taskCompletedCount,
            taskTotalCount = summary.taskTotalCount,
            requiredTaskIncompleteCount = summary.requiredTaskIncompleteCount,
            patrolCompletedCount = summary.patrolCompletedCount,
            patrolTotalCount = summary.patrolTotalCount,
            darCount = summary.darCount,
            incidentCount = summary.incidentCount,
            highestIncidentSeverity = summary.highestIncidentSeverity,
            postOrderAcknowledgements = projection.postOrderAcknowledgements.map { acknowledgement ->
                ShiftActivityPostOrderAcknowledgement(
                    postOrderId = acknowledgement.postOrderId,
                    postOrderTitle = acknowledgement.postOrderTitle,
                    versionId = acknowledgement.versionId,
                    versionNumber = acknowledgement.versionNumber,
                    acknowledgedAtUtc = acknowledgement.acknowledgedAt.toString(),
                )
            },
            timeline = timeline,
        )
    }

    private fun needsAttention(
        lifecycleStatus: ShiftLifecycleStatus,
        summary: ShiftActivityOperationalSummary,
    ): Boolean {
        val hasImportantIncident =
            summary.highestIncidentSeverity == IncidentSeverity.HIGH ||
                    summary.highestIncidentSeverity == IncidentSeverity.CRITICAL

        val hasIncompleteRequiredWork =
            lifecycleStatus == ShiftLifecycleStatus.COMPLETED &&
                    (
                            summary.requiredTaskIncompleteCount > 0 ||
                                    summary.patrolCompletedCount < summary.patrolTotalCount
                            )

        return hasImportantIncident || hasIncompleteRequiredWork
    }

    private fun validateRangeAndPage(
        from: LocalDateTime,
        to: LocalDateTime,
        page: Int,
        pageSize: Int,
    ) {
        if (!from.isBefore(to)) {
            throw ValidationException(
                message = "Shift Activity range start must be before range end.",
                details = mapOf("from" to "must_be_before_to"),
            )
        }
        if (page < 1) {
            throw ValidationException(
                message = "Page must be at least 1.",
                details = mapOf("page" to "invalid"),
            )
        }
        if (pageSize !in 1..100) {
            throw ValidationException(
                message = "Page size must be between 1 and 100.",
                details = mapOf("pageSize" to "invalid"),
            )
        }
    }

    private fun emptyPage(page: Int, pageSize: Int) =
        ShiftActivityPage(
            items = emptyList(),
            page = page,
            pageSize = pageSize,
            total = 0,
            totalPages = 0,
        )
}
