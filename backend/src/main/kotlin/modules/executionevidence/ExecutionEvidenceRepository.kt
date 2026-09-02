package com.modules.executionevidence

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Persistence boundary for Task and Patrol checkpoint photo evidence.
 *
 * Frontera de persistencia para evidencia fotográfica de Tasks y checkpoints.
 */
class ExecutionEvidenceRepository {

    suspend fun countTaskAttachments(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ): Long =
        dbQuery {
            ShiftTaskAttachmentsTable
                .selectAll()
                .where {
                    (ShiftTaskAttachmentsTable.companyId eq companyId) and
                            (ShiftTaskAttachmentsTable.shiftId eq shiftId) and
                            (ShiftTaskAttachmentsTable.shiftTaskId eq taskId)
                }
                .count()
        }

    suspend fun findTaskAttachments(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ): List<ShiftTaskAttachment> =
        dbQuery {
            ShiftTaskAttachmentsTable
                .selectAll()
                .where {
                    (ShiftTaskAttachmentsTable.companyId eq companyId) and
                            (ShiftTaskAttachmentsTable.shiftId eq shiftId) and
                            (ShiftTaskAttachmentsTable.shiftTaskId eq taskId)
                }
                .orderBy(
                    ShiftTaskAttachmentsTable.createdAt to SortOrder.ASC,
                )
                .map { it.toTaskAttachment() }
        }

    suspend fun findTaskAttachmentById(
        attachmentId: UUID,
    ): ShiftTaskAttachment? =
        dbQuery {
            ShiftTaskAttachmentsTable
                .selectAll()
                .where {
                    ShiftTaskAttachmentsTable.id eq attachmentId
                }
                .singleOrNull()
                ?.toTaskAttachment()
        }

    suspend fun findTaskAttachment(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
        attachmentId: UUID,
    ): ShiftTaskAttachment? =
        dbQuery {
            ShiftTaskAttachmentsTable
                .selectAll()
                .where {
                    (ShiftTaskAttachmentsTable.companyId eq companyId) and
                            (ShiftTaskAttachmentsTable.shiftId eq shiftId) and
                            (ShiftTaskAttachmentsTable.shiftTaskId eq taskId) and
                            (ShiftTaskAttachmentsTable.id eq attachmentId)
                }
                .singleOrNull()
                ?.toTaskAttachment()
        }

    suspend fun addTaskAttachment(
        attachmentId: UUID,
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
        originalFileName: String,
        storageKey: String,
        mimeType: String,
        fileSizeBytes: Long,
        employeeId: UUID,
    ): ShiftTaskAttachment =
        dbQuery {
            val now = OffsetDateTime.now(ZoneOffset.UTC)

            ShiftTaskAttachmentsTable.insert {
                it[ShiftTaskAttachmentsTable.id] = attachmentId
                it[ShiftTaskAttachmentsTable.companyId] = companyId
                it[ShiftTaskAttachmentsTable.shiftId] = shiftId
                it[ShiftTaskAttachmentsTable.shiftTaskId] = taskId
                it[ShiftTaskAttachmentsTable.originalFileName] = originalFileName
                it[ShiftTaskAttachmentsTable.storageKey] = storageKey
                it[ShiftTaskAttachmentsTable.mimeType] = mimeType
                it[ShiftTaskAttachmentsTable.fileSizeBytes] = fileSizeBytes
                it[ShiftTaskAttachmentsTable.createdByEmployeeId] = employeeId
                it[ShiftTaskAttachmentsTable.createdAt] = now
            }

            ShiftTaskAttachmentsTable
                .selectAll()
                .where { ShiftTaskAttachmentsTable.id eq attachmentId }
                .single()
                .toTaskAttachment()
        }

    suspend fun deleteTaskAttachment(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
        attachmentId: UUID,
    ): Boolean =
        dbQuery {
            ShiftTaskAttachmentsTable.deleteWhere {
                (ShiftTaskAttachmentsTable.companyId eq companyId) and
                        (ShiftTaskAttachmentsTable.shiftId eq shiftId) and
                        (ShiftTaskAttachmentsTable.shiftTaskId eq taskId) and
                        (ShiftTaskAttachmentsTable.id eq attachmentId)
            } > 0
        }

    suspend fun countPatrolCheckpointAttachments(
        companyId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
    ): Long =
        dbQuery {
            ShiftPatrolCheckpointAttachmentsTable
                .selectAll()
                .where {
                    (ShiftPatrolCheckpointAttachmentsTable.companyId eq companyId) and
                            (ShiftPatrolCheckpointAttachmentsTable.shiftId eq shiftId) and
                            (ShiftPatrolCheckpointAttachmentsTable.shiftPatrolId eq patrolId) and
                            (ShiftPatrolCheckpointAttachmentsTable.checkpointId eq checkpointId)
                }
                .count()
        }

    suspend fun findPatrolCheckpointAttachments(
        companyId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
    ): List<ShiftPatrolCheckpointAttachment> =
        dbQuery {
            ShiftPatrolCheckpointAttachmentsTable
                .selectAll()
                .where {
                    (ShiftPatrolCheckpointAttachmentsTable.companyId eq companyId) and
                            (ShiftPatrolCheckpointAttachmentsTable.shiftId eq shiftId) and
                            (ShiftPatrolCheckpointAttachmentsTable.shiftPatrolId eq patrolId) and
                            (ShiftPatrolCheckpointAttachmentsTable.checkpointId eq checkpointId)
                }
                .orderBy(
                    ShiftPatrolCheckpointAttachmentsTable.createdAt to SortOrder.ASC,
                )
                .map { it.toPatrolAttachment() }
        }

    suspend fun findPatrolCheckpointAttachmentById(
        attachmentId: UUID,
    ): ShiftPatrolCheckpointAttachment? =
        dbQuery {
            ShiftPatrolCheckpointAttachmentsTable
                .selectAll()
                .where {
                    ShiftPatrolCheckpointAttachmentsTable.id eq attachmentId
                }
                .singleOrNull()
                ?.toPatrolAttachment()
        }

    suspend fun findPatrolCheckpointAttachment(
        companyId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        attachmentId: UUID,
    ): ShiftPatrolCheckpointAttachment? =
        dbQuery {
            ShiftPatrolCheckpointAttachmentsTable
                .selectAll()
                .where {
                    (ShiftPatrolCheckpointAttachmentsTable.companyId eq companyId) and
                            (ShiftPatrolCheckpointAttachmentsTable.shiftId eq shiftId) and
                            (ShiftPatrolCheckpointAttachmentsTable.shiftPatrolId eq patrolId) and
                            (ShiftPatrolCheckpointAttachmentsTable.checkpointId eq checkpointId) and
                            (ShiftPatrolCheckpointAttachmentsTable.id eq attachmentId)
                }
                .singleOrNull()
                ?.toPatrolAttachment()
        }

    suspend fun addPatrolCheckpointAttachment(
        attachmentId: UUID,
        companyId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        originalFileName: String,
        storageKey: String,
        mimeType: String,
        fileSizeBytes: Long,
        employeeId: UUID,
    ): ShiftPatrolCheckpointAttachment =
        dbQuery {
            val now = OffsetDateTime.now(ZoneOffset.UTC)

            ShiftPatrolCheckpointAttachmentsTable.insert {
                it[ShiftPatrolCheckpointAttachmentsTable.id] = attachmentId
                it[ShiftPatrolCheckpointAttachmentsTable.companyId] = companyId
                it[ShiftPatrolCheckpointAttachmentsTable.shiftId] = shiftId
                it[ShiftPatrolCheckpointAttachmentsTable.shiftPatrolId] = patrolId
                it[ShiftPatrolCheckpointAttachmentsTable.checkpointId] = checkpointId
                it[ShiftPatrolCheckpointAttachmentsTable.originalFileName] = originalFileName
                it[ShiftPatrolCheckpointAttachmentsTable.storageKey] = storageKey
                it[ShiftPatrolCheckpointAttachmentsTable.mimeType] = mimeType
                it[ShiftPatrolCheckpointAttachmentsTable.fileSizeBytes] = fileSizeBytes
                it[ShiftPatrolCheckpointAttachmentsTable.createdByEmployeeId] = employeeId
                it[ShiftPatrolCheckpointAttachmentsTable.createdAt] = now
            }

            ShiftPatrolCheckpointAttachmentsTable
                .selectAll()
                .where {
                    ShiftPatrolCheckpointAttachmentsTable.id eq attachmentId
                }
                .single()
                .toPatrolAttachment()
        }

    suspend fun deletePatrolCheckpointAttachment(
        companyId: UUID,
        shiftId: UUID,
        patrolId: UUID,
        checkpointId: UUID,
        attachmentId: UUID,
    ): Boolean =
        dbQuery {
            ShiftPatrolCheckpointAttachmentsTable.deleteWhere {
                (ShiftPatrolCheckpointAttachmentsTable.companyId eq companyId) and
                        (ShiftPatrolCheckpointAttachmentsTable.shiftId eq shiftId) and
                        (ShiftPatrolCheckpointAttachmentsTable.shiftPatrolId eq patrolId) and
                        (ShiftPatrolCheckpointAttachmentsTable.checkpointId eq checkpointId) and
                        (ShiftPatrolCheckpointAttachmentsTable.id eq attachmentId)
            } > 0
        }

    private fun ResultRow.toTaskAttachment() =
        ShiftTaskAttachment(
            id = this[ShiftTaskAttachmentsTable.id],
            companyId = this[ShiftTaskAttachmentsTable.companyId],
            shiftId = this[ShiftTaskAttachmentsTable.shiftId],
            shiftTaskId = this[ShiftTaskAttachmentsTable.shiftTaskId],
            originalFileName = this[ShiftTaskAttachmentsTable.originalFileName],
            storageKey = this[ShiftTaskAttachmentsTable.storageKey],
            mimeType = this[ShiftTaskAttachmentsTable.mimeType],
            fileSizeBytes = this[ShiftTaskAttachmentsTable.fileSizeBytes],
            createdByEmployeeId = this[ShiftTaskAttachmentsTable.createdByEmployeeId],
            createdAt = this[ShiftTaskAttachmentsTable.createdAt].toInstant(),
        )

    private fun ResultRow.toPatrolAttachment() =
        ShiftPatrolCheckpointAttachment(
            id = this[ShiftPatrolCheckpointAttachmentsTable.id],
            companyId = this[ShiftPatrolCheckpointAttachmentsTable.companyId],
            shiftId = this[ShiftPatrolCheckpointAttachmentsTable.shiftId],
            shiftPatrolId = this[ShiftPatrolCheckpointAttachmentsTable.shiftPatrolId],
            checkpointId = this[ShiftPatrolCheckpointAttachmentsTable.checkpointId],
            originalFileName = this[ShiftPatrolCheckpointAttachmentsTable.originalFileName],
            storageKey = this[ShiftPatrolCheckpointAttachmentsTable.storageKey],
            mimeType = this[ShiftPatrolCheckpointAttachmentsTable.mimeType],
            fileSizeBytes = this[ShiftPatrolCheckpointAttachmentsTable.fileSizeBytes],
            createdByEmployeeId = this[ShiftPatrolCheckpointAttachmentsTable.createdByEmployeeId],
            createdAt = this[ShiftPatrolCheckpointAttachmentsTable.createdAt].toInstant(),
        )
}
