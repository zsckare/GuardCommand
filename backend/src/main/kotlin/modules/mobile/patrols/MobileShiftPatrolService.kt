package com.modules.patrols

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.executionevidence.ExecutionEvidenceFileStorage
import com.modules.executionevidence.ExecutionEvidenceRepository
import com.modules.executionevidence.ExecutionPhotoResponse
import com.modules.executionevidence.ShiftPatrolCheckpointAttachment
import com.modules.executionevidence.toResponse
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftRepository
import java.util.UUID

/**
 * Guard-facing Patrol execution use cases.
 *
 * Casos de uso Mobile para ejecución de Patrols. All identity comes from JWT,
 * reads remain available historically, and writes require an active Clock In.
 */
class MobileShiftPatrolService(
    private val shiftRepository: ShiftRepository,
    private val repository: ShiftPatrolRepository,
    private val evidenceRepository: ExecutionEvidenceRepository,
    private val evidenceFileStorage: ExecutionEvidenceFileStorage,
) {

    companion object {
        const val MAX_PHOTOS_PER_CHECKPOINT = 10
        const val MAX_PHOTO_BYTES: Long = 10L * 1024L * 1024L

        private val PHOTO_TYPES =
            setOf(
                "image/jpeg",
                "image/png",
                "image/webp",
            )
    }

    suspend fun findForEmployee(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): List<ShiftPatrolResponse> {
        requireOwnedShift(companyId, employeeId, shiftId)

        return repository
            .findByShift(companyId, shiftId)
            .map { toResponse(companyId, it) }
    }

    suspend fun start(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
    ): ShiftPatrolResponse {
        requireWritableOwnedShift(companyId, employeeId, shiftId)
        val patrol = requirePatrol(companyId, shiftId, patrolId)

        if (patrol.status == ShiftPatrolStatus.COMPLETED) {
            throw ConflictException(
                code = "SHIFT_PATROL_ALREADY_COMPLETED",
                message = "A completed Patrol cannot be started again.",
            )
        }

        if (patrol.status == ShiftPatrolStatus.IN_PROGRESS) {
            return toResponse(companyId, patrol)
        }

        val updated =
            repository.start(companyId, shiftId, patrolId)
                ?: throw patrolNotFound()

        return toResponse(companyId, updated)
    }

    suspend fun completeCheckpoint(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        request: ShiftPatrolCheckpointResolutionRequest =
            ShiftPatrolCheckpointResolutionRequest(),
    ): ShiftPatrolResponse {
        requireWritableOwnedShift(companyId, employeeId, shiftId)
        val patrol = requirePatrol(companyId, shiftId, patrolId)
        requirePatrolInProgress(patrol)

        val checkpoint =
            requireCheckpoint(companyId, patrolId, checkpointId)

        if (checkpoint.status != ShiftPatrolCheckpointStatus.PENDING) {
            return toResponse(companyId, patrol)
        }

        val completion =
            validateCompletion(
                companyId = companyId,
                shiftId = shiftId,
                patrolId = patrolId,
                checkpoint = checkpoint,
                request = request,
            )

        repository.completeCheckpoint(
            companyId = companyId,
            shiftPatrolId = patrolId,
            checkpointId = checkpointId,
            employeeId = employeeId,
            completionNote = completion.note,
            completionLatitude = completion.latitude,
            completionLongitude = completion.longitude,
        ) ?: throw checkpointNotFound()

        return toResponse(
            companyId,
            requirePatrol(companyId, shiftId, patrolId),
        )
    }

    /**
     * Explicitly skips one checkpoint.
     *
     * Omite explícitamente un checkpoint. Required checkpoints may be skipped,
     * but a reason is mandatory so Operations can audit the exception.
     */
    suspend fun skipCheckpoint(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        request: ShiftPatrolCheckpointResolutionRequest =
            ShiftPatrolCheckpointResolutionRequest(),
    ): ShiftPatrolResponse {
        requireWritableOwnedShift(companyId, employeeId, shiftId)
        val patrol = requirePatrol(companyId, shiftId, patrolId)
        requirePatrolInProgress(patrol)

        val checkpoint = requireCheckpoint(companyId, patrolId, checkpointId)
        if (checkpoint.status != ShiftPatrolCheckpointStatus.PENDING) {
            return toResponse(companyId, patrol)
        }

        val note = normalizeNote(request.note)
        val gps = validateGps(request.latitude, request.longitude)

        if (checkpoint.required && note == null) {
            throw ValidationException(
                message = "A reason is required when skipping a required Patrol checkpoint.",
                details = mapOf("note" to "required"),
            )
        }

        repository.skipCheckpoint(
            companyId = companyId,
            shiftPatrolId = patrolId,
            checkpointId = checkpointId,
            employeeId = employeeId,
            completionNote = note,
            completionLatitude = gps?.first,
            completionLongitude = gps?.second,
        ) ?: throw checkpointNotFound()

        return toResponse(
            companyId,
            requirePatrol(companyId, shiftId, patrolId),
        )
    }

    suspend fun complete(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
    ): ShiftPatrolResponse {
        requireWritableOwnedShift(companyId, employeeId, shiftId)
        val patrol = requirePatrol(companyId, shiftId, patrolId)

        if (patrol.status == ShiftPatrolStatus.COMPLETED) {
            return toResponse(companyId, patrol)
        }
        requirePatrolInProgress(patrol)

        val unresolvedRequired =
            repository.findCheckpoints(companyId, patrolId)
                .filter {
                    it.required &&
                            it.status == ShiftPatrolCheckpointStatus.PENDING
                }

        if (unresolvedRequired.isNotEmpty()) {
            throw ConflictException(
                code = "SHIFT_PATROL_REQUIRED_CHECKPOINTS_INCOMPLETE",
                message =
                    "Complete or explicitly skip all required checkpoints before completing the Patrol.",
            )
        }

        val updated =
            repository.complete(companyId, shiftId, patrolId)
                ?: throw patrolNotFound()

        return toResponse(companyId, updated)
    }

    suspend fun findCheckpointAttachments(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
    ): List<ExecutionPhotoResponse> {
        requireOwnedShift(companyId, employeeId, shiftId)
        requirePatrol(companyId, shiftId, patrolId)
        requireCheckpoint(companyId, patrolId, checkpointId)

        return evidenceRepository
            .findPatrolCheckpointAttachments(
                companyId,
                shiftId,
                patrolId,
                checkpointId,
            )
            .map { it.toResponse() }
    }

    suspend fun addCheckpointAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        clientGeneratedId: String?,
        originalFileName: String,
        contentType: String?,
        bytes: ByteArray,
    ): ExecutionPhotoResponse {
        requireWritableOwnedShift(companyId, employeeId, shiftId)
        val patrol = requirePatrol(companyId, shiftId, patrolId)
        requirePatrolInProgress(patrol)
        val checkpoint = requireCheckpoint(companyId, patrolId, checkpointId)

        if (checkpoint.status != ShiftPatrolCheckpointStatus.PENDING) {
            throw ConflictException(
                code = "SHIFT_PATROL_CHECKPOINT_ALREADY_RESOLVED",
                message = "Evidence cannot be changed after a Patrol checkpoint is resolved.",
            )
        }

        val attachmentId = parseClientGeneratedId(clientGeneratedId)
            ?: UUID.randomUUID()

        val existing =
            evidenceRepository.findPatrolCheckpointAttachmentById(attachmentId)

        if (existing != null) {
            if (
                existing.companyId != companyId ||
                existing.shiftId != shiftId ||
                existing.shiftPatrolId != patrolId ||
                existing.checkpointId != checkpointId
            ) {
                throw ConflictException(
                    code = "SHIFT_PATROL_ATTACHMENT_CLIENT_ID_CONFLICT",
                    message = "This attachment ID is already in use.",
                )
            }
            return existing.toResponse()
        }

        if (
            evidenceRepository.countPatrolCheckpointAttachments(
                companyId,
                shiftId,
                patrolId,
                checkpointId,
            ) >= MAX_PHOTOS_PER_CHECKPOINT
        ) {
            throw ValidationException(
                message =
                    "A Patrol checkpoint can contain at most $MAX_PHOTOS_PER_CHECKPOINT photos.",
            )
        }

        val normalizedType = validatePhoto(contentType, bytes)
        val safeName = normalizeFileName(originalFileName)
        val storageKey =
            "patrols/$companyId/$shiftId/$patrolId/$checkpointId/$attachmentId"

        evidenceFileStorage.save(storageKey, bytes)

        return try {
            evidenceRepository
                .addPatrolCheckpointAttachment(
                    attachmentId = attachmentId,
                    companyId = companyId,
                    shiftId = shiftId,
                    patrolId = patrolId,
                    checkpointId = checkpointId,
                    originalFileName = safeName,
                    storageKey = storageKey,
                    mimeType = normalizedType,
                    fileSizeBytes = bytes.size.toLong(),
                    employeeId = employeeId,
                )
                .toResponse()
        } catch (error: Throwable) {
            evidenceFileStorage.delete(storageKey)
            throw error
        }
    }

    suspend fun readCheckpointAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        attachmentId: UUID,
    ): Pair<ShiftPatrolCheckpointAttachment, ByteArray> {
        requireOwnedShift(companyId, employeeId, shiftId)
        requirePatrol(companyId, shiftId, patrolId)
        requireCheckpoint(companyId, patrolId, checkpointId)

        val attachment =
            evidenceRepository.findPatrolCheckpointAttachment(
                companyId,
                shiftId,
                patrolId,
                checkpointId,
                attachmentId,
            ) ?: throw NotFoundException(
                code = "SHIFT_PATROL_ATTACHMENT_NOT_FOUND",
                message = "The Patrol checkpoint photo does not exist.",
            )

        return attachment to evidenceFileStorage.read(attachment.storageKey)
    }

    suspend fun deleteCheckpointAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        attachmentId: UUID,
    ) {
        requireWritableOwnedShift(companyId, employeeId, shiftId)
        val patrol = requirePatrol(companyId, shiftId, patrolId)
        requirePatrolInProgress(patrol)
        val checkpoint = requireCheckpoint(companyId, patrolId, checkpointId)

        if (checkpoint.status != ShiftPatrolCheckpointStatus.PENDING) {
            throw ConflictException(
                code = "SHIFT_PATROL_CHECKPOINT_ALREADY_RESOLVED",
                message = "Evidence cannot be changed after a Patrol checkpoint is resolved.",
            )
        }

        val attachment =
            evidenceRepository.findPatrolCheckpointAttachment(
                companyId,
                shiftId,
                patrolId,
                checkpointId,
                attachmentId,
            ) ?: return

        if (
            evidenceRepository.deletePatrolCheckpointAttachment(
                companyId,
                shiftId,
                patrolId,
                checkpointId,
                attachmentId,
            )
        ) {
            evidenceFileStorage.delete(attachment.storageKey)
        }
    }

    private suspend fun validateCompletion(
        companyId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpoint: ShiftPatrolCheckpoint,
        request: ShiftPatrolCheckpointResolutionRequest,
    ): ValidatedCompletion {
        val note = normalizeNote(request.note)
        val gps = validateGps(request.latitude, request.longitude)

        if (checkpoint.requireNote && note == null) {
            throw ValidationException(
                message = "A completion note is required for this Patrol checkpoint.",
                details = mapOf("note" to "required"),
            )
        }

        if (checkpoint.requireGps && gps == null) {
            throw ValidationException(
                message = "GPS coordinates are required for this Patrol checkpoint.",
                details = mapOf("gps" to "required"),
            )
        }

        if (
            checkpoint.requirePhoto &&
            evidenceRepository.countPatrolCheckpointAttachments(
                companyId,
                shiftId,
                patrolId,
                checkpoint.id,
            ) == 0L
        ) {
            throw ValidationException(
                message = "At least one photo is required for this Patrol checkpoint.",
                details = mapOf("photo" to "required"),
            )
        }

        return ValidatedCompletion(
            note = note,
            latitude = gps?.first,
            longitude = gps?.second,
        )
    }

    private suspend fun requireOwnedShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository.findPublishedByIdAndEmployee(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        ) ?: throw NotFoundException(
            code = "SHIFT_NOT_FOUND",
            message = "The requested Shift does not exist.",
        )

    private suspend fun requireWritableOwnedShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift = requireOwnedShift(companyId, employeeId, shiftId)

        if (
            shift.lifecycleStatus.name != "IN_PROGRESS" ||
            shift.employeeClockInUtc == null ||
            shift.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code = "SHIFT_PATROLS_READ_ONLY",
                message = "Patrols can be executed only while you are clocked in.",
            )
        }
        return shift
    }

    private suspend fun requirePatrol(
        companyId: UUID,
        shiftId: UUID,
        patrolId: UUID,
    ): ShiftPatrol =
        repository.findById(companyId, shiftId, patrolId)
            ?: throw patrolNotFound()

    private suspend fun requireCheckpoint(
        companyId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
    ): ShiftPatrolCheckpoint =
        repository.findCheckpoints(companyId, patrolId)
            .firstOrNull { it.id == checkpointId }
            ?: throw checkpointNotFound()

    private fun requirePatrolInProgress(
        patrol: ShiftPatrol,
    ) {
        if (patrol.status != ShiftPatrolStatus.IN_PROGRESS) {
            throw ConflictException(
                code = "SHIFT_PATROL_NOT_IN_PROGRESS",
                message = "Start the Patrol before resolving checkpoints.",
            )
        }
    }

    private suspend fun toResponse(
        companyId: UUID,
        patrol: ShiftPatrol,
    ): ShiftPatrolResponse {
        val checkpoints =
            repository.findCheckpoints(companyId, patrol.id)
                .map { checkpoint ->
                    ShiftPatrolCheckpointResponse(
                        id = checkpoint.id.toString(),
                        name = checkpoint.name,
                        instructions = checkpoint.instructions,
                        sortOrder = checkpoint.sortOrder,
                        required = checkpoint.required,
                        requireNote = checkpoint.requireNote,
                        requirePhoto = checkpoint.requirePhoto,
                        requireGps = checkpoint.requireGps,
                        status = checkpoint.status.name,
                        completedAt = checkpoint.completedAt?.toString(),
                        completionNote = checkpoint.completionNote,
                        completionLatitude = checkpoint.completionLatitude,
                        completionLongitude = checkpoint.completionLongitude,
                    )
                }

        return ShiftPatrolResponse(
            id = patrol.id.toString(),
            shiftId = patrol.shiftId.toString(),
            sourcePatrolTemplateId = patrol.sourcePatrolTemplateId.toString(),
            name = patrol.name,
            description = patrol.description,
            scheduledAt = patrol.scheduledAt?.toString(),
            status = patrol.status.name,
            startedAt = patrol.startedAt?.toString(),
            completedAt = patrol.completedAt?.toString(),
            checkpoints = checkpoints,
            assignedAt = patrol.assignedAt.toString(),
        )
    }

    private fun normalizeNote(raw: String?): String? {
        val note = raw?.trim()?.takeIf { it.isNotEmpty() }
        if (note != null && note.length > 4000) {
            throw ValidationException(
                message = "Completion note cannot exceed 4000 characters.",
                details = mapOf("note" to "max_length"),
            )
        }
        return note
    }

    private fun validateGps(
        latitude: Double?,
        longitude: Double?,
    ): Pair<Double, Double>? {
        if (latitude == null && longitude == null) return null
        if (latitude == null || longitude == null) {
            throw ValidationException(
                message = "Latitude and longitude must be provided together.",
                details = mapOf("gps" to "incomplete"),
            )
        }
        if (latitude !in -90.0..90.0) {
            throw ValidationException(
                message = "Latitude must be between -90 and 90.",
                details = mapOf("latitude" to "invalid_range"),
            )
        }
        if (longitude !in -180.0..180.0) {
            throw ValidationException(
                message = "Longitude must be between -180 and 180.",
                details = mapOf("longitude" to "invalid_range"),
            )
        }
        return latitude to longitude
    }

    private fun validatePhoto(
        contentType: String?,
        bytes: ByteArray,
    ): String {
        val normalizedType =
            contentType
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                ?: ""

        if (normalizedType !in PHOTO_TYPES) {
            throw ValidationException(
                message = "Only JPEG, PNG and WebP photos are supported.",
            )
        }
        if (bytes.isEmpty()) {
            throw ValidationException(message = "The photo is empty.")
        }
        if (bytes.size.toLong() > MAX_PHOTO_BYTES) {
            throw ValidationException(message = "A photo cannot exceed 10 MB.")
        }
        return normalizedType
    }

    private fun normalizeFileName(raw: String): String =
        raw.trim().takeIf { it.isNotEmpty() }?.take(255) ?: "photo"

    private fun parseClientGeneratedId(raw: String?): UUID? {
        val normalized = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            UUID.fromString(normalized)
        } catch (_: IllegalArgumentException) {
            throw ValidationException(message = "Invalid clientGeneratedId.")
        }
    }

    private fun patrolNotFound() =
        NotFoundException(
            code = "SHIFT_PATROL_NOT_FOUND",
            message = "The requested Patrol does not exist for this Shift.",
        )

    private fun checkpointNotFound() =
        NotFoundException(
            code = "SHIFT_PATROL_CHECKPOINT_NOT_FOUND",
            message = "The Patrol checkpoint does not exist.",
        )

    private data class ValidatedCompletion(
        val note: String?,
        val latitude: Double?,
        val longitude: Double?,
    )
}
