package com.modules.timeoff

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchScopeService
import com.modules.notifications.NotificationService
import com.modules.notifications.NotificationType
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Business workflow for Time Off.
 *
 * Flujo de negocio de Time Off.
 */
class TimeOffService(
    private val repository: TimeOffRepository,
    private val branchScopeService: BranchScopeService,
    private val notificationService: NotificationService,
) {

    suspend fun listForAdmin(
        companyId: UUID,
        viewerEmployeeId: UUID,
        employeeId: UUID? = null,
        status: TimeOffStatus? = null,
        from: Instant? = null,
        to: Instant? = null,
    ): List<TimeOffResponse> {
        val fullAccess = branchScopeService.hasFullCompanyAccess(companyId, viewerEmployeeId)
        val branches = branchScopeService.findAccessibleBranchIds(companyId, viewerEmployeeId)
        return repository.findAll(
            companyId = companyId,
            accessibleBranchIds = branches,
            fullCompanyAccess = fullAccess,
            employeeId = employeeId,
            status = status,
            from = from,
            to = to,
        ).map { enrich(it) }
    }

    suspend fun findForAdmin(
        companyId: UUID,
        viewerEmployeeId: UUID,
        id: UUID,
    ): TimeOffResponse {
        val record = requireRecord(companyId, id)
        requireEmployeeScope(companyId, viewerEmployeeId, record.employeeId)
        return enrich(record)
    }

    suspend fun createForAdmin(
        companyId: UUID,
        viewerEmployeeId: UUID,
        request: CreateTimeOffRequest,
    ): TimeOffResponse {
        val employeeId = request.employeeId?.toUuid("employeeId")
            ?: throw ValidationException(
                message = "Employee is required.",
                details = mapOf("employeeId" to "required"),
            )
        requireEmployeeScope(companyId, viewerEmployeeId, employeeId)
        val parsed = validateMutation(request.typeCode, request.startAt, request.endAt, request.reason)
        return enrich(
            repository.create(
                companyId = companyId,
                employeeId = employeeId,
                type = parsed.type,
                startAt = parsed.startAt,
                endAt = parsed.endAt,
                reason = parsed.reason,
                createdBy = viewerEmployeeId,
            )
        )
    }

    suspend fun updateForAdmin(
        companyId: UUID,
        viewerEmployeeId: UUID,
        id: UUID,
        request: UpdateTimeOffRequest,
    ): TimeOffResponse {
        val current = requireRecord(companyId, id)
        requireEmployeeScope(companyId, viewerEmployeeId, current.employeeId)
        if (current.status != TimeOffStatus.PENDING) {
            throw ConflictException(
                code = "TIME_OFF_CANNOT_BE_MODIFIED",
                message = "Only pending Time Off requests can be updated.",
            )
        }
        val parsed = validateMutation(request.typeCode, request.startAt, request.endAt, request.reason)
        val updated = repository.updatePending(
            companyId = companyId,
            id = id,
            type = parsed.type,
            startAt = parsed.startAt,
            endAt = parsed.endAt,
            reason = parsed.reason,
            expectedVersion = request.expectedVersion,
        ) ?: throw versionConflict()
        return enrich(updated)
    }

    suspend fun approve(
        companyId: UUID,
        reviewerEmployeeId: UUID,
        id: UUID,
        request: ReviewTimeOffRequest,
    ): TimeOffResponse {
        val response = review(
            companyId,
            reviewerEmployeeId,
            id,
            request,
            TimeOffStatus.APPROVED,
        )
        notificationService.tryNotify(
            companyId = companyId,
            employeeId = UUID.fromString(response.employeeId),
            type = NotificationType.TIME_OFF_APPROVED,
            title = "Time Off approved",
            message = "Your Time Off request has been approved.",
            entityType = "TIME_OFF",
            entityId = id,
            actionPath = "/time-off",
        )
        return response
    }

    suspend fun deny(
        companyId: UUID,
        reviewerEmployeeId: UUID,
        id: UUID,
        request: ReviewTimeOffRequest,
    ): TimeOffResponse {
        val response = review(
            companyId,
            reviewerEmployeeId,
            id,
            request,
            TimeOffStatus.DENIED,
        )
        notificationService.tryNotify(
            companyId = companyId,
            employeeId = UUID.fromString(response.employeeId),
            type = NotificationType.TIME_OFF_DENIED,
            title = "Time Off denied",
            message = "Your Time Off request has been denied.",
            entityType = "TIME_OFF",
            entityId = id,
            actionPath = "/time-off",
        )
        return response
    }

    suspend fun cancelForAdmin(
        companyId: UUID,
        reviewerEmployeeId: UUID,
        id: UUID,
        request: CancelTimeOffRequest,
    ): TimeOffResponse {
        val current = requireRecord(companyId, id)
        requireEmployeeScope(companyId, reviewerEmployeeId, current.employeeId)
        validateCancelable(current)
        val response = enrich(
            repository.cancel(
                companyId = companyId,
                id = id,
                note = normalizeText(request.note, 2000),
                reviewedBy = reviewerEmployeeId,
                expectedVersion = request.expectedVersion,
            ) ?: throw versionConflict()
        )
        if (current.employeeId != reviewerEmployeeId) {
            notificationService.tryNotify(
                companyId = companyId,
                employeeId = current.employeeId,
                type = NotificationType.TIME_OFF_CANCELLED,
                title = "Time Off cancelled",
                message = "Your Time Off request has been cancelled.",
                entityType = "TIME_OFF",
                entityId = id,
                actionPath = "/time-off",
            )
        }
        return response
    }

    suspend fun listOwn(
        companyId: UUID,
        employeeId: UUID,
    ): List<TimeOffResponse> =
        repository.findOwn(companyId, employeeId).map { enrich(it) }

    suspend fun createOwn(
        companyId: UUID,
        employeeId: UUID,
        request: CreateTimeOffRequest,
    ): TimeOffResponse {
        val parsed = validateMutation(request.typeCode, request.startAt, request.endAt, request.reason)
        return enrich(
            repository.create(
                companyId = companyId,
                employeeId = employeeId,
                type = parsed.type,
                startAt = parsed.startAt,
                endAt = parsed.endAt,
                reason = parsed.reason,
                createdBy = employeeId,
            )
        )
    }

    suspend fun cancelOwn(
        companyId: UUID,
        employeeId: UUID,
        id: UUID,
        request: CancelTimeOffRequest,
    ): TimeOffResponse {
        val current = requireRecord(companyId, id)
        if (current.employeeId != employeeId) {
            throw NotFoundException(
                code = "TIME_OFF_NOT_FOUND",
                message = "The requested Time Off request does not exist.",
            )
        }
        validateCancelable(current)
        return enrich(
            repository.cancel(
                companyId = companyId,
                id = id,
                note = normalizeText(request.note, 2000),
                reviewedBy = employeeId,
                expectedVersion = request.expectedVersion,
            ) ?: throw versionConflict()
        )
    }

    private suspend fun review(
        companyId: UUID,
        reviewerEmployeeId: UUID,
        id: UUID,
        request: ReviewTimeOffRequest,
        status: TimeOffStatus,
    ): TimeOffResponse {
        val current = requireRecord(companyId, id)
        requireEmployeeScope(companyId, reviewerEmployeeId, current.employeeId)
        if (current.status != TimeOffStatus.PENDING) {
            throw ConflictException(
                code = when (current.status) {
                    TimeOffStatus.APPROVED -> "TIME_OFF_ALREADY_APPROVED"
                    TimeOffStatus.DENIED -> "TIME_OFF_ALREADY_DENIED"
                    TimeOffStatus.CANCELLED -> "TIME_OFF_ALREADY_CANCELLED"
                    TimeOffStatus.PENDING -> "TIME_OFF_CANNOT_BE_MODIFIED"
                },
                message = "This Time Off request has already been resolved.",
            )
        }
        return enrich(
            repository.review(
                companyId = companyId,
                id = id,
                status = status,
                note = normalizeText(request.note, 2000),
                reviewedBy = reviewerEmployeeId,
                expectedVersion = request.expectedVersion,
            ) ?: throw versionConflict()
        )
    }

    private suspend fun requireEmployeeScope(
        companyId: UUID,
        viewerEmployeeId: UUID,
        targetEmployeeId: UUID,
    ) {
        val fullAccess = branchScopeService.hasFullCompanyAccess(companyId, viewerEmployeeId)
        val branches = branchScopeService.findAccessibleBranchIds(companyId, viewerEmployeeId)
        if (!repository.employeeInScope(companyId, targetEmployeeId, branches, fullAccess)) {
            throw NotFoundException(
                code = "EMPLOYEE_NOT_FOUND",
                message = "The requested employee does not exist.",
            )
        }
    }

    private suspend fun requireRecord(companyId: UUID, id: UUID): TimeOffRequestRecord =
        repository.findById(companyId, id)
            ?: throw NotFoundException(
                code = "TIME_OFF_NOT_FOUND",
                message = "The requested Time Off request does not exist.",
            )

    private suspend fun enrich(record: TimeOffRequestRecord): TimeOffResponse =
        record.toResponse(
            repository.findShiftConflicts(
                companyId = record.companyId,
                employeeId = record.employeeId,
                startAt = record.startAt,
                endAt = record.endAt,
            )
        )

    private fun validateCancelable(record: TimeOffRequestRecord) {
        if (record.status !in setOf(TimeOffStatus.PENDING, TimeOffStatus.APPROVED)) {
            throw ConflictException(
                code = "TIME_OFF_CANNOT_BE_MODIFIED",
                message = "Only pending or approved Time Off requests can be cancelled.",
            )
        }
    }

    private fun validateMutation(
        typeCode: String,
        startAt: String,
        endAt: String,
        reason: String?,
    ): ParsedMutation {
        val type = try {
            TimeOffType.valueOf(typeCode.trim().uppercase())
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                message = "Invalid Time Off type.",
                details = mapOf("typeCode" to "invalid_value"),
            )
        }
        val start = parseInstant(startAt, "startAt")
        val end = parseInstant(endAt, "endAt")
        if (!start.isBefore(end)) {
            throw ValidationException(
                code = "TIME_OFF_INVALID_RANGE",
                message = "Time Off end must be after start.",
                details = mapOf("endAt" to "must_be_after_start"),
            )
        }
        return ParsedMutation(type, start, end, normalizeText(reason, 4000))
    }

    private fun parseInstant(value: String, field: String): Instant =
        try {
            Instant.parse(value.trim())
        } catch (_: DateTimeParseException) {
            throw ValidationException(
                message = "$field must be an ISO-8601 UTC timestamp.",
                details = mapOf(field to "invalid_format"),
            )
        }

    private fun normalizeText(value: String?, maxLength: Int): String? {
        val normalized = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (normalized.length > maxLength) {
            throw ValidationException(
                message = "Text is too long.",
            )
        }
        return normalized
    }

    private fun String.toUuid(field: String): UUID =
        try {
            UUID.fromString(this)
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                message = "Invalid $field.",
                details = mapOf(field to "invalid_format"),
            )
        }

    private fun versionConflict() = ConflictException(
        code = "TIME_OFF_VERSION_CONFLICT",
        message = "The Time Off request changed. Refresh and try again.",
    )

    private data class ParsedMutation(
        val type: TimeOffType,
        val startAt: Instant,
        val endAt: Instant,
        val reason: String?,
    )
}
