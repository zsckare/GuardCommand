package com.modules.operations.coverage

import java.time.LocalDateTime
import java.util.UUID

/**
 * Read model used by the Dispatch / Coverage Board.
 *
 * A board item can represent:
 *
 * 1. A persisted Coverage Case, such as CALL_OUT or REPLACEMENT_REQUIRED.
 * 2. An implicit coverage requirement produced by an unassigned Shift.
 *
 * For implicit UNASSIGNED items, coverageCaseId is null.
 */
data class CoverageBoardItem(
    val coverageCaseId: UUID?,
    val shiftId: UUID,
    val reason: CoverageReason,
    val status: CoverageStatus,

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

    /**
     * Only populated for persisted Coverage Cases.
     *
     * Implicit UNASSIGNED items do not have an openedAt value because
     * no Coverage Case has been created yet.
     */
    val openedAt: String?,

    val notes: String?,
)