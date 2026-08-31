package com.modules.operations.coverage

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

/**
 * Explains why a Shift currently requires operational coverage.
 */
@Serializable
enum class CoverageReason {

    /**
     * The Shift currently has no assigned Employee.
     */
    UNASSIGNED,

    /**
     * The originally assigned Employee reported that they cannot work
     * the Shift.
     */
    CALL_OUT,

    /**
     * Operations explicitly decided that the currently assigned Employee
     * must be replaced.
     */
    REPLACEMENT_REQUIRED,
}

/**
 * Current lifecycle state of a Coverage Case.
 */

@Serializable
enum class CoverageStatus {

    /**
     * The Shift still requires coverage.
     */
    OPEN,

    /**
     * A replacement Employee has been assigned successfully.
     */
    COVERED,

    /**
     * Operations closed the Coverage Case without assigning a replacement.
     */
    CANCELLED,
}

/**
 * Persistent operational record describing one Shift coverage workflow.
 *
 * This record preserves the original Employee and the eventual replacement
 * even after ShiftsTable.employeeId changes.
 */
data class CoverageCase(
    val id: UUID,

    val companyId: UUID,
    val branchId: UUID,
    val shiftId: UUID,

    val reason: CoverageReason,
    val status: CoverageStatus,

    val originalEmployeeId: UUID?,
    val replacementEmployeeId: UUID?,

    val openedAt: Instant,
    val openedByEmployeeId: UUID,

    val coveredAt: Instant?,
    val coveredByEmployeeId: UUID?,

    val cancelledAt: Instant?,
    val cancelledByEmployeeId: UUID?,

    val notes: String?,

    val createdAt: Instant,
    val updatedAt: Instant,
)

/**
 * Read model used by Coverage History.
 *
 * Unlike CoverageCase, this projection also includes the related Shift,
 * Branch, Client, Location, Site and Employee information needed by the
 * administrative history screen.
 */
data class CoverageHistoryItem(
    val id: UUID,
    val shiftId: UUID,

    val reason: CoverageReason,
    val status: CoverageStatus,

    val shiftStartLocalDateTime:
    java.time.LocalDateTime,

    val shiftEndLocalDateTime:
    java.time.LocalDateTime,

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

    val replacementEmployeeId: UUID?,
    val replacementEmployeeNumber: String?,
    val replacementEmployeeFirstName: String?,
    val replacementEmployeeLastName: String?,

    val openedAt: Instant,
    val openedByEmployeeId: UUID,
    val openedByEmployeeNumber: String?,
    val openedByEmployeeFirstName: String?,
    val openedByEmployeeLastName: String?,

    val coveredAt: Instant?,
    val coveredByEmployeeId: UUID?,
    val coveredByEmployeeNumber: String?,
    val coveredByEmployeeFirstName: String?,
    val coveredByEmployeeLastName: String?,

    val cancelledAt: Instant?,
    val cancelledByEmployeeId: UUID?,
    val cancelledByEmployeeNumber: String?,
    val cancelledByEmployeeFirstName: String?,
    val cancelledByEmployeeLastName: String?,

    val notes: String?,
)

/**
 * Paginated Coverage History result returned by the repository/service layer.
 */
data class CoverageHistoryPage(
    val items: List<CoverageHistoryItem>,
    val page: Int,
    val pageSize: Int,
    val totalItems: Long,
)