package com.modules.contract

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

data class ContractAdditionalItemWrite(
    val additionalItemId: UUID,
    val itemName: String,
    val itemDescription: String?,
    val quantity: Int,
    val unitPrice: BigDecimal,
)

class ContractAdditionalItemRepository {
    suspend fun findByVersion(companyId: UUID, versionId: UUID): List<ContractAdditionalItem> = dbQuery {
        ContractAdditionalItemsTable
            .selectAll()
            .where {
                (ContractAdditionalItemsTable.companyId eq companyId) and
                        (ContractAdditionalItemsTable.contractVersionId eq versionId)
            }
            .orderBy(ContractAdditionalItemsTable.itemName to SortOrder.ASC)
            .map { it.toModel() }
    }

    suspend fun replace(
        companyId: UUID,
        versionId: UUID,
        items: List<ContractAdditionalItemWrite>,
    ) = dbQuery {
        ContractAdditionalItemsTable.deleteWhere {
            (ContractAdditionalItemsTable.companyId eq companyId) and
                    (ContractAdditionalItemsTable.contractVersionId eq versionId)
        }

        val now = OffsetDateTime.now(ZoneOffset.UTC)
        items.forEach { item ->
            ContractAdditionalItemsTable.insert {
                it[id] = UUID.randomUUID()
                it[ContractAdditionalItemsTable.companyId] = companyId
                it[contractVersionId] = versionId
                it[additionalItemId] = item.additionalItemId
                it[itemName] = item.itemName
                it[itemDescription] = item.itemDescription
                it[quantity] = item.quantity
                it[unitPrice] = item.unitPrice
                it[createdAt] = now
                it[updatedAt] = now
            }
        }
    }

    private fun ResultRow.toModel() = ContractAdditionalItem(
        id = this[ContractAdditionalItemsTable.id],
        companyId = this[ContractAdditionalItemsTable.companyId],
        contractVersionId = this[ContractAdditionalItemsTable.contractVersionId],
        additionalItemId = this[ContractAdditionalItemsTable.additionalItemId],
        itemName = this[ContractAdditionalItemsTable.itemName],
        itemDescription = this[ContractAdditionalItemsTable.itemDescription],
        quantity = this[ContractAdditionalItemsTable.quantity],
        unitPrice = this[ContractAdditionalItemsTable.unitPrice],
        createdAt = this[ContractAdditionalItemsTable.createdAt].toInstant(),
        updatedAt = this[ContractAdditionalItemsTable.updatedAt].toInstant(),
    )
}
