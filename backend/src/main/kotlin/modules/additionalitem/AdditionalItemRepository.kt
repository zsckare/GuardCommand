package com.modules.additionalitem

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class AdditionalItemRepository {
    suspend fun findAll(companyId: UUID): List<AdditionalItem> = dbQuery {
        AdditionalItemsTable
            .selectAll()
            .where { AdditionalItemsTable.companyId eq companyId }
            .orderBy(AdditionalItemsTable.name to SortOrder.ASC)
            .map { it.toModel() }
    }

    suspend fun findByIdAndCompany(id: UUID, companyId: UUID): AdditionalItem? = dbQuery {
        AdditionalItemsTable
            .selectAll()
            .where {
                (AdditionalItemsTable.id eq id) and
                        (AdditionalItemsTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toModel()
    }

    suspend fun existsByName(
        companyId: UUID,
        name: String,
        excludingId: UUID? = null,
    ): Boolean = dbQuery {
        AdditionalItemsTable
            .selectAll()
            .where {
                var condition =
                    (AdditionalItemsTable.companyId eq companyId) and
                            (AdditionalItemsTable.name eq name)

                if (excludingId != null) {
                    condition = condition and (AdditionalItemsTable.id neq excludingId)
                }

                condition
            }
            .limit(1)
            .any()
    }

    suspend fun create(
        companyId: UUID,
        name: String,
        description: String?,
    ): AdditionalItem = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)
        val id = UUID.randomUUID()

        AdditionalItemsTable.insert {
            it[AdditionalItemsTable.id] = id
            it[AdditionalItemsTable.companyId] = companyId
            it[AdditionalItemsTable.name] = name
            it[AdditionalItemsTable.description] = description
            it[createdAt] = now
            it[updatedAt] = now
        }

        AdditionalItemsTable
            .selectAll()
            .where {
                (AdditionalItemsTable.id eq id) and
                        (AdditionalItemsTable.companyId eq companyId)
            }
            .single()
            .toModel()
    }

    suspend fun update(
        id: UUID,
        companyId: UUID,
        name: String?,
        description: String?,
        updateDescription: Boolean,
    ): AdditionalItem? = dbQuery {
        val updated = AdditionalItemsTable.update({
            (AdditionalItemsTable.id eq id) and
                    (AdditionalItemsTable.companyId eq companyId)
        }) {
            if (name != null) {
                it[AdditionalItemsTable.name] = name
            }

            if (updateDescription) {
                it[AdditionalItemsTable.description] = description
            }

            it[updatedAt] = OffsetDateTime.now(ZoneOffset.UTC)
        }

        if (updated == 0) {
            null
        } else {
            AdditionalItemsTable
                .selectAll()
                .where {
                    (AdditionalItemsTable.id eq id) and
                            (AdditionalItemsTable.companyId eq companyId)
                }
                .singleOrNull()
                ?.toModel()
        }
    }

    private fun ResultRow.toModel() = AdditionalItem(
        id = this[AdditionalItemsTable.id],
        companyId = this[AdditionalItemsTable.companyId],
        name = this[AdditionalItemsTable.name],
        description = this[AdditionalItemsTable.description],
        createdAt = this[AdditionalItemsTable.createdAt].toInstant(),
        updatedAt = this[AdditionalItemsTable.updatedAt].toInstant(),
    )
}
