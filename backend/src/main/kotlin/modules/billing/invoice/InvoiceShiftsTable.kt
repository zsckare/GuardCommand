package com.modules.billing.invoice

import com.modules.company.CompaniesTable
import com.modules.employee.EmployeesTable
import com.modules.schedule.shift.ShiftsTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object InvoiceShiftsTable : Table("invoice_shifts") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val invoiceLocationId =
        javaUUID("invoice_location_id")
            .references(InvoiceLocationsTable.id)

    val shiftId =
        javaUUID("shift_id")
            .references(ShiftsTable.id)

    val employeeId =
        javaUUID("employee_id")
            .references(EmployeesTable.id)
            .nullable()

    val employeeName = varchar("employee_name", 250).nullable()

    val shiftDate = date("shift_date")
    val shiftStartUtc = timestampWithTimeZone("shift_start_utc")
    val shiftEndUtc = timestampWithTimeZone("shift_end_utc")

    val regularHours = decimal("regular_hours", precision = 10, scale = 4)
    val overtimeHours = decimal("overtime_hours", precision = 10, scale = 4)
    val doubleTimeHours = decimal("double_time_hours", precision = 10, scale = 4)
    val holidayHours = decimal("holiday_hours", precision = 10, scale = 4)

    val baseBillRate = decimal("base_bill_rate", precision = 14, scale = 4)

    val overtimeMultiplier = decimal("overtime_multiplier", precision = 8, scale = 4)
    val doubleTimeMultiplier = decimal("double_time_multiplier", precision = 8, scale = 4)
    val holidayMultiplier = decimal("holiday_multiplier", precision = 8, scale = 4)

    val subtotal = decimal("subtotal", precision = 14, scale = 2)

    val createdAt = timestampWithTimeZone("created_at")
    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}
