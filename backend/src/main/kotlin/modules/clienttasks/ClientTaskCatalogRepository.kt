package com.modules.clienttasks

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ClientTaskCatalogRepository {

    suspend fun findAllByClient(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientTaskCatalogItem> =
        dbQuery {
            ClientTaskCatalogTable
                .selectAll()
                .where {
                    (ClientTaskCatalogTable.companyId eq companyId) and
                            (ClientTaskCatalogTable.clientId eq clientId)
                }
                .orderBy(
                    ClientTaskCatalogTable.status to SortOrder.ASC,
                    ClientTaskCatalogTable.name to SortOrder.ASC,
                )
                .map {
                    it.toCatalogItem()
                }
        }

    suspend fun findById(
        companyId: UUID,
        clientId: UUID,
        taskId: UUID,
    ): ClientTaskCatalogItem? =
        dbQuery {
            ClientTaskCatalogTable
                .selectAll()
                .where {
                    (ClientTaskCatalogTable.companyId eq companyId) and
                            (ClientTaskCatalogTable.clientId eq clientId) and
                            (ClientTaskCatalogTable.id eq taskId)
                }
                .singleOrNull()
                ?.toCatalogItem()
        }

    suspend fun create(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        name: String,
        instructions: String?,
        requireNote: Boolean,
        requirePhoto: Boolean,
        requireGps: Boolean,
    ): ClientTaskCatalogItem =
        dbQuery {
            val id =
                UUID.randomUUID()

            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            ClientTaskCatalogTable.insert {
                it[ClientTaskCatalogTable.id] =
                    id

                it[ClientTaskCatalogTable.companyId] =
                    companyId

                it[ClientTaskCatalogTable.clientId] =
                    clientId

                it[ClientTaskCatalogTable.name] =
                    name

                it[ClientTaskCatalogTable.instructions] =
                    instructions

                it[ClientTaskCatalogTable.requireNote] =
                    requireNote

                it[ClientTaskCatalogTable.requirePhoto] =
                    requirePhoto

                it[ClientTaskCatalogTable.requireGps] =
                    requireGps

                it[ClientTaskCatalogTable.status] =
                    ClientTaskCatalogStatus.ACTIVE.name

                it[ClientTaskCatalogTable.createdByEmployeeId] =
                    employeeId

                it[ClientTaskCatalogTable.updatedByEmployeeId] =
                    employeeId

                it[ClientTaskCatalogTable.createdAt] =
                    now

                it[ClientTaskCatalogTable.updatedAt] =
                    now
            }

            findByIdInTransaction(
                companyId = companyId,
                clientId = clientId,
                taskId = id,
            )!!
        }

    suspend fun update(
        companyId: UUID,
        clientId: UUID,
        taskId: UUID,
        employeeId: UUID,
        name: String,
        instructions: String?,
        requireNote: Boolean,
        requirePhoto: Boolean,
        requireGps: Boolean,
        status: ClientTaskCatalogStatus,
    ): ClientTaskCatalogItem? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val updated =
                ClientTaskCatalogTable.update(
                    where = {
                        (ClientTaskCatalogTable.companyId eq companyId) and
                                (ClientTaskCatalogTable.clientId eq clientId) and
                                (ClientTaskCatalogTable.id eq taskId)
                    },
                ) {
                    it[ClientTaskCatalogTable.name] =
                        name

                    it[ClientTaskCatalogTable.instructions] =
                        instructions

                    it[ClientTaskCatalogTable.requireNote] =
                        requireNote

                    it[ClientTaskCatalogTable.requirePhoto] =
                        requirePhoto

                    it[ClientTaskCatalogTable.requireGps] =
                        requireGps

                    it[ClientTaskCatalogTable.status] =
                        status.name

                    it[ClientTaskCatalogTable.updatedByEmployeeId] =
                        employeeId

                    it[ClientTaskCatalogTable.updatedAt] =
                        now
                }

            if (updated == 0) {
                return@dbQuery null
            }

            findByIdInTransaction(
                companyId = companyId,
                clientId = clientId,
                taskId = taskId,
            )
        }

    private fun findByIdInTransaction(
        companyId: UUID,
        clientId: UUID,
        taskId: UUID,
    ): ClientTaskCatalogItem? =
        ClientTaskCatalogTable
            .selectAll()
            .where {
                (ClientTaskCatalogTable.companyId eq companyId) and
                        (ClientTaskCatalogTable.clientId eq clientId) and
                        (ClientTaskCatalogTable.id eq taskId)
            }
            .singleOrNull()
            ?.toCatalogItem()

    private fun ResultRow.toCatalogItem() =
        ClientTaskCatalogItem(
            id =
                this[ClientTaskCatalogTable.id],

            companyId =
                this[ClientTaskCatalogTable.companyId],

            clientId =
                this[ClientTaskCatalogTable.clientId],

            name =
                this[ClientTaskCatalogTable.name],

            instructions =
                this[ClientTaskCatalogTable.instructions],

            requireNote =
                this[ClientTaskCatalogTable.requireNote],

            requirePhoto =
                this[ClientTaskCatalogTable.requirePhoto],

            requireGps =
                this[ClientTaskCatalogTable.requireGps],

            status =
                ClientTaskCatalogStatus.valueOf(
                    this[ClientTaskCatalogTable.status],
                ),

            createdByEmployeeId =
                this[
                    ClientTaskCatalogTable.createdByEmployeeId
                ],

            updatedByEmployeeId =
                this[
                    ClientTaskCatalogTable.updatedByEmployeeId
                ],

            createdAt =
                this[
                    ClientTaskCatalogTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    ClientTaskCatalogTable.updatedAt
                ].toInstant(),
        )
}