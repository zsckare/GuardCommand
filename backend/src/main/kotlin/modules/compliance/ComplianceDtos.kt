package com.modules.compliance

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CredentialTypeResponse(
    val id: String,
    val name: String,
    val description: String?,
    val requiresExpiration: Boolean,
    val warningDaysBeforeExpiration: Int,
    val active: Boolean,
)

@Serializable
data class CreateCredentialTypeRequest(
    val name: String,
    val description: String? = null,
    val requiresExpiration: Boolean = true,
    val warningDaysBeforeExpiration: Int = 30,
)

@Serializable
data class EmployeeCredentialResponse(
    val id: String,
    val employeeId: String,
    val credentialTypeId: String,
    val credentialTypeName: String,
    val credentialNumber: String?,
    val issuedDate: String?,
    val expirationDate: String?,
    val issuingAuthority: String?,
    val status: String,
    val notes: String?,
    val originalFileName: String? = null,
    val documentContentType: String? = null,
    val hasDocument: Boolean = false,
)

@Serializable
data class CreateEmployeeCredentialRequest(
    val employeeId: String,
    val credentialTypeId: String,
    val credentialNumber: String? = null,
    val issuedDate: String? = null,
    val expirationDate: String? = null,
    val issuingAuthority: String? = null,
    val status: String = "ACTIVE",
    val notes: String? = null,
)

@Serializable
data class AssignmentRequirementResponse(
    val id: String,
    val credentialTypeId: String,
    val credentialTypeName: String,
    val locationId: String?,
    val siteId: String?,
    val requirementLevel: String,
)

@Serializable
data class CreateAssignmentRequirementRequest(
    val credentialTypeId: String,
    val locationId: String? = null,
    val siteId: String? = null,
    val requirementLevel: String = "REQUIRED",
)

@Serializable
data class ComplianceIssueResponse(
    val employeeId: String,
    val employeeName: String,
    val credentialTypeId: String,
    val credentialTypeName: String,
    val issue: String,
    val expirationDate: String? = null,
)

@Serializable
data class ComplianceDashboardResponse(
    val expiredCount: Int,
    val expiring7DaysCount: Int,
    val expiring30DaysCount: Int,
    val expiring90DaysCount: Int,
    val issues: List<ComplianceIssueResponse>,
)

@Serializable
data class MissingCredentialReason(
    val credentialTypeId: String,
    val credentialTypeName: String,
    val reason: String,
)


data class CredentialDocumentRecord(
    val credentialId: UUID,
    val storageKey: String?,
    val originalFileName: String?,
    val contentType: String?,
)

data class CredentialDocumentDownload(
    val fileName: String,
    val contentType: String,
    val bytes: ByteArray,
)
