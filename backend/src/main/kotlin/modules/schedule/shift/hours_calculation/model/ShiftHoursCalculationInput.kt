package com.modules.schedule.shift.hours_calculation.model

import java.time.Instant
import java.util.UUID

/**
 * Raw input consumed by Shift Hours Calculation.
 *
 * Input crudo consumido por Shift Hours Calculation.
 *
 * PostgreSQL owns all timezone-sensitive day/week/holiday boundaries.
 * Kotlin only consumes absolute UTC Instants.
 *
 * PostgreSQL es dueño de todas las fronteras de día/semana/holiday
 * sensibles al timezone. Kotlin solamente consume Instants UTC absolutos.
 */
data class ShiftHoursCalculationInput(
    val shiftId: UUID,
    val companyId: UUID,
    val branchId: UUID,
    val clientId: UUID,
    val locationId: UUID,
    val employeeId: UUID?,

    val locationTimezone: String,
    val locationState: String?,

    val scheduledStartUtc: Instant,
    val scheduledEndUtc: Instant,
    val scheduledDayStartUtc: Instant,
    val scheduledDayEndUtc: Instant,
    val scheduledDayBoundariesUtc: List<Instant> = emptyList(),
    val scheduledWeekBoundariesUtc: List<Instant> = emptyList(),

    val employeeClockInUtc: Instant?,
    val employeeClockOutUtc: Instant?,

    val payrollClockInUtc: Instant?,
    val payrollClockOutUtc: Instant?,
    val payrollDayStartUtc: Instant?,
    val payrollDayEndUtc: Instant?,
    val payrollDayBoundariesUtc: List<Instant> = emptyList(),
    val payrollWeekBoundariesUtc: List<Instant> = emptyList(),

    val billingClockInUtc: Instant?,
    val billingClockOutUtc: Instant?,
    val billingDayStartUtc: Instant?,
    val billingDayEndUtc: Instant?,
    val billingDayBoundariesUtc: List<Instant> = emptyList(),
    val billingWeekBoundariesUtc: List<Instant> = emptyList(),

    val breaks: List<ShiftHoursBreakInput>,
    val holidays: List<ShiftHoursHolidayInput> = emptyList(),
    val overtimeRules: ShiftHoursOvertimeRulesInput?,
    val operationalWeek: ShiftHoursOperationalWeekInput,

    val payrollSplitDay: Boolean,
    val billingSplitDay: Boolean,

    val lifecycleStatus: String,
    val publicationStatus: String,
    val isTargetShift: Boolean,
) {
    init {
        require(scheduledEndUtc > scheduledStartUtc) {
            "Scheduled Shift interval must be positive."
        }

        validateBoundaries(
            name = "scheduledDayBoundariesUtc",
            boundaries = scheduledDayBoundariesUtc,
            start = scheduledStartUtc,
            end = scheduledEndUtc,
        )
        validateBoundaries(
            name = "scheduledWeekBoundariesUtc",
            boundaries = scheduledWeekBoundariesUtc,
            start = scheduledStartUtc,
            end = scheduledEndUtc,
        )

        validateOptionalTimeline(
            name = "Payroll",
            start = payrollClockInUtc,
            end = payrollClockOutUtc,
            dayBoundaries = payrollDayBoundariesUtc,
            weekBoundaries = payrollWeekBoundariesUtc,
        )

        validateOptionalTimeline(
            name = "Billing",
            start = billingClockInUtc,
            end = billingClockOutUtc,
            dayBoundaries = billingDayBoundariesUtc,
            weekBoundaries = billingWeekBoundariesUtc,
        )
    }

    private fun validateOptionalTimeline(
        name: String,
        start: Instant?,
        end: Instant?,
        dayBoundaries: List<Instant>,
        weekBoundaries: List<Instant>,
    ) {
        if (start == null || end == null) {
            require(start == null && end == null) {
                "$name clock range must either provide both boundaries or neither."
            }
            require(dayBoundaries.isEmpty() && weekBoundaries.isEmpty()) {
                "$name boundaries cannot exist without a complete clock range."
            }
            return
        }

        require(end > start) { "$name clock range must be positive." }
        validateBoundaries("${name}DayBoundariesUtc", dayBoundaries, start, end)
        validateBoundaries("${name}WeekBoundariesUtc", weekBoundaries, start, end)
    }

    private fun validateBoundaries(
        name: String,
        boundaries: List<Instant>,
        start: Instant,
        end: Instant,
    ) {
        require(boundaries == boundaries.distinct().sorted()) {
            "$name must be unique and ordered."
        }
        require(boundaries.all { it > start && it < end }) {
            "$name must contain only boundaries strictly inside the timeline."
        }
    }
}
