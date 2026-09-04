package com.modules.billing.invoice

import com.common.ValidationException
import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Administrative persistence/query repository for persisted invoices.
 *
 * Invoice generation has its own read-side repository. This class owns the
 * lifecycle of already-created invoice snapshots.
 */
class InvoiceAdminRepository {

    suspend fun listInvoices(
        companyId: UUID,
        status: InvoiceStatus? = null,
        clientId: UUID? = null,
        periodFrom: LocalDate? = null,
        periodTo: LocalDate? = null,
    ): List<InvoiceListItemResponse> = dbQuery {
        val connection = currentConnection()

        val conditions = mutableListOf("i.company_id = ?")
        if (status != null) conditions += "i.status = ?"
        if (clientId != null) conditions += "i.client_id = ?"
        if (periodFrom != null) conditions += "i.period_to >= ?"
        if (periodTo != null) conditions += "i.period_from <= ?"

        val sql =
            """
            SELECT
                i.id,
                i.invoice_number,
                i.status,
                i.client_id,
                c.name AS client_name,
                ct.contract_number,
                NULLIF(
                    STRING_AGG(
                        DISTINCT COALESCE(il.site_name, il.location_name),
                        ', '
                    ),
                    ''
                ) AS scope_label,
                i.period_from,
                i.period_to,
                i.invoice_date,
                i.due_date,
                i.subtotal,
                i.sales_tax_total,
                i.total,
                i.created_at
            FROM invoices i
            INNER JOIN clients c ON c.id = i.client_id
            INNER JOIN contracts ct ON ct.id = i.contract_id
            LEFT JOIN invoice_locations il ON il.invoice_id = i.id
            WHERE ${conditions.joinToString(" AND ")}
            GROUP BY
                i.id,
                i.invoice_number,
                i.status,
                i.client_id,
                c.name,
                ct.contract_number,
                i.period_from,
                i.period_to,
                i.invoice_date,
                i.due_date,
                i.subtotal,
                i.sales_tax_total,
                i.total,
                i.created_at
            ORDER BY i.created_at DESC
            LIMIT 500
            """.trimIndent()

        connection.prepareStatement(sql).use { statement ->
            var index = 1
            statement.setObject(index++, companyId)
            status?.let { statement.setString(index++, it.name) }
            clientId?.let { statement.setObject(index++, it) }
            periodFrom?.let { statement.setObject(index++, it) }
            periodTo?.let { statement.setObject(index++, it) }

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            InvoiceListItemResponse(
                                id = result.uuid("id").toString(),
                                invoiceNumber = result.getString("invoice_number"),
                                status = result.getString("status"),
                                clientId = result.uuid("client_id").toString(),
                                clientName = result.getString("client_name"),
                                contractNumber = result.getString("contract_number"),
                                scopeLabel = result.getString("scope_label"),
                                periodFrom = result.localDate("period_from").toString(),
                                periodTo = result.localDate("period_to").toString(),
                                invoiceDate = result.localDate("invoice_date").toString(),
                                dueDate = result.nullableLocalDate("due_date")?.toString(),
                                subtotal = result.moneyString("subtotal"),
                                salesTaxTotal = result.moneyString("sales_tax_total"),
                                total = result.moneyString("total"),
                                createdAt = result.offsetDateTime("created_at").toInstant().toString(),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun listInvoicesByRun(
        companyId: UUID,
        runId: UUID,
    ): List<InvoiceListItemResponse> = dbQuery {
        val connection = currentConnection()

        connection.prepareStatement(
            """
            SELECT
                i.id,
                i.invoice_number,
                i.status,
                i.client_id,
                c.name AS client_name,
                ct.contract_number,
                NULLIF(
                    STRING_AGG(
                        DISTINCT COALESCE(il.site_name, il.location_name),
                        ', '
                    ),
                    ''
                ) AS scope_label,
                i.period_from,
                i.period_to,
                i.invoice_date,
                i.due_date,
                i.subtotal,
                i.sales_tax_total,
                i.total,
                i.created_at
            FROM invoices i
            INNER JOIN clients c ON c.id = i.client_id
            INNER JOIN contracts ct ON ct.id = i.contract_id
            LEFT JOIN invoice_locations il ON il.invoice_id = i.id
            WHERE i.company_id = ?
              AND i.invoice_run_id = ?
            GROUP BY
                i.id, i.invoice_number, i.status, i.client_id, c.name,
                ct.contract_number, i.period_from, i.period_to,
                i.invoice_date, i.due_date, i.subtotal,
                i.sales_tax_total, i.total, i.created_at
            ORDER BY i.created_at, c.name
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, runId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            InvoiceListItemResponse(
                                id = result.uuid("id").toString(),
                                invoiceNumber = result.getString("invoice_number"),
                                status = result.getString("status"),
                                clientId = result.uuid("client_id").toString(),
                                clientName = result.getString("client_name"),
                                contractNumber = result.getString("contract_number"),
                                scopeLabel = result.getString("scope_label"),
                                periodFrom = result.localDate("period_from").toString(),
                                periodTo = result.localDate("period_to").toString(),
                                invoiceDate = result.localDate("invoice_date").toString(),
                                dueDate = result.nullableLocalDate("due_date")?.toString(),
                                subtotal = result.moneyString("subtotal"),
                                salesTaxTotal = result.moneyString("sales_tax_total"),
                                total = result.moneyString("total"),
                                createdAt = result.offsetDateTime("created_at").toInstant().toString(),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun listRuns(
        companyId: UUID,
    ): List<InvoiceRunListItemResponse> = dbQuery {
        val connection = currentConnection()

        connection.prepareStatement(
            """
            SELECT
                id,
                period_from,
                period_to,
                status,
                generated_invoice_count,
                subtotal,
                sales_tax_total,
                total,
                created_at
            FROM invoice_runs
            WHERE company_id = ?
            ORDER BY created_at DESC
            LIMIT 50
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            InvoiceRunListItemResponse(
                                id = result.uuid("id").toString(),
                                periodFrom = result.localDate("period_from").toString(),
                                periodTo = result.localDate("period_to").toString(),
                                status = result.getString("status"),
                                generatedInvoiceCount = result.getInt("generated_invoice_count"),
                                subtotal = result.moneyString("subtotal"),
                                salesTaxTotal = result.moneyString("sales_tax_total"),
                                total = result.moneyString("total"),
                                createdAt = result.offsetDateTime("created_at").toInstant().toString(),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun findDetail(
        companyId: UUID,
        invoiceId: UUID,
    ): InvoiceDetailResponse? = dbQuery {
        val connection = currentConnection()

        val header =
            connection.prepareStatement(
                """
                SELECT
                    i.*,
                    co.name AS company_name,
                    c.name AS client_name,
                    ct.contract_number,
                    ct.name AS contract_name,
                    cv.version AS contract_version
                FROM invoices i
                INNER JOIN companies co ON co.id = i.company_id
                INNER JOIN clients c ON c.id = i.client_id
                INNER JOIN contracts ct ON ct.id = i.contract_id
                INNER JOIN contract_versions cv ON cv.id = i.contract_version_id
                WHERE i.company_id = ?
                  AND i.id = ?
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)

                statement.executeQuery().use { result ->
                    if (result.next()) result.toHeader() else null
                }
            } ?: return@dbQuery null

        val locations =
            loadLocations(
                connection = connection,
                companyId = companyId,
                invoiceId = invoiceId,
            )

        header.copy(locations = locations)
    }

    suspend fun updateDraft(
        companyId: UUID,
        invoiceId: UUID,
        dueDate: LocalDate?,
        notes: String?,
    ): Boolean = dbQuery {
        val connection = currentConnection()

        val updated =
            connection.prepareStatement(
                """
                UPDATE invoices
                SET
                    due_date = ?,
                    notes = ?,
                    updated_at = NOW()
                WHERE company_id = ?
                  AND id = ?
                  AND status = 'DRAFT'
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, dueDate)
                statement.setString(2, notes?.trim()?.takeIf { it.isNotBlank() })
                statement.setObject(3, companyId)
                statement.setObject(4, invoiceId)
                statement.executeUpdate()
            }

        updated == 1
    }

    /**
     * Restores one Contract Additional Item into a Draft invoice block after a
     * user previously removed it. The source must belong to the exact Contract
     * Version snapshotted by this Invoice and to the same Location.
     */
    suspend fun restoreDraftAdditionalItem(
        companyId: UUID,
        invoiceId: UUID,
        invoiceLocationId: UUID,
        sourceId: UUID,
    ): Boolean = dbQuery {
        val connection = currentConnection()

        data class SourceItem(
            val itemName: String,
            val itemDescription: String?,
            val quantity: BigDecimal,
            val unitPrice: BigDecimal,
        )

        val source =
            connection.prepareStatement(
                """
                SELECT
                    cai.item_name,
                    cai.item_description,
                    cai.quantity,
                    cai.unit_price
                FROM invoices i
                INNER JOIN invoice_locations il
                    ON il.invoice_id = i.id
                INNER JOIN contract_additional_items cai
                    ON cai.company_id = i.company_id
                   AND cai.contract_version_id = i.contract_version_id
                   AND cai.location_id = il.location_id
                WHERE i.company_id = ?
                  AND i.id = ?
                  AND i.status = 'DRAFT'
                  AND il.id = ?
                  AND cai.id = ?
                  AND NOT EXISTS (
                      SELECT 1
                      FROM invoice_lines l
                      WHERE l.invoice_location_id = il.id
                        AND l.source_type = 'CONTRACT_ADDITIONAL_ITEM'
                        AND l.source_id = cai.id
                  )
                FOR UPDATE OF i
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)
                statement.setObject(3, invoiceLocationId)
                statement.setObject(4, sourceId)

                statement.executeQuery().use { result ->
                    if (!result.next()) {
                        null
                    } else {
                        SourceItem(
                            itemName = result.getString("item_name"),
                            itemDescription = result.getString("item_description"),
                            quantity = result.getBigDecimal("quantity"),
                            unitPrice = result.getBigDecimal("unit_price"),
                        )
                    }
                }
            } ?: return@dbQuery false

        val sortOrder =
            connection.prepareStatement(
                """
                SELECT COALESCE(MAX(sort_order), 0) + 1 AS next_sort_order
                FROM invoice_lines
                WHERE invoice_location_id = ?
                  AND invoice_shift_id IS NULL
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, invoiceLocationId)
                statement.executeQuery().use { result ->
                    result.next()
                    result.getInt("next_sort_order")
                }
            }

        val amount =
            source.quantity
                .multiply(source.unitPrice)
                .setScale(2, java.math.RoundingMode.HALF_UP)

        val inserted =
            connection.prepareStatement(
                """
                INSERT INTO invoice_lines (
                    id,
                    company_id,
                    invoice_location_id,
                    invoice_shift_id,
                    type,
                    description,
                    quantity,
                    unit_price,
                    amount,
                    taxable,
                    source_type,
                    source_id,
                    sort_order,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, NULL, 'ADDITIONAL_ITEM', ?, ?, ?, ?, TRUE,
                        'CONTRACT_ADDITIONAL_ITEM', ?, ?, NOW(), NOW())
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, UUID.randomUUID())
                statement.setObject(2, companyId)
                statement.setObject(3, invoiceLocationId)
                statement.setString(4, source.itemName)
                statement.setBigDecimal(5, source.quantity)
                statement.setBigDecimal(6, source.unitPrice)
                statement.setBigDecimal(7, amount)
                statement.setObject(8, sourceId)
                statement.setInt(9, sortOrder)
                statement.executeUpdate()
            }

        if (inserted != 1) {
            return@dbQuery false
        }

        recalculateLocation(connection, invoiceLocationId)
        recalculateInvoice(connection, invoiceId)

        true
    }

    /**
     * Creates one ad-hoc MANUAL line inside a specific persisted invoice block.
     * The parent Invoice must still be DRAFT.
     */
    suspend fun createDraftManualLine(
        companyId: UUID,
        invoiceId: UUID,
        invoiceLocationId: UUID,
        description: String,
        quantity: BigDecimal,
        unitPrice: BigDecimal,
    ): Boolean = dbQuery {
        val connection = currentConnection()

        val locationExists =
            connection.prepareStatement(
                """
                SELECT 1
                FROM invoice_locations il
                INNER JOIN invoices i
                    ON i.id = il.invoice_id
                WHERE i.company_id = ?
                  AND i.id = ?
                  AND i.status = 'DRAFT'
                  AND il.id = ?
                FOR UPDATE OF i
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)
                statement.setObject(3, invoiceLocationId)

                statement.executeQuery().use { result ->
                    result.next()
                }
            }

        if (!locationExists) {
            return@dbQuery false
        }

        val sortOrder =
            connection.prepareStatement(
                """
                SELECT COALESCE(MAX(sort_order), 0) + 1 AS next_sort_order
                FROM invoice_lines
                WHERE invoice_location_id = ?
                  AND invoice_shift_id IS NULL
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, invoiceLocationId)
                statement.executeQuery().use { result ->
                    result.next()
                    result.getInt("next_sort_order")
                }
            }

        val amount =
            quantity
                .multiply(unitPrice)
                .setScale(2, java.math.RoundingMode.HALF_UP)

        val inserted =
            connection.prepareStatement(
                """
                INSERT INTO invoice_lines (
                    id,
                    company_id,
                    invoice_location_id,
                    invoice_shift_id,
                    type,
                    description,
                    quantity,
                    unit_price,
                    amount,
                    taxable,
                    source_type,
                    source_id,
                    sort_order,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, NULL, 'MANUAL', ?, ?, ?, ?, TRUE, NULL, NULL, ?, NOW(), NOW())
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, UUID.randomUUID())
                statement.setObject(2, companyId)
                statement.setObject(3, invoiceLocationId)
                statement.setString(4, description)
                statement.setBigDecimal(5, quantity)
                statement.setBigDecimal(6, unitPrice)
                statement.setBigDecimal(7, amount)
                statement.setInt(8, sortOrder)
                statement.executeUpdate()
            }

        if (inserted != 1) {
            return@dbQuery false
        }

        recalculateLocation(connection, invoiceLocationId)
        recalculateInvoice(connection, invoiceId)

        true
    }

    /**
     * Updates one editable non-labor Draft line.
     *
     * ADDITIONAL_ITEM keeps the source snapshot description and may only change
     * quantity / unit price. MANUAL may also change description.
     */
    suspend fun updateDraftEditableLine(
        companyId: UUID,
        invoiceId: UUID,
        lineId: UUID,
        description: String?,
        quantity: BigDecimal,
        unitPrice: BigDecimal,
    ): Boolean = dbQuery {
        val connection = currentConnection()

        data class EditableLine(
            val invoiceLocationId: UUID,
            val type: String,
            val currentDescription: String,
        )

        val line =
            connection.prepareStatement(
                """
                SELECT
                    l.invoice_location_id,
                    l.type,
                    l.description
                FROM invoice_lines l
                INNER JOIN invoice_locations il
                    ON il.id = l.invoice_location_id
                INNER JOIN invoices i
                    ON i.id = il.invoice_id
                WHERE i.company_id = ?
                  AND i.id = ?
                  AND i.status = 'DRAFT'
                  AND l.id = ?
                  AND l.invoice_shift_id IS NULL
                  AND l.type IN ('ADDITIONAL_ITEM', 'MANUAL')
                FOR UPDATE OF i
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)
                statement.setObject(3, lineId)

                statement.executeQuery().use { result ->
                    if (!result.next()) {
                        null
                    } else {
                        EditableLine(
                            invoiceLocationId = result.uuid("invoice_location_id"),
                            type = result.getString("type"),
                            currentDescription = result.getString("description"),
                        )
                    }
                }
            } ?: return@dbQuery false

        val finalDescription =
            if (line.type == InvoiceLineType.MANUAL.name) {
                description
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: line.currentDescription
            } else {
                line.currentDescription
            }

        val amount =
            quantity
                .multiply(unitPrice)
                .setScale(2, java.math.RoundingMode.HALF_UP)

        val updated =
            connection.prepareStatement(
                """
                UPDATE invoice_lines
                SET
                    description = ?,
                    quantity = ?,
                    unit_price = ?,
                    amount = ?,
                    updated_at = NOW()
                WHERE id = ?
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, finalDescription)
                statement.setBigDecimal(2, quantity)
                statement.setBigDecimal(3, unitPrice)
                statement.setBigDecimal(4, amount)
                statement.setObject(5, lineId)
                statement.executeUpdate()
            }

        if (updated != 1) {
            return@dbQuery false
        }

        recalculateLocation(connection, line.invoiceLocationId)
        recalculateInvoice(connection, invoiceId)

        true
    }

    /**
     * Removes an editable non-labor line from a DRAFT invoice.
     */
    suspend fun deleteDraftEditableLine(
        companyId: UUID,
        invoiceId: UUID,
        lineId: UUID,
    ): Boolean = dbQuery {
        val connection = currentConnection()

        val invoiceLocationId =
            connection.prepareStatement(
                """
                SELECT l.invoice_location_id
                FROM invoice_lines l
                INNER JOIN invoice_locations il
                    ON il.id = l.invoice_location_id
                INNER JOIN invoices i
                    ON i.id = il.invoice_id
                WHERE i.company_id = ?
                  AND i.id = ?
                  AND i.status = 'DRAFT'
                  AND l.id = ?
                  AND l.invoice_shift_id IS NULL
                  AND l.type IN ('ADDITIONAL_ITEM', 'MANUAL')
                FOR UPDATE OF i
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)
                statement.setObject(3, lineId)

                statement.executeQuery().use { result ->
                    if (result.next()) result.uuid("invoice_location_id") else null
                }
            } ?: return@dbQuery false

        val deleted =
            connection.prepareStatement(
                "DELETE FROM invoice_lines WHERE id = ?"
            ).use { statement ->
                statement.setObject(1, lineId)
                statement.executeUpdate()
            }

        if (deleted != 1) {
            return@dbQuery false
        }

        recalculateLocation(connection, invoiceLocationId)
        recalculateInvoice(connection, invoiceId)

        true
    }

    suspend fun finalize(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
    ): String? = dbQuery {
        val connection = currentConnection()

        val invoiceDate =
            connection.prepareStatement(
                """
                SELECT invoice_date
                FROM invoices
                WHERE company_id = ?
                  AND id = ?
                  AND status = 'DRAFT'
                FOR UPDATE
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)

                statement.executeQuery().use { result ->
                    if (result.next()) {
                        result.localDate("invoice_date")
                    } else {
                        null
                    }
                }
            } ?: return@dbQuery null

        validateDraftForFinalize(
            connection = connection,
            companyId = companyId,
            invoiceId = invoiceId,
        )

        val invoiceNumber =
            nextInvoiceNumber(
                connection = connection,
                companyId = companyId,
                invoiceYear = invoiceDate.year,
            )

        val updated =
            connection.prepareStatement(
                """
                UPDATE invoices
                SET
                    invoice_number = ?,
                    status = 'FINALIZED',
                    finalized_by_employee_id = ?,
                    finalized_at = NOW(),
                    updated_at = NOW()
                WHERE company_id = ?
                  AND id = ?
                  AND status = 'DRAFT'
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, invoiceNumber)
                statement.setObject(2, employeeId)
                statement.setObject(3, companyId)
                statement.setObject(4, invoiceId)
                statement.executeUpdate()
            }

        if (updated == 1) invoiceNumber else null
    }

    /**
     * DRAFT -> VOID releases only the Shift Hours periods consumed by this
     * invoice. FINALIZED -> VOID keeps those periods processed because a
     * finalized financial document must never silently make labor billable
     * again.
     */
    suspend fun void(
        companyId: UUID,
        invoiceId: UUID,
    ): Boolean = dbQuery {
        val connection = currentConnection()

        val status =
            connection.prepareStatement(
                """
                SELECT status
                FROM invoices
                WHERE company_id = ?
                  AND id = ?
                  AND status IN ('DRAFT', 'FINALIZED')
                FOR UPDATE
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)

                statement.executeQuery().use { result ->
                    if (result.next()) result.getString("status") else null
                }
            } ?: return@dbQuery false

        if (status == "FINALIZED") {
            val hasFinancialActivity =
                connection.prepareStatement(
                    """
                    SELECT
                        EXISTS(
                            SELECT 1
                            FROM invoice_payments p
                            WHERE p.company_id = ?
                              AND p.invoice_id = ?
                        )
                        OR EXISTS(
                            SELECT 1
                            FROM credit_memos cm
                            WHERE cm.company_id = ?
                              AND cm.invoice_id = ?
                              AND cm.status <> 'VOID'
                        ) AS has_financial_activity
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, companyId)
                    statement.setObject(2, invoiceId)
                    statement.setObject(3, companyId)
                    statement.setObject(4, invoiceId)
                    statement.executeQuery().use { result ->
                        result.next()
                        result.getBoolean("has_financial_activity")
                    }
                }

            if (hasFinancialActivity) {
                throw ValidationException(
                    message = "Invoice cannot be voided while it has payments or active Credit Memos.",
                    details = mapOf(
                        "invoice" to "has_financial_activity"
                    ),
                )
            }
        }

        if (status == "DRAFT") {
            /*
             * Processed Shift Hours periods are normally immutable at the
             * database level. A Draft Invoice VOID is the one intentional
             * exception because the invoice has not become a finalized
             * financial document yet.
             *
             * V99 reads this transaction-local setting inside the protection
             * trigger. The trigger also verifies that every released period is
             * actually linked to this exact DRAFT Invoice, so this does not
             * create a general-purpose way to unprocess periods.
             */
            connection.prepareStatement(
                """
                SELECT set_config(
                    'guardcommand.billing_void_invoice_id',
                    ?,
                    TRUE
                )
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, invoiceId.toString())
                statement.executeQuery().use { result ->
                    result.next()
                }
            }

            connection.prepareStatement(
                """
                UPDATE shift_hours_calculation_period p
                SET
                    is_processed = FALSE,
                    updated_at = NOW()
                WHERE p.id IN (
                    SELECT isp.shift_hours_calculation_period_id
                    FROM invoice_shift_periods isp
                    INNER JOIN invoice_shifts ish
                        ON ish.id = isp.invoice_shift_id
                    INNER JOIN invoice_locations il
                        ON il.id = ish.invoice_location_id
                    WHERE il.invoice_id = ?
                )
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, invoiceId)
                statement.executeUpdate()
            }
        }

        val updated =
            connection.prepareStatement(
                """
                UPDATE invoices
                SET
                    status = 'VOID',
                    voided_at = NOW(),
                    updated_at = NOW()
                WHERE company_id = ?
                  AND id = ?
                  AND status = ?
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)
                statement.setString(3, status)
                statement.executeUpdate()
            }

        updated == 1
    }

    /**
     * Permanently deletes a DRAFT or VOID invoice.
     *
     * DRAFT invoices first release only the Shift Hours periods consumed by
     * this invoice. VOID invoices do not touch Shift Hours because a Draft
     * VOID already released them, while a Finalized VOID intentionally kept
     * them processed. FINALIZED invoices can never be deleted.
     *
     * Child invoice rows are removed by the existing ON DELETE CASCADE FKs.
     */
    suspend fun deleteInvoice(
        companyId: UUID,
        invoiceId: UUID,
    ): Boolean = dbQuery {
        val connection = currentConnection()

        val status =
            connection.prepareStatement(
                """
                SELECT status
                FROM invoices
                WHERE company_id = ?
                  AND id = ?
                  AND status IN ('DRAFT', 'VOID')
                FOR UPDATE
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)

                statement.executeQuery().use { result ->
                    if (result.next()) result.getString("status") else null
                }
            } ?: return@dbQuery false

        if (status == "DRAFT") {
            /*
             * Reuse the guarded V99 release path before deleting the Draft.
             * The trigger validates that each period belongs to this exact
             * DRAFT invoice, so this remains narrowly scoped and safe.
             */
            connection.prepareStatement(
                """
                SELECT set_config(
                    'guardcommand.billing_void_invoice_id',
                    ?,
                    TRUE
                )
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, invoiceId.toString())
                statement.executeQuery().use { result ->
                    result.next()
                }
            }

            connection.prepareStatement(
                """
                UPDATE shift_hours_calculation_period p
                SET
                    is_processed = FALSE,
                    updated_at = NOW()
                WHERE p.id IN (
                    SELECT isp.shift_hours_calculation_period_id
                    FROM invoice_shift_periods isp
                    INNER JOIN invoice_shifts ish
                        ON ish.id = isp.invoice_shift_id
                    INNER JOIN invoice_locations il
                        ON il.id = ish.invoice_location_id
                    WHERE il.invoice_id = ?
                )
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, invoiceId)
                statement.executeUpdate()
            }
        }

        val deleted =
            connection.prepareStatement(
                """
                DELETE FROM invoices
                WHERE company_id = ?
                  AND id = ?
                  AND status = ?
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)
                statement.setString(3, status)
                statement.executeUpdate()
            }

        deleted == 1
    }

    private fun loadLocations(
        connection: Connection,
        companyId: UUID,
        invoiceId: UUID,
    ): List<InvoiceLocationDetailResponse> {
        val locations =
            connection.prepareStatement(
                """
                SELECT *
                FROM invoice_locations
                WHERE company_id = ?
                  AND invoice_id = ?
                ORDER BY sort_order, location_name, site_name NULLS FIRST
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, invoiceId)

                statement.executeQuery().use { result ->
                    buildList {
                        while (result.next()) {
                            add(result.toLocationShell())
                        }
                    }
                }
            }

        return locations.map { shell ->
            val shifts =
                loadShifts(
                    connection = connection,
                    companyId = companyId,
                    invoiceLocationId = UUID.fromString(shell.id),
                )

            val blockLines =
                loadLines(
                    connection = connection,
                    companyId = companyId,
                    invoiceLocationId = UUID.fromString(shell.id),
                    invoiceShiftId = null,
                )

            shell.copy(
                shifts = shifts,
                additionalItems =
                    blockLines.filter {
                        it.type == InvoiceLineType.ADDITIONAL_ITEM.name
                    },
                manualItems =
                    blockLines.filter {
                        it.type == InvoiceLineType.MANUAL.name
                    },
                availableAdditionalItems =
                    loadAvailableAdditionalItems(
                        connection = connection,
                        companyId = companyId,
                        invoiceId = invoiceId,
                        invoiceLocationId = UUID.fromString(shell.id),
                        locationId = UUID.fromString(shell.locationId),
                    ),
            )
        }
    }

    private fun loadAvailableAdditionalItems(
        connection: Connection,
        companyId: UUID,
        invoiceId: UUID,
        invoiceLocationId: UUID,
        locationId: UUID,
    ): List<AvailableContractAdditionalItemResponse> =
        connection.prepareStatement(
            """
            SELECT
                cai.id,
                cai.item_name,
                cai.item_description,
                cai.quantity,
                cai.unit_price
            FROM invoices i
            INNER JOIN contract_additional_items cai
                ON cai.company_id = i.company_id
               AND cai.contract_version_id = i.contract_version_id
            WHERE i.company_id = ?
              AND i.id = ?
              AND i.status = 'DRAFT'
              AND cai.location_id = ?
              AND NOT EXISTS (
                  SELECT 1
                  FROM invoice_lines l
                  WHERE l.invoice_location_id = ?
                    AND l.source_type = 'CONTRACT_ADDITIONAL_ITEM'
                    AND l.source_id = cai.id
              )
            ORDER BY cai.item_name, cai.id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)
            statement.setObject(3, locationId)
            statement.setObject(4, invoiceLocationId)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            AvailableContractAdditionalItemResponse(
                                sourceId = result.uuid("id").toString(),
                                itemName = result.getString("item_name"),
                                itemDescription = result.getString("item_description"),
                                quantity = result.decimalString("quantity"),
                                unitPrice = result.decimalString("unit_price"),
                            )
                        )
                    }
                }
            }
        }

    private fun loadShifts(
        connection: Connection,
        companyId: UUID,
        invoiceLocationId: UUID,
    ): List<InvoiceShiftDetailResponse> =
        connection.prepareStatement(
            """
            SELECT *
            FROM invoice_shifts
            WHERE company_id = ?
              AND invoice_location_id = ?
            ORDER BY shift_date, shift_start_utc, id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceLocationId)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        val shiftId = result.uuid("id")
                        add(
                            result.toShiftShell().copy(
                                lines =
                                    loadLines(
                                        connection = connection,
                                        companyId = companyId,
                                        invoiceLocationId = invoiceLocationId,
                                        invoiceShiftId = shiftId,
                                    )
                            )
                        )
                    }
                }
            }
        }

    private fun loadLines(
        connection: Connection,
        companyId: UUID,
        invoiceLocationId: UUID,
        invoiceShiftId: UUID?,
    ): List<InvoiceLineDetailResponse> {
        val condition =
            if (invoiceShiftId == null) {
                "invoice_shift_id IS NULL"
            } else {
                "invoice_shift_id = ?"
            }

        return connection.prepareStatement(
            """
            SELECT *
            FROM invoice_lines
            WHERE company_id = ?
              AND invoice_location_id = ?
              AND $condition
            ORDER BY sort_order, id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceLocationId)
            if (invoiceShiftId != null) {
                statement.setObject(3, invoiceShiftId)
            }

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(result.toLine())
                    }
                }
            }
        }
    }

    /**
     * Finalization is the financial lock boundary. Validate the persisted
     * snapshot while the Invoice row is locked so we never assign an invoice
     * number to an incomplete or internally inconsistent Draft.
     */
    private fun validateDraftForFinalize(
        connection: Connection,
        companyId: UUID,
        invoiceId: UUID,
    ) {
        connection.prepareStatement(
            """
            SELECT
                i.billing_name,
                (SELECT COUNT(*) FROM invoice_locations il WHERE il.invoice_id = i.id) AS location_count,
                (
                    SELECT COUNT(*)
                    FROM invoice_lines l
                    INNER JOIN invoice_locations il ON il.id = l.invoice_location_id
                    WHERE il.invoice_id = i.id
                ) AS line_count,
                (
                    SELECT COUNT(*)
                    FROM invoice_shifts ish
                    INNER JOIN invoice_locations il ON il.id = ish.invoice_location_id
                    WHERE il.invoice_id = i.id
                      AND NOT EXISTS (
                          SELECT 1
                          FROM invoice_shift_periods isp
                          WHERE isp.invoice_shift_id = ish.id
                      )
                ) AS shifts_without_periods,
                (
                    SELECT COUNT(*)
                    FROM invoice_shift_periods isp
                    INNER JOIN invoice_shifts ish ON ish.id = isp.invoice_shift_id
                    INNER JOIN invoice_locations il ON il.id = ish.invoice_location_id
                    INNER JOIN shift_hours_calculation_period p
                        ON p.id = isp.shift_hours_calculation_period_id
                    WHERE il.invoice_id = i.id
                      AND p.is_processed = FALSE
                ) AS released_periods
            FROM invoices i
            WHERE i.company_id = ?
              AND i.id = ?
              AND i.status = 'DRAFT'
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ValidationException(
                        message = "Only Draft invoices can be finalized.",
                        details = mapOf("invoice" to "not_draft"),
                    )
                }

                if (result.getString("billing_name").isNullOrBlank()) {
                    throw ValidationException(
                        message = "Invoice billing information is incomplete.",
                        details = mapOf("billingName" to "required"),
                    )
                }

                if (result.getLong("location_count") == 0L) {
                    throw ValidationException(
                        message = "Invoice must contain at least one Location or Site block.",
                        details = mapOf("locations" to "required"),
                    )
                }

                if (result.getLong("line_count") == 0L) {
                    throw ValidationException(
                        message = "Invoice must contain at least one financial line before finalization.",
                        details = mapOf("lines" to "required"),
                    )
                }

                if (result.getLong("shifts_without_periods") > 0L) {
                    throw ValidationException(
                        message = "Invoice contains labor without Shift Hours traceability.",
                        details = mapOf("shiftHours" to "missing_traceability"),
                    )
                }

                if (result.getLong("released_periods") > 0L) {
                    throw ValidationException(
                        message = "One or more billing periods are no longer processed.",
                        details = mapOf("shiftHours" to "period_released"),
                    )
                }
            }
        }
    }

    private fun nextInvoiceNumber(
        connection: Connection,
        companyId: UUID,
        invoiceYear: Int,
    ): String {
        connection.prepareStatement(
            """
            INSERT INTO invoice_number_sequences (
                company_id,
                invoice_year,
                next_number
            )
            VALUES (?, ?, 1)
            ON CONFLICT (company_id, invoice_year)
            DO NOTHING
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setInt(2, invoiceYear)
            statement.executeUpdate()
        }

        val sequence =
            connection.prepareStatement(
                """
                SELECT next_number
                FROM invoice_number_sequences
                WHERE company_id = ?
                  AND invoice_year = ?
                FOR UPDATE
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setInt(2, invoiceYear)

                statement.executeQuery().use { result ->
                    check(result.next()) {
                        "Invoice number sequence could not be created."
                    }
                    result.getLong("next_number")
                }
            }

        connection.prepareStatement(
            """
            UPDATE invoice_number_sequences
            SET next_number = next_number + 1
            WHERE company_id = ?
              AND invoice_year = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setInt(2, invoiceYear)
            statement.executeUpdate()
        }

        val prefix =
            connection.prepareStatement(
                """
                SELECT COALESCE(
                    (
                        SELECT invoice_prefix
                        FROM company_billing_settings
                        WHERE company_id = ?
                    ),
                    'INV'
                )
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.executeQuery().use { result ->
                    result.next()
                    result.getString(1)
                }
            }

        return "$prefix-$invoiceYear-${sequence.toString().padStart(6, '0')}"
    }

    private fun recalculateLocation(
        connection: Connection,
        invoiceLocationId: UUID,
    ) {
        connection.prepareStatement(
            """
            UPDATE invoice_locations il
            SET
                subtotal = totals.subtotal,
                sales_tax_amount = ROUND(
                    totals.subtotal * il.sales_tax_rate / 100.0,
                    2
                ),
                total = totals.subtotal + ROUND(
                    totals.subtotal * il.sales_tax_rate / 100.0,
                    2
                ),
                updated_at = NOW()
            FROM (
                SELECT
                    ?::uuid AS invoice_location_id,
                    COALESCE(SUM(amount), 0)::numeric(14,2) AS subtotal
                FROM invoice_lines
                WHERE invoice_location_id = ?
            ) totals
            WHERE il.id = totals.invoice_location_id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, invoiceLocationId)
            statement.setObject(2, invoiceLocationId)
            statement.executeUpdate()
        }
    }

    private fun recalculateInvoice(
        connection: Connection,
        invoiceId: UUID,
    ) {
        connection.prepareStatement(
            """
            UPDATE invoices i
            SET
                subtotal = totals.subtotal,
                sales_tax_total = totals.sales_tax_total,
                total = totals.total,
                updated_at = NOW()
            FROM (
                SELECT
                    ?::uuid AS invoice_id,
                    COALESCE(SUM(subtotal), 0)::numeric(14,2) AS subtotal,
                    COALESCE(SUM(sales_tax_amount), 0)::numeric(14,2) AS sales_tax_total,
                    COALESCE(SUM(total), 0)::numeric(14,2) AS total
                FROM invoice_locations
                WHERE invoice_id = ?
            ) totals
            WHERE i.id = totals.invoice_id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, invoiceId)
            statement.setObject(2, invoiceId)
            statement.executeUpdate()
        }
    }

    private fun ResultSet.toHeader() =
        InvoiceDetailResponse(
            id = uuid("id").toString(),
            invoiceRunId = uuid("invoice_run_id").toString(),
            invoiceNumber = getString("invoice_number"),
            status = getString("status"),
            companyName = getString("company_name"),
            clientId = uuid("client_id").toString(),
            clientName = getString("client_name"),
            contractId = uuid("contract_id").toString(),
            contractNumber = getString("contract_number"),
            contractName = getString("contract_name"),
            contractVersionId = uuid("contract_version_id").toString(),
            contractVersion = getInt("contract_version"),
            periodFrom = localDate("period_from").toString(),
            periodTo = localDate("period_to").toString(),
            invoiceDate = localDate("invoice_date").toString(),
            dueDate = nullableLocalDate("due_date")?.toString(),
            billingName = getString("billing_name"),
            billingAddressLine1 = getString("billing_address_line_1"),
            billingAddressLine2 = getString("billing_address_line_2"),
            billingCity = getString("billing_city"),
            billingState = getString("billing_state"),
            billingPostalCode = getString("billing_postal_code"),
            billingCountry = getString("billing_country"),
            sellerName = getString("seller_name"),
            sellerAddressLine1 = getString("seller_address_line_1"),
            sellerAddressLine2 = getString("seller_address_line_2"),
            sellerCity = getString("seller_city"),
            sellerState = getString("seller_state"),
            sellerPostalCode = getString("seller_postal_code"),
            sellerCountry = getString("seller_country"),
            sellerPhone = getString("seller_phone"),
            sellerBillingEmail = getString("seller_billing_email"),
            sellerLogoStorageKey = getString("seller_logo_storage_key"),
            sellerLogoFileName = getString("seller_logo_file_name"),
            sellerLogoMimeType = getString("seller_logo_mime_type"),
            invoiceFooter = getString("invoice_footer"),
            paymentInstructions = getString("payment_instructions"),
            notes = getString("notes"),
            subtotal = moneyString("subtotal"),
            salesTaxTotal = moneyString("sales_tax_total"),
            total = moneyString("total"),
            finalizedAt = nullableOffsetDateTime("finalized_at")?.toInstant()?.toString(),
            voidedAt = nullableOffsetDateTime("voided_at")?.toInstant()?.toString(),
            createdAt = offsetDateTime("created_at").toInstant().toString(),
            updatedAt = offsetDateTime("updated_at").toInstant().toString(),
            locations = emptyList(),
        )

    private fun ResultSet.toLocationShell() =
        InvoiceLocationDetailResponse(
            id = uuid("id").toString(),
            locationId = uuid("location_id").toString(),
            locationName = getString("location_name"),
            siteId = nullableUuid("site_id")?.toString(),
            siteName = getString("site_name"),
            addressLine1 = getString("location_address_line_1"),
            addressLine2 = getString("location_address_line_2"),
            city = getString("location_city"),
            state = getString("location_state"),
            postalCode = getString("location_postal_code"),
            country = getString("location_country"),
            purchaseOrderNumber = getString("purchase_order_number"),
            salesTaxRate = decimalString("sales_tax_rate"),
            subtotal = moneyString("subtotal"),
            salesTaxAmount = moneyString("sales_tax_amount"),
            total = moneyString("total"),
            shifts = emptyList(),
            additionalItems = emptyList(),
            manualItems = emptyList(),
            availableAdditionalItems = emptyList(),
        )

    private fun ResultSet.toShiftShell() =
        InvoiceShiftDetailResponse(
            id = uuid("id").toString(),
            shiftId = uuid("shift_id").toString(),
            employeeId = nullableUuid("employee_id")?.toString(),
            employeeName = getString("employee_name"),
            shiftDate = localDate("shift_date").toString(),
            shiftStartUtc = offsetDateTime("shift_start_utc").toInstant().toString(),
            shiftEndUtc = offsetDateTime("shift_end_utc").toInstant().toString(),
            regularHours = decimalString("regular_hours"),
            overtimeHours = decimalString("overtime_hours"),
            doubleTimeHours = decimalString("double_time_hours"),
            holidayHours = decimalString("holiday_hours"),
            baseBillRate = decimalString("base_bill_rate"),
            overtimeMultiplier = decimalString("overtime_multiplier"),
            doubleTimeMultiplier = decimalString("double_time_multiplier"),
            holidayMultiplier = decimalString("holiday_multiplier"),
            subtotal = moneyString("subtotal"),
            lines = emptyList(),
        )

    private fun ResultSet.toLine() =
        InvoiceLineDetailResponse(
            id = uuid("id").toString(),
            type = getString("type"),
            description = getString("description"),
            quantity = decimalString("quantity"),
            unitPrice = decimalString("unit_price"),
            amount = moneyString("amount"),
            taxable = getBoolean("taxable"),
            sourceType = getString("source_type"),
            sourceId = nullableUuid("source_id")?.toString(),
        )

    private fun ResultSet.uuid(column: String): UUID =
        getObject(column, UUID::class.java)

    private fun ResultSet.nullableUuid(column: String): UUID? =
        getObject(column, UUID::class.java)

    private fun ResultSet.localDate(column: String): LocalDate =
        getObject(column, LocalDate::class.java)

    private fun ResultSet.nullableLocalDate(column: String): LocalDate? =
        getObject(column, LocalDate::class.java)

    private fun ResultSet.offsetDateTime(column: String): OffsetDateTime =
        getObject(column, OffsetDateTime::class.java)

    private fun ResultSet.nullableOffsetDateTime(column: String): OffsetDateTime? =
        getObject(column, OffsetDateTime::class.java)

    private fun ResultSet.decimalString(column: String): String =
        (getBigDecimal(column) ?: BigDecimal.ZERO)
            .stripTrailingZeros()
            .toPlainString()

    private fun ResultSet.moneyString(column: String): String =
        (getBigDecimal(column) ?: BigDecimal.ZERO)
            .setScale(2)
            .toPlainString()

    private fun currentConnection(): Connection =
        TransactionManager.current()
            .connection
            .connection as Connection
}
