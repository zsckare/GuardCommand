package com.modules.patrols

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/** Validated checkpoint ready to be persisted transactionally. */
data class ValidatedClientPatrolCheckpoint(
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
    val requireNote: Boolean,
    val requirePhoto: Boolean,
    val requireGps: Boolean,
)

/** Validated Location/Site scope ready to be persisted. */
data class ValidatedClientPatrolAssignment(
    val locationId: UUID,
    val siteId: UUID?,
)

/**
 * Persistence boundary for Client Patrol Templates.
 *
 * Template metadata, checkpoints, and Location/Site scopes are written in one
 * database transaction so the admin never observes a partially updated patrol.
 */
class ClientPatrolRepository {

    suspend fun findAllByClient(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientPatrolTemplate> =
        dbQuery {
            ClientPatrolTemplatesTable
                .selectAll()
                .where {
                    (ClientPatrolTemplatesTable.companyId eq companyId) and
                            (ClientPatrolTemplatesTable.clientId eq clientId)
                }
                .orderBy(
                    ClientPatrolTemplatesTable.status to SortOrder.ASC,
                    ClientPatrolTemplatesTable.name to SortOrder.ASC,
                )
                .map { it.toPatrolTemplate() }
        }

    suspend fun findById(
        companyId: UUID,
        clientId: UUID,
        templateId: UUID,
    ): ClientPatrolTemplate? =
        dbQuery {
            findTemplateInTransaction(
                companyId = companyId,
                clientId = clientId,
                templateId = templateId,
            )
        }

    suspend fun findCheckpoints(
        companyId: UUID,
        templateId: UUID,
    ): List<ClientPatrolCheckpoint> =
        dbQuery {
            ClientPatrolTemplateCheckpointsTable
                .selectAll()
                .where {
                    (ClientPatrolTemplateCheckpointsTable.companyId eq companyId) and
                            (ClientPatrolTemplateCheckpointsTable.patrolTemplateId eq templateId)
                }
                .orderBy(
                    ClientPatrolTemplateCheckpointsTable.sortOrder to SortOrder.ASC,
                    ClientPatrolTemplateCheckpointsTable.createdAt to SortOrder.ASC,
                )
                .map { it.toPatrolCheckpoint() }
        }

    suspend fun findAssignments(
        companyId: UUID,
        templateId: UUID,
    ): List<ClientPatrolTemplateAssignment> =
        dbQuery {
            ClientPatrolTemplateAssignmentsTable
                .selectAll()
                .where {
                    (ClientPatrolTemplateAssignmentsTable.companyId eq companyId) and
                            (ClientPatrolTemplateAssignmentsTable.patrolTemplateId eq templateId)
                }
                .orderBy(
                    ClientPatrolTemplateAssignmentsTable.createdAt to SortOrder.ASC,
                )
                .map { it.toPatrolAssignment() }
        }

    suspend fun create(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        name: String,
        description: String?,
        checkpoints: List<ValidatedClientPatrolCheckpoint>,
        assignments: List<ValidatedClientPatrolAssignment>,
    ): ClientPatrolTemplate =
        dbQuery {
            val templateId = UUID.randomUUID()
            val now = OffsetDateTime.now(ZoneOffset.UTC)

            ClientPatrolTemplatesTable.insert {
                it[ClientPatrolTemplatesTable.id] = templateId
                it[ClientPatrolTemplatesTable.companyId] = companyId
                it[ClientPatrolTemplatesTable.clientId] = clientId
                it[ClientPatrolTemplatesTable.name] = name
                it[ClientPatrolTemplatesTable.description] = description
                it[ClientPatrolTemplatesTable.status] = ClientPatrolTemplateStatus.ACTIVE.name
                it[ClientPatrolTemplatesTable.createdByEmployeeId] = employeeId
                it[ClientPatrolTemplatesTable.updatedByEmployeeId] = employeeId
                it[ClientPatrolTemplatesTable.createdAt] = now
                it[ClientPatrolTemplatesTable.updatedAt] = now
            }

            insertCheckpoints(
                companyId = companyId,
                templateId = templateId,
                checkpoints = checkpoints,
                now = now,
            )

            insertAssignments(
                companyId = companyId,
                clientId = clientId,
                templateId = templateId,
                assignments = assignments,
                now = now,
            )

            findTemplateInTransaction(
                companyId = companyId,
                clientId = clientId,
                templateId = templateId,
            )!!
        }

    suspend fun update(
        companyId: UUID,
        clientId: UUID,
        templateId: UUID,
        employeeId: UUID,
        name: String,
        description: String?,
        status: ClientPatrolTemplateStatus,
        checkpoints: List<ValidatedClientPatrolCheckpoint>,
        assignments: List<ValidatedClientPatrolAssignment>,
    ): ClientPatrolTemplate? =
        dbQuery {
            val now = OffsetDateTime.now(ZoneOffset.UTC)

            val updated =
                ClientPatrolTemplatesTable.update(
                    where = {
                        (ClientPatrolTemplatesTable.companyId eq companyId) and
                                (ClientPatrolTemplatesTable.clientId eq clientId) and
                                (ClientPatrolTemplatesTable.id eq templateId)
                    },
                ) {
                    it[ClientPatrolTemplatesTable.name] = name
                    it[ClientPatrolTemplatesTable.description] = description
                    it[ClientPatrolTemplatesTable.status] = status.name
                    it[ClientPatrolTemplatesTable.updatedByEmployeeId] = employeeId
                    it[ClientPatrolTemplatesTable.updatedAt] = now
                }

            if (updated == 0) {
                return@dbQuery null
            }

            // Definitions are configuration data. Replacing children is safe
            // because operational Shift Patrol snapshots will be independent.
            ClientPatrolTemplateCheckpointsTable.deleteWhere {
                (ClientPatrolTemplateCheckpointsTable.companyId eq companyId) and
                        (ClientPatrolTemplateCheckpointsTable.patrolTemplateId eq templateId)
            }

            ClientPatrolTemplateAssignmentsTable.deleteWhere {
                (ClientPatrolTemplateAssignmentsTable.companyId eq companyId) and
                        (ClientPatrolTemplateAssignmentsTable.patrolTemplateId eq templateId)
            }

            insertCheckpoints(
                companyId = companyId,
                templateId = templateId,
                checkpoints = checkpoints,
                now = now,
            )

            insertAssignments(
                companyId = companyId,
                clientId = clientId,
                templateId = templateId,
                assignments = assignments,
                now = now,
            )

            findTemplateInTransaction(
                companyId = companyId,
                clientId = clientId,
                templateId = templateId,
            )
        }

    private fun insertCheckpoints(
        companyId: UUID,
        templateId: UUID,
        checkpoints: List<ValidatedClientPatrolCheckpoint>,
        now: OffsetDateTime,
    ) {
        checkpoints.forEach { checkpoint ->
            ClientPatrolTemplateCheckpointsTable.insert {
                it[ClientPatrolTemplateCheckpointsTable.id] = UUID.randomUUID()
                it[ClientPatrolTemplateCheckpointsTable.companyId] = companyId
                it[ClientPatrolTemplateCheckpointsTable.patrolTemplateId] = templateId
                it[ClientPatrolTemplateCheckpointsTable.name] = checkpoint.name
                it[ClientPatrolTemplateCheckpointsTable.instructions] = checkpoint.instructions
                it[ClientPatrolTemplateCheckpointsTable.sortOrder] = checkpoint.sortOrder
                it[ClientPatrolTemplateCheckpointsTable.required] = checkpoint.required
                it[
                    ClientPatrolTemplateCheckpointsTable.requireNote
                ] = checkpoint.requireNote

                it[
                    ClientPatrolTemplateCheckpointsTable.requirePhoto
                ] = checkpoint.requirePhoto

                it[
                    ClientPatrolTemplateCheckpointsTable.requireGps
                ] = checkpoint.requireGps
                it[ClientPatrolTemplateCheckpointsTable.createdAt] = now
            }
        }
    }

    private fun insertAssignments(
        companyId: UUID,
        clientId: UUID,
        templateId: UUID,
        assignments: List<ValidatedClientPatrolAssignment>,
        now: OffsetDateTime,
    ) {
        assignments.forEach { assignment ->
            ClientPatrolTemplateAssignmentsTable.insert {
                it[ClientPatrolTemplateAssignmentsTable.id] = UUID.randomUUID()
                it[ClientPatrolTemplateAssignmentsTable.companyId] = companyId
                it[ClientPatrolTemplateAssignmentsTable.clientId] = clientId
                it[ClientPatrolTemplateAssignmentsTable.patrolTemplateId] = templateId
                it[ClientPatrolTemplateAssignmentsTable.locationId] = assignment.locationId
                it[ClientPatrolTemplateAssignmentsTable.siteId] = assignment.siteId
                it[ClientPatrolTemplateAssignmentsTable.createdAt] = now
            }
        }
    }

    private fun findTemplateInTransaction(
        companyId: UUID,
        clientId: UUID,
        templateId: UUID,
    ): ClientPatrolTemplate? =
        ClientPatrolTemplatesTable
            .selectAll()
            .where {
                (ClientPatrolTemplatesTable.companyId eq companyId) and
                        (ClientPatrolTemplatesTable.clientId eq clientId) and
                        (ClientPatrolTemplatesTable.id eq templateId)
            }
            .singleOrNull()
            ?.toPatrolTemplate()

    private fun ResultRow.toPatrolTemplate() =
        ClientPatrolTemplate(
            id = this[ClientPatrolTemplatesTable.id],
            companyId = this[ClientPatrolTemplatesTable.companyId],
            clientId = this[ClientPatrolTemplatesTable.clientId],
            name = this[ClientPatrolTemplatesTable.name],
            description = this[ClientPatrolTemplatesTable.description],
            status = ClientPatrolTemplateStatus.valueOf(
                this[ClientPatrolTemplatesTable.status]
            ),
            createdByEmployeeId = this[ClientPatrolTemplatesTable.createdByEmployeeId],
            updatedByEmployeeId = this[ClientPatrolTemplatesTable.updatedByEmployeeId],
            createdAt = this[ClientPatrolTemplatesTable.createdAt].toInstant(),
            updatedAt = this[ClientPatrolTemplatesTable.updatedAt].toInstant(),
        )

    private fun ResultRow.toPatrolCheckpoint() =
        ClientPatrolCheckpoint(
            id = this[ClientPatrolTemplateCheckpointsTable.id],
            companyId = this[ClientPatrolTemplateCheckpointsTable.companyId],
            patrolTemplateId = this[ClientPatrolTemplateCheckpointsTable.patrolTemplateId],
            name = this[ClientPatrolTemplateCheckpointsTable.name],
            instructions = this[ClientPatrolTemplateCheckpointsTable.instructions],
            sortOrder = this[ClientPatrolTemplateCheckpointsTable.sortOrder],
            required = this[ClientPatrolTemplateCheckpointsTable.required],
            requireNote =
                this[
                    ClientPatrolTemplateCheckpointsTable.requireNote
                ],

            requirePhoto =
                this[
                    ClientPatrolTemplateCheckpointsTable.requirePhoto
                ],

            requireGps =
                this[
                    ClientPatrolTemplateCheckpointsTable.requireGps
                ],
            createdAt = this[ClientPatrolTemplateCheckpointsTable.createdAt].toInstant(),
        )

    private fun ResultRow.toPatrolAssignment() =
        ClientPatrolTemplateAssignment(
            id = this[ClientPatrolTemplateAssignmentsTable.id],
            companyId = this[ClientPatrolTemplateAssignmentsTable.companyId],
            clientId = this[ClientPatrolTemplateAssignmentsTable.clientId],
            patrolTemplateId = this[ClientPatrolTemplateAssignmentsTable.patrolTemplateId],
            locationId = this[ClientPatrolTemplateAssignmentsTable.locationId],
            siteId = this[ClientPatrolTemplateAssignmentsTable.siteId],
            createdAt = this[ClientPatrolTemplateAssignmentsTable.createdAt].toInstant(),
        )
}
