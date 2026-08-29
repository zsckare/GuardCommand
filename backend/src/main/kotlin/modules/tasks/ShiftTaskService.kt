package com.modules.tasks

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftRepository
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Shared Shift Task business rules for admin assignment and mobile execution.
 */
class ShiftTaskService(
    private val shiftRepository:
    ShiftRepository,
    private val repository:
    ShiftTaskRepository,
) {

    suspend fun findForAdmin(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftTaskResponse> {
        requireShift(
            companyId = companyId,
            shiftId = shiftId,
        )

        return repository
            .findByShift(
                companyId = companyId,
                shiftId = shiftId,
            )
            .map { it.toResponse() }
    }

    suspend fun createForAdmin(
        companyId: UUID,
        shiftId: UUID,
        actorEmployeeId: UUID,
        request: ShiftTaskUpsertRequest,
    ): ShiftTaskResponse {
        requireAdminEditableShift(
            companyId = companyId,
            shiftId = shiftId,
        )

        val input =
            validateRequest(request)

        return repository
            .create(
                companyId = companyId,
                shiftId = shiftId,
                title = input.title,
                instructions =
                    input.instructions,
                sortOrder =
                    input.sortOrder,
                dueAt = input.dueAt,
                required =
                    input.required,
                actorEmployeeId =
                    actorEmployeeId,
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
        requireAdminEditableShift(
            companyId = companyId,
            shiftId = shiftId,
        )

        val existing =
            repository.findById(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
            )
                ?: throw NotFoundException(
                    code = "SHIFT_TASK_NOT_FOUND",
                    message =
                        "The Shift task does not exist.",
                )

        if (
            existing.sourceTaskGroupId !=
            null
        ) {
            throw ConflictException(
                code =
                    "SHIFT_TASK_MANAGED_BY_GROUP",
                message =
                    "Tasks created from a Task Group must be managed through the Group assignment.",
            )
        }

        val input =
            validateRequest(request)

        return repository
            .updateDefinition(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
                title = input.title,
                instructions =
                    input.instructions,
                sortOrder =
                    input.sortOrder,
                dueAt = input.dueAt,
                required =
                    input.required,
                actorEmployeeId =
                    actorEmployeeId,
            )
            ?.toResponse()
            ?: throw NotFoundException(
                code = "SHIFT_TASK_NOT_FOUND",
                message =
                    "The Shift task does not exist.",
            )
    }

    suspend fun deleteForAdmin(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ) {
        requireAdminEditableShift(
            companyId = companyId,
            shiftId = shiftId,
        )

        val existing =
            repository.findById(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
            )
                ?: throw NotFoundException(
                    code = "SHIFT_TASK_NOT_FOUND",
                    message =
                        "The Shift task does not exist.",
                )

        if (
            existing.sourceTaskGroupId !=
            null
        ) {
            throw ConflictException(
                code =
                    "SHIFT_TASK_MANAGED_BY_GROUP",
                message =
                    "Tasks created from a Task Group must be managed through the Group assignment.",
            )
        }

        if (
            existing.status ==
            ShiftTaskStatus.COMPLETED
        ) {
            throw ConflictException(
                code =
                    "SHIFT_TASK_ALREADY_COMPLETED",
                message =
                    "Completed Shift tasks cannot be deleted.",
            )
        }

        repository.delete(
            companyId = companyId,
            shiftId = shiftId,
            taskId = taskId,
        )
    }

    suspend fun findForEmployee(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): List<ShiftTaskResponse> {
        requireOwnedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        return repository
            .findByShift(
                companyId = companyId,
                shiftId = shiftId,
            )
            .map { it.toResponse() }
    }

    suspend fun setEmployeeCompletion(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        taskId: UUID,
        completed: Boolean,
    ): ShiftTaskResponse {
        requireWritableOwnedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        repository.findById(
            companyId = companyId,
            shiftId = shiftId,
            taskId = taskId,
        )
            ?: throw NotFoundException(
                code = "SHIFT_TASK_NOT_FOUND",
                message =
                    "The Shift task does not exist.",
            )

        return repository
            .setCompletion(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
                completed = completed,
                employeeId = employeeId,
            )
            ?.toResponse()
            ?: throw NotFoundException(
                code = "SHIFT_TASK_NOT_FOUND",
                message =
                    "The Shift task does not exist.",
            )
    }

    private suspend fun requireShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository.findById(
            companyId = companyId,
            id = shiftId,
        )
            ?: throw NotFoundException(
                code = "SHIFT_NOT_FOUND",
                message =
                    "The requested Shift does not exist.",
            )

    private suspend fun requireAdminEditableShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift =
            requireShift(
                companyId = companyId,
                shiftId = shiftId,
            )

        if (
            shift.lifecycleStatus.name ==
            "COMPLETED" ||
            shift.lifecycleStatus.name ==
            "CANCELLED"
        ) {
            throw ConflictException(
                code =
                    "SHIFT_TASKS_READ_ONLY",
                message =
                    "Tasks cannot be changed on a completed or cancelled Shift.",
            )
        }

        return shift
    }

    private suspend fun requireOwnedShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository
            .findPublishedByIdAndEmployee(
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )
            ?: throw NotFoundException(
                code = "SHIFT_NOT_FOUND",
                message =
                    "The requested Shift does not exist.",
            )

    private suspend fun requireWritableOwnedShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift =
            requireOwnedShift(
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )

        if (
            shift.lifecycleStatus.name !=
            "IN_PROGRESS" ||
            shift.employeeClockInUtc == null ||
            shift.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code =
                    "SHIFT_TASKS_READ_ONLY",
                message =
                    "Shift tasks can be changed only while you are clocked in.",
            )
        }

        return shift
    }

    private fun validateRequest(
        request: ShiftTaskUpsertRequest,
    ): ValidatedTask {
        val title =
            request.title.trim()

        if (title.isEmpty()) {
            throw ValidationException(
                message =
                    "Task title is required.",
            )
        }

        if (title.length > 200) {
            throw ValidationException(
                message =
                    "Task title cannot exceed 200 characters.",
            )
        }

        val instructions =
            request.instructions
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }

        if (
            instructions != null &&
            instructions.length > 5000
        ) {
            throw ValidationException(
                message =
                    "Task instructions cannot exceed 5000 characters.",
            )
        }

        val dueAt =
            request.dueAt
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }
                ?.let {
                    try {
                        Instant.parse(it)
                    } catch (
                        _: DateTimeParseException
                    ) {
                        throw ValidationException(
                            message =
                                "Invalid task dueAt timestamp.",
                        )
                    }
                }

        return ValidatedTask(
            title = title,
            instructions = instructions,
            sortOrder =
                request.sortOrder,
            dueAt = dueAt,
            required = request.required,
        )
    }

    private data class ValidatedTask(
        val title: String,
        val instructions: String?,
        val sortOrder: Int,
        val dueAt: Instant?,
        val required: Boolean,
    )
}
