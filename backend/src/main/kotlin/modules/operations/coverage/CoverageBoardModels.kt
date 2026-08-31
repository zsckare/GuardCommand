package com.modules.operations.coverage

import java.time.LocalDateTime
import java.util.UUID

/**
 * Read model used by the Dispatch / Coverage board.
 *
 * CoverageCase remains the domain model for the Coverage workflow.
 * This model enriches an OPEN Coverage Case with the operational
 * information required by the Dispatch UI.
 */
data class CoverageBoardItem(
    val coverageCase: CoverageCase,

    val shiftStartLocalDateTime: LocalDateTime,
    val shiftEndLocalDateTime: LocalDateTime,

    val branchId: UUID,
    val branchCode: String,
    val branchName: String,

    val clientId: UUID,
    val clientName: String,

    val locationId: UUID,
    val locationName: String,
    val locationTimezone: String?,

    val siteId: UUID?,
    val siteName: String?,

    val originalEmployeeId: UUID?,
    val originalEmployeeNumber: String?,
    val originalEmployeeFirstName: String?,
    val originalEmployeeLastName: String?,
)