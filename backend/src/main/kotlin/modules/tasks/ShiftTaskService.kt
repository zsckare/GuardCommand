package com.modules.tasks

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.executionevidence.ExecutionEvidenceFileStorage
import com.modules.executionevidence.ExecutionEvidenceRepository
import com.modules.executionevidence.ExecutionPhotoResponse
import com.modules.executionevidence.ShiftTaskAttachment
import com.modules.executionevidence.toResponse
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftRepository
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Shared Shift Task business rules for admin assignment and mobile execution.
 *
 * Reglas compartidas de Shift Tasks para administración y ejecución Mobile.
 */
class ShiftTaskService(
    private val shiftRepository: ShiftRepository,
    private val repository: ShiftTaskRepository,
    private val evidenceRepository: ExecutionEvidenceRepository,
    private val evidenceFileStorage: ExecutionEvidenceFileStorage,
) {

    companion object {
        const val MAX_PHOTOS_PER_TASK = 10
        const val MAX_PHOTO_BYTES: Long = 10L * 1024L * 1024L

        private val PHOTO_TYPES =
            setOf(
                "image/jpeg",
                "image/png",
                "image/webp",
            )
    }

    suspend fun findForAdmin(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftTaskResponse> {
        requireShift(companyId, shiftId)
        return repository
            .findByShift(companyId, shiftId)
            .map { it.toResponse() }
    }

    suspend fun createForAdmin(
        companyId: UUID,
        shiftId: UUID,
        actorEmployeeId: UUID,
        request: ShiftTaskUpsertRequest,
    ): ShiftTaskResponse {
        requireAdminEditableShift(companyId, shiftId)
        val input = validateRequest(request)

        return repository
            .create(
                companyId = companyId,
                shiftId = shiftId,
                title = input.title,
                instructions = input.instructions,
                sortOrder = input.sortOrder,
                dueAt = input.dueAt,
                required = input.required,
                requireNote = input.requireNote,
                requirePhoto = input.requirePhoto,
                requireGps = input.requireGps,
                actorEmployeeId = actorEmployeeId,
            )
            .toResponse()
    }

    suspend fun updateForAdmin(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
        actorEmployeeId: UUID,
        request: ShiftTaskUpsertRequest,
    ): ShiftTaskResponse {
        requireAdminEditableShift(companyId, shiftId)

        val existing =
            repository.findById(companyId, shiftId, taskId)
                ?: throw taskNotFound()

        if (existing.sourceTaskGroupId != null) {
            throw ConflictException(
                code = "SHIFT_TASK_MANAGED_BY_GROUP",
                message =
                    "Tasks created from a Task Group must be managed through the Group assignment.",
            )
        }

        if (existing.status == ShiftTaskStatus.COMPLETED) {
            throw ConflictException(
                code = "SHIFT_TASK_ALREADY_COMPLETED",
                message = "Completed Shift tasks cannot be edited.",
            )
        }

        val input = validateRequest(request)

        return repository
            .updateDefinition(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
                title = input.title,
                instructions = input.instructions,
                sortOrder = input.sortOrder,
                dueAt = input.dueAt,
                required = input.required,
                requireNote = input.requireNote,
                requirePhoto = input.requirePhoto,
                requireGps = input.requireGps,
                actorEmployeeId = actorEmployeeId,
            )
            ?.toResponse()
            ?: throw taskNotFound()
    }

    suspend fun deleteForAdmin(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ) {
        requireAdminEditableShift(companyId, shiftId)

        val existing =
            repository.findById(companyId, shiftId, taskId)
                ?: throw taskNotFound()

        if (existing.sourceTaskGroupId != null) {
            throw ConflictException(
                code = "SHIFT_TASK_MANAGED_BY_GROUP",
                message =
                    "Tasks created from a Task Group must be managed through the Group assignment.",
            )
        }

        if (existing.status == ShiftTaskStatus.COMPLETED) {
            throw ConflictException(
                code = "SHIFT_TASK_ALREADY_COMPLETED",
                message = "Completed Shift tasks cannot be deleted.",
            )
        }

        repository.delete(companyId, shiftId, taskId)
    }

    suspend fun findForEmployee(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): List<ShiftTaskResponse> {
        requireOwnedShift(companyId, employeeId, shiftId)
        return repository
            .findByShift(companyId, shiftId)
            .map { it.toResponse() }
    }

    /**
     * Completes or reopens one Task.
     *
     * Completa o reabre una Task. Completion requirements are enforced only
     * when moving to COMPLETED; reopening clears all completion metadata.
     */
    suspend fun setEmployeeCompletion(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        taskId: UUID,
        completed: Boolean,
        request: ShiftTaskCompletionRequest = ShiftTaskCompletionRequest(),
    ): ShiftTaskResponse {
        requireWritableOwnedShift(companyId, employeeId, shiftId)

        val task =
            repository.findById(companyId, shiftId, taskId)
                ?: throw taskNotFound()

        if (completed && task.status == ShiftTaskStatus.COMPLETED) {
            return task.toResponse()
        }

        val completion =
            if (completed) {
                validateCompletion(
                    companyId = companyId,
                    shiftId = shiftId,
                    task = task,
                    request = request,
                )
            } else {
                ValidatedCompletion(
                    note = null,
                    latitude = null,
                    longitude = null,
                )
            }

        return repository
            .setCompletion(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
                completed = completed,
                employeeId = employeeId,
                completionNote = completion.note,
                completionLatitude = completion.latitude,
                completionLongitude = completion.longitude,
            )
            ?.toResponse()
            ?: throw taskNotFound()
    }

    suspend fun findAttachmentsForEmployee(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ): List<ExecutionPhotoResponse> {
        requireOwnedShift(companyId, employeeId, shiftId)
        requireTask(companyId, shiftId, taskId)

        return evidenceRepository
            .findTaskAttachments(companyId, shiftId, taskId)
            .map { it.toResponse() }
    }

    suspend fun addAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        taskId: UUID,
        clientGeneratedId: String?,
        originalFileName: String,
        contentType: String?,
        bytes: ByteArray,
    ): ExecutionPhotoResponse {
        requireWritableOwnedShift(companyId, employeeId, shiftId)

        val task = requireTask(companyId, shiftId, taskId)

        if (task.status == ShiftTaskStatus.COMPLETED) {
            throw ConflictException(
                code = "SHIFT_TASK_ALREADY_COMPLETED",
                message = "Evidence cannot be changed after the Task is completed.",
            )
        }

        val attachmentId = parseClientGeneratedId(clientGeneratedId)
            ?: UUID.randomUUID()

        val existing = evidenceRepository.findTaskAttachmentById(attachmentId)
        if (existing != null) {
            if (
                existing.companyId != companyId ||
                existing.shiftId != shiftId ||
                existing.shiftTaskId != taskId
            ) {
                throw ConflictException(
                    code = "SHIFT_TASK_ATTACHMENT_CLIENT_ID_CONFLICT",
                    message = "This attachment ID is already in use.",
                )
            }
            return existing.toResponse()
        }

        if (
            evidenceRepository.countTaskAttachments(companyId, shiftId, taskId) >=
            MAX_PHOTOS_PER_TASK
        ) {
            throw ValidationException(
                message = "A Shift Task can contain at most $MAX_PHOTOS_PER_TASK photos.",
            )
        }

        val normalizedType = validatePhoto(contentType, bytes)
        val safeName = normalizeFileName(originalFileName)
        val storageKey =
            "tasks/$companyId/$shiftId/$taskId/$attachmentId"

        evidenceFileStorage.save(storageKey, bytes)

        return try {
            evidenceRepository
                .addTaskAttachment(
                    attachmentId = attachmentId,
                    companyId = companyId,
                    shiftId = shiftId,
                    taskId = taskId,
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

    suspend fun readAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        taskId: UUID,
        attachmentId: UUID,
    ): Pair<ShiftTaskAttachment, ByteArray> {
        requireOwnedShift(companyId, employeeId, shiftId)
        requireTask(companyId, shiftId, taskId)

        val attachment =
            evidenceRepository.findTaskAttachment(
                companyId,
                shiftId,
                taskId,
                attachmentId,
            ) ?: throw NotFoundException(
                code = "SHIFT_TASK_ATTACHMENT_NOT_FOUND",
                message = "The Task photo does not exist.",
            )

        return attachment to evidenceFileStorage.read(attachment.storageKey)
    }

    suspend fun deleteAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        taskId: UUID,
        attachmentId: UUID,
    ) {
        requireWritableOwnedShift(companyId, employeeId, shiftId)

        val task = requireTask(companyId, shiftId, taskId)
        if (task.status == ShiftTaskStatus.COMPLETED) {
            throw ConflictException(
                code = "SHIFT_TASK_ALREADY_COMPLETED",
                message = "Evidence cannot be changed after the Task is completed.",
            )
        }

        val attachment =
            evidenceRepository.findTaskAttachment(
                companyId,
                shiftId,
                taskId,
                attachmentId,
            ) ?: return

        if (
            evidenceRepository.deleteTaskAttachment(
                companyId,
                shiftId,
                taskId,
                attachmentId,
            )
        ) {
            evidenceFileStorage.delete(attachment.storageKey)
        }
    }

    private suspend fun validateCompletion(
        companyId: UUID,
        shiftId: UUID,
        task: ShiftTask,
        request: ShiftTaskCompletionRequest,
    ): ValidatedCompletion {
        val note = normalizeNote(request.note)
        val gps = validateGps(request.latitude, request.longitude)

        if (task.requireNote && note == null) {
            throw ValidationException(
                message = "A completion note is required for this Task.",
                details = mapOf("note" to "required"),
            )
        }

        if (task.requireGps && gps == null) {
            throw ValidationException(
                message = "GPS coordinates are required for this Task.",
                details = mapOf("gps" to "required"),
            )
        }

        if (
            task.requirePhoto &&
            evidenceRepository.countTaskAttachments(
                companyId,
                shiftId,
                task.id,
            ) == 0L
        ) {
            throw ValidationException(
                message = "At least one photo is required for this Task.",
                details = mapOf("photo" to "required"),
            )
        }

        return ValidatedCompletion(
            note = note,
            latitude = gps?.first,
            longitude = gps?.second,
        )
    }

    private suspend fun requireShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository.findById(
            companyId = companyId,
            id = shiftId,
        ) ?: throw NotFoundException(
            code = "SHIFT_NOT_FOUND",
            message = "The requested Shift does not exist.",
        )

    private suspend fun requireAdminEditableShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift = requireShift(companyId, shiftId)

        if (
            shift.lifecycleStatus.name == "COMPLETED" ||
            shift.lifecycleStatus.name == "CANCELLED"
        ) {
            throw ConflictException(
                code = "SHIFT_TASKS_READ_ONLY",
                message = "Tasks cannot be changed on a completed or cancelled Shift.",
            )
        }

        return shift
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
                code = "SHIFT_TASKS_READ_ONLY",
                message = "Shift tasks can be changed only while you are clocked in.",
            )
        }

        return shift
    }

    private suspend fun requireTask(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ): ShiftTask =
        repository.findById(companyId, shiftId, taskId)
            ?: throw taskNotFound()

    private fun validateRequest(
        request: ShiftTaskUpsertRequest,
    ): ValidatedTask {
        val title = request.title.trim()

        if (title.isEmpty()) {
            throw ValidationException(message = "Task title is required.")
        }
        if (title.length > 200) {
            throw ValidationException(message = "Task title cannot exceed 200 characters.")
        }

        val instructions =
            request.instructions
                ?.trim()
                ?.takeIf { it.isNotEmpty() }

        if (instructions != null && instructions.length > 5000) {
            throw ValidationException(
                message = "Task instructions cannot exceed 5000 characters.",
            )
        }

        val dueAt =
            request.dueAt
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let {
                    try {
                        Instant.parse(it)
                    } catch (_: DateTimeParseException) {
                        throw ValidationException(
                            message = "Invalid task dueAt timestamp.",
                        )
                    }
                }

        return ValidatedTask(
            title = title,
            instructions = instructions,
            sortOrder = request.sortOrder,
            dueAt = dueAt,
            required = request.required,
            requireNote = request.requireNote,
            requirePhoto = request.requirePhoto,
            requireGps = request.requireGps,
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

    private fun normalizeFileName(raw: String): String {
        val name = raw.trim().takeIf { it.isNotEmpty() } ?: "photo"
        return name.take(255)
    }

    private fun parseClientGeneratedId(raw: String?): UUID? {
        val normalized = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            UUID.fromString(normalized)
        } catch (_: IllegalArgumentException) {
            throw ValidationException(message = "Invalid clientGeneratedId.")
        }
    }

    private fun taskNotFound() =
        NotFoundException(
            code = "SHIFT_TASK_NOT_FOUND",
            message = "The Shift task does not exist.",
        )

    private data class ValidatedTask(
        val title: String,
        val instructions: String?,
        val sortOrder: Int,
        val dueAt: Instant?,
        val required: Boolean,
        val requireNote: Boolean,
        val requirePhoto: Boolean,
        val requireGps: Boolean,
    )

    private data class ValidatedCompletion(
        val note: String?,
        val latitude: Double?,
        val longitude: Double?,
    )
}
