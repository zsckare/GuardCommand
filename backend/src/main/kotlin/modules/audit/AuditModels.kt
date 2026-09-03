package com.modules.audit

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

enum class AuditOutcome {
    SUCCESS,
    FAILURE,
}

data class AuditRecord(
    val id: UUID,
    val companyId: UUID,
    val actorEmployeeId: UUID?,
    val actorFirstName: String?,
    val actorLastName: String?,
    val actorSessionId: UUID?,
    val actionCode: String,
    val entityType: String,
    val entityId: UUID?,
    val outcome: AuditOutcome,
    val requestMethod: String,
    val requestPath: String,
    val requestId: String?,
    val responseStatus: Int,
    val ipAddress: String?,
    val userAgent: String?,
    val metadata: Map<String, String>,
    val beforeData: String?,
    val afterData: String?,
    val createdAt: Instant,
)

@Serializable
data class AuditLogResponse(
    val id: String,
    val actorEmployeeId: String?,
    val actorName: String,
    val actionCode: String,
    val entityType: String,
    val entityId: String?,
    val outcome: String,
    val requestMethod: String,
    val requestPath: String,
    val requestId: String?,
    val responseStatus: Int,
    val ipAddress: String?,
    val userAgent: String?,
    val metadata: Map<String, String>,
    val beforeData: String?,
    val afterData: String?,
    val createdAt: String,
)

@Serializable
data class AuditLogPageResponse(
    val items: List<AuditLogResponse>,
    val page: Int,
    val pageSize: Int,
    val total: Long,
)

data class AuditLogFilters(
    val actorEmployeeId: UUID? = null,
    val actionCode: String? = null,
    val entityType: String? = null,
    val entityId: UUID? = null,
    val outcome: AuditOutcome? = null,
    val requestId: String? = null,
    val from: Instant? = null,
    val to: Instant? = null,
)

fun AuditRecord.toResponse(): AuditLogResponse {
    val fullName = listOfNotNull(
        actorFirstName?.trim()?.takeIf { it.isNotEmpty() },
        actorLastName?.trim()?.takeIf { it.isNotEmpty() },
    ).joinToString(" ")

    return AuditLogResponse(
        id = id.toString(),
        actorEmployeeId = actorEmployeeId?.toString(),
        actorName = fullName.ifBlank { "System / Deleted employee" },
        actionCode = actionCode,
        entityType = entityType,
        entityId = entityId?.toString(),
        outcome = outcome.name,
        requestMethod = requestMethod,
        requestPath = requestPath,
        requestId = requestId,
        responseStatus = responseStatus,
        ipAddress = ipAddress,
        userAgent = userAgent,
        metadata = metadata,
        beforeData = beforeData,
        afterData = afterData,
        createdAt = createdAt.toString(),
    )
}
