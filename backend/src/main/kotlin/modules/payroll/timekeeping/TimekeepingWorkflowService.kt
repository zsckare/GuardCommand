package com.modules.payroll.timekeeping

import com.common.ConflictException
import com.common.ValidationException
import java.time.LocalDate
import java.util.UUID

class TimekeepingWorkflowService(
    private val timekeepingService: TimekeepingService,
    private val workflowRepository: TimekeepingWorkflowRepository,
) {
    suspend fun dashboard(
        companyId: UUID,
        branches: List<UUID>,
        from: LocalDate,
        to: LocalDate,
        branchId: UUID?
    ): TimekeepingDashboardResponse {
        val data = timekeepingService.findForPeriod(companyId, branches, from, to, branchId)
        var approved = 0
        for (row in data.shifts) if (workflowRepository.findReview(
                companyId,
                UUID.fromString(row.shiftId)
            )?.status == "APPROVED"
        ) approved++
        return TimekeepingDashboardResponse(
            from.toString(), to.toString(), data.shifts.size, data.summary.missingAttendance,
            data.shifts.size - approved, approved, data.summary.adjusted, data.summary.blockingPayrollExceptions,
            workflowRepository.activeLockCount(companyId, from, to)
        )
    }

    suspend fun approve(
        companyId: UUID,
        branches: List<UUID>,
        shiftId: UUID,
        actorId: UUID,
        request: TimekeepingReviewRequest
    ): TimekeepingShiftReviewResponse {
        val shift = timekeepingService.findForPeriod(
            companyId,
            branches,
            LocalDate.of(2000, 1, 1),
            LocalDate.of(2100, 1, 1),
            null
        ).shifts.firstOrNull { it.shiftId == shiftId.toString() }
            ?: throw ValidationException(message = "Timesheet Shift was not found in your Branch Scope.")
        val missingOut = shift.actualClockInUtc != null && shift.actualClockOutUtc == null
        if (missingOut || shift.exceptions.any { it.blocksPayroll && it.code != "MISSING_CLOCK_IN" }) throw ConflictException(
            code = "TIMEKEEPING_REVIEW_BLOCKED",
            message = "Resolve blocking Payroll exceptions before approving this Timesheet."
        )
        if (workflowRepository.isShiftLocked(
                companyId,
                shiftId
            )
        ) throw ConflictException(
            code = "TIMEKEEPING_PERIOD_LOCKED",
            message = "This Timesheet belongs to a locked period."
        )
        return workflowRepository.approveShift(companyId, shiftId, actorId, request.note)
    }

    suspend fun reopen(
        companyId: UUID,
        shiftId: UUID,
        actorId: UUID,
        request: TimekeepingReopenRequest
    ): TimekeepingShiftReviewResponse {
        val reason = request.reason.trim()
        if (reason.length < 3) throw ValidationException(message = "A reopen reason is required.")
        if (workflowRepository.isShiftLocked(
                companyId,
                shiftId
            )
        ) throw ConflictException(code = "TIMEKEEPING_PERIOD_LOCKED", message = "Locked Timesheets cannot be reopened.")
        return try {
            workflowRepository.reopenShift(companyId, shiftId, actorId, reason)
        } catch (e: IllegalArgumentException) {
            throw ValidationException(message = e.message ?: "Unable to reopen Timesheet.")
        }
    }

    suspend fun lock(
        companyId: UUID,
        accessibleBranches: List<UUID>,
        actorId: UUID,
        request: TimekeepingPeriodLockRequest
    ): TimekeepingPeriodLockResponse {
        val from =
            runCatching { LocalDate.parse(request.from) }.getOrElse { throw ValidationException(message = "from must use YYYY-MM-DD.") }
        val to =
            runCatching { LocalDate.parse(request.to) }.getOrElse { throw ValidationException(message = "to must use YYYY-MM-DD.") }
        if (to.isBefore(from)) throw ValidationException(message = "to cannot be before from.")
        val branch =
            request.branchId?.let { runCatching { UUID.fromString(it) }.getOrElse { throw ValidationException(message = "branchId must be a UUID.") } }
        if (branch != null && branch !in accessibleBranches) throw ValidationException(message = "Branch is outside your Branch Scope.")
        val reason =
            request.reason.trim(); if (reason.length < 3) throw ValidationException(message = "A lock reason is required.")
        val period = timekeepingService.findForPeriod(companyId, accessibleBranches, from, to, branch)
        if (period.shifts.any { row -> row.exceptions.any { it.blocksPayroll && it.code != "MISSING_CLOCK_IN" } }) {
            throw ConflictException(
                code = "TIMEKEEPING_LOCK_BLOCKED",
                message = "Resolve blocking Payroll exceptions before locking this period."
            )
        }
        val unapproved = period.shifts.count { row ->
            workflowRepository.findReview(
                companyId,
                UUID.fromString(row.shiftId)
            )?.status != "APPROVED"
        }
        if (unapproved > 0) {
            throw ConflictException(
                code = "TIMEKEEPING_LOCK_REQUIRES_APPROVAL",
                message = "$unapproved Timesheet(s) must be approved before this period can be locked."
            )
        }
        return workflowRepository.lockPeriod(companyId, branch, from, to, actorId, reason)
    }
}
