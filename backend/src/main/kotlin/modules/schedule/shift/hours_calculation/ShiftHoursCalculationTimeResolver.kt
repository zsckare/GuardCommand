package com.modules.schedule.shift.hours_calculation

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Resolves the effective time interval used by Shift Hours Calculation.
 *
 * Attendance answers whether Payroll work actually occurred.
 * Payroll clocks answer which time Payroll should calculate.
 * Billing clocks answer which time Billing should calculate.
 *
 * Scheduled time remains the projection fallback.
 */
class ShiftHoursCalculationTimeResolver {

    fun resolvePayroll(
        shift: ShiftHoursCalculationPayrollShift,
    ): ShiftHoursCalculationTimeInterval {

        val input =
            shift.input

        val payrollClockIn =
            input.payrollClockInUtc

        val payrollClockOut =
            input.payrollClockOutUtc

        if (
            shift.worked &&
            payrollClockIn != null &&
            payrollClockOut != null
        ) {
            return createActualInterval(
                shift = input,
                clockInUtc = payrollClockIn,
                clockOutUtc = payrollClockOut,
                source =
                    ShiftHoursCalculationTimeSource
                        .PAYROLL_CLOCKS,
            )
        }

        return createProjectedInterval(
            shift = input,
        )
    }

    fun resolveBilling(
        shift: ShiftHoursCalculationBillingShift,
    ): ShiftHoursCalculationTimeInterval {

        val input =
            shift.input

        val billingClockIn =
            input.billingClockInUtc

        val billingClockOut =
            input.billingClockOutUtc

        if (
            billingClockIn != null &&
            billingClockOut != null
        ) {
            return createActualInterval(
                shift = input,
                clockInUtc = billingClockIn,
                clockOutUtc = billingClockOut,
                source =
                    ShiftHoursCalculationTimeSource
                        .BILLING_CLOCKS,
            )
        }

        return createProjectedInterval(
            shift = input,
        )
    }

    private fun createActualInterval(
        shift: ShiftHoursCalculationInput,
        clockInUtc: Instant,
        clockOutUtc: Instant,
        source: ShiftHoursCalculationTimeSource,
    ): ShiftHoursCalculationTimeInterval {

        require(
            clockOutUtc >
                    clockInUtc
        ) {
            "Shift '${shift.shiftId}' has an invalid $source clock range."
        }

        val zoneId =
            resolveZoneId(
                shift
            )

        val startLocal =
            clockInUtc
                .atZone(
                    zoneId
                )
                .toLocalDateTime()

        val endLocal =
            clockOutUtc
                .atZone(
                    zoneId
                )
                .toLocalDateTime()

        require(
            endLocal >
                    startLocal
        ) {
            "Shift '${shift.shiftId}' produced an invalid local $source range."
        }

        return ShiftHoursCalculationTimeInterval(
            startLocal = startLocal,
            endLocal = endLocal,
            source = source,
            status =
                ShiftHoursCalculationTimeStatus
                    .ACTUAL,
        )
    }

    private fun createProjectedInterval(
        shift: ShiftHoursCalculationInput,
    ): ShiftHoursCalculationTimeInterval {

        require(
            shift.scheduledEndLocal >
                    shift.scheduledStartLocal
        ) {
            "Shift '${shift.shiftId}' has an invalid scheduled range."
        }

        return ShiftHoursCalculationTimeInterval(
            startLocal =
                shift.scheduledStartLocal,
            endLocal =
                shift.scheduledEndLocal,
            source =
                ShiftHoursCalculationTimeSource
                    .SCHEDULED,
            status =
                ShiftHoursCalculationTimeStatus
                    .PROJECTED,
        )
    }

    private fun resolveZoneId(
        shift: ShiftHoursCalculationInput,
    ): ZoneId {

        val timezone =
            shift.locationTimezone
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }
                ?: error(
                    "Shift '${shift.shiftId}' does not have a Location timezone."
                )

        return try {
            ZoneId.of(
                timezone
            )
        } catch (
            exception: Exception
        ) {
            throw IllegalStateException(
                "Shift '${shift.shiftId}' has invalid Location timezone '$timezone'.",
                exception,
            )
        }
    }
}

data class ShiftHoursCalculationTimeInterval(
    val startLocal: LocalDateTime,
    val endLocal: LocalDateTime,
    val source: ShiftHoursCalculationTimeSource,
    val status: ShiftHoursCalculationTimeStatus,
) {
    val isActual: Boolean
        get() =
            status ==
                    ShiftHoursCalculationTimeStatus
                        .ACTUAL

    val isProjected: Boolean
        get() =
            status ==
                    ShiftHoursCalculationTimeStatus
                        .PROJECTED
}

enum class ShiftHoursCalculationTimeSource {
    SCHEDULED,
    PAYROLL_CLOCKS,
    BILLING_CLOCKS,
}

enum class ShiftHoursCalculationTimeStatus {
    ACTUAL,
    PROJECTED,
}
