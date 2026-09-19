package com.modules.payroll.core

import kotlinx.serialization.Serializable

@Serializable
data class PayRateResponse(
    val id: String,
    val employeeId: String,
    val effectiveFrom: String,
    val effectiveTo: String?,
    val payType: String,
    val hourlyRate: String?,
    val salaryAmount: String?,
    val payFrequency: String?,
)

@Serializable
data class CreatePayRateRequest(
    val employeeId: String,
    val effectiveFrom: String,
    val effectiveTo: String? = null,
    val payType: String,
    val hourlyRate: String? = null,
    val salaryAmount: String? = null,
    val payFrequency: String? = null,
)

@Serializable
data class PayrollSettingsResponse(
    val frequency: String,
    val payDateOffsetDays: Int,
    val active: Boolean,
)

@Serializable
data class UpdatePayrollSettingsRequest(
    val frequency: String,
    val payDateOffsetDays: Int,
    val active: Boolean = true,
)

@Serializable
data class PayrollPeriodResponse(
    val id: String,
    val startDate: String,
    val endDate: String,
    val payDate: String,
    val frequency: String,
    val status: String,
)

@Serializable
data class CreatePayrollPeriodRequest(
    val startDate: String,
    val endDate: String,
    val payDate: String,
    val frequency: String,
)

@Serializable
data class GeneratePayrollRunRequest(
    val payrollPeriodId: String,
)

@Serializable
data class PayrollRunSummaryResponse(
    val id: String,
    val payrollPeriodId: String,
    val startDate: String,
    val endDate: String,
    val payDate: String,
    val status: String,
    val employeeCount: Int,
    val regularHours: String,
    val overtimeHours: String,
    val doubleTimeHours: String,
    val holidayHours: String,
    val grossPay: String,
    val createdAt: String,
    val generatedByEmployeeId: String? = null,
    val generatedByEmployeeName: String? = null,
    val reviewedAt: String? = null,
    val reviewedByEmployeeId: String? = null,
    val reviewedByEmployeeName: String? = null,
    val finalizedAt: String? = null,
    val finalizedByEmployeeId: String? = null,
    val finalizedByEmployeeName: String? = null,
    val voidedAt: String? = null,
    val voidedByEmployeeId: String? = null,
    val voidedByEmployeeName: String? = null,
    val voidReason: String? = null,
)

@Serializable
data class PayrollAdjustmentResponse(
    val id: String,
    val type: String,
    val description: String,
    val amount: String,
    val createdAt: String,
)

@Serializable
data class CreatePayrollAdjustmentRequest(
    val type: String,
    val description: String,
    val amount: String,
)

@Serializable
data class PayrollHourSourceResponse(
    val shiftId: String,
    val periodId: String,
    val periodStartUtc: String,
    val periodEndUtc: String,
    val payType: String,
    val hourlyRate: String?,
    val salaryAmount: String?,
    val payFrequency: String?,
    val regularHours: String,
    val overtimeHours: String,
    val doubleTimeHours: String,
    val holidayHours: String,
)

@Serializable
data class PayrollEmployeeDetailResponse(
    val id: String,
    val employeeId: String,
    val employeeNumber: String,
    val employeeName: String,
    val payType: String,
    val hourlyRate: String?,
    val salaryAmount: String?,
    val payFrequency: String?,
    val regularHours: String,
    val overtimeHours: String,
    val doubleTimeHours: String,
    val holidayHours: String,
    val ptoHours: String,
    val regularAmount: String,
    val overtimeAmount: String,
    val doubleTimeAmount: String,
    val holidayAmount: String,
    val otherEarnings: String,
    val grossPay: String,
    val adjustments: List<PayrollAdjustmentResponse>,
    val sources: List<PayrollHourSourceResponse>,
)

@Serializable
data class PayrollRunDetailResponse(
    val run: PayrollRunSummaryResponse,
    val employees: List<PayrollEmployeeDetailResponse>,
)


@Serializable
data class PayrollReadinessIssueResponse(
    val code: String,
    val severity: String,
    val message: String,
    val employeeId: String? = null,
    val employeeName: String? = null,
    val shiftId: String? = null,
    val workDate: String? = null,
)

@Serializable
data class PayrollReadinessResponse(
    val payrollPeriodId: String,
    val startDate: String,
    val endDate: String,
    val ready: Boolean,
    val sourcePeriods: Int,
    val employees: Int,
    val blockingIssues: Int,
    val warnings: Int,
    val issues: List<PayrollReadinessIssueResponse>,
)

@Serializable
data class PayrollRunValidationResponse(
    val runId: String,
    val status: String,
    val readyToFinalize: Boolean,
    val blockingIssues: Int,
    val warnings: Int,
    val issues: List<PayrollReadinessIssueResponse>,
)

@Serializable
data class PayrollDashboardResponse(
    val currentPeriod: PayrollPeriodResponse? = null,
    val activeRun: PayrollRunSummaryResponse? = null,
    val draftRuns: Int,
    val reviewRuns: Int,
    val finalizedRuns: Int,
    val runsRequiringAttention: Int,
    val recentRuns: List<PayrollRunSummaryResponse>,
)


@Serializable
data class VoidPayrollRunRequest(
    val reason: String,
)

@Serializable
data class PayrollFinalizationSummaryResponse(
    val run: PayrollRunSummaryResponse,
    val validation: PayrollRunValidationResponse,
    val employeeCount: Int,
    val hourlyEmployees: Int,
    val salaryEmployees: Int,
    val totalHours: String,
    val totalAdjustments: String,
    val grossPay: String,
)

@Serializable
data class EmployeePayrollHistoryItemResponse(
    val runId: String,
    val payrollPeriodId: String,
    val startDate: String,
    val endDate: String,
    val payDate: String,
    val runStatus: String,
    val payType: String,
    val regularHours: String,
    val overtimeHours: String,
    val doubleTimeHours: String,
    val holidayHours: String,
    val otherEarnings: String,
    val grossPay: String,
    val finalizedAt: String? = null,
)
