package com.modules.tasks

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

class ShiftTaskRepository {

    suspend fun findByShift(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftTask> =
        dbQuery {
            ShiftTasksTable
                .selectAll()
                .where {
                    (ShiftTasksTable.companyId eq companyId) and
                            (ShiftTasksTable.shiftId eq shiftId)
                }
                .orderBy(
                    ShiftTasksTable.sortOrder to SortOrder.ASC,
                    ShiftTasksTable.createdAt to SortOrder.ASC,
                )
                .map {
                    it.toShiftTask()
                }
        }

    suspend fun findById(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ): ShiftTask? =
        dbQuery {
            ShiftTasksTable
                .selectAll()
                .where {
                    (ShiftTasksTable.companyId eq companyId) and
                            (ShiftTasksTable.shiftId eq shiftId) and
                            (ShiftTasksTable.id eq taskId)
                }
                .singleOrNull()
                ?.toShiftTask()
        }

    suspend fun create(
        companyId: UUID,
        shiftId: UUID,
        title: String,
        instructions: String?,
        sortOrder: Int,
        dueAt: Instant?,
        required: Boolean = true,
        requireNote: Boolean = false,
        requirePhoto: Boolean = false,
        requireGps: Boolean = false,
        sourceTaskCatalogId: UUID? = null,
        sourceTaskGroupId: UUID? = null,
        actorEmployeeId: UUID,
    ): ShiftTask =
        dbQuery {
            val id =
                UUID.randomUUID()

            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ShiftTasksTable.insert {
                it[ShiftTasksTable.id] =
                    id

                it[ShiftTasksTable.companyId] =
                    companyId

                it[ShiftTasksTable.shiftId] =
                    shiftId

                it[ShiftTasksTable.sourceTaskCatalogId] =
                    sourceTaskCatalogId

                it[ShiftTasksTable.sourceTaskGroupId] =
                    sourceTaskGroupId

                it[ShiftTasksTable.title] =
                    title

                it[ShiftTasksTable.instructions] =
                    instructions

                it[ShiftTasksTable.sortOrder] =
                    sortOrder

                it[ShiftTasksTable.dueAt] =
                    dueAt?.atOffset(
                        ZoneOffset.UTC,
                    )

                it[ShiftTasksTable.required] =
                    required

                it[ShiftTasksTable.requireNote] =
                    requireNote

                it[ShiftTasksTable.requirePhoto] =
                    requirePhoto

                it[ShiftTasksTable.requireGps] =
                    requireGps

                it[ShiftTasksTable.status] =
                    ShiftTaskStatus.PENDING.name

                it[ShiftTasksTable.completedAt] =
                    null

                it[ShiftTasksTable.completedByEmployeeId] =
                    null

                it[ShiftTasksTable.completionNote] =
                    null

                it[ShiftTasksTable.completionLatitude] =
                    null

                it[ShiftTasksTable.completionLongitude] =
                    null

                it[ShiftTasksTable.createdByEmployeeId] =
                    actorEmployeeId

                it[ShiftTasksTable.updatedByEmployeeId] =
                    actorEmployeeId

                it[ShiftTasksTable.createdAt] =
                    now

                it[ShiftTasksTable.updatedAt] =
                    now
            }

            findByIdInTransaction(
                companyId = companyId,
                shiftId = shiftId,
                taskId = id,
            )!!
        }

    suspend fun updateDefinition(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
        title: String,
        instructions: String?,
        sortOrder: Int,
        dueAt: Instant?,
        required: Boolean = true,
        requireNote: Boolean = false,
        requirePhoto: Boolean = false,
        requireGps: Boolean = false,
        actorEmployeeId: UUID,
    ): ShiftTask? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val updated =
                ShiftTasksTable.update(
                    where = {
                        (ShiftTasksTable.companyId eq companyId) and
                                (ShiftTasksTable.shiftId eq shiftId) and
                                (ShiftTasksTable.id eq taskId)
                    },
                ) {
                    it[ShiftTasksTable.title] =
                        title

                    it[ShiftTasksTable.instructions] =
                        instructions

                    it[ShiftTasksTable.sortOrder] =
                        sortOrder

                    it[ShiftTasksTable.dueAt] =
                        dueAt?.atOffset(
                            ZoneOffset.UTC,
                        )

                    it[ShiftTasksTable.required] =
                        required

                    it[ShiftTasksTable.requireNote] =
                        requireNote

                    it[ShiftTasksTable.requirePhoto] =
                        requirePhoto

                    it[ShiftTasksTable.requireGps] =
                        requireGps

                    it[ShiftTasksTable.updatedByEmployeeId] =
                        actorEmployeeId

                    it[ShiftTasksTable.updatedAt] =
                        now
                }

            if (updated == 0) {
                return@dbQuery null
            }

            findByIdInTransaction(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
            )
        }

    suspend fun delete(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ): Boolean =
        dbQuery {
            ShiftTasksTable.deleteWhere {
                (ShiftTasksTable.companyId eq companyId) and
                        (ShiftTasksTable.shiftId eq shiftId) and
                        (ShiftTasksTable.id eq taskId) and
                        (
                                ShiftTasksTable.status eq
                                        ShiftTaskStatus.PENDING.name
                                )
            } > 0
        }

    /**
     * Persists status and execution metadata together.
     *
     * Persiste status y metadata de ejecución en una sola operación.
     */
    suspend fun setCompletion(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
        completed: Boolean,
        employeeId: UUID,
        completionNote: String? = null,
        completionLatitude: Double? = null,
        completionLongitude: Double? = null,
    ): ShiftTask? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val updated =
                ShiftTasksTable.update(
                    where = {
                        (ShiftTasksTable.companyId eq companyId) and
                                (ShiftTasksTable.shiftId eq shiftId) and
                                (ShiftTasksTable.id eq taskId)
                    },
                ) {
                    it[ShiftTasksTable.status] =
                        if (completed) {
                            ShiftTaskStatus.COMPLETED.name
                        } else {
                            ShiftTaskStatus.PENDING.name
                        }

                    it[ShiftTasksTable.completedAt] =
                        if (completed) {
                            now
                        } else {
                            null
                        }

                    it[ShiftTasksTable.completedByEmployeeId] =
                        if (completed) {
                            employeeId
                        } else {
                            null
                        }

                    it[ShiftTasksTable.completionNote] =
                        if (completed) {
                            completionNote
                        } else {
                            null
                        }

                    it[ShiftTasksTable.completionLatitude] =
                        if (completed) {
                            completionLatitude
                        } else {
                            null
                        }

                    it[ShiftTasksTable.completionLongitude] =
                        if (completed) {
                            completionLongitude
                        } else {
                            null
                        }

                    it[ShiftTasksTable.updatedByEmployeeId] =
                        employeeId

                    it[ShiftTasksTable.updatedAt] =
                        now
                }

            if (updated == 0) {
                return@dbQuery null
            }

            findByIdInTransaction(
                companyId = companyId,
                shiftId = shiftId,
                taskId = taskId,
            )
        }

    private fun findByIdInTransaction(
        companyId: UUID,
        shiftId: UUID,
        taskId: UUID,
    ): ShiftTask? =
        ShiftTasksTable
            .selectAll()
            .where {
                (ShiftTasksTable.companyId eq companyId) and
                        (ShiftTasksTable.shiftId eq shiftId) and
                        (ShiftTasksTable.id eq taskId)
            }
            .singleOrNull()
            ?.toShiftTask()

    private fun ResultRow.toShiftTask() =
        ShiftTask(
            id =
                this[ShiftTasksTable.id],

            companyId =
                this[ShiftTasksTable.companyId],

            shiftId =
                this[ShiftTasksTable.shiftId],

            sourceTaskCatalogId =
                this[
                    ShiftTasksTable.sourceTaskCatalogId
                ],

            sourceTaskGroupId =
                this[
                    ShiftTasksTable.sourceTaskGroupId
                ],

            title =
                this[ShiftTasksTable.title],

            instructions =
                this[
                    ShiftTasksTable.instructions
                ],

            sortOrder =
                this[ShiftTasksTable.sortOrder],

            dueAt =
                this[
                    ShiftTasksTable.dueAt
                ]?.toInstant(),

            required =
                this[ShiftTasksTable.required],

            requireNote =
                this[ShiftTasksTable.requireNote],

            requirePhoto =
                this[ShiftTasksTable.requirePhoto],

            requireGps =
                this[ShiftTasksTable.requireGps],

            status =
                ShiftTaskStatus.valueOf(
                    this[
                        ShiftTasksTable.status
                    ],
                ),

            completedAt =
                this[
                    ShiftTasksTable.completedAt
                ]?.toInstant(),

            completedByEmployeeId =
                this[
                    ShiftTasksTable.completedByEmployeeId
                ],

            completionNote =
                this[
                    ShiftTasksTable.completionNote
                ],

            completionLatitude =
                this[
                    ShiftTasksTable.completionLatitude
                ],

            completionLongitude =
                this[
                    ShiftTasksTable.completionLongitude
                ],

            createdByEmployeeId =
                this[
                    ShiftTasksTable.createdByEmployeeId
                ],

            updatedByEmployeeId =
                this[
                    ShiftTasksTable.updatedByEmployeeId
                ],

            createdAt =
                this[
                    ShiftTasksTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    ShiftTasksTable.updatedAt
                ].toInstant(),
        )
}