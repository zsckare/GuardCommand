package com.modules.billing.invoice

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.util.UUID

/**
 * Reads Location/Site scope needed by invoice grouping.
 *
 * This repository is intentionally not limited to Locations/Sites with Shift
 * Hours. Additional Items can create an invoice block even when no labor was
 * recorded during the requested billing period.
 */
class InvoiceGenerationScopeRepository {

    suspend fun findLocations(
        companyId: UUID,
        clientId: UUID,
        locationIds: Set<UUID>,
    ): List<InvoiceGenerationLocationSite> = dbQuery {
        if (locationIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        val connection = currentConnection()
        val placeholders =
            List(locationIds.size) { "?" }
                .joinToString(",")

        val sql =
            """
            SELECT
                l.id AS location_id,
                l.name AS location_name,
                NULL::uuid AS site_id,
                NULL::varchar AS site_name,
                l.address_line_1,
                l.address_line_2,
                l.city,
                l.state,
                l.postal_code,
                l.country,
                l.bill_rate,
                l.purchase_order_number,
                l.sales_tax_rate
            FROM locations l
            WHERE l.company_id = ?
              AND l.client_id = ?
              AND l.id IN ($placeholders)
            ORDER BY l.name
            """.trimIndent()

        executeScopeQuery(
            connection = connection,
            sql = sql,
            companyId = companyId,
            clientId = clientId,
            locationIds = locationIds,
        )
    }

    suspend fun findActiveSitesForLocations(
        companyId: UUID,
        clientId: UUID,
        locationIds: Set<UUID>,
    ): List<InvoiceGenerationLocationSite> = dbQuery {
        if (locationIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        val connection = currentConnection()
        val placeholders =
            List(locationIds.size) { "?" }
                .joinToString(",")

        val sql =
            """
            SELECT
                l.id AS location_id,
                l.name AS location_name,

                s.id AS site_id,
                s.name AS site_name,

                l.address_line_1,
                l.address_line_2,
                l.city,
                l.state,
                l.postal_code,
                l.country,

                l.bill_rate,
                l.purchase_order_number,
                l.sales_tax_rate
            FROM locations l
            INNER JOIN sites s
                ON s.location_id = l.id
               AND s.company_id = l.company_id
               AND s.status = 'ACTIVE'
            WHERE l.company_id = ?
              AND l.client_id = ?
              AND l.status = 'ACTIVE'
              AND l.id IN ($placeholders)
            ORDER BY l.name, s.name
            """.trimIndent()

        executeScopeQuery(
            connection = connection,
            sql = sql,
            companyId = companyId,
            clientId = clientId,
            locationIds = locationIds,
        )
    }

    private fun executeScopeQuery(
        connection: Connection,
        sql: String,
        companyId: UUID,
        clientId: UUID,
        locationIds: Set<UUID>,
    ): List<InvoiceGenerationLocationSite> =
        connection.prepareStatement(sql).use { statement ->
            var index = 1

            statement.setObject(index++, companyId)
            statement.setObject(index++, clientId)

            locationIds.forEach {
                statement.setObject(index++, it)
            }

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            InvoiceGenerationLocationSite(
                                locationId =
                                    result.getObject(
                                        "location_id",
                                        UUID::class.java,
                                    ),
                                locationName =
                                    result.getString(
                                        "location_name"
                                    ),
                                siteId =
                                    result.getObject(
                                        "site_id",
                                        UUID::class.java,
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name"
                                    ),
                                addressLine1 =
                                    result.getString(
                                        "address_line_1"
                                    ),
                                addressLine2 =
                                    result.getString(
                                        "address_line_2"
                                    ),
                                city =
                                    result.getString(
                                        "city"
                                    ),
                                state =
                                    result.getString(
                                        "state"
                                    ),
                                postalCode =
                                    result.getString(
                                        "postal_code"
                                    ),
                                country =
                                    result.getString(
                                        "country"
                                    ),
                                billRate =
                                    result.getBigDecimal(
                                        "bill_rate"
                                    ),
                                purchaseOrderNumber =
                                    result.getString(
                                        "purchase_order_number"
                                    ),
                                salesTaxRate =
                                    result.getBigDecimal(
                                        "sales_tax_rate"
                                    )
                                        ?: BigDecimal.ZERO,
                            )
                        )
                    }
                }
            }
        }

    private fun currentConnection(): Connection =
        TransactionManager.current()
            .connection
            .connection as Connection
}
