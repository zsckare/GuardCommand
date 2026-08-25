package com.modules.contract

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ContractVersion(
    val id: UUID,
    val companyId: UUID,
    val contractId: UUID,

    val version: Int,
    val status: ContractVersionStatus,

    val invoiceGenerationFrequency:
    InvoiceGenerationFrequency,

    val invoiceGenerationMode:
    InvoiceGenerationMode,

    val allowEarlyCheckIn: Boolean,

    val overtimeMultiplier: BigDecimal,
    val doubleTimeMultiplier: BigDecimal,

    val effectiveDate: LocalDate?,

    val createdAt: Instant,
    val updatedAt: Instant,
)