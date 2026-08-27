// EmployeeAvailabilityDtos.kt
package com.modules.employeeavailability

import kotlinx.serialization.Serializable

@Serializable
data class EmployeeAvailabilityRuleRequest(
    val dayOfWeek: String,
    val startTime: String,
    val endTime: String,
)

@Serializable
data class UpdateEmployeeAvailabilityRequest(
    val rules:
    List<EmployeeAvailabilityRuleRequest>,
)

@Serializable
data class EmployeeAvailabilityRuleResponse(
    val id: String,
    val dayOfWeek: String,
    val startTime: String,
    val endTime: String,
)

@Serializable
data class EmployeeAvailabilityResponse(
    val employeeId: String,

    /*
     * Empty means that no recurring Availability
     * has been configured and therefore the
     * Employee is available by default.
     */
    val rules:
    List<EmployeeAvailabilityRuleResponse>,
)

@Serializable
data class EmployeeAvailabilityExceptionWindowRequest(
    val startTime: String,
    val endTime: String,
)

@Serializable
data class UpdateEmployeeAvailabilityExceptionRequest(
    val available: Boolean,

    /*
     * available = false
     * -> windows must be empty.
     *
     * available = true
     * -> one or more windows.
     */
    val windows:
    List<EmployeeAvailabilityExceptionWindowRequest> =
        emptyList(),
)

@Serializable
data class EmployeeAvailabilityExceptionWindowResponse(
    val id: String,
    val startTime: String,
    val endTime: String,
)

@Serializable
data class EmployeeAvailabilityExceptionResponse(
    val employeeId: String,
    val date: String,
    val available: Boolean,

    val windows:
    List<EmployeeAvailabilityExceptionWindowResponse>,
)
@Serializable
data class EmployeeAvailabilityCheckResponse(
    val employeeId: String,
    val startLocalDateTime: String,
    val endLocalDateTime: String,
    val available: Boolean,
)