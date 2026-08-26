package com.modules.schedule.breaktype

import java.time.Instant
import java.util.UUID

data class BreakType(
    val id: UUID,
    val companyId: UUID,

    val code: String,
    val name: String,

    val payrollTreatment:
    BreakTreatment,

    val billingTreatment:
    BreakTreatment,

    val defaultDurationMinutes: Int?,

    val status:
    BreakTypeStatus,

    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class BreakTreatment {
    NONE,
    BASE,
    WORK,
}

enum class BreakTypeStatus {
    ACTIVE,
    INACTIVE,
}