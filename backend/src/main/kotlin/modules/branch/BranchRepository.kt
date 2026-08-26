package com.modules.branch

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

class BranchRepository {

    suspend fun create(
        companyId: UUID,
        code: String,
        name: String,
    ): Branch = dbQuery {
        createInTransaction(
            companyId = companyId,
            code = code,
            name = name,
        )
    }

    fun createInTransaction(
        companyId: UUID,
        code: String,
        name: String,
    ): Branch {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        BranchesTable.insert {
            it[BranchesTable.id] =
                id

            it[BranchesTable.companyId] =
                companyId

            it[BranchesTable.code] =
                code

            it[BranchesTable.name] =
                name

            it[BranchesTable.createdAt] =
                now

            it[BranchesTable.updatedAt] =
                now
        }

        return Branch(
            id = id,
            companyId = companyId,
            code = code,
            name = name,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun findByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): Branch? = dbQuery {
        BranchesTable
            .selectAll()
            .where {
                (
                        BranchesTable.id eq id
                        ) and
                        (
                                BranchesTable.companyId eq
                                        companyId
                                )
            }
            .singleOrNull()
            ?.toBranch()
    }

    suspend fun findByCode(
        companyId: UUID,
        code: String,
    ): Branch? = dbQuery {
        BranchesTable
            .selectAll()
            .where {
                (
                        BranchesTable.companyId eq
                                companyId
                        ) and
                        (
                                BranchesTable.code eq
                                        code
                                )
            }
            .singleOrNull()
            ?.toBranch()
    }

    suspend fun findAllByCompany(
        companyId: UUID,
    ): List<Branch> = dbQuery {
        BranchesTable
            .selectAll()
            .where {
                BranchesTable.companyId eq
                        companyId
            }
            .orderBy(
                BranchesTable.name to
                        SortOrder.ASC,
            )
            .map {
                it.toBranch()
            }
    }

    suspend fun update(
        id: UUID,
        companyId: UUID,
        code: String?,
        name: String?,
    ): Branch? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updated =
            BranchesTable.update(
                where = {
                    (
                            BranchesTable.id eq id
                            ) and
                            (
                                    BranchesTable.companyId eq
                                            companyId
                                    )
                },
            ) {
                code?.let { value ->
                    it[BranchesTable.code] =
                        value
                }

                name?.let { value ->
                    it[BranchesTable.name] =
                        value
                }

                it[BranchesTable.updatedAt] =
                    now
            }

        if (updated == 0) {
            null
        } else {
            BranchesTable
                .selectAll()
                .where {
                    (
                            BranchesTable.id eq id
                            ) and
                            (
                                    BranchesTable.companyId eq
                                            companyId
                                    )
                }
                .singleOrNull()
                ?.toBranch()
        }
    }

    private fun ResultRow.toBranch():
            Branch =
        Branch(
            id =
                this[BranchesTable.id],

            companyId =
                this[
                    BranchesTable.companyId
                ],

            code =
                this[BranchesTable.code],

            name =
                this[BranchesTable.name],

            createdAt =
                this[
                    BranchesTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    BranchesTable.updatedAt
                ].toInstant(),
        )
}