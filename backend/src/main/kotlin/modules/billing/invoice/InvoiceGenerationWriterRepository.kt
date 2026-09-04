package com.modules.billing.invoice

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Writes a complete generation batch atomically.
 *
 * Critical invariant:
 * invoice rows + invoice_shift_periods + is_processed = TRUE are persisted in
 * one database transaction. If any period was consumed by another process
 * between planning and persistence, the transaction fails and no Draft from
 * this batch is committed.
 */
class InvoiceGenerationWriterRepository {

    suspend fun persistDrafts(
        invoices: List<PlannedInvoice>,
    ): List<UUID> = dbQuery {
        if (invoices.isEmpty()) {
            return@dbQuery emptyList()
        }

        val connection = currentConnection()
        val allPeriodIds =
            invoices
                .flatMap { it.consumedPeriodIds }
                .distinct()

        lockAndValidatePeriods(
            connection = connection,
            periodIds = allPeriodIds,
        )

        invoices.forEach { invoice ->
            insertInvoice(
                connection = connection,
                invoice = invoice,
            )
        }

        markPeriodsProcessed(
            connection = connection,
            periodIds = allPeriodIds,
        )

        invoices.map { it.id }
    }

    private fun insertInvoice(
        connection: Connection,
        invoice: PlannedInvoice,
    ) {
        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        connection.prepareStatement(
            """
            INSERT INTO invoices (
                id,
                company_id,
                invoice_run_id,
                client_id,
                contract_id,
                contract_version_id,
                invoice_number,
                period_from,
                period_to,
                invoice_date,
                due_date,
                status,
                billing_name,
                billing_address_line_1,
                billing_address_line_2,
                billing_city,
                billing_state,
                billing_postal_code,
                billing_country,
                seller_name,
                seller_address_line_1,
                seller_address_line_2,
                seller_city,
                seller_state,
                seller_postal_code,
                seller_country,
                seller_phone,
                seller_billing_email,
                seller_logo_url,
                seller_logo_storage_key,
                seller_logo_file_name,
                seller_logo_mime_type,
                invoice_footer,
                payment_instructions,
                notes,
                subtotal,
                sales_tax_total,
                total,
                created_by_employee_id,
                finalized_by_employee_id,
                finalized_at,
                voided_at,
                created_at,
                updated_at
            )
            SELECT
                ?,
                ?,
                ?,
                ?,
                ?,
                ?,
                NULL,
                ?,
                ?,
                ?,
                ?,
                'DRAFT',
                ?,
                ?,
                ?,
                ?,
                ?,
                ?,
                ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?, ?, ?, ?, ?,
                NULL,
                ?,
                ?,
                ?,
                ir.created_by_employee_id,
                NULL,
                NULL,
                NULL,
                ?,
                ?
            FROM invoice_runs ir
            WHERE ir.id = ?
              AND ir.company_id = ?
              AND ir.status = 'GENERATING'
            """.trimIndent()
        ).use { statement ->
            var index = 1

            statement.setObject(index++, invoice.id)
            statement.setObject(index++, invoice.companyId)
            statement.setObject(index++, invoice.invoiceRunId)
            statement.setObject(index++, invoice.clientId)
            statement.setObject(index++, invoice.contractId)
            statement.setObject(index++, invoice.contractVersionId)

            statement.setObject(index++, invoice.periodFrom)
            statement.setObject(index++, invoice.periodTo)
            statement.setObject(index++, invoice.invoiceDate)
            statement.setObject(index++, invoice.dueDate)

            statement.setString(index++, invoice.billingName)
            statement.setString(index++, invoice.billingAddressLine1)
            statement.setString(index++, invoice.billingAddressLine2)
            statement.setString(index++, invoice.billingCity)
            statement.setString(index++, invoice.billingState)
            statement.setString(index++, invoice.billingPostalCode)
            statement.setString(index++, invoice.billingCountry)

            statement.setString(index++, invoice.sellerName)
            statement.setString(index++, invoice.sellerAddressLine1)
            statement.setString(index++, invoice.sellerAddressLine2)
            statement.setString(index++, invoice.sellerCity)
            statement.setString(index++, invoice.sellerState)
            statement.setString(index++, invoice.sellerPostalCode)
            statement.setString(index++, invoice.sellerCountry)
            statement.setString(index++, invoice.sellerPhone)
            statement.setString(index++, invoice.sellerBillingEmail)
            statement.setString(index++, invoice.sellerLogoStorageKey)
            statement.setString(index++, invoice.sellerLogoFileName)
            statement.setString(index++, invoice.sellerLogoMimeType)
            statement.setString(index++, invoice.invoiceFooter)
            statement.setString(index++, invoice.paymentInstructions)

            statement.setBigDecimal(index++, invoice.subtotal)
            statement.setBigDecimal(index++, invoice.salesTaxTotal)
            statement.setBigDecimal(index++, invoice.total)

            statement.setObject(index++, now)
            statement.setObject(index++, now)

            statement.setObject(index++, invoice.invoiceRunId)
            statement.setObject(index++, invoice.companyId)

            check(statement.executeUpdate() == 1) {
                "Invoice Run ${invoice.invoiceRunId} is not available for generation."
            }
        }

        invoice.locations.forEach { location ->
            insertLocation(
                connection = connection,
                invoice = invoice,
                location = location,
                now = now,
            )
        }
    }

    private fun insertLocation(
        connection: Connection,
        invoice: PlannedInvoice,
        location: PlannedInvoiceLocation,
        now: OffsetDateTime,
    ) {
        connection.prepareStatement(
            """
            INSERT INTO invoice_locations (
                id,
                company_id,
                invoice_id,
                location_id,
                site_id,
                location_name,
                site_name,
                location_address_line_1,
                location_address_line_2,
                location_city,
                location_state,
                location_postal_code,
                location_country,
                purchase_order_number,
                sales_tax_rate,
                subtotal,
                sales_tax_amount,
                total,
                sort_order,
                created_at,
                updated_at
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            """.trimIndent()
        ).use { statement ->
            var index = 1

            statement.setObject(index++, location.id)
            statement.setObject(index++, invoice.companyId)
            statement.setObject(index++, invoice.id)
            statement.setObject(index++, location.locationId)
            statement.setObject(index++, location.siteId)

            statement.setString(index++, location.locationName)
            statement.setString(index++, location.siteName)

            statement.setString(index++, location.addressLine1)
            statement.setString(index++, location.addressLine2)
            statement.setString(index++, location.city)
            statement.setString(index++, location.state)
            statement.setString(index++, location.postalCode)
            statement.setString(index++, location.country)

            statement.setString(
                index++,
                location.purchaseOrderNumber,
            )

            statement.setBigDecimal(
                index++,
                location.salesTaxRate,
            )

            statement.setBigDecimal(
                index++,
                location.subtotal,
            )

            statement.setBigDecimal(
                index++,
                location.salesTaxAmount,
            )

            statement.setBigDecimal(
                index++,
                location.total,
            )

            statement.setInt(
                index++,
                location.sortOrder,
            )

            statement.setObject(index++, now)
            statement.setObject(index++, now)

            statement.executeUpdate()
        }

        location.shifts.forEach { shift ->
            insertShift(
                connection = connection,
                companyId = invoice.companyId,
                location = location,
                shift = shift,
                now = now,
            )
        }

        location.additionalItems.forEachIndexed { itemIndex, item ->
            insertAdditionalItemLine(
                connection = connection,
                companyId = invoice.companyId,
                invoiceLocationId = location.id,
                item = item,
                sortOrder =
                    location.shifts.size
                        .times(10)
                        .plus(itemIndex),
                now = now,
            )
        }
    }

    private fun insertShift(
        connection: Connection,
        companyId: UUID,
        location: PlannedInvoiceLocation,
        shift: PlannedInvoiceShift,
        now: OffsetDateTime,
    ) {
        connection.prepareStatement(
            """
            INSERT INTO invoice_shifts (
                id,
                company_id,
                invoice_location_id,
                shift_id,
                employee_id,
                employee_name,
                shift_date,
                shift_start_utc,
                shift_end_utc,
                regular_hours,
                overtime_hours,
                double_time_hours,
                holiday_hours,
                base_bill_rate,
                overtime_multiplier,
                double_time_multiplier,
                holiday_multiplier,
                subtotal,
                created_at,
                updated_at
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            """.trimIndent()
        ).use { statement ->
            var index = 1

            statement.setObject(index++, shift.id)
            statement.setObject(index++, companyId)
            statement.setObject(index++, location.id)
            statement.setObject(index++, shift.shiftId)

            statement.setObject(index++, shift.employeeId)
            statement.setString(index++, shift.employeeName)

            statement.setObject(index++, shift.shiftDate)
            statement.setObject(
                index++,
                OffsetDateTime.ofInstant(
                    shift.shiftStartUtc,
                    ZoneOffset.UTC,
                ),
            )
            statement.setObject(
                index++,
                OffsetDateTime.ofInstant(
                    shift.shiftEndUtc,
                    ZoneOffset.UTC,
                ),
            )

            statement.setBigDecimal(
                index++,
                shift.regularHours,
            )
            statement.setBigDecimal(
                index++,
                shift.overtimeHours,
            )
            statement.setBigDecimal(
                index++,
                shift.doubleTimeHours,
            )
            statement.setBigDecimal(
                index++,
                shift.holidayHours,
            )

            statement.setBigDecimal(
                index++,
                shift.baseBillRate,
            )
            statement.setBigDecimal(
                index++,
                shift.overtimeMultiplier,
            )
            statement.setBigDecimal(
                index++,
                shift.doubleTimeMultiplier,
            )
            statement.setBigDecimal(
                index++,
                shift.holidayMultiplier,
            )

            statement.setBigDecimal(
                index++,
                shift.subtotal,
            )

            statement.setObject(index++, now)
            statement.setObject(index++, now)

            statement.executeUpdate()
        }

        shift.lines.forEach { line ->
            insertLaborLine(
                connection = connection,
                companyId = companyId,
                invoiceLocationId = location.id,
                invoiceShiftId = shift.id,
                line = line,
                now = now,
            )
        }

        shift.periodIds.forEach { periodId ->
            connection.prepareStatement(
                """
                INSERT INTO invoice_shift_periods (
                    id,
                    invoice_shift_id,
                    shift_hours_calculation_period_id,
                    created_at
                )
                VALUES (?, ?, ?, ?)
                """.trimIndent()
            ).use { statement ->
                statement.setObject(
                    1,
                    UUID.randomUUID(),
                )
                statement.setObject(
                    2,
                    shift.id,
                )
                statement.setObject(
                    3,
                    periodId,
                )
                statement.setObject(
                    4,
                    now,
                )
                statement.executeUpdate()
            }
        }
    }

    private fun insertLaborLine(
        connection: Connection,
        companyId: UUID,
        invoiceLocationId: UUID,
        invoiceShiftId: UUID,
        line: PlannedInvoiceLine,
        now: OffsetDateTime,
    ) {
        insertLine(
            connection = connection,
            id = line.id,
            companyId = companyId,
            invoiceLocationId = invoiceLocationId,
            invoiceShiftId = invoiceShiftId,
            type = line.type,
            description = line.description,
            quantity = line.quantity,
            unitPrice = line.unitPrice,
            amount = line.amount,
            sourceType = line.sourceType,
            sourceId = line.sourceId,
            sortOrder = line.sortOrder,
            now = now,
        )
    }

    private fun insertAdditionalItemLine(
        connection: Connection,
        companyId: UUID,
        invoiceLocationId: UUID,
        item: PlannedInvoiceAdditionalItem,
        sortOrder: Int,
        now: OffsetDateTime,
    ) {
        insertLine(
            connection = connection,
            id = item.id,
            companyId = companyId,
            invoiceLocationId = invoiceLocationId,
            invoiceShiftId = null,
            type = InvoiceLineType.ADDITIONAL_ITEM,
            description = item.description,
            quantity = item.quantity,
            unitPrice = item.unitPrice,
            amount = item.amount,
            sourceType =
                InvoiceLineSourceType
                    .CONTRACT_ADDITIONAL_ITEM,
            sourceId =
                item.contractAdditionalItemId,
            sortOrder = sortOrder,
            now = now,
        )
    }

    private fun insertLine(
        connection: Connection,
        id: UUID,
        companyId: UUID,
        invoiceLocationId: UUID,
        invoiceShiftId: UUID?,
        type: InvoiceLineType,
        description: String,
        quantity: java.math.BigDecimal,
        unitPrice: java.math.BigDecimal,
        amount: java.math.BigDecimal,
        sourceType: InvoiceLineSourceType?,
        sourceId: UUID?,
        sortOrder: Int,
        now: OffsetDateTime,
    ) {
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
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, ?, ?, ?, ?, ?
            )
            """.trimIndent()
        ).use { statement ->
            var index = 1

            statement.setObject(index++, id)
            statement.setObject(index++, companyId)
            statement.setObject(
                index++,
                invoiceLocationId,
            )
            statement.setObject(
                index++,
                invoiceShiftId,
            )

            statement.setString(
                index++,
                type.name,
            )

            statement.setString(
                index++,
                description,
            )

            statement.setBigDecimal(
                index++,
                quantity,
            )

            statement.setBigDecimal(
                index++,
                unitPrice,
            )

            statement.setBigDecimal(
                index++,
                amount,
            )

            statement.setString(
                index++,
                sourceType?.name,
            )

            statement.setObject(
                index++,
                sourceId,
            )

            statement.setInt(
                index++,
                sortOrder,
            )

            statement.setObject(
                index++,
                now,
            )

            statement.setObject(
                index++,
                now,
            )

            statement.executeUpdate()
        }
    }

    /**
     * FOR UPDATE protects the same source periods from a concurrent generator.
     */
    private fun lockAndValidatePeriods(
        connection: Connection,
        periodIds: List<UUID>,
    ) {
        if (periodIds.isEmpty()) {
            return
        }

        val placeholders =
            List(periodIds.size) { "?" }
                .joinToString(",")

        val sql =
            """
            SELECT id, is_processed
            FROM shift_hours_calculation_period
            WHERE id IN ($placeholders)
            FOR UPDATE
            """.trimIndent()

        val found =
            connection.prepareStatement(sql).use { statement ->
                periodIds.forEachIndexed { index, id ->
                    statement.setObject(
                        index + 1,
                        id,
                    )
                }

                statement.executeQuery().use { result ->
                    buildMap {
                        while (result.next()) {
                            put(
                                result.getObject(
                                    "id",
                                    UUID::class.java,
                                ),
                                result.getBoolean(
                                    "is_processed"
                                ),
                            )
                        }
                    }
                }
            }

        check(found.size == periodIds.size) {
            "One or more Shift Hours periods no longer exist."
        }

        val alreadyProcessed =
            found
                .filterValues { it }
                .keys

        check(alreadyProcessed.isEmpty()) {
            "One or more Shift Hours periods were already processed by another billing operation: $alreadyProcessed"
        }
    }

    private fun markPeriodsProcessed(
        connection: Connection,
        periodIds: List<UUID>,
    ) {
        if (periodIds.isEmpty()) {
            return
        }

        val placeholders =
            List(periodIds.size) { "?" }
                .joinToString(",")

        val sql =
            """
            UPDATE shift_hours_calculation_period
            SET
                is_processed = TRUE,
                updated_at = NOW()
            WHERE id IN ($placeholders)
              AND is_processed = FALSE
            """.trimIndent()

        val updated =
            connection.prepareStatement(sql).use { statement ->
                periodIds.forEachIndexed { index, id ->
                    statement.setObject(
                        index + 1,
                        id,
                    )
                }

                statement.executeUpdate()
            }

        check(updated == periodIds.size) {
            "Expected to process ${periodIds.size} Shift Hours periods, but updated $updated."
        }
    }

    private fun currentConnection(): Connection =
        TransactionManager.current()
            .connection
            .connection as Connection
}
