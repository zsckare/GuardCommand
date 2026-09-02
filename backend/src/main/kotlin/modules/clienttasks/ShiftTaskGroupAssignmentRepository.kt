package com.modules.clienttasks

import com.database.dbQuery
import com.modules.tasks.ShiftTaskStatus
import com.modules.tasks.ShiftTasksTable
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

class ShiftTaskGroupAssignmentRepository {

    suspend fun findByShift(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftTaskGroupAssignment> =
        dbQuery {
            ShiftTaskGroupAssignmentsTable
                .selectAll()
                .where {
                    (ShiftTaskGroupAssignmentsTable.companyId eq companyId) and
                            (ShiftTaskGroupAssignmentsTable.shiftId eq shiftId)
                }
                .orderBy(
                    ShiftTaskGroupAssignmentsTable.assignedAt to
                            SortOrder.ASC,
                )
                .map {
                    it.toAssignment()
                }
        }

    suspend fun isAssigned(
        companyId: UUID,
        shiftId: UUID,
        groupId: UUID,
    ): Boolean =
        dbQuery {
            ShiftTaskGroupAssignmentsTable
                .selectAll()
                .where {
                    (ShiftTaskGroupAssignmentsTable.companyId eq companyId) and
                            (ShiftTaskGroupAssignmentsTable.shiftId eq shiftId) and
                            (ShiftTaskGroupAssignmentsTable.taskGroupId eq groupId)
                }
                .limit(1)
                .any()
        }

    /**
     * Creates the group assignment and all Shift Task snapshots in one
     * transaction. A partially materialized checklist is therefore impossible.
     */
    suspend fun assignWithSnapshots(
        companyId: UUID,
        shiftId: UUID,
        groupId: UUID,
        employeeId: UUID,
        snapshots: List<ShiftTaskSnapshotInput>,
    ) {
        dbQuery {
            val alreadyAssigned =
                ShiftTaskGroupAssignmentsTable
                    .selectAll()
                    .where {
                        (ShiftTaskGroupAssignmentsTable.companyId eq companyId) and
                                (ShiftTaskGroupAssignmentsTable.shiftId eq shiftId) and
                                (ShiftTaskGroupAssignmentsTable.taskGroupId eq groupId)
                    }
                    .limit(1)
                    .any()

            if (alreadyAssigned) {
                return@dbQuery
            }

            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ShiftTaskGroupAssignmentsTable.insert {
                it[ShiftTaskGroupAssignmentsTable.id] =
                    UUID.randomUUID()
                it[ShiftTaskGroupAssignmentsTable.companyId] =
                    companyId
                it[ShiftTaskGroupAssignmentsTable.shiftId] =
                    shiftId
                it[ShiftTaskGroupAssignmentsTable.taskGroupId] =
                    groupId
                it[ShiftTaskGroupAssignmentsTable.assignedByEmployeeId] =
                    employeeId
                it[ShiftTaskGroupAssignmentsTable.assignedAt] =
                    now
            }

            snapshots.forEach {
                    snapshot ->
                ShiftTasksTable.insert {
                    it[ShiftTasksTable.id] =
                        UUID.randomUUID()
                    it[ShiftTasksTable.companyId] =
                        companyId
                    it[ShiftTasksTable.shiftId] =
                        shiftId
                    it[ShiftTasksTable.sourceTaskCatalogId] =
                        snapshot.sourceTaskCatalogId
                    it[ShiftTasksTable.sourceTaskGroupId] =
                        snapshot.sourceTaskGroupId
                    it[ShiftTasksTable.title] =
                        snapshot.title
                    it[ShiftTasksTable.instructions] =
                        snapshot.instructions
                    it[ShiftTasksTable.sortOrder] =
                        snapshot.sortOrder
                    it[ShiftTasksTable.dueAt] =
                        snapshot.dueAt
                            ?.atOffset(
                                ZoneOffset.UTC,
                            )
                    it[ShiftTasksTable.required] =
                        snapshot.required
                    it[ShiftTasksTable.status] =
                        ShiftTaskStatus.PENDING.name
                    it[ShiftTasksTable.requireNote] =
                        snapshot.requireNote

                    it[ShiftTasksTable.requirePhoto] =
                        snapshot.requirePhoto

                    it[ShiftTasksTable.requireGps] =
                        snapshot.requireGps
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
                        employeeId
                    it[ShiftTasksTable.updatedByEmployeeId] =
                        employeeId
                    it[ShiftTasksTable.createdAt] =
                        now
                    it[ShiftTasksTable.updatedAt] =
                        now
                }
            }
        }
    }

    /**
     * Removes a group only when none of its materialized tasks has already been
     * completed. This prevents an administrator from erasing operational work.
     */
    suspend fun unassignIfPending(
        companyId: UUID,
        shiftId: UUID,
        groupId: UUID,
    ): Boolean =
        dbQuery {
            val completedExists =
                ShiftTasksTable
                    .selectAll()
                    .where {
                        (ShiftTasksTable.companyId eq companyId) and
                                (ShiftTasksTable.shiftId eq shiftId) and
                                (ShiftTasksTable.sourceTaskGroupId eq groupId) and
                                (ShiftTasksTable.status eq ShiftTaskStatus.COMPLETED.name)
                    }
                    .limit(1)
                    .any()

            if (completedExists) {
                return@dbQuery false
            }

            ShiftTasksTable.deleteWhere {
                (ShiftTasksTable.companyId eq companyId) and
                        (ShiftTasksTable.shiftId eq shiftId) and
                        (ShiftTasksTable.sourceTaskGroupId eq groupId)
            }

            ShiftTaskGroupAssignmentsTable.deleteWhere {
                (ShiftTaskGroupAssignmentsTable.companyId eq companyId) and
                        (ShiftTaskGroupAssignmentsTable.shiftId eq shiftId) and
                        (ShiftTaskGroupAssignmentsTable.taskGroupId eq groupId)
            }

            true
        }

    private fun ResultRow.toAssignment() =
        ShiftTaskGroupAssignment(
            id =
                this[ShiftTaskGroupAssignmentsTable.id],
            companyId =
                this[ShiftTaskGroupAssignmentsTable.companyId],
            shiftId =
                this[ShiftTaskGroupAssignmentsTable.shiftId],
            taskGroupId =
                this[ShiftTaskGroupAssignmentsTable.taskGroupId],
            assignedByEmployeeId =
                this[
                    ShiftTaskGroupAssignmentsTable.assignedByEmployeeId
                ],
            assignedAt =
                this[ShiftTaskGroupAssignmentsTable.assignedAt]
                    .toInstant(),
        )
}
