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