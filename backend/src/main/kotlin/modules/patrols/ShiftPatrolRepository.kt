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
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Persistence boundary for operational Shift Patrol snapshots.
 *
 * Assignment and checkpoint materialization happen in one transaction so a
 * Shift can never end up with only part of a Patrol.
 */
class ShiftPatrolRepository {

    suspend fun findByShift(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftPatrol> =
        dbQuery {
            ShiftPatrolsTable
                .selectAll()
                .where {
                    (ShiftPatrolsTable.companyId eq companyId) and
                            (ShiftPatrolsTable.shiftId eq shiftId)
                }
                .orderBy(
                    ShiftPatrolsTable.scheduledAt to SortOrder.ASC,
                    ShiftPatrolsTable.assignedAt to SortOrder.ASC,
                )
                .map {
                    it.toShiftPatrol()
                }
        }

    suspend fun findById(
        companyId: UUID,
        shiftId: UUID,
        shiftPatrolId: UUID,
    ): ShiftPatrol? =
        dbQuery {
            ShiftPatrolsTable
                .selectAll()
                .where {
                    (ShiftPatrolsTable.companyId eq companyId) and
                            (ShiftPatrolsTable.shiftId eq shiftId) and
                            (ShiftPatrolsTable.id eq shiftPatrolId)
                }
                .singleOrNull()
                ?.toShiftPatrol()
        }

    suspend fun findByTemplate(
        companyId: UUID,
        shiftId: UUID,
        templateId: UUID,
    ): ShiftPatrol? =
        dbQuery {
            ShiftPatrolsTable
                .selectAll()
                .where {
                    (ShiftPatrolsTable.companyId eq companyId) and
                            (ShiftPatrolsTable.shiftId eq shiftId) and
                            (
                                    ShiftPatrolsTable.sourcePatrolTemplateId eq
                                            templateId
                                    )
                }
                .singleOrNull()
                ?.toShiftPatrol()
        }

    suspend fun findCheckpoints(
        companyId: UUID,
        shiftPatrolId: UUID,
    ): List<ShiftPatrolCheckpoint> =
        dbQuery {
            ShiftPatrolCheckpointsTable
                .selectAll()
                .where {
                    (ShiftPatrolCheckpointsTable.companyId eq companyId) and
                            (
                                    ShiftPatrolCheckpointsTable.shiftPatrolId eq
                                            shiftPatrolId
                                    )
                }
                .orderBy(
                    ShiftPatrolCheckpointsTable.sortOrder to SortOrder.ASC,
                    ShiftPatrolCheckpointsTable.createdAt to SortOrder.ASC,
                )
                .map {
                    it.toShiftPatrolCheckpoint()
                }
        }

    /**
     * Idempotently assigns a Template and snapshots its checkpoints.
     */
    suspend fun assignWithSnapshots(
        companyId: UUID,
        shiftId: UUID,
        templateId: UUID,
        employeeId: UUID,
        name: String,
        description: String?,
        scheduledAt: Instant?,
        checkpoints:
        List<ShiftPatrolCheckpointSnapshotInput>,
    ): ShiftPatrol =
        dbQuery {
            val existing =
                ShiftPatrolsTable
                    .selectAll()
                    .where {
                        (ShiftPatrolsTable.companyId eq companyId) and
                                (ShiftPatrolsTable.shiftId eq shiftId) and
                                (
                                        ShiftPatrolsTable.sourcePatrolTemplateId eq
                                                templateId
                                        )
                    }
                    .singleOrNull()
                    ?.toShiftPatrol()

            if (existing != null) {
                return@dbQuery existing
            }

            val patrolId =
                UUID.randomUUID()

            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ShiftPatrolsTable.insert {
                it[ShiftPatrolsTable.id] =
                    patrolId
                it[ShiftPatrolsTable.companyId] =
                    companyId
                it[ShiftPatrolsTable.shiftId] =
                    shiftId
                it[
                    ShiftPatrolsTable
                        .sourcePatrolTemplateId
                ] = templateId
                it[ShiftPatrolsTable.name] =
                    name
                it[ShiftPatrolsTable.description] =
                    description
                it[ShiftPatrolsTable.scheduledAt] =
                    scheduledAt
                        ?.atOffset(
                            ZoneOffset.UTC
                        )
                it[ShiftPatrolsTable.status] =
                    ShiftPatrolStatus.PENDING.name
                it[ShiftPatrolsTable.startedAt] =
                    null
                it[ShiftPatrolsTable.completedAt] =
                    null
                it[
                    ShiftPatrolsTable
                        .assignedByEmployeeId
                ] = employeeId
                it[ShiftPatrolsTable.assignedAt] =
                    now
                it[ShiftPatrolsTable.createdAt] =
                    now
                it[ShiftPatrolsTable.updatedAt] =
                    now
            }

            checkpoints.forEach {
                    checkpoint ->
                ShiftPatrolCheckpointsTable
                    .insert {
                        it[
                            ShiftPatrolCheckpointsTable
                                .id
                        ] = UUID.randomUUID()
                        it[
                            ShiftPatrolCheckpointsTable
                                .companyId
                        ] = companyId
                        it[
                            ShiftPatrolCheckpointsTable
                                .shiftPatrolId
                        ] = patrolId
                        it[
                            ShiftPatrolCheckpointsTable
                                .sourceCheckpointId
                        ] = checkpoint
                            .sourceCheckpointId
                        it[
                            ShiftPatrolCheckpointsTable
                                .name
                        ] = checkpoint.name
                        it[
                            ShiftPatrolCheckpointsTable
                                .instructions
                        ] = checkpoint.instructions
                        it[
                            ShiftPatrolCheckpointsTable
                                .sortOrder
                        ] = checkpoint.sortOrder
                        it[
                            ShiftPatrolCheckpointsTable
                                .required
                        ] = checkpoint.required
                        it[
                            ShiftPatrolCheckpointsTable
                                .requireNote
                        ] = checkpoint.requireNote
                        it[
                            ShiftPatrolCheckpointsTable
                                .requirePhoto
                        ] = checkpoint.requirePhoto
                        it[
                            ShiftPatrolCheckpointsTable
                                .requireGps
                        ] = checkpoint.requireGps
                        it[
                            ShiftPatrolCheckpointsTable
                                .status
                        ] =
                            ShiftPatrolCheckpointStatus
                                .PENDING
                                .name
                        it[
                            ShiftPatrolCheckpointsTable
                                .completedAt
                        ] = null
                        it[
                            ShiftPatrolCheckpointsTable
                                .completedByEmployeeId
                        ] = null
                        it[
                            ShiftPatrolCheckpointsTable
                                .completionNote
                        ] = null
                        it[
                            ShiftPatrolCheckpointsTable
                                .completionLatitude
                        ] = null
                        it[
                            ShiftPatrolCheckpointsTable
                                .completionLongitude
                        ] = null
                        it[
                            ShiftPatrolCheckpointsTable
                                .createdAt
                        ] = now
                        it[
                            ShiftPatrolCheckpointsTable
                                .updatedAt
                        ] = now
                    }
            }

            ShiftPatrolsTable
                .selectAll()
                .where {
                    (ShiftPatrolsTable.companyId eq companyId) and
                            (ShiftPatrolsTable.id eq patrolId)
                }
                .single()
                .toShiftPatrol()
        }

    /**
     * Starts one Patrol using server UTC.
     *
     * The status condition makes this safe against duplicate taps: only a
     * PENDING Patrol can transition to IN_PROGRESS.
     */
    suspend fun start(
        companyId: UUID,
        shiftId: UUID,
        shiftPatrolId: UUID,
    ): ShiftPatrol? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ShiftPatrolsTable.update({
                (ShiftPatrolsTable.companyId eq companyId) and
                        (ShiftPatrolsTable.shiftId eq shiftId) and
                        (ShiftPatrolsTable.id eq shiftPatrolId) and
                        (
                                ShiftPatrolsTable.status eq
                                        ShiftPatrolStatus.PENDING.name
                                )
            }) {
                it[ShiftPatrolsTable.status] =
                    ShiftPatrolStatus.IN_PROGRESS.name
                it[ShiftPatrolsTable.startedAt] =
                    now
                it[ShiftPatrolsTable.updatedAt] =
                    now
            }

            ShiftPatrolsTable
                .selectAll()
                .where {
                    (ShiftPatrolsTable.companyId eq companyId) and
                            (ShiftPatrolsTable.shiftId eq shiftId) and
                            (ShiftPatrolsTable.id eq shiftPatrolId)
                }
                .singleOrNull()
                ?.toShiftPatrol()
        }

    /**
     * Completes one checkpoint using server UTC.
     *
     * Completion is idempotent at the service layer; this update only touches
     * PENDING checkpoints and records the authenticated employee as actor.
     */
    suspend fun completeCheckpoint(
        companyId: UUID,
        shiftPatrolId: UUID,
        checkpointId: UUID,
        employeeId: UUID,
        completionNote: String?,
        completionLatitude: Double?,
        completionLongitude: Double?,
    ): ShiftPatrolCheckpoint? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ShiftPatrolCheckpointsTable.update({
                (ShiftPatrolCheckpointsTable.companyId eq companyId) and
                        (
                                ShiftPatrolCheckpointsTable.shiftPatrolId eq
                                        shiftPatrolId
                                ) and
                        (ShiftPatrolCheckpointsTable.id eq checkpointId) and
                        (
                                ShiftPatrolCheckpointsTable.status eq
                                        ShiftPatrolCheckpointStatus.PENDING.name
                                )
            }) {
                it[ShiftPatrolCheckpointsTable.status] =
                    ShiftPatrolCheckpointStatus.COMPLETED.name
                it[ShiftPatrolCheckpointsTable.completedAt] =
                    now
                it[
                    ShiftPatrolCheckpointsTable
                        .completedByEmployeeId
                ] = employeeId
                it[ShiftPatrolCheckpointsTable.completionNote] =
                    completionNote
                it[ShiftPatrolCheckpointsTable.completionLatitude] =
                    completionLatitude
                it[ShiftPatrolCheckpointsTable.completionLongitude] =
                    completionLongitude
                it[ShiftPatrolCheckpointsTable.updatedAt] =
                    now
            }

            ShiftPatrolCheckpointsTable
                .selectAll()
                .where {
                    (ShiftPatrolCheckpointsTable.companyId eq companyId) and
                            (
                                    ShiftPatrolCheckpointsTable.shiftPatrolId eq
                                            shiftPatrolId
                                    ) and
                            (
                                    ShiftPatrolCheckpointsTable.id eq
                                            checkpointId
                                    )
                }
                .singleOrNull()
                ?.toShiftPatrolCheckpoint()
        }

    /**
     * Resolves one checkpoint as SKIPPED. Validation of whether a skip is
     * allowed belongs to MobileShiftPatrolService.
     *
     * Resuelve un checkpoint como SKIPPED. Las reglas de negocio del skip se
     * validan en MobileShiftPatrolService.
     */
    suspend fun skipCheckpoint(
        companyId: UUID,
        shiftPatrolId: UUID,
        checkpointId: UUID,
        employeeId: UUID,
        completionNote: String?,
        completionLatitude: Double?,
        completionLongitude: Double?,
    ): ShiftPatrolCheckpoint? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ShiftPatrolCheckpointsTable.update({
                (ShiftPatrolCheckpointsTable.companyId eq companyId) and
                        (ShiftPatrolCheckpointsTable.shiftPatrolId eq shiftPatrolId) and
                        (ShiftPatrolCheckpointsTable.id eq checkpointId) and
                        (ShiftPatrolCheckpointsTable.status eq ShiftPatrolCheckpointStatus.PENDING.name)
            }) {
                it[ShiftPatrolCheckpointsTable.status] =
                    ShiftPatrolCheckpointStatus.SKIPPED.name
                it[ShiftPatrolCheckpointsTable.completedAt] = now
                it[ShiftPatrolCheckpointsTable.completedByEmployeeId] = employeeId
                it[ShiftPatrolCheckpointsTable.completionNote] = completionNote
                it[ShiftPatrolCheckpointsTable.completionLatitude] = completionLatitude
                it[ShiftPatrolCheckpointsTable.completionLongitude] = completionLongitude
                it[ShiftPatrolCheckpointsTable.updatedAt] = now
            }

            ShiftPatrolCheckpointsTable
                .selectAll()
                .where {
                    (ShiftPatrolCheckpointsTable.companyId eq companyId) and
                            (ShiftPatrolCheckpointsTable.shiftPatrolId eq shiftPatrolId) and
                            (ShiftPatrolCheckpointsTable.id eq checkpointId)
                }
                .singleOrNull()
                ?.toShiftPatrolCheckpoint()
        }

    /**
     * Final Patrol transition. Required-checkpoint validation is performed by
     * the service immediately before this repository call.
     */
    suspend fun complete(
        companyId: UUID,
        shiftId: UUID,
        shiftPatrolId: UUID,
    ): ShiftPatrol? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ShiftPatrolsTable.update({
                (ShiftPatrolsTable.companyId eq companyId) and
                        (ShiftPatrolsTable.shiftId eq shiftId) and
                        (ShiftPatrolsTable.id eq shiftPatrolId) and
                        (
                                ShiftPatrolsTable.status eq
                                        ShiftPatrolStatus.IN_PROGRESS.name
                                )
            }) {
                it[ShiftPatrolsTable.status] =
                    ShiftPatrolStatus.COMPLETED.name
                it[ShiftPatrolsTable.completedAt] =
                    now
                it[ShiftPatrolsTable.updatedAt] =
                    now
            }

            ShiftPatrolsTable
                .selectAll()
                .where {
                    (ShiftPatrolsTable.companyId eq companyId) and
                            (ShiftPatrolsTable.shiftId eq shiftId) and
                            (ShiftPatrolsTable.id eq shiftPatrolId)
                }
                .singleOrNull()
                ?.toShiftPatrol()
        }

    /**
     * A Patrol may be removed only before guard execution starts.
     */
    suspend fun deleteIfPending(
        companyId: UUID,
        shiftId: UUID,
        shiftPatrolId: UUID,
    ): Boolean =
        dbQuery {
            val patrol =
                ShiftPatrolsTable
                    .selectAll()
                    .where {
                        (ShiftPatrolsTable.companyId eq companyId) and
                                (ShiftPatrolsTable.shiftId eq shiftId) and
                                (ShiftPatrolsTable.id eq shiftPatrolId)
                    }
                    .singleOrNull()
                    ?.toShiftPatrol()
                    ?: return@dbQuery true

            if (
                patrol.status !=
                ShiftPatrolStatus.PENDING
            ) {
                return@dbQuery false
            }

            ShiftPatrolsTable.deleteWhere {
                (ShiftPatrolsTable.companyId eq companyId) and
                        (ShiftPatrolsTable.shiftId eq shiftId) and
                        (ShiftPatrolsTable.id eq shiftPatrolId)
            }

            true
        }

    private fun ResultRow.toShiftPatrol() =
        ShiftPatrol(
            id =
                this[ShiftPatrolsTable.id],
            companyId =
                this[ShiftPatrolsTable.companyId],
            shiftId =
                this[ShiftPatrolsTable.shiftId],
            sourcePatrolTemplateId =
                this[
                    ShiftPatrolsTable
                        .sourcePatrolTemplateId
                ],
            name =
                this[ShiftPatrolsTable.name],
            description =
                this[
                    ShiftPatrolsTable
                        .description
                ],
            scheduledAt =
                this[
                    ShiftPatrolsTable
                        .scheduledAt
                ]?.toInstant(),
            status =
                ShiftPatrolStatus.valueOf(
                    this[ShiftPatrolsTable.status]
                ),
            startedAt =
                this[
                    ShiftPatrolsTable
                        .startedAt
                ]?.toInstant(),
            completedAt =
                this[
                    ShiftPatrolsTable
                        .completedAt
                ]?.toInstant(),
            assignedByEmployeeId =
                this[
                    ShiftPatrolsTable
                        .assignedByEmployeeId
                ],
            assignedAt =
                this[
                    ShiftPatrolsTable
                        .assignedAt
                ].toInstant(),
            createdAt =
                this[
                    ShiftPatrolsTable
                        .createdAt
                ].toInstant(),
            updatedAt =
                this[
                    ShiftPatrolsTable
                        .updatedAt
                ].toInstant(),
        )

    private fun ResultRow
            .toShiftPatrolCheckpoint() =
        ShiftPatrolCheckpoint(
            id =
                this[
                    ShiftPatrolCheckpointsTable
                        .id
                ],
            companyId =
                this[
                    ShiftPatrolCheckpointsTable
                        .companyId
                ],
            shiftPatrolId =
                this[
                    ShiftPatrolCheckpointsTable
                        .shiftPatrolId
                ],
            sourceCheckpointId =
                this[
                    ShiftPatrolCheckpointsTable
                        .sourceCheckpointId
                ],
            name =
                this[
                    ShiftPatrolCheckpointsTable
                        .name
                ],
            instructions =
                this[
                    ShiftPatrolCheckpointsTable
                        .instructions
                ],
            sortOrder =
                this[
                    ShiftPatrolCheckpointsTable
                        .sortOrder
                ],
            required =
                this[
                    ShiftPatrolCheckpointsTable
                        .required
                ],
            requireNote =
                this[
                    ShiftPatrolCheckpointsTable
                        .requireNote
                ],
            requirePhoto =
                this[
                    ShiftPatrolCheckpointsTable
                        .requirePhoto
                ],
            requireGps =
                this[
                    ShiftPatrolCheckpointsTable
                        .requireGps
                ],
            status =
                ShiftPatrolCheckpointStatus
                    .valueOf(
                        this[
                            ShiftPatrolCheckpointsTable
                                .status
                        ]
                    ),
            completedAt =
                this[
                    ShiftPatrolCheckpointsTable
                        .completedAt
                ]?.toInstant(),
            completedByEmployeeId =
                this[
                    ShiftPatrolCheckpointsTable
                        .completedByEmployeeId
                ],
            completionNote =
                this[
                    ShiftPatrolCheckpointsTable
                        .completionNote
                ],
            completionLatitude =
                this[
                    ShiftPatrolCheckpointsTable
                        .completionLatitude
                ],
            completionLongitude =
                this[
                    ShiftPatrolCheckpointsTable
                        .completionLongitude
                ],
            createdAt =
                this[
                    ShiftPatrolCheckpointsTable
                        .createdAt
                ].toInstant(),
            updatedAt =
                this[
                    ShiftPatrolCheckpointsTable
                        .updatedAt
                ].toInstant(),
        )
}
