package com.modules.schedule.shift

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ShiftsTable :
    Table("shifts") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val branchId =
        javaUUID("branch_id")

    val clientId =
        javaUUID("client_id")

    val locationId =
        javaUUID("location_id")

    val siteId =
        javaUUID("site_id")
            .nullable()

    /*
     * NULL = Open Shift.
     */
    val employeeId =
        javaUUID("employee_id")
            .nullable()

    /*
     * NULL = standalone Shift.
     */
    val shiftSeriesId =
        javaUUID("shift_series_id")
            .nullable()

    /*
     * Scheduled local Location time.
     */
    val startLocalDateTime =
        datetime(
            "start_local_datetime"
        )

    val endLocalDateTime =
        datetime(
            "end_local_datetime"
        )

    /*
     * Employee actual clocks.
     */
    val employeeClockInUtc =
        timestampWithTimeZone(
            "employee_clockin_utc"
        )
            .nullable()

    val employeeClockOutUtc =
        timestampWithTimeZone(
            "employee_clockout_utc"
        )
            .nullable()

    /*
     * Payroll clocks.
     */
    val payrollClockInUtc =
        timestampWithTimeZone(
            "payroll_clockin_utc"
        )
            .nullable()

    val payrollClockOutUtc =
        timestampWithTimeZone(
            "payroll_clockout_utc"
        )
            .nullable()

    /*
     * Billing clocks.
     */
    val billingClockInUtc =
        timestampWithTimeZone(
            "billing_clockin_utc"
        )
            .nullable()

    val billingClockOutUtc =
        timestampWithTimeZone(
            "billing_clockout_utc"
        )
            .nullable()

    val billableOt =
        bool(
            "billable_ot"
        )

    val billableOnly =
        bool(
            "billable_only"
        )

    val publicationStatus =
        varchar(
            "publication_status",
            20,
        )

    val lifecycleStatus =
        varchar(
            "lifecycle_status",
            20,
        )

    val notes =
        text("notes")
            .nullable()

    val version =
        long("version")

    val createdByEmployeeId =
        javaUUID(
            "created_by_employee_id"
        )

    val updatedByEmployeeId =
        javaUUID(
            "updated_by_employee_id"
        )

    val publishedByEmployeeId =
        javaUUID(
            "published_by_employee_id"
        )
            .nullable()

    val publishedAt =
        timestampWithTimeZone(
            "published_at"
        )
            .nullable()

    val employeeConfirmedAt =
        timestampWithTimeZone(
            "employee_confirmed_at"
        )
            .nullable()

    val employeeConfirmedVersion =
        long(
            "employee_confirmed_version"
        )
            .nullable()

    val cancelledAt =
        timestampWithTimeZone(
            "cancelled_at"
        )
            .nullable()

    val createdAt =
        timestampWithTimeZone(
            "created_at"
        )

    val updatedAt =
        timestampWithTimeZone(
            "updated_at"
        )

    override val primaryKey =
        PrimaryKey(id)
}