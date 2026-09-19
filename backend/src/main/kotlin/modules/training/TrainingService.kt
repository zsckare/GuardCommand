package com.modules.training

import com.common.ValidationException
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

class TrainingService(private val repository: TrainingRepository, private val fileStorage: TrainingFileStorage) {
    suspend fun listCourses(companyId: UUID) = repository.listCourses(companyId)
    suspend fun createCourse(companyId: UUID, r: CreateTrainingCourseRequest): TrainingCourseResponse {
        requireText(r.code, "code"); requireText(
            r.name,
            "name"
        ); if (r.validityDays != null && r.validityDays <= 0) throw ValidationException(message = "validityDays must be greater than zero."); if (r.warningDaysBeforeExpiration !in 0..3650) throw ValidationException(
            message = "warningDaysBeforeExpiration must be between 0 and 3650."
        ); return try {
            repository.createCourse(
                companyId,
                r.code.trim().uppercase(),
                r.name.trim(),
                r.description.clean(),
                r.validityDays,
                r.warningDaysBeforeExpiration
            )
        } catch (e: Exception) {
            throw ValidationException(message = e.message ?: "Unable to create Training Course.")
        }
    }

    suspend fun listEmployeeTraining(companyId: UUID, employeeId: UUID) =
        repository.listEmployeeTraining(companyId, employeeId)

    suspend fun assign(companyId: UUID, actor: UUID, r: AssignTrainingRequest) = try {
        repository.assign(
            companyId,
            actor,
            r.employeeId.uuid("employeeId"),
            r.courseId.uuid("courseId"),
            r.assignedDate.date("assignedDate") ?: LocalDate.now(),
            r.dueDate.date("dueDate"),
            r.provider.clean(),
            r.notes.clean()
        )
    } catch (e: Exception) {
        throw ValidationException(message = e.message ?: "Unable to assign Training.")
    }

    suspend fun update(companyId: UUID, id: UUID, r: UpdateEmployeeTrainingRequest): EmployeeTrainingResponse {
        val status = r.status.trim().uppercase(); if (status !in setOf(
                "ASSIGNED",
                "IN_PROGRESS",
                "COMPLETED",
                "WAIVED"
            )
        ) throw ValidationException(message = "Invalid Training status.");
        val completed =
            r.completedDate.date("completedDate"); if (status == "COMPLETED" && completed == null) throw ValidationException(
            message = "completedDate is required when Training is completed."
        );
        val score = r.score?.takeIf { it.isNotBlank() }?.toBigDecimalOrNull()
            ?: if (r.score.isNullOrBlank()) null else throw ValidationException(message = "score must be numeric."); if (score != null && (score < BigDecimal.ZERO || score > BigDecimal(
                "100"
            ))
        ) throw ValidationException(message = "score must be between 0 and 100."); return repository.updateAssignment(
            companyId,
            id,
            status,
            r.startedDate.date("startedDate"),
            completed,
            r.expirationDate.date("expirationDate"),
            score,
            r.provider.clean(),
            r.notes.clean()
        ) ?: throw ValidationException(message = "Employee Training not found.")
    }

    suspend fun listRequirements(companyId: UUID) = repository.listRequirements(companyId)
    suspend fun createRequirement(
        companyId: UUID,
        actor: UUID,
        r: CreateTrainingRequirementRequest
    ): TrainingRequirementResponse {
        val location = r.locationId?.takeIf { it.isNotBlank() }?.uuid("locationId");
        val site = r.siteId?.takeIf { it.isNotBlank() }
            ?.uuid("siteId"); if (location == null && site == null) throw ValidationException(message = "A Location or Site is required.");
        val level = r.requirementLevel.trim().uppercase(); if (level !in setOf(
                "REQUIRED",
                "OPTIONAL"
            )
        ) throw ValidationException(message = "requirementLevel must be REQUIRED or OPTIONAL."); return try {
            repository.createRequirement(companyId, actor, r.courseId.uuid("courseId"), location, site, level)
        } catch (e: Exception) {
            throw ValidationException(message = e.message ?: "Unable to create Training requirement.")
        }
    }

    suspend fun missingRequiredTraining(
        companyId: UUID,
        employeeId: UUID,
        locationId: UUID,
        siteId: UUID?,
        shiftDate: LocalDate
    ) = repository.missingRequiredTraining(companyId, employeeId, locationId, siteId, shiftDate)

    suspend fun dashboard(companyId: UUID) = repository.dashboard(companyId)
    suspend fun uploadDocument(
        companyId: UUID,
        id: UUID,
        fileName: String?,
        contentType: String?,
        bytes: ByteArray
    ): EmployeeTrainingResponse {
        if (bytes.isEmpty()) throw ValidationException(message = "Training document cannot be empty."); if (bytes.size > 10 * 1024 * 1024) throw ValidationException(
            message = "Training document cannot exceed 10 MB."
        );
        val existing = repository.findDocument(companyId, id)
            ?: throw ValidationException(message = "Employee Training not found.");
        val safeName = fileName.clean() ?: "training-document";
        val type = contentType.clean() ?: "application/octet-stream";
        val key = "${companyId}/${id}/${UUID.randomUUID()}"; fileStorage.save(key, bytes); return try {
            val updated = repository.attachDocument(companyId, id, key, safeName, type) ?: throw ValidationException(
                message = "Employee Training not found."
            ); existing.storageKey?.let { runCatching { fileStorage.delete(it) } }; updated
        } catch (e: Exception) {
            runCatching { fileStorage.delete(key) }; throw e
        }
    }

    suspend fun downloadDocument(companyId: UUID, id: UUID): TrainingDocumentDownload {
        val d = repository.findDocument(companyId, id)
            ?: throw ValidationException(message = "Employee Training not found.");
        val key = d.storageKey
            ?: throw ValidationException(message = "Training document not found."); return TrainingDocumentDownload(
            d.originalFileName ?: "training-document",
            d.contentType ?: "application/octet-stream",
            fileStorage.read(key)
        )
    }

    suspend fun removeDocument(companyId: UUID, id: UUID): EmployeeTrainingResponse {
        val d = repository.findDocument(companyId, id)
            ?: throw ValidationException(message = "Employee Training not found.");
        val updated = repository.clearDocument(companyId, id)
            ?: throw ValidationException(message = "Employee Training not found."); d.storageKey?.let {
            runCatching {
                fileStorage.delete(
                    it
                )
            }
        }; return updated
    }
}

private fun String.uuid(field: String) = try {
    UUID.fromString(trim())
} catch (_: Exception) {
    throw ValidationException(message = "$field must be a valid UUID.")
}

private fun String?.date(field: String) = this?.takeIf { it.isNotBlank() }?.let {
    try {
        LocalDate.parse(it.trim())
    } catch (_: Exception) {
        throw ValidationException(message = "$field must use YYYY-MM-DD format.")
    }
}

private fun String?.clean() = this?.trim()?.takeIf { it.isNotBlank() }
private fun requireText(v: String, field: String) {
    if (v.isBlank()) throw ValidationException(message = "$field is required.")
}
