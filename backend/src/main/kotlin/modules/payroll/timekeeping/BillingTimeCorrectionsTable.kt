package com.modules.payroll.timekeeping

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/**
 * Immutable audit log for administrative Billing time corrections.
 *
 * Billing corrections are intentionally separate from Payroll corrections
 * because they affect a different financial responsibility and permission.
 */
object BillingTimeCorrectionsTable :
    Table("billing_time_corrections") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val branchId =
        javaUUID("branch_id")

    val shiftId =
        javaUUID("shift_id")

    val employeeId =
        javaUUID("employee_id")

    val previousBillingClockInUtc =
        timestampWithTimeZone(
            "previous_billing_clock_in_utc",
        ).nullable()

    val previousBillingClockOutUtc =
        timestampWithTimeZone(
            "previous_billing_clock_out_utc",
        ).nullable()

    val newBillingClockInUtc =
        timestampWithTimeZone(
            "new_billing_clock_in_utc",
        )

    val newBillingClockOutUtc =
        timestampWithTimeZone(
            "new_billing_clock_out_utc",
        )

    val reason =
        text("reason")

    val performedByEmployeeId =
        javaUUID(
            "performed_by_employee_id",
        )

    val recordedAt =
        timestampWithTimeZone(
            "recorded_at",
        )

    override val primaryKey =
        PrimaryKey(id)
}
