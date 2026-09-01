package com.modules.schedule.shift.hours_calculation.model

import java.time.LocalDate
import java.util.UUID

/**
 * Raw Holiday configuration associated with the
 * historical Contract Version used for this Shift.
 *
 * Holidays will not participate in the first version
 * of the hours calculation engine.
 */
data class ShiftHoursHolidayInput(

    val holidayId: UUID,

    val name: String,

    val date: LocalDate?,

    val year: Int?,

    val active: Boolean,

    val rateType: String?,
)