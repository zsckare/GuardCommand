package com.modules.schedule.health

import com.modules.selfservice.EmployeeShiftEligibilityService
import java.time.LocalDateTime
import java.util.UUID

/**
 * One read-only health pass over the visible Schedule range.
 *
 * Assignment validity is delegated to EmployeeShiftEligibilityService so
 * Schedule, Coverage, Open Shifts and Shift Swaps share the same authority.
 */
class ScheduleHealthService(
    private val repository: ScheduleHealthRepository,
    private val eligibilityService: EmployeeShiftEligibilityService,
) {
    suspend fun evaluate(
        companyId: UUID,
        branchId: UUID,
        from: LocalDateTime,
        to: LocalDateTime,
    ): ScheduleHealthResponse {
        require(from.isBefore(to)) {
            "from must be before to."
        }

        val rows =
            repository.listRows(
                companyId,
                branchId,
                from,
                to,
            )

        val issues =
            buildList {
                rows.forEach { row ->
                    val employeeId =
                        row.employeeId

                    if (employeeId == null) {
                        add(
                            row.issue(
                                code =
                                    "UNASSIGNED_SHIFT",
                                severity =
                                    "BLOCKING",
                                message =
                                    "Shift is not assigned to an employee.",
                            ),
                        )
                        return@forEach
                    }

                    val eligibility =
                        eligibilityService.evaluate(
                            companyId =
                                companyId,
                            employeeId =
                                employeeId,
                            locationId =
                                row.locationId,
                            siteId =
                                row.siteId,
                            startLocalDateTime =
                                row.startLocalDateTime,
                            endLocalDateTime =
                                row.endLocalDateTime,
                            excludeShiftId =
                                row.shiftId,
                        )

                    eligibility.reasons.forEach { reason ->
                        add(
                            row.issue(
                                code =
                                    reason.code,
                                severity =
                                    if (reason.blocking)
                                        "BLOCKING"
                                    else
                                        "WARNING",
                                message =
                                    reason.message,
                            ),
                        )
                    }
                }
            }

        val grouped =
            issues.groupBy {
                it.shiftId
            }

        val blockingShifts =
            grouped.count { (_, rows) ->
                rows.any {
                    it.severity ==
                            "BLOCKING"
                }
            }

        val warningShifts =
            grouped.count { (_, rows) ->
                rows.none {
                    it.severity ==
                            "BLOCKING"
                } &&
                        rows.any {
                            it.severity ==
                                    "WARNING"
                        }
            }

        return ScheduleHealthResponse(
            totalShifts =
                rows.size,
            healthyShifts =
                rows.size -
                        blockingShifts -
                        warningShifts,
            blockingShifts =
                blockingShifts,
            warningShifts =
                warningShifts,
            issues =
                issues,
        )
    }

    private fun ScheduleHealthRow.issue(
        code: String,
        severity: String,
        message: String,
    ) =
        ScheduleHealthIssueResponse(
            code = code,
            severity = severity,
            message = message,
            shiftId =
                shiftId.toString(),
            employeeId =
                employeeId?.toString(),
            employeeName =
                employeeName,
            clientName =
                clientName,
            locationName =
                locationName,
            siteName =
                siteName,
            startLocalDateTime =
                startLocalDateTime.toString(),
            endLocalDateTime =
                endLocalDateTime.toString(),
        )
}
