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

/**
 * Validated payload used when persisting Contract Additional Items.
 *
 * Location is mandatory for all new writes. The database column itself remains
 * nullable only to preserve older Contract Versions created before V97.
 */
data class ContractAdditionalItemWrite(
    val locationId: UUID?,
    val locationName: String?,
    val additionalItemId: UUID,
    val itemName: String,
    val itemDescription: String?,
    val quantity: Int,
    val unitPrice: BigDecimal,
)

class ContractAdditionalItemRepository {

    /**
     * Returns all Additional Items for a Contract Version grouped naturally by
     * Location name and then item name for stable UI/invoice ordering.
     */
    suspend fun findByVersion(
        companyId: UUID,
        versionId: UUID,
    ): List<ContractAdditionalItem> = dbQuery {
        ContractAdditionalItemsTable
            .selectAll()
            .where {
                (ContractAdditionalItemsTable.companyId eq companyId) and
                        (ContractAdditionalItemsTable.contractVersionId eq versionId)
            }
            .orderBy(
                ContractAdditionalItemsTable.locationName to SortOrder.ASC,
                ContractAdditionalItemsTable.itemName to SortOrder.ASC,
            )
            .map { it.toModel() }
    }

    /**
     * Replaces the complete Additional Item configuration for a draft Contract
     * Version. ContractService validates Location ownership and catalog items
     * before calling this method.
     */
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

                it[locationId] = item.locationId
                it[locationName] = item.locationName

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

        locationId = this[ContractAdditionalItemsTable.locationId],
        locationName = this[ContractAdditionalItemsTable.locationName],

        additionalItemId = this[ContractAdditionalItemsTable.additionalItemId],
        itemName = this[ContractAdditionalItemsTable.itemName],
        itemDescription = this[ContractAdditionalItemsTable.itemDescription],
        quantity = this[ContractAdditionalItemsTable.quantity],
        unitPrice = this[ContractAdditionalItemsTable.unitPrice],
        createdAt = this[ContractAdditionalItemsTable.createdAt].toInstant(),
        updatedAt = this[ContractAdditionalItemsTable.updatedAt].toInstant(),
    )
}
