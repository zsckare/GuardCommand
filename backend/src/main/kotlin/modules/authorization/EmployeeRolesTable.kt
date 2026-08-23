package com.modules.authorization

import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID

object EmployeeRolesTable : Table("employee_roles") {

    val employeeId =
        javaUUID("employee_id")
            .references(EmployeesTable.id)

    val roleId =
        javaUUID("role_id")
            .references(RolesTable.id)

    override val primaryKey =
        PrimaryKey(
            employeeId,
            roleId
        )
}