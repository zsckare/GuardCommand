package com.modules.employee.branchaccess

import com.modules.branch.BranchesTable
import com.modules.company.CompaniesTable
import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object EmployeeBranchAccessTable :
    Table("employee_branch_access") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val employeeId =
        javaUUID("employee_id")
            .references(
                EmployeesTable.id
            )

    val branchId =
        javaUUID("branch_id")
            .references(
                BranchesTable.id
            )

    val createdAt =
        timestampWithTimeZone(
            "created_at"
        )

    override val primaryKey =
        PrimaryKey(id)
}