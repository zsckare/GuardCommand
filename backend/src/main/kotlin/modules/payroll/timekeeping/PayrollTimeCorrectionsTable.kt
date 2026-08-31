package com.modules.payroll.timekeeping

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/**
 * Immutable audit log for administrative Payroll time corrections.
 *
 * The current Payroll clock state remains on ShiftsTable. This table preserves
 * the before/after values, reason, actor, and real recorded time.
 */
object PayrollTimeCorrectionsTable :
    Table("payroll_time_corrections") {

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

    val previousPayrollClockInUtc =
        timestampWithTimeZone(
            "previous_payroll_clock_in_utc",
        ).nullable()

    val previousPayrollClockOutUtc =
        timestampWithTimeZone(
            "previous_payroll_clock_out_utc",
        ).nullable()

    val newPayrollClockInUtc =
        timestampWithTimeZone(
            "new_payroll_clock_in_utc",
        )

    val newPayrollClockOutUtc =
        timestampWithTimeZone(
            "new_payroll_clock_out_utc",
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
