package com.modules.dashboard

import com.modules.operations.coverage.CoverageReason
import com.modules.operations.coverage.CoverageService
import com.modules.operations.live.LiveOperationsService
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * Composes the Home dashboard from existing operational projections.
 *
 * No Dashboard-specific operational tables are introduced here. This keeps
 * Schedule, Live Operations and Coverage as the sources of truth and prevents
 * the Home page from drifting into a second implementation of their rules.
 */
class DashboardOverviewService(
    private val liveOperationsService: LiveOperationsService,
    private val coverageService: CoverageService,
) {

    /**
     * Builds the dashboard for one operational date and optional Branch.
     *
     * accessibleBranchIds is resolved from the authenticated Employee before
     * this method is called. An optional requested Branch can only narrow that
     * scope; it can never expand it.
     */
    suspend fun getOverview(
        companyId: UUID,
        date: LocalDate,
        accessibleBranchIds: List<UUID>,
        fallbackZoneId: ZoneId,
        branchId: UUID? = null,
    ): DashboardOverviewResponse {

        val effectiveBranchIds =
            if (branchId == null) {
                accessibleBranchIds
            } else {
                accessibleBranchIds.filter {
                    it == branchId
                }
            }

        /*
         * Reuse Live Operations so attendance grace periods, current Shift
         * status, task/patrol exceptions and replacement grace behavior remain
         * exactly the same everywhere in the product.
         */
        val live =
            liveOperationsService.getLiveOperations(
                companyId = companyId,
                date = date,
                accessibleBranchIds = effectiveBranchIds,
                fallbackZoneId = fallbackZoneId,
            )

        /*
         * Coverage contains both persisted CALL_OUT / REPLACEMENT_REQUIRED
         * cases and implicit UNASSIGNED Shifts. The same Dispatch projection is
         * reused here rather than rebuilding that logic in Dashboard.
         */
        val coverageBoard =
            coverageService.findOpenCoverageBoard(
                companyId = companyId,
                branchIds = effectiveBranchIds,
            )

        val dayStart =
            date.atStartOfDay()

        val dayEnd =
            date
                .plusDays(1)
                .atStartOfDay()

        /*
         * Dashboard Coverage should describe the same operational date as the
         * Schedule/Live counters. Coverage board Shift times are local Location
         * date-times, matching the local Shift schedule representation.
         */
        val coverageForDate =
            coverageBoard.filter { item ->
                item.shiftStartLocalDateTime < dayEnd &&
                        item.shiftEndLocalDateTime > dayStart
            }

        val liveSummary =
            live.summary

        val totalExceptions =
            live.shifts.sumOf {
                it.exceptions.size
            }

        val tasksTotal =
            live.shifts.sumOf {
                it.tasks.total
            }

        val tasksCompleted =
            live.shifts.sumOf {
                it.tasks.completed
            }

        val tasksPending =
            live.shifts.sumOf {
                it.tasks.pending
            }

        val patrolsTotal =
            live.shifts.sumOf {
                it.patrols.total
            }

        val patrolsCompleted =
            live.shifts.sumOf {
                it.patrols.completed
            }

        val patrolsInProgress =
            live.shifts.sumOf {
                it.patrols.inProgress
            }

        return DashboardOverviewResponse(
            date = live.date,
            generatedAtUtc = live.generatedAtUtc,
            branchId = branchId?.toString(),

            headline =
                DashboardHeadlineSummary(
                    scheduled =
                        liveSummary.totalShifts,
                    onDuty =
                        liveSummary.clockedIn +
                                liveSummary.onBreak,
                    coverageNeeded =
                        coverageForDate.size,
                    exceptions =
                        totalExceptions,
                ),

            liveOperations =
                DashboardLiveOperationsSummary(
                    upcoming =
                        liveSummary.upcoming,
                    clockedIn =
                        liveSummary.clockedIn,
                    onBreak =
                        liveSummary.onBreak,
                    completed =
                        liveSummary.completed,
                ),

            attention =
                DashboardAttentionSummary(
                    missingClockIn =
                        liveSummary.missingClockIn,
                    missingClockOut =
                        liveSummary.missingClockOut,
                    lateClockIn =
                        liveSummary.late,
                    overdueTasks =
                        liveSummary.overdueTasks,
                    missedPatrols =
                        liveSummary.missedPatrols,
                ),

            coverage =
                DashboardCoverageSummary(
                    total =
                        coverageForDate.size,
                    unassigned =
                        coverageForDate.count {
                            it.reason ==
                                    CoverageReason.UNASSIGNED
                        },
                    callOut =
                        coverageForDate.count {
                            it.reason ==
                                    CoverageReason.CALL_OUT
                        },
                    replacementRequired =
                        coverageForDate.count {
                            it.reason ==
                                    CoverageReason.REPLACEMENT_REQUIRED
                        },
                ),

            activity =
                DashboardActivitySummary(
                    incidents =
                        liveSummary.incidents,
                    tasksTotal =
                        tasksTotal,
                    tasksCompleted =
                        tasksCompleted,
                    tasksPending =
                        tasksPending,
                    patrolsTotal =
                        patrolsTotal,
                    patrolsCompleted =
                        patrolsCompleted,
                    patrolsInProgress =
                        patrolsInProgress,
                    patrolsMissed =
                        liveSummary.missedPatrols,
                ),
        )
    }
}
