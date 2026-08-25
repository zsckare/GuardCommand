package com.modules.contract

import java.time.LocalDate
import java.time.Instant
import java.util.UUID

data class ContractHoliday(
    val id: UUID,
    val companyId: UUID,
    val contractVersionId: UUID,
    val holidayId: UUID,

    val rateType: ContractHolidayRateType,

    val createdAt: Instant,
    val updatedAt: Instant,
)
data class ContractHolidayDetail(
    val contractHoliday: ContractHoliday,
    val holidayName: String,
    val holidayDate: LocalDate,
)