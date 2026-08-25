package com.modules.employee.branchaccess

import kotlinx.serialization.Serializable

@Serializable
data class EmployeeBranchAccessResponse(
    val branchIds: List<String>,
)

@Serializable
data class UpdateEmployeeBranchAccessRequest(
    val branchIds: List<String>,
)