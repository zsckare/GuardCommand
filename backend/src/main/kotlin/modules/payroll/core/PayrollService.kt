package com.modules.payroll.core

import com.common.NotFoundException
import com.common.ValidationException
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

class PayrollService(
    private val repository: PayrollRepository,
) {
    suspend fun listPayRates(companyId: UUID, employeeId: UUID) = repository.listPayRates(companyId, employeeId)

    suspend fun createPayRate(companyId: UUID, actorEmployeeId: UUID, request: CreatePayRateRequest): PayRateResponse {
        val employeeId = request.employeeId.uuid("employeeId")
        val from = request.effectiveFrom.date("effectiveFrom")
        val to = request.effectiveTo?.takeIf { it.isNotBlank() }?.date("effectiveTo")
        if (to != null && to.isBefore(from)) throw ValidationException(message = "effectiveTo cannot be before effectiveFrom.")
        val type = request.payType.trim().uppercase()
        if (type !in setOf("HOURLY", "SALARY")) throw ValidationException(message = "payType must be HOURLY or SALARY.")
        val hourly = request.hourlyRate.decimalOrNull("hourlyRate")
        val salary = request.salaryAmount.decimalOrNull("salaryAmount")
        if (type == "HOURLY" && hourly == null) throw ValidationException(message = "Hourly Pay Rates require hourlyRate.")
        if (type == "SALARY" && salary == null) throw ValidationException(message = "Salary Pay Rates require salaryAmount.")
        if (hourly != null && hourly < BigDecimal.ZERO) throw ValidationException(message = "hourlyRate cannot be negative.")
        if (salary != null && salary < BigDecimal.ZERO) throw ValidationException(message = "salaryAmount cannot be negative.")
        val frequency = request.payFrequency?.trim()?.uppercase()?.takeIf { it.isNotBlank() }

        if (
            type == "SALARY" &&
            frequency !in frequencies
        ) {
            throw ValidationException(
                message = "Salary Pay Rates require payFrequency: WEEKLY, BIWEEKLY, SEMIMONTHLY, or MONTHLY.",
            )
        }

        return try {
            repository.createPayRate(companyId, actorEmployeeId, employeeId, from, to, type, hourly, salary, frequency)
        } catch (error: IllegalArgumentException) {
            throw ValidationException(message = error.message ?: "Unable to create Pay Rate.")
        }
    }

    suspend fun getSettings(companyId: UUID) = repository.getSettings(companyId)

    suspend fun updateSettings(companyId: UUID, request: UpdatePayrollSettingsRequest): PayrollSettingsResponse {
        val frequency = request.frequency.trim().uppercase()
        if (frequency !in frequencies) throw ValidationException(message = "Invalid payroll frequency.")
        if (request.payDateOffsetDays !in 0..60) throw ValidationException(message = "payDateOffsetDays must be between 0 and 60.")
        return repository.updateSettings(companyId, frequency, request.payDateOffsetDays, request.active)
    }

    suspend fun listPeriods(companyId: UUID) = repository.listPeriods(companyId)

    suspend fun createPeriod(
        companyId: UUID,
        actorEmployeeId: UUID,
        request: CreatePayrollPeriodRequest
    ): PayrollPeriodResponse {
        val start = request.startDate.date("startDate")
        val end = request.endDate.date("endDate")
        val pay = request.payDate.date("payDate")
        if (end.isBefore(start)) throw ValidationException(message = "endDate cannot be before startDate.")
        val frequency = request.frequency.trim().uppercase()
        if (frequency !in frequencies) throw ValidationException(message = "Invalid payroll frequency.")
        return try {
            repository.createPeriod(companyId, actorEmployeeId, start, end, pay, frequency)
        } catch (error: Exception) {
            throw ValidationException(message = error.message ?: "Unable to create Payroll Period.")
        }
    }

    suspend fun listRuns(companyId: UUID) = repository.listRuns(companyId)

    /**
     * Lightweight control-center projection built from the authoritative
     * Payroll periods and runs. No payroll amounts are recalculated here.
     */
    suspend fun dashboard(companyId: UUID): PayrollDashboardResponse {
        val periods = repository.listPeriods(companyId)
        val runs = repository.listRuns(companyId)
        val currentPeriod = periods
            .filter { it.status in setOf("PROCESSING", "OPEN") }
            .maxByOrNull { LocalDate.parse(it.endDate) }
        val activeRun = currentPeriod?.let { period ->
            runs.firstOrNull { it.payrollPeriodId == period.id && it.status != "VOID" }
        }

        return PayrollDashboardResponse(
            currentPeriod = currentPeriod,
            activeRun = activeRun,
            draftRuns = runs.count { it.status == "DRAFT" },
            reviewRuns = runs.count { it.status == "REVIEW" },
            finalizedRuns = runs.count { it.status == "FINALIZED" },
            runsRequiringAttention = runs.count { it.status == "DRAFT" || it.status == "REVIEW" },
            recentRuns = runs.take(5),
        )
    }

    suspend fun readiness(
        companyId: UUID,
        payrollPeriodId: UUID,
    ): PayrollReadinessResponse =
        repository.readiness(
            companyId,
            payrollPeriodId,
        )

    suspend fun generateRun(
        companyId: UUID,
        actorEmployeeId: UUID,
        request: GeneratePayrollRunRequest
    ): PayrollRunDetailResponse =
        try {
            repository.generateRun(companyId, actorEmployeeId, request.payrollPeriodId.uuid("payrollPeriodId"))
        } catch (error: IllegalArgumentException) {
            throw ValidationException(message = error.message ?: "Unable to generate Payroll Run.")
        }

    suspend fun findRun(companyId: UUID, runId: UUID): PayrollRunDetailResponse =
        repository.findRun(companyId, runId) ?: throw NotFoundException(message = "Payroll Run not found.")

    suspend fun review(companyId: UUID, runId: UUID, actorEmployeeId: UUID): PayrollRunDetailResponse =
        repository.setRunReview(companyId, runId, actorEmployeeId)
            ?: throw ValidationException(message = "Only a Draft Payroll Run can move to Review.")

    suspend fun addAdjustment(
        companyId: UUID,
        runId: UUID,
        employeeId: UUID,
        actorEmployeeId: UUID,
        request: CreatePayrollAdjustmentRequest,
    ): PayrollRunDetailResponse {
        val type = request.type.trim().uppercase()
        if (type !in adjustmentTypes) throw ValidationException(message = "Invalid Payroll adjustment type.")
        val description = request.description.trim()
        if (description.isBlank()) throw ValidationException(message = "Adjustment description is required.")
        val amount = request.amount.decimal("amount")
        return repository.addAdjustment(companyId, runId, employeeId, actorEmployeeId, type, description, amount)
            ?: throw ValidationException(message = "Adjustments can only be added to Draft or Review Payroll Runs.")
    }

    suspend fun validateRun(companyId: UUID, runId: UUID): PayrollRunValidationResponse {
        val detail = findRun(companyId, runId)
        val issues = mutableListOf<PayrollReadinessIssueResponse>()

        if (detail.run.status == "VOID" || detail.run.status == "FINALIZED") {
            issues += PayrollReadinessIssueResponse(
                code = "RUN_NOT_EDITABLE",
                severity = "BLOCKING",
                message = "Only an active Payroll Run can be validated for finalization.",
            )
        }
        if (detail.employees.isEmpty()) {
            issues += PayrollReadinessIssueResponse(
                code = "EMPTY_PAYROLL_RUN",
                severity = "BLOCKING",
                message = "The Payroll Run contains no employees.",
            )
        }

        detail.employees.forEach { employee ->
            if (employee.payType == "HOURLY" && employee.hourlyRate.isNullOrBlank()) {
                issues += PayrollReadinessIssueResponse(
                    code = "MISSING_RATE_SNAPSHOT", severity = "BLOCKING",
                    message = "${employee.employeeName} has no hourly Pay Rate snapshot.",
                    employeeId = employee.employeeId, employeeName = employee.employeeName,
                )
            }
            if (employee.payType == "SALARY" && (employee.salaryAmount.isNullOrBlank() || employee.payFrequency.isNullOrBlank())) {
                issues += PayrollReadinessIssueResponse(
                    code = "INCOMPLETE_SALARY_SNAPSHOT", severity = "BLOCKING",
                    message = "${employee.employeeName} has an incomplete Salary Pay Rate snapshot.",
                    employeeId = employee.employeeId, employeeName = employee.employeeName,
                )
            }
            if (employee.grossPay.decimal("grossPay") < BigDecimal.ZERO) {
                issues += PayrollReadinessIssueResponse(
                    code = "NEGATIVE_GROSS_PAY", severity = "BLOCKING",
                    message = "${employee.employeeName} has negative Gross Pay.",
                    employeeId = employee.employeeId, employeeName = employee.employeeName,
                )
            }
            if (employee.sources.isEmpty() && employee.payType != "SALARY") {
                issues += PayrollReadinessIssueResponse(
                    code = "NO_HOUR_SOURCES", severity = "WARNING",
                    message = "${employee.employeeName} has no Shift Hours sources in this run.",
                    employeeId = employee.employeeId, employeeName = employee.employeeName,
                )
            }
        }

        val blocking = issues.count { it.severity == "BLOCKING" }
        return PayrollRunValidationResponse(
            runId = detail.run.id, status = detail.run.status, readyToFinalize = blocking == 0,
            blockingIssues = blocking, warnings = issues.count { it.severity == "WARNING" }, issues = issues,
        )
    }

    suspend fun finalize(companyId: UUID, runId: UUID, actorEmployeeId: UUID): PayrollRunDetailResponse {
        val detail = findRun(companyId, runId)
        if (detail.run.status != "REVIEW") {
            throw ValidationException(message = "Payroll Run must be in Review before it can be finalized.")
        }
        val validation = validateRun(companyId, runId)
        if (!validation.readyToFinalize) {
            throw ValidationException(message = "Payroll Run has ${validation.blockingIssues} blocking validation issue(s). Resolve them before finalizing.")
        }
        return repository.finalizeRun(companyId, runId, actorEmployeeId)
            ?: throw ValidationException(message = "Only a Review Payroll Run can be finalized.")
    }

    suspend fun void(
        companyId: UUID,
        runId: UUID,
        actorEmployeeId: UUID,
        request: VoidPayrollRunRequest,
    ): PayrollRunDetailResponse {
        val reason = request.reason.trim()
        if (reason.length < 5) throw ValidationException(message = "A meaningful Void reason is required (minimum 5 characters).")
        if (reason.length > 1000) throw ValidationException(message = "Void reason cannot exceed 1000 characters.")
        return repository.voidRun(companyId, runId, actorEmployeeId, reason)
            ?: throw NotFoundException(message = "Payroll Run not found.")
    }

    suspend fun finalizationSummary(companyId: UUID, runId: UUID): PayrollFinalizationSummaryResponse {
        val detail = findRun(companyId, runId)
        val validation = validateRun(companyId, runId)
        val totalHours = detail.employees.fold(BigDecimal.ZERO) { total, employee ->
            total + employee.regularHours.decimal("regularHours") + employee.overtimeHours.decimal("overtimeHours") +
                    employee.doubleTimeHours.decimal("doubleTimeHours") + employee.holidayHours.decimal("holidayHours")
        }
        val totalAdjustments = detail.employees.fold(BigDecimal.ZERO) { total, employee ->
            total + employee.otherEarnings.decimal("otherEarnings")
        }
        return PayrollFinalizationSummaryResponse(
            run = detail.run,
            validation = validation,
            employeeCount = detail.employees.size,
            hourlyEmployees = detail.employees.count { it.payType == "HOURLY" },
            salaryEmployees = detail.employees.count { it.payType == "SALARY" },
            totalHours = totalHours.stripTrailingZeros().toPlainString(),
            totalAdjustments = totalAdjustments.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            grossPay = detail.run.grossPay,
        )
    }

    suspend fun employeeHistory(companyId: UUID, employeeId: UUID) =
        repository.employeeHistory(companyId, employeeId)

    suspend fun exportCsv(companyId: UUID, runId: UUID): String =
        repository.exportCsv(companyId, runId) ?: throw NotFoundException(message = "Payroll Run not found.")

    suspend fun exportRegisterPdf(
        companyId: UUID,
        runId: UUID,
        pdfService: PayrollRegisterPdfService,
    ): PayrollPdfDocument {
        val detail = findRun(companyId, runId)
        return pdfService.render(repository.companyName(companyId), detail)
    }

    private val frequencies = setOf("WEEKLY", "BIWEEKLY", "SEMIMONTHLY", "MONTHLY")
    private val adjustmentTypes = setOf("BONUS", "REIMBURSEMENT", "CORRECTION", "MANUAL_EARNING", "DIFFERENTIAL")
}

private fun String.uuid(field: String): UUID = try {
    UUID.fromString(trim())
} catch (_: Exception) {
    throw ValidationException(message = "$field must be a valid UUID.")
}

private fun String.date(field: String): LocalDate = try {
    LocalDate.parse(trim())
} catch (_: Exception) {
    throw ValidationException(message = "$field must use YYYY-MM-DD format.")
}

private fun String.decimal(field: String): BigDecimal = try {
    BigDecimal(trim())
} catch (_: Exception) {
    throw ValidationException(message = "$field must be a valid decimal.")
}

private fun String?.decimalOrNull(field: String): BigDecimal? = this?.takeIf { it.isNotBlank() }?.decimal(field)
