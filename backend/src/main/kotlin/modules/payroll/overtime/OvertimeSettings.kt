package com.modules.payroll.overtime

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class OvertimeSettings(
    val id: UUID,
    val companyId: UUID,
    val stateId: UUID,

    val dailyOvertimeActive: Boolean,
    val dailyOvertimeMinimumHours: BigDecimal,
    val dailyOvertimeMultiplier: BigDecimal,

    val dailyDoubleOvertimeActive: Boolean,
    val dailyDoubleOvertimeMinimumHours: BigDecimal,
    val dailyDoubleOvertimeMultiplier: BigDecimal,

    val weeklyOvertimeActive: Boolean,
    val weeklyOvertimeMinimumHours: BigDecimal,
    val weeklyOvertimeMultiplier: BigDecimal,

    val weeklyDoubleOvertimeActive: Boolean,
    val weeklyDoubleOvertimeMinimumHours: BigDecimal,
    val weeklyDoubleOvertimeMultiplier: BigDecimal,

    val seventhDayOvertimeActive: Boolean,
    val seventhDayOvertimeMinimumHours: BigDecimal,
    val seventhDayOvertimeMultiplier: BigDecimal,

    val seventhDayDoubleOvertimeActive: Boolean,
    val seventhDayDoubleOvertimeMinimumHours: BigDecimal,
    val seventhDayDoubleOvertimeMultiplier: BigDecimal,

    val allowPyramidOvertime: Boolean,

    val createdAt: Instant,
    val updatedAt: Instant,
)