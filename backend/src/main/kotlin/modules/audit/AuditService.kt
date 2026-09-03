package com.modules.audit

import com.common.ValidationException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Query and append boundary for immutable audit history.
 *
 * Frontera de consulta y escritura para el historial de auditoría inmutable.
 */
class AuditService(
    private val repository: AuditRepository,
) {
    suspend fun append(
        companyId: UUID,
        actorEmployeeId: UUID?,
        actorSessionId: UUID?,
        actionCode: String,
        entityType: String,
        entityId: UUID?,
        outcome: AuditOutcome,
        requestMethod: String,
        requestPath: String,
        requestId: String?,
        responseStatus: Int,
        ipAddress: String?,
        userAgent: String?,
        metadata: Map<String, String> = emptyMap(),
        beforeData: String? = null,
        afterData: String? = null,
    ) {
        repository.append(
            companyId = companyId,
            actorEmployeeId = actorEmployeeId,
            actorSessionId = actorSessionId,
            actionCode = actionCode.take(80),
            entityType = entityType.take(100),
            entityId = entityId,
            outcome = outcome,
            requestMethod = requestMethod.take(10),
            requestPath = requestPath.take(700),
            requestId = requestId?.take(128),
            responseStatus = responseStatus,
            ipAddress = ipAddress?.take(128),
            userAgent = userAgent?.take(1000),
            metadata = metadata,
            beforeData = beforeData,
            afterData = afterData,
        )
    }

    suspend fun list(
        companyId: UUID,
        actorEmployeeId: String?,
        actionCode: String?,
        entityType: String?,
        entityId: String?,
        outcome: String?,
        requestId: String?,
        from: String?,
        to: String?,
        page: Int,
        pageSize: Int,
    ): AuditLogPageResponse {
        val safePage = page.coerceAtLeast(1)
        val safePageSize = pageSize.coerceIn(1, 100)

        val filters = AuditLogFilters(
            actorEmployeeId = actorEmployeeId?.toUuid("actorEmployeeId"),
            actionCode = actionCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
            entityType = entityType?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
            entityId = entityId?.toUuid("entityId"),
            outcome = outcome?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.let {
                runCatching { AuditOutcome.valueOf(it) }
                    .getOrElse {
                        throw ValidationException(
                            message = "Invalid audit outcome.",
                            details = mapOf("outcome" to "invalid_value"),
                        )
                    }
            },
            requestId = requestId?.trim()?.takeIf { it.isNotEmpty() },
            from = from?.toInstant("from"),
            to = to?.toInstant("to"),
        )

        val (items, total) = repository.findPage(
            companyId = companyId,
            filters = filters,
            page = safePage,
            pageSize = safePageSize,
        )

        return AuditLogPageResponse(
            items = items.map { it.toResponse() },
            page = safePage,
            pageSize = safePageSize,
            total = total,
        )
    }

    private fun String.toUuid(field: String): UUID =
        runCatching { UUID.fromString(this) }
            .getOrElse {
                throw ValidationException(
                    message = "Invalid $field.",
                    details = mapOf(field to "invalid_format"),
                )
            }

    private fun String.toInstant(field: String): Instant =
        try {
            Instant.parse(this)
        } catch (_: DateTimeParseException) {
            throw ValidationException(
                message = "$field must be an ISO-8601 UTC timestamp.",
                details = mapOf(field to "invalid_format"),
            )
        }
}
