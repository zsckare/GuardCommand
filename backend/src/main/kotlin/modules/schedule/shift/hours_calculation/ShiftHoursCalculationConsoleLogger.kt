package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Development logger for Shift Hours Calculation.
 *
 * Logger de desarrollo para Shift Hours Calculation.
 */
class ShiftHoursCalculationConsoleLogger {

    fun log(
        shift: ShiftHoursCalculationInput,
        result: ShiftHoursCalculationResult,
    ) {
        println()
        println("============================================================")
        println("SHIFT HOURS CALCULATION")
        println("============================================================")
        println("Shift:       ${shift.shiftId}")
        println("Employee:    ${shift.employeeId ?: "UNASSIGNED"}")
        println("Location:    ${shift.locationId}")
        println("Timezone:    ${shift.locationTimezone}")
        println("Scheduled:   ${shift.scheduledStartUtc} -> ${shift.scheduledEndUtc}")
        println("Publication: ${shift.publicationStatus}")
        println("Lifecycle:   ${shift.lifecycleStatus}")
        println()

        logOvertimeRules(shift)
        println()
        logSegments(result)
        println()
        logAccumulation(result)
        println()
        logTotals(result)

        println("============================================================")
        println()
    }

    private fun logOvertimeRules(shift: ShiftHoursCalculationInput) {
        println("OVERTIME RULES")
        println("------------------------------------------------------------")
        val rules = shift.overtimeRules
        if (rules == null) {
            println("No overtime rules configured.")
            return
        }

        println("Daily OT Active:        ${rules.dailyOtActive}")
        println("Daily OT Threshold:     ${rules.dailyOtMinHours ?: "-"}")
        println("Daily Double Active:    ${rules.dailyDoubleOtActive}")
        println("Daily Double Threshold: ${rules.dailyDoubleOtMinHours ?: "-"}")
        println("Weekly OT Active:       ${rules.weeklyOtActive}")
        println("Weekly OT Threshold:    ${rules.weeklyOtMinHours ?: "-"}")
        println("Weekly Double Active:   ${rules.weeklyDoubleOtActive}")
        println("Weekly Double Threshold: ${rules.weeklyDoubleOtMinHours ?: "-"}")
        println("Seventh Day OT Active:  ${rules.seventhDayOtActive}")
        println("Seventh Day Threshold:  ${rules.seventhDayOtMinHours ?: "-"}")
        println("7th Day Double Active:  ${rules.seventhDayDoubleOtActive}")
        println("7th Day Double Threshold: ${rules.seventhDayDoubleOtMinHours ?: "-"}")
        println("Pyramid OT:             ${rules.allowPyramidOt}")
    }

    private fun logSegments(result: ShiftHoursCalculationResult) {
        println("SEGMENTS")
        println("------------------------------------------------------------")
        if (result.segments.isEmpty()) {
            println("No segments.")
            return
        }

        result.segments.forEachIndexed { index, segment ->
            println("#${index + 1}")
            println("  Type:            ${segment.type}")
            println("  Classifications: ${segment.classifications.joinToString()}")
            println("  Basis:           ${segment.basis}")
            println("  OT Eligible:     ${segment.overtimeEligible}")
            println("  Start:           ${segment.start}")
            println("  End:             ${segment.end}")
            println("  Seconds:         ${segment.durationSeconds}")
            println("  Hours:           ${formatHours(segment.durationSeconds)}")
            println()
        }
    }

    private fun logAccumulation(result: ShiftHoursCalculationResult) {
        println("ACCUMULATION")
        println("------------------------------------------------------------")

        if (result.dailyAccumulations.isNotEmpty()) {
            println("Daily:")
            result.dailyAccumulations.forEachIndexed { index, daily ->
                println()
                println("  Day #${index + 1}")
                println("  Calculation Day Start: ${daily.calculationDayStartUtc}")
                printSnapshot("  Before", daily.before.workedSeconds, daily.before.projectedSeconds)
                printSnapshot("  After", daily.after.workedSeconds, daily.after.projectedSeconds)
                println("  Contributed: ${formatHours(daily.contributedSeconds)}h")
            }
        } else {
            printSnapshot(
                "Daily Before",
                result.dailyAccumulationBefore.workedSeconds,
                result.dailyAccumulationBefore.projectedSeconds,
            )
            printSnapshot(
                "Daily After",
                result.dailyAccumulationAfter.workedSeconds,
                result.dailyAccumulationAfter.projectedSeconds,
            )
        }

        println()

        if (result.weeklyAccumulations.isNotEmpty()) {
            println("Weekly:")
            result.weeklyAccumulations.forEachIndexed { index, weekly ->
                println()
                println("  Week #${index + 1}")
                println("  Operational Week Start: ${weekly.operationalWeekStartUtc}")
                printSnapshot("  Before", weekly.before.workedSeconds, weekly.before.projectedSeconds)
                printSnapshot("  After", weekly.after.workedSeconds, weekly.after.projectedSeconds)
                println("  Contributed: ${formatHours(weekly.contributedSeconds)}h")
            }
        } else {
            printSnapshot(
                "Weekly Before",
                result.weeklyAccumulationBefore.workedSeconds,
                result.weeklyAccumulationBefore.projectedSeconds,
            )
            printSnapshot(
                "Weekly After",
                result.weeklyAccumulationAfter.workedSeconds,
                result.weeklyAccumulationAfter.projectedSeconds,
            )
        }
    }

    private fun printSnapshot(
        label: String,
        worked: Long,
        projected: Long,
    ) {
        println("$label:")
        println("    Worked:    ${formatHours(worked)}h")
        println("    Projected: ${formatHours(projected)}h")
        println("    Total:     ${formatHours(worked + projected)}h")
    }

    private fun logTotals(result: ShiftHoursCalculationResult) {
        println("TOTALS")
        println("------------------------------------------------------------")
        println("Regular:          ${formatHours(result.regularSeconds)}h")
        println("Base:             ${formatHours(result.baseSeconds)}h")
        println("Daily OT:         ${formatHours(result.dailyOvertimeSeconds)}h")
        println("Daily Double OT:  ${formatHours(result.dailyDoubleOvertimeSeconds)}h")
        println("Weekly OT:        ${formatHours(result.weeklyOvertimeSeconds)}h")
        println("Weekly Double OT: ${formatHours(result.weeklyDoubleOvertimeSeconds)}h")
        println("Seventh Day OT:   ${formatHours(result.seventhDayOvertimeSeconds)}h")
        println("7th Day Double:   ${formatHours(result.seventhDayDoubleOvertimeSeconds)}h")
        println("Holiday Overlay:  ${formatHours(result.holidaySeconds)}h")
        println("Physical Total:   ${formatHours(result.totalSeconds)}h")
    }

    private fun formatHours(seconds: Long): String {
        if (seconds == 0L) return "0"
        return BigDecimal.valueOf(seconds)
            .divide(BigDecimal.valueOf(3600L), 4, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }
}
