package com.modules.employee.branchaccess

import java.time.Instant
import java.util.UUID

data class EmployeeBranchAccess(
    val id: UUID,
    val companyId: UUID,
    val employeeId: UUID,
    val branchId: UUID,
    val createdAt: Instant,
)