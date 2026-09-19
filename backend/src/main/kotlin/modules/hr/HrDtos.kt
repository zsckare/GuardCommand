package com.modules.hr

import kotlinx.serialization.Serializable

@Serializable
data class EmergencyContactResponse(
    val id: String,
    val employeeId: String,
    val name: String,
    val relationship: String?,
    val phone: String,
    val alternatePhone: String?,
    val email: String?,
    val isPrimary: Boolean,
    val notes: String?,
    val createdAt: String
)

@Serializable
data class SaveEmergencyContactRequest(
    val name: String,
    val relationship: String? = null,
    val phone: String,
    val alternatePhone: String? = null,
    val email: String? = null,
    val isPrimary: Boolean = false,
    val notes: String? = null
)

@Serializable
data class HrDocumentResponse(
    val id: String,
    val employeeId: String,
    val category: String,
    val title: String,
    val description: String?,
    val issuedDate: String?,
    val signedDate: String?,
    val expirationDate: String?,
    val originalFileName: String,
    val contentType: String?,
    val archived: Boolean,
    val createdByName: String?,
    val createdAt: String
)

@Serializable
data class EmploymentHistoryResponse(
    val id: String,
    val employeeId: String,
    val eventType: String,
    val effectiveDate: String,
    val previousValue: String?,
    val newValue: String?,
    val reason: String?,
    val notes: String?,
    val createdByName: String?,
    val createdAt: String
)

@Serializable
data class CreateEmploymentHistoryRequest(
    val eventType: String,
    val effectiveDate: String,
    val previousValue: String? = null,
    val newValue: String? = null,
    val reason: String? = null,
    val notes: String? = null
)

@Serializable
data class HrNoteResponse(
    val id: String,
    val employeeId: String,
    val category: String,
    val note: String,
    val createdByName: String?,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class CreateHrNoteRequest(val category: String = "GENERAL", val note: String)
@Serializable
data class CorrectiveActionResponse(
    val id: String,
    val employeeId: String,
    val actionType: String,
    val incidentDate: String?,
    val actionDate: String,
    val status: String,
    val description: String,
    val correctivePlan: String?,
    val acknowledged: Boolean,
    val acknowledgedDate: String?,
    val hasDocument: Boolean,
    val originalFileName: String?,
    val createdByName: String?,
    val createdAt: String
)

@Serializable
data class CreateCorrectiveActionRequest(
    val actionType: String,
    val incidentDate: String? = null,
    val actionDate: String,
    val description: String,
    val correctivePlan: String? = null
)

@Serializable
data class UpdateCorrectiveActionRequest(
    val status: String,
    val acknowledged: Boolean = false,
    val acknowledgedDate: String? = null,
    val description: String,
    val correctivePlan: String? = null
)

@Serializable
data class TimelineItemResponse(
    val id: String,
    val date: String,
    val type: String,
    val title: String,
    val detail: String?
)

@Serializable
data class HrDashboardResponse(
    val activeEmployees: Int,
    val newHires30Days: Int,
    val separations30Days: Int,
    val expiringDocuments30Days: Int,
    val expiredDocuments: Int,
    val expiringCredentials30Days: Int,
    val expiredCredentials: Int,
    val overdueTraining: Int,
    val expiringTraining30Days: Int,
    val openCorrectiveActions: Int
)

data class HrFileDownload(val fileName: String, val contentType: String, val bytes: ByteArray)
