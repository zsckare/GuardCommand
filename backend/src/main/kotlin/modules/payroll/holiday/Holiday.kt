package com.modules.payroll.holiday

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class Holiday(
    val id: UUID,
    val companyId: UUID,

    val name: String,
    val date: LocalDate,
    val year: Int,
    val active: Boolean,

    val createdAt: Instant,
    val updatedAt: Instant,
)