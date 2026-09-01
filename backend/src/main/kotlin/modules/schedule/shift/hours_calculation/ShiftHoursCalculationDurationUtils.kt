package com.modules.schedule.shift.hours_calculation

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Shared duration conversions used by the Shift Hours Calculation engine.
 *
 * The calculation engine uses seconds as its internal temporal unit.
 */
internal object ShiftHoursCalculationDurationUtils {

    private val SECONDS_PER_HOUR =
        BigDecimal("3600")

    /**
     * Converts a decimal-hour configuration value into seconds.
     *
     * Examples:
     *
     * 8    hours -> 28,800 seconds
     * 8.5  hours -> 30,600 seconds
     * 12   hours -> 43,200 seconds
     *
     * Overtime configuration is expected to ultimately represent a whole
     * number of seconds. HALF_UP provides deterministic behavior if the
     * configured decimal contains greater precision.
     */
    fun hoursToSeconds(
        hours: BigDecimal?,
    ): Long? {

        if (hours == null) {
            return null
        }

        require(hours >= BigDecimal.ZERO) {
            "Hour configuration cannot be negative."
        }

        return hours
            .multiply(SECONDS_PER_HOUR)
            .setScale(
                0,
                RoundingMode.HALF_UP,
            )
            .longValueExact()
    }
}