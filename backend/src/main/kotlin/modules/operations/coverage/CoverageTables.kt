package com.modules.operations.coverage

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/**
 * Persistent workflow state for operational Shift coverage.
 *
 * The Shift remains the source of truth for the actual Employee assignment.
 * This table stores why coverage was required and how that coverage workflow
 * was resolved.
 */
object ShiftCoverageCasesTable :
    Table("shift_coverage_cases") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val branchId =
        javaUUID("branch_id")

    val shiftId =
        javaUUID("shift_id")

    val reason =
        varchar(
            "reason",
            40,
        )

    val status =
        varchar(
            "status",
            30,
        )

    /**
     * Employee assigned when the Coverage Case was opened.
     *
     * null is valid for an UNASSIGNED Shift.
     */
    val originalEmployeeId =
        javaUUID(
            "original_employee_id",
        ).nullable()

    /**
     * Employee eventually assigned to cover the Shift.
     */
    val replacementEmployeeId =
        javaUUID(
            "replacement_employee_id",
        ).nullable()

    val openedAt =
        timestampWithTimeZone(
            "opened_at",
        )

    val openedByEmployeeId =
        javaUUID(
            "opened_by_employee_id",
        )

    val coveredAt =
        timestampWithTimeZone(
            "covered_at",
        ).nullable()

    val coveredByEmployeeId =
        javaUUID(
            "covered_by_employee_id",
        ).nullable()

    val cancelledAt =
        timestampWithTimeZone(
            "cancelled_at",
        ).nullable()

    val cancelledByEmployeeId =
        javaUUID(
            "cancelled_by_employee_id",
        ).nullable()

    val notes =
        text("notes")
            .nullable()

    val createdAt =
        timestampWithTimeZone(
            "created_at",
        )

    val updatedAt =
        timestampWithTimeZone(
            "updated_at",
        )

    override val primaryKey =
        PrimaryKey(id)
}