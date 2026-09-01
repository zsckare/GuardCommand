package com.modules.schedule.shift.hours_calculation

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

/**
 * Complete raw input required by the Shift Hours Calculation engine.
 *
 * PostgreSQL only retrieves these values. All business rules and time
 * classification remain in Kotlin.
 */
data class ShiftHoursCalculationInput(
    val shiftId: UUID,
    val companyId: UUID,
    val branchId: UUID,
    val clientId: UUID,
    val locationId: UUID,
    val employeeId: UUID?,

    val employeePayType: String?,
    val employeeSalaryAmount: BigDecimal?,
    val employeePayFrequency: String?,
    val employeeHourlyRate: BigDecimal?,

    val locationTimezone: String?,
    val locationState: String?,
    val locationPayRate: BigDecimal?,
    val locationBillRate: BigDecimal?,

    val contractId: UUID?,
    val contractVersionId: UUID?,
    val contractVersionNumber: Int?,
    val contractVersionStatus: String?,
    val contractEffectiveDate: LocalDate?,
    val contractOvertimeMultiplier: BigDecimal?,
    val contractDoubleTimeMultiplier: BigDecimal?,

    val holidays: List<ShiftHoursHolidayInput>,

    val overtimeStateId: UUID?,
    val overtimeStateCode: String?,
    val overtimeStateName: String?,
    val overtimeRules: ShiftHoursOvertimeRulesInput?,

    val scheduledStartLocal: LocalDateTime,
    val scheduledEndLocal: LocalDateTime,

    val employeeClockInUtc: Instant?,
    val employeeClockOutUtc: Instant?,

    val payrollClockInUtc: Instant?,
    val payrollClockOutUtc: Instant?,

    val billingClockInUtc: Instant?,
    val billingClockOutUtc: Instant?,

    val billableOt: Boolean,
    val billableOnly: Boolean,

    val breaks: List<ShiftHoursBreakInput>,

    val lifecycleStatus: String,
    val publicationStatus: String,

    val weekStartDay: String,
    val weekStartTime: LocalTime,
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val weekRangeStart: LocalDateTime,
    val weekRangeEnd: LocalDateTime,

    /**
     * When true, Payroll calculation days are split at local midnight.
     *
     * The UTC equivalent is intentionally not stored as a fixed time:
     * Kotlin resolves each midnight with the Location ZoneId so DST is
     * handled correctly for the actual calculation date.
     */
    val payrollSplitDay: Boolean,

    /**
     * When true, Billing calculation days are split at local midnight.
     */
    val billingSplitDay: Boolean,

    val isTargetShift: Boolean,
)

data class ShiftHoursOvertimeRulesInput(
    val dailyOtActive: Boolean,
    val dailyOtMinHours: BigDecimal?,
    val dailyOtMultiplier: BigDecimal?,

    val dailyDoubleOtActive: Boolean,
    val dailyDoubleOtMinHours: BigDecimal?,
    val dailyDoubleOtMultiplier: BigDecimal?,

    val weeklyOtActive: Boolean,
    val weeklyOtMinHours: BigDecimal?,
    val weeklyOtMultiplier: BigDecimal?,

    val weeklyDoubleOtActive: Boolean,
    val weeklyDoubleOtMinHours: BigDecimal?,
    val weeklyDoubleOtMultiplier: BigDecimal?,

    val seventhDayOtActive: Boolean,
    val seventhDayOtMinHours: BigDecimal?,
    val seventhDayOtMultiplier: BigDecimal?,

    val seventhDayDoubleOtActive: Boolean,
    val seventhDayDoubleOtMinHours: BigDecimal?,
    val seventhDayDoubleOtMultiplier: BigDecimal?,

    val allowPyramidOvertime: Boolean,
)

data class ShiftHoursHolidayInput(
    val holidayId: UUID,
    val name: String,
    val date: LocalDate,
    val year: Int,
    val active: Boolean,
    val rateType: String,
)

data class ShiftHoursBreakInput(
    val breakId: UUID,
    val breakTypeId: UUID,
    val breakTypeCode: String?,
    val breakTypeName: String?,

    val scheduledStartLocal: LocalDateTime?,
    val scheduledEndLocal: LocalDateTime?,

    /**
     * Break configuration/storage currently uses whole minutes.
     * The calculation engine converts this value to seconds once.
     */
    val durationMinutes: Int,

    val employeeClockInUtc: Instant?,
    val employeeClockOutUtc: Instant?,

    val payrollTreatment: String,
    val billingTreatment: String,
)
