package com.modules.clienttasks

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

data class ValidatedClientTaskGroupItem(
    val taskCatalogId: UUID,
    val sortOrder: Int,
    val dueOffsetMinutes: Int?,
    val required: Boolean,
)

data class ValidatedClientTaskGroupAssignment(
    val locationId: UUID,
    val siteId: UUID?,
)

class ClientTaskGroupRepository {

    suspend fun findAllByClient(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientTaskGroup> =
        dbQuery {
            ClientTaskGroupsTable
                .selectAll()
                .where {
                    (ClientTaskGroupsTable.companyId eq companyId) and
                            (ClientTaskGroupsTable.clientId eq clientId)
                }
                .orderBy(
                    ClientTaskGroupsTable.status to SortOrder.ASC,
                    ClientTaskGroupsTable.name to SortOrder.ASC,
                )
                .map {
                    it.toTaskGroup()
                }
        }

    suspend fun findById(
        companyId: UUID,
        clientId: UUID,
        groupId: UUID,
    ): ClientTaskGroup? =
        dbQuery {
            ClientTaskGroupsTable
                .selectAll()
                .where {
                    (ClientTaskGroupsTable.companyId eq companyId) and
                            (ClientTaskGroupsTable.clientId eq clientId) and
                            (ClientTaskGroupsTable.id eq groupId)
                }
                .singleOrNull()
                ?.toTaskGroup()
        }

    suspend fun findItems(
        companyId: UUID,
        groupId: UUID,
    ): List<ClientTaskGroupItem> =
        dbQuery {
            ClientTaskGroupItemsTable
                .selectAll()
                .where {
                    (ClientTaskGroupItemsTable.companyId eq companyId) and
                            (ClientTaskGroupItemsTable.taskGroupId eq groupId)
                }
                .orderBy(
                    ClientTaskGroupItemsTable.sortOrder to SortOrder.ASC,
                    ClientTaskGroupItemsTable.createdAt to SortOrder.ASC,
                )
                .map {
                    it.toTaskGroupItem()
                }
        }

    suspend fun findAssignments(
        companyId: UUID,
        groupId: UUID,
    ): List<ClientTaskGroupAssignment> =
        dbQuery {
            ClientTaskGroupAssignmentsTable
                .selectAll()
                .where {
                    (ClientTaskGroupAssignmentsTable.companyId eq companyId) and
                            (ClientTaskGroupAssignmentsTable.taskGroupId eq groupId)
                }
                .orderBy(
                    ClientTaskGroupAssignmentsTable.createdAt to SortOrder.ASC,
                )
                .map {
                    it.toTaskGroupAssignment()
                }
        }

    suspend fun create(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        name: String,
        description: String?,
        items: List<ValidatedClientTaskGroupItem>,
        assignments: List<ValidatedClientTaskGroupAssignment>,
    ): ClientTaskGroup =
        dbQuery {
            val groupId =
                UUID.randomUUID()

            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            ClientTaskGroupsTable.insert {
                it[ClientTaskGroupsTable.id] =
                    groupId

                it[ClientTaskGroupsTable.companyId] =
                    companyId

                it[ClientTaskGroupsTable.clientId] =
                    clientId

                it[ClientTaskGroupsTable.name] =
                    name

                it[ClientTaskGroupsTable.description] =
                    description

                it[ClientTaskGroupsTable.status] =
                    ClientTaskGroupStatus.ACTIVE.name

                it[ClientTaskGroupsTable.createdByEmployeeId] =
                    employeeId

                it[ClientTaskGroupsTable.updatedByEmployeeId] =
                    employeeId

                it[ClientTaskGroupsTable.createdAt] =
                    now

                it[ClientTaskGroupsTable.updatedAt] =
                    now
            }

            insertItems(
                companyId = companyId,
                groupId = groupId,
                items = items,
                now = now,
            )

            insertAssignments(
                companyId = companyId,
                clientId = clientId,
                groupId = groupId,
                assignments = assignments,
                now = now,
            )

            findGroupInTransaction(
                companyId = companyId,
                clientId = clientId,
                groupId = groupId,
            )!!
        }

    suspend fun update(
        companyId: UUID,
        clientId: UUID,
        groupId: UUID,
        employeeId: UUID,
        name: String,
        description: String?,
        status: ClientTaskGroupStatus,
        items: List<ValidatedClientTaskGroupItem>,
        assignments: List<ValidatedClientTaskGroupAssignment>,
    ): ClientTaskGroup? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updated =
                ClientTaskGroupsTable.update(
                    where = {
                        (ClientTaskGroupsTable.companyId eq companyId) and
                                (ClientTaskGroupsTable.clientId eq clientId) and
                                (ClientTaskGroupsTable.id eq groupId)
                    },
                ) {
                    it[ClientTaskGroupsTable.name] =
                        name

                    it[ClientTaskGroupsTable.description] =
                        description

                    it[ClientTaskGroupsTable.status] =
                        status.name

                    it[ClientTaskGroupsTable.updatedByEmployeeId] =
                        employeeId

                    it[ClientTaskGroupsTable.updatedAt] =
                        now
                }

            if (updated == 0) {
                return@dbQuery null
            }

            ClientTaskGroupItemsTable.deleteWhere {
                (ClientTaskGroupItemsTable.companyId eq companyId) and
                        (ClientTaskGroupItemsTable.taskGroupId eq groupId)
            }

            ClientTaskGroupAssignmentsTable.deleteWhere {
                (ClientTaskGroupAssignmentsTable.companyId eq companyId) and
                        (ClientTaskGroupAssignmentsTable.taskGroupId eq groupId)
            }

            insertItems(
                companyId = companyId,
                groupId = groupId,
                items = items,
                now = now,
            )

            insertAssignments(
                companyId = companyId,
                clientId = clientId,
                groupId = groupId,
                assignments = assignments,
                now = now,
            )

            findGroupInTransaction(
                companyId = companyId,
                clientId = clientId,
                groupId = groupId,
            )
        }

    private fun insertItems(
        companyId: UUID,
        groupId: UUID,
        items: List<ValidatedClientTaskGroupItem>,
        now: OffsetDateTime,
    ) {
        items.forEach {
                item ->
            ClientTaskGroupItemsTable.insert {
                it[ClientTaskGroupItemsTable.id] =
                    UUID.randomUUID()

                it[ClientTaskGroupItemsTable.companyId] =
                    companyId

                it[ClientTaskGroupItemsTable.taskGroupId] =
                    groupId

                it[ClientTaskGroupItemsTable.taskCatalogId] =
                    item.taskCatalogId

                it[ClientTaskGroupItemsTable.sortOrder] =
                    item.sortOrder

                it[ClientTaskGroupItemsTable.dueOffsetMinutes] =
                    item.dueOffsetMinutes

                it[ClientTaskGroupItemsTable.required] =
                    item.required

                it[ClientTaskGroupItemsTable.createdAt] =
                    now
            }
        }
    }

    private fun insertAssignments(
        companyId: UUID,
        clientId: UUID,
        groupId: UUID,
        assignments: List<ValidatedClientTaskGroupAssignment>,
        now: OffsetDateTime,
    ) {
        assignments.forEach {
                assignment ->
            ClientTaskGroupAssignmentsTable.insert {
                it[ClientTaskGroupAssignmentsTable.id] =
                    UUID.randomUUID()

                it[ClientTaskGroupAssignmentsTable.companyId] =
                    companyId

                it[ClientTaskGroupAssignmentsTable.clientId] =
                    clientId

                it[ClientTaskGroupAssignmentsTable.taskGroupId] =
                    groupId

                it[ClientTaskGroupAssignmentsTable.locationId] =
                    assignment.locationId

                it[ClientTaskGroupAssignmentsTable.siteId] =
                    assignment.siteId

                it[ClientTaskGroupAssignmentsTable.createdAt] =
                    now
            }
        }
    }

    private fun findGroupInTransaction(
        companyId: UUID,
        clientId: UUID,
        groupId: UUID,
    ): ClientTaskGroup? =
        ClientTaskGroupsTable
            .selectAll()
            .where {
                (ClientTaskGroupsTable.companyId eq companyId) and
                        (ClientTaskGroupsTable.clientId eq clientId) and
                        (ClientTaskGroupsTable.id eq groupId)
            }
            .singleOrNull()
            ?.toTaskGroup()

    private fun ResultRow.toTaskGroup() =
        ClientTaskGroup(
            id =
                this[ClientTaskGroupsTable.id],

            companyId =
                this[ClientTaskGroupsTable.companyId],

            clientId =
                this[ClientTaskGroupsTable.clientId],

            name =
                this[ClientTaskGroupsTable.name],

            description =
                this[ClientTaskGroupsTable.description],

            status =
                ClientTaskGroupStatus.valueOf(
                    this[ClientTaskGroupsTable.status]
                ),

            createdByEmployeeId =
                this[
                    ClientTaskGroupsTable.createdByEmployeeId
                ],

            updatedByEmployeeId =
                this[
                    ClientTaskGroupsTable.updatedByEmployeeId
                ],

            createdAt =
                this[ClientTaskGroupsTable.createdAt]
                    .toInstant(),

            updatedAt =
                this[ClientTaskGroupsTable.updatedAt]
                    .toInstant(),
        )

    private fun ResultRow.toTaskGroupItem() =
        ClientTaskGroupItem(
            id =
                this[ClientTaskGroupItemsTable.id],

            companyId =
                this[ClientTaskGroupItemsTable.companyId],

            taskGroupId =
                this[ClientTaskGroupItemsTable.taskGroupId],

            taskCatalogId =
                this[ClientTaskGroupItemsTable.taskCatalogId],

            sortOrder =
                this[ClientTaskGroupItemsTable.sortOrder],

            dueOffsetMinutes =
                this[
                    ClientTaskGroupItemsTable.dueOffsetMinutes
                ],

            required =
                this[ClientTaskGroupItemsTable.required],

            createdAt =
                this[ClientTaskGroupItemsTable.createdAt]
                    .toInstant(),
        )

    private fun ResultRow.toTaskGroupAssignment() =
        ClientTaskGroupAssignment(
            id =
                this[ClientTaskGroupAssignmentsTable.id],

            companyId =
                this[ClientTaskGroupAssignmentsTable.companyId],

            clientId =
                this[ClientTaskGroupAssignmentsTable.clientId],

            taskGroupId =
                this[ClientTaskGroupAssignmentsTable.taskGroupId],

            locationId =
                this[ClientTaskGroupAssignmentsTable.locationId],

            siteId =
                this[ClientTaskGroupAssignmentsTable.siteId],

            createdAt =
                this[ClientTaskGroupAssignmentsTable.createdAt]
                    .toInstant(),
        )
}
