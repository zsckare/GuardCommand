package com.modules.operations.commandcenter

import com.modules.operations.coverage.CoverageRepository
import com.modules.operations.live.LiveOperationExceptionSeverity
import com.modules.operations.live.LiveOperationsService
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class CommandCenterService(
    private val repository: CommandCenterRepository,
    private val liveOperationsService: LiveOperationsService,
    private val coverageRepository: CoverageRepository,
) {
    suspend fun get(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        date: LocalDate,
        fallbackZoneId: ZoneId,
    ): CommandCenterResponse {
        val live =
            liveOperationsService.getLiveOperations(
                companyId = companyId,
                date = date,
                accessibleBranchIds = accessibleBranchIds,
                fallbackZoneId = fallbackZoneId,
            )

        val coverage =
            coverageRepository.findOpenBoardByCompanyAndBranches(
                companyId = companyId,
                branchIds = accessibleBranchIds,
            )

        val workflowAttention =
            repository.findWorkflowAttention(
                companyId,
                accessibleBranchIds,
            )

        val complianceAttention =
            repository.findComplianceRisks(
                companyId,
                accessibleBranchIds,
            )

        val liveAttention =
            live.shifts.flatMap { shift ->
                shift.exceptions.mapIndexed { index, exception ->
                    CommandCenterAttentionItemResponse(
                        id = "live-${shift.shiftId}-${exception.type}-$index",
                        type = exception.type.name,
                        severity = exception.severity.name,
                        title = exception.type.name.replace('_', ' '),
                        description = exception.message,
                        shiftId = shift.shiftId,
                        employeeId = shift.employeeId,
                        employeeName = shift.employeeName,
                        clientName = shift.clientName,
                        locationName = shift.locationName,
                        siteName = shift.siteName,
                        occurredAt = shift.actualClockInUtc ?: shift.scheduledStartLocalDateTime,
                        actionPath = "/operations/shift-activity/${shift.shiftId}",
                    )
                }
            }

        val coverageAttention =
            coverage.map { item ->
                CommandCenterAttentionItemResponse(
                    id = "coverage-${item.coverageCaseId ?: item.shiftId}",
                    type = "COVERAGE",
                    severity = "CRITICAL",
                    title = when (item.reason.name) {
                        "CALL_OUT" -> "Call-out requires coverage"
                        "REPLACEMENT_REQUIRED" -> "Replacement required"
                        else -> "Uncovered Shift"
                    },
                    description = "${item.clientName} · ${item.locationName}",
                    shiftId = item.shiftId.toString(),
                    employeeId = item.originalEmployeeId?.toString(),
                    employeeName = listOfNotNull(
                        item.originalEmployeeFirstName,
                        item.originalEmployeeLastName,
                    ).joinToString(" ").takeIf { it.isNotBlank() },
                    clientName = item.clientName,
                    locationName = item.locationName,
                    siteName = item.siteName,
                    occurredAt = item.openedAt ?: item.shiftStartLocalDateTime.toString(),
                    actionPath = "/operations/coverage",
                )
            }

        val attention =
            (liveAttention + coverageAttention + workflowAttention + complianceAttention)
                .distinctBy { it.id }
                .sortedWith(
                    compareBy<CommandCenterAttentionItemResponse> {
                        when (it.severity) {
                            "CRITICAL" -> 0
                            "WARNING" -> 1
                            else -> 2
                        }
                    }.thenBy { it.occurredAt ?: "" },
                )

        val feed =
            repository.findRecentFeed(
                companyId,
                accessibleBranchIds,
            )

        val criticalLiveCount =
            live.shifts.sumOf { shift ->
                shift.exceptions.count {
                    it.severity == LiveOperationExceptionSeverity.CRITICAL
                }
            }

        return CommandCenterResponse(
            generatedAtUtc = live.generatedAtUtc,
            operationalDate = date.toString(),
            summary = CommandCenterSummaryResponse(
                activeShifts = live.summary.clockedIn + live.summary.onBreak,
                criticalExceptions = criticalLiveCount,
                coverageOpen = coverage.size,
                pendingOpenShiftRequests = workflowAttention.count { it.type == "OPEN_SHIFT_REQUEST" },
                pendingShiftSwaps = workflowAttention.count { it.type == "SHIFT_SWAP" },
                complianceRisks = complianceAttention.size,
                recentIncidents = live.summary.incidents,
            ),
            attention = attention,
            feed = feed,
        )
    }
}
