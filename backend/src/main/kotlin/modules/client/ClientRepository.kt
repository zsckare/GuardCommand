package com.modules.client

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ClientRepository {

    suspend fun create(
        companyId: UUID,
        branchId: UUID,
        code: String,
        name: String,
        contactName: String?,
        contactEmail: String?,
        contactPhone: String?,
        billingEmail: String?,
        address: String?,
        aptSuite: String?,
    ): Client = dbQuery {
        val id = UUID.randomUUID()
        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        ClientsTable.insert {
            it[ClientsTable.id] = id
            it[ClientsTable.companyId] =
                companyId
            it[ClientsTable.branchId] =
                branchId
            it[ClientsTable.code] = code
            it[ClientsTable.name] = name

            it[ClientsTable.status] =
                ClientStatus.ACTIVE.name

            it[ClientsTable.contactName] =
                contactName

            it[ClientsTable.contactEmail] =
                contactEmail

            it[ClientsTable.contactPhone] =
                contactPhone

            it[ClientsTable.billingEmail] =
                billingEmail

            it[ClientsTable.address] =
                address

            it[ClientsTable.aptSuite] =
                aptSuite

            it[ClientsTable.createdAt] =
                now

            it[ClientsTable.updatedAt] =
                now
        }

        Client(
            id = id,
            companyId = companyId,
            branchId = branchId,
            code = code,
            name = name,
            status = ClientStatus.ACTIVE,
            contactName = contactName,
            contactEmail = contactEmail,
            contactPhone = contactPhone,
            billingEmail = billingEmail,
            address = address,
            aptSuite = aptSuite,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun findById(
        id: UUID,
    ): Client? = dbQuery {
        ClientsTable
            .selectAll()
            .where {
                ClientsTable.id eq id
            }
            .singleOrNull()
            ?.toClient()
    }

    suspend fun findByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): Client? = dbQuery {
        ClientsTable
            .selectAll()
            .where {
                (ClientsTable.id eq id) and
                        (ClientsTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toClient()
    }

    suspend fun findAllByCompany(
        companyId: UUID,
    ): List<Client> = dbQuery {
        ClientsTable
            .selectAll()
            .where {
                ClientsTable.companyId eq companyId
            }
            .orderBy(
                ClientsTable.name to SortOrder.ASC
            )
            .map {
                it.toClient()
            }
    }

    suspend fun findByCode(
        companyId: UUID,
        code: String,
    ): Client? = dbQuery {
        ClientsTable
            .selectAll()
            .where {
                (ClientsTable.companyId eq companyId) and
                        (ClientsTable.code eq code)
            }
            .singleOrNull()
            ?.toClient()
    }

    suspend fun update(
        id: UUID,
        companyId: UUID,
        branchId: UUID?,
        code: String?,
        name: String?,
        status: ClientStatus?,
        contactName: String?,
        contactEmail: String?,
        contactPhone: String?,
        billingEmail: String?,
        address: String?,
        aptSuite: String?,
    ): Client? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        val updatedRows =
            ClientsTable.update(
                where = {
                    (ClientsTable.id eq id) and
                            (ClientsTable.companyId eq companyId)
                }
            ) {
                code?.let { value ->
                    it[ClientsTable.code] =
                        value
                }

                name?.let { value ->
                    it[ClientsTable.name] =
                        value
                }

                status?.let { value ->
                    it[ClientsTable.status] =
                        value.name
                }

                contactName?.let { value ->
                    it[ClientsTable.contactName] =
                        value
                }

                branchId?.let { value ->
                    it[ClientsTable.branchId] =
                        value
                }

                contactEmail?.let { value ->
                    it[ClientsTable.contactEmail] =
                        value
                }

                contactPhone?.let { value ->
                    it[ClientsTable.contactPhone] =
                        value
                }

                billingEmail?.let { value ->
                    it[ClientsTable.billingEmail] =
                        value
                }

                address?.let { value ->
                    it[ClientsTable.address] =
                        value
                }

                aptSuite?.let { value ->
                    it[ClientsTable.aptSuite] =
                        value
                }

                it[ClientsTable.updatedAt] =
                    now
            }

        if (updatedRows == 0) {
            null
        } else {
            ClientsTable
                .selectAll()
                .where {
                    (ClientsTable.id eq id) and
                            (ClientsTable.companyId eq companyId)
                }
                .singleOrNull()
                ?.toClient()
        }
    }

    suspend fun findAllByCompanyAndBranches(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<Client> = dbQuery {

        if (branchIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        ClientsTable
            .selectAll()
            .where {
                (
                        ClientsTable.companyId eq
                                companyId
                        ) and
                        (
                                ClientsTable.branchId inList
                                        branchIds
                                )
            }
            .orderBy(
                ClientsTable.name to
                        SortOrder.ASC,
            )
            .map {
                it.toClient()
            }
    }

    private fun ResultRow.toClient(): Client =
        Client(
            id =
                this[ClientsTable.id],

            companyId =
                this[ClientsTable.companyId],

            code =
                this[ClientsTable.code],

            name =
                this[ClientsTable.name],

            status =
                ClientStatus.valueOf(
                    this[ClientsTable.status]
                ),

            contactName =
                this[
                    ClientsTable.contactName
                ],

            contactEmail =
                this[
                    ClientsTable.contactEmail
                ],

            contactPhone =
                this[
                    ClientsTable.contactPhone
                ],

            billingEmail =
                this[
                    ClientsTable.billingEmail
                ],

            address =
                this[
                    ClientsTable.address
                ],

            aptSuite =
                this[
                    ClientsTable.aptSuite
                ],

            branchId =
                this[
                    ClientsTable.branchId
                ],
            createdAt =
                this[
                    ClientsTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    ClientsTable.updatedAt
                ].toInstant(),
        )
}