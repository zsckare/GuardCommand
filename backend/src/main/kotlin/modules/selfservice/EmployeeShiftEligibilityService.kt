package com.modules.selfservice

import com.modules.compliance.ComplianceService
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeStatus
import com.modules.employeeavailability.EmployeeAvailabilityService
import com.modules.schedule.shift.ShiftRepository
import com.modules.training.TrainingService
import java.math.RoundingMode
import java.time.LocalDateTime
import java.util.UUID

/**
 * Single reusable employee-to-shift eligibility boundary.
 *
 * Schedule, Coverage, Open Shifts and Shift Swaps should consume this service
 * instead of implementing their own independent eligibility rules.
 */
class EmployeeShiftEligibilityService(
    private val employeeRepository: EmployeeRepository,
    private val shiftRepository: ShiftRepository,
    private val availabilityService: EmployeeAvailabilityService,
    private val complianceService: ComplianceService,
    private val trainingService: TrainingService,
    private val repository: EligibilityRepository,
) {
    suspend fun evaluate(
        companyId: UUID,
        employeeId: UUID,
        locationId: UUID,
        siteId: UUID?,
        startLocalDateTime: LocalDateTime,
        endLocalDateTime: LocalDateTime,
        excludeShiftId: UUID? = null,
    ): ShiftEligibilityResponse {
        val reasons = mutableListOf<EligibilityReasonResponse>()
        val employee = employeeRepository.findByIdAndCompany(employeeId, companyId)
        if (employee == null || employee.status != EmployeeStatus.ACTIVE) {
            reasons += EligibilityReasonResponse("EMPLOYEE_INACTIVE", "Employee is not active.")
            return ShiftEligibilityResponse(false, reasons)
        }

        if (!availabilityService.isAvailable(companyId, employeeId, startLocalDateTime, endLocalDateTime)) {
            reasons += EligibilityReasonResponse("UNAVAILABLE", "Employee is not available for the complete Shift interval.")
        }

        val conflict = shiftRepository.findEmployeeOverlap(
            companyId = companyId,
            employeeId = employeeId,
            locationId = locationId,
            startLocalDateTime = startLocalDateTime,
            endLocalDateTime = endLocalDateTime,
            excludeShiftId = excludeShiftId,
        )
        if (conflict != null) {
            reasons += EligibilityReasonResponse("SCHEDULE_CONFLICT", "Employee has an overlapping Shift (${conflict.id}).")
        }

        complianceService.missingRequiredCredentials(
            companyId = companyId,
            employeeId = employeeId,
            locationId = locationId,
            siteId = siteId,
            shiftDate = startLocalDateTime.toLocalDate(),
        ).forEach { missing ->
            reasons += EligibilityReasonResponse(
                code = missing.reason,
                message = "${missing.credentialTypeName} is required and must be valid for the Shift date.",
            )
        }

        trainingService.missingRequiredTraining(
            companyId = companyId,
            employeeId = employeeId,
            locationId = locationId,
            siteId = siteId,
            shiftDate = startLocalDateTime.toLocalDate(),
        ).forEach { missing ->
            reasons += EligibilityReasonResponse(
                code = missing.reason,
                message = "${missing.courseName} training is required and must be valid for the Shift date.",
            )
        }

        val projectedHours = repository.projectedWeekHours(companyId, employeeId, startLocalDateTime, endLocalDateTime, excludeShiftId)
        if (projectedHours > java.math.BigDecimal("40")) {
            reasons += EligibilityReasonResponse(
                code = "PROJECTED_OVERTIME",
                message = "Assignment projects ${projectedHours.setScale(2, RoundingMode.HALF_UP)} scheduled hours for the week.",
                blocking = false,
            )
        }

        return ShiftEligibilityResponse(
            eligible = reasons.none { it.blocking },
            reasons = reasons,
            projectedWeeklyHours = projectedHours.setScale(2, RoundingMode.HALF_UP).toPlainString(),
        )
    }
}
