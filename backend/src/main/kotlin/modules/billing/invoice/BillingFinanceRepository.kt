package com.modules.billing.invoice

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

class BillingFinanceRepository {

    suspend fun listPayments(companyId: UUID, invoiceId: UUID): List<InvoicePaymentResponse> = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            SELECT id, payment_date, amount, method, reference, notes, created_at
            FROM invoice_payments
            WHERE company_id = ? AND invoice_id = ?
            ORDER BY payment_date DESC, created_at DESC
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) add(result.toPayment())
                }
            }
        }
    }

    suspend fun paymentSummary(companyId: UUID, invoiceId: UUID): InvoicePaymentSummaryResponse? = dbQuery {
        summary(currentConnection(), companyId, invoiceId)
    }

    suspend fun createPayment(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
        paymentDate: LocalDate,
        amount: BigDecimal,
        method: String,
        reference: String?,
        notes: String?,
    ): InvoicePaymentResponse? = dbQuery {
        val connection = currentConnection()
        val status = lockInvoice(connection, companyId, invoiceId) ?: return@dbQuery null
        if (status != InvoiceStatus.FINALIZED.name) return@dbQuery null

        val current = summary(connection, companyId, invoiceId) ?: return@dbQuery null
        val balance = current.balanceDue.toBigDecimal()
        if (amount > balance) {
            throw IllegalArgumentException("Payment amount cannot exceed the invoice balance due.")
        }

        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO invoice_payments (
                id, company_id, invoice_id, payment_date, amount, method,
                reference, notes, created_by_employee_id, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            """.trimIndent()
        ).use { statement ->
            var i = 1
            statement.setObject(i++, id)
            statement.setObject(i++, companyId)
            statement.setObject(i++, invoiceId)
            statement.setObject(i++, paymentDate)
            statement.setBigDecimal(i++, amount.money())
            statement.setString(i++, method)
            statement.setString(i++, reference.clean())
            statement.setString(i++, notes.clean())
            statement.setObject(i++, employeeId)
            statement.executeUpdate()
        }

        listPaymentsInTransaction(connection, companyId, invoiceId)
            .first { it.id == id.toString() }
    }

    suspend fun deletePayment(companyId: UUID, paymentId: UUID): Boolean = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            DELETE FROM invoice_payments p
            USING invoices i
            WHERE p.id = ?
              AND p.company_id = ?
              AND i.id = p.invoice_id
              AND i.company_id = p.company_id
              AND i.status = 'FINALIZED'
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, paymentId)
            statement.setObject(2, companyId)
            statement.executeUpdate() == 1
        }
    }

    suspend fun accountsReceivable(companyId: UUID, filter: AccountsReceivableFilter = AccountsReceivableFilter()): AccountsReceivableResponse = dbQuery {
        val connection = currentConnection()
        val today = LocalDate.now(ZoneOffset.UTC)
        val items = mutableListOf<AccountsReceivableInvoiceResponse>()

        val sql = buildString {
            append(
                """
                SELECT
                    i.id,
                    i.invoice_number,
                    i.client_id,
                    c.name AS client_name,
                    i.invoice_date,
                    i.due_date,
                    i.total,
                    COALESCE(cm.credited_total, 0) AS credited_total,
                    COALESCE(p.paid_total, 0) AS paid_total
                FROM invoices i
                JOIN clients c ON c.id = i.client_id
                LEFT JOIN (
                    SELECT invoice_id, SUM(total) AS credited_total
                    FROM credit_memos
                    WHERE status = 'FINALIZED'
                    GROUP BY invoice_id
                ) cm ON cm.invoice_id = i.id
                LEFT JOIN (
                    SELECT invoice_id, SUM(amount) AS paid_total
                    FROM invoice_payments
                    GROUP BY invoice_id
                ) p ON p.invoice_id = i.id
                WHERE i.company_id = ?
                  AND i.status = 'FINALIZED'
                """.trimIndent()
            )
            if (filter.clientId != null) append("\n AND i.client_id = ?")
            if (filter.periodFrom != null) append("\n AND i.invoice_date >= ?")
            if (filter.periodTo != null) append("\n AND i.invoice_date <= ?")
            if (!filter.search.isNullOrBlank()) {
                append("\n AND (LOWER(COALESCE(i.invoice_number, '')) LIKE ? OR LOWER(c.name) LIKE ?)")
            }
            append("\n ORDER BY COALESCE(i.due_date, i.invoice_date), i.invoice_number")
        }

        connection.prepareStatement(sql).use { statement ->
            var parameter = 1
            statement.setObject(parameter++, companyId)
            filter.clientId?.let { statement.setObject(parameter++, it) }
            filter.periodFrom?.let { statement.setObject(parameter++, it) }
            filter.periodTo?.let { statement.setObject(parameter++, it) }
            filter.search?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let {
                val pattern = "%$it%"
                statement.setString(parameter++, pattern)
                statement.setString(parameter++, pattern)
            }
            statement.executeQuery().use { result ->
                while (result.next()) {
                    val total = result.getBigDecimal("total").money()
                    val credits = result.getBigDecimal("credited_total").money()
                    val paid = result.getBigDecimal("paid_total").money()
                    val balance = total.subtract(credits).subtract(paid).max(BigDecimal.ZERO).money()
                    if (balance == BigDecimal.ZERO.setScale(2)) continue

                    val dueDate = result.getObject("due_date", LocalDate::class.java)
                    val agingDate = dueDate ?: result.getObject("invoice_date", LocalDate::class.java)
                    val overdueDays = if (agingDate.isBefore(today)) {
                        ChronoUnit.DAYS.between(agingDate, today).toInt()
                    } else 0
                    val bucket = when {
                        overdueDays == 0 -> "CURRENT"
                        overdueDays <= 30 -> "1_30"
                        overdueDays <= 60 -> "31_60"
                        overdueDays <= 90 -> "61_90"
                        else -> "90_PLUS"
                    }

                    if (filter.agingBucket != null && filter.agingBucket != bucket) continue

                    items += AccountsReceivableInvoiceResponse(
                        invoiceId = result.getObject("id", UUID::class.java).toString(),
                        invoiceNumber = result.getString("invoice_number") ?: "—",
                        clientId = result.getObject("client_id", UUID::class.java).toString(),
                        clientName = result.getString("client_name"),
                        invoiceDate = result.getObject("invoice_date", LocalDate::class.java).toString(),
                        dueDate = dueDate?.toString(),
                        originalTotal = total.text(),
                        creditedTotal = credits.text(),
                        paidTotal = paid.text(),
                        balanceDue = balance.text(),
                        daysOverdue = overdueDays,
                        agingBucket = bucket,
                    )
                }
            }
        }

        fun sum(bucket: String) = items.filter { it.agingBucket == bucket }.sumOf { it.balanceDue.toBigDecimal() }.money()
        val current = sum("CURRENT")
        val d1 = sum("1_30")
        val d31 = sum("31_60")
        val d61 = sum("61_90")
        val d90 = sum("90_PLUS")
        val outstanding = items.sumOf { it.balanceDue.toBigDecimal() }.money()
        val overdue = outstanding.subtract(current).money()

        AccountsReceivableResponse(
            current = current.text(),
            days1To30 = d1.text(),
            days31To60 = d31.text(),
            days61To90 = d61.text(),
            days90Plus = d90.text(),
            outstandingTotal = outstanding.text(),
            overdueTotal = overdue.text(),
            outstandingInvoiceCount = items.size,
            invoices = items,
        )
    }

    suspend fun listCreditMemos(companyId: UUID, invoiceId: UUID): List<CreditMemoResponse> = dbQuery {
        listCreditMemosInTransaction(currentConnection(), companyId, invoiceId)
    }

    suspend fun createCreditMemo(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
        creditDate: LocalDate,
        reason: String,
        description: String,
        quantity: BigDecimal,
        unitPrice: BigDecimal,
        salesTaxRate: BigDecimal,
    ): CreditMemoResponse? = dbQuery {
        val connection = currentConnection()
        val status = lockInvoice(connection, companyId, invoiceId) ?: return@dbQuery null
        if (status != InvoiceStatus.FINALIZED.name) return@dbQuery null

        val id = UUID.randomUUID()
        val lineId = UUID.randomUUID()
        val subtotal = quantity.multiply(unitPrice).money()
        val tax = subtotal.multiply(salesTaxRate).divide(BigDecimal("100")).money()
        val total = subtotal.add(tax).money()
        val current = summary(connection, companyId, invoiceId) ?: return@dbQuery null
        if (total > current.balanceDue.toBigDecimal()) {
            throw IllegalArgumentException("Credit memo cannot exceed the current invoice balance due.")
        }

        connection.prepareStatement(
            """
            INSERT INTO credit_memos (
                id, company_id, invoice_id, status, credit_date, reason,
                subtotal, sales_tax_total, total, created_by_employee_id,
                created_at, updated_at
            ) VALUES (?, ?, ?, 'DRAFT', ?, ?, ?, ?, ?, ?, NOW(), NOW())
            """.trimIndent()
        ).use { statement ->
            var i = 1
            statement.setObject(i++, id)
            statement.setObject(i++, companyId)
            statement.setObject(i++, invoiceId)
            statement.setObject(i++, creditDate)
            statement.setString(i++, reason)
            statement.setBigDecimal(i++, subtotal)
            statement.setBigDecimal(i++, tax)
            statement.setBigDecimal(i++, total)
            statement.setObject(i++, employeeId)
            statement.executeUpdate()
        }

        insertCreditLine(connection, lineId, id, description, quantity, unitPrice, subtotal, salesTaxRate, tax, total)
        listCreditMemosInTransaction(connection, companyId, invoiceId).first { it.id == id.toString() }
    }

    suspend fun updateCreditMemo(
        companyId: UUID,
        creditMemoId: UUID,
        creditDate: LocalDate,
        reason: String,
        description: String,
        quantity: BigDecimal,
        unitPrice: BigDecimal,
        salesTaxRate: BigDecimal,
    ): CreditMemoResponse? = dbQuery {
        val connection = currentConnection()
        val invoiceId = lockDraftCreditMemo(connection, companyId, creditMemoId) ?: return@dbQuery null
        val subtotal = quantity.multiply(unitPrice).money()
        val tax = subtotal.multiply(salesTaxRate).divide(BigDecimal("100")).money()
        val total = subtotal.add(tax).money()
        val current = summary(connection, companyId, invoiceId) ?: return@dbQuery null
        val otherCredits = current.creditedTotal.toBigDecimal()
        val paid = current.paidTotal.toBigDecimal()
        val invoiceTotal = current.invoiceTotal.toBigDecimal()
        val maxCredit = invoiceTotal.subtract(otherCredits).subtract(paid).max(BigDecimal.ZERO)
        if (total > maxCredit) throw IllegalArgumentException("Credit memo cannot exceed the current invoice balance due.")

        connection.prepareStatement(
            """
            UPDATE credit_memos
            SET credit_date = ?, reason = ?, subtotal = ?, sales_tax_total = ?, total = ?, updated_at = NOW()
            WHERE id = ? AND company_id = ? AND status = 'DRAFT'
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, creditDate)
            statement.setString(2, reason)
            statement.setBigDecimal(3, subtotal)
            statement.setBigDecimal(4, tax)
            statement.setBigDecimal(5, total)
            statement.setObject(6, creditMemoId)
            statement.setObject(7, companyId)
            statement.executeUpdate()
        }
        connection.prepareStatement(
            """
            UPDATE credit_memo_lines
            SET description = ?, quantity = ?, unit_price = ?, amount = ?, sales_tax_rate = ?, sales_tax_amount = ?, total = ?, updated_at = NOW()
            WHERE credit_memo_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, description)
            statement.setBigDecimal(2, quantity)
            statement.setBigDecimal(3, unitPrice)
            statement.setBigDecimal(4, subtotal)
            statement.setBigDecimal(5, salesTaxRate)
            statement.setBigDecimal(6, tax)
            statement.setBigDecimal(7, total)
            statement.setObject(8, creditMemoId)
            statement.executeUpdate()
        }
        listCreditMemosInTransaction(connection, companyId, invoiceId).first { it.id == creditMemoId.toString() }
    }

    suspend fun finalizeCreditMemo(companyId: UUID, creditMemoId: UUID, employeeId: UUID): CreditMemoResponse? = dbQuery {
        val connection = currentConnection()
        val invoiceId = lockDraftCreditMemo(connection, companyId, creditMemoId) ?: return@dbQuery null
        if (lockInvoice(connection, companyId, invoiceId) != InvoiceStatus.FINALIZED.name) {
            return@dbQuery null
        }
        val currentMemo = listCreditMemosInTransaction(connection, companyId, invoiceId).firstOrNull { it.id == creditMemoId.toString() } ?: return@dbQuery null
        val summary = summary(connection, companyId, invoiceId) ?: return@dbQuery null
        if (currentMemo.total.toBigDecimal() > summary.balanceDue.toBigDecimal()) {
            throw IllegalArgumentException("Credit memo cannot exceed the current invoice balance due.")
        }

        val year = LocalDate.parse(currentMemo.creditDate).year
        connection.prepareStatement(
            """
            INSERT INTO credit_memo_number_sequences (company_id, credit_year, next_number)
            VALUES (?, ?, 1)
            ON CONFLICT (company_id, credit_year) DO NOTHING
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setInt(2, year)
            statement.executeUpdate()
        }
        val number = connection.prepareStatement(
            """
            UPDATE credit_memo_number_sequences
            SET next_number = next_number + 1
            WHERE company_id = ? AND credit_year = ?
            RETURNING next_number - 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setInt(2, year)
            statement.executeQuery().use { result -> result.next(); result.getLong(1) }
        }
        val creditNumber = "CM-$year-${number.toString().padStart(6, '0')}"

        connection.prepareStatement(
            """
            UPDATE credit_memos
            SET status = 'FINALIZED', credit_number = ?, finalized_by_employee_id = ?, finalized_at = NOW(), updated_at = NOW()
            WHERE id = ? AND company_id = ? AND status = 'DRAFT'
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, creditNumber)
            statement.setObject(2, employeeId)
            statement.setObject(3, creditMemoId)
            statement.setObject(4, companyId)
            statement.executeUpdate()
        }
        listCreditMemosInTransaction(connection, companyId, invoiceId).first { it.id == creditMemoId.toString() }
    }

    suspend fun voidCreditMemo(companyId: UUID, creditMemoId: UUID): CreditMemoResponse? = dbQuery {
        val connection = currentConnection()
        val invoiceId = connection.prepareStatement(
            """
            UPDATE credit_memos
            SET status = 'VOID', voided_at = NOW(), updated_at = NOW()
            WHERE id = ? AND company_id = ? AND status IN ('DRAFT','FINALIZED')
            RETURNING invoice_id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, creditMemoId)
            statement.setObject(2, companyId)
            statement.executeQuery().use { result ->
                if (result.next()) result.getObject(1, UUID::class.java) else null
            }
        } ?: return@dbQuery null
        listCreditMemosInTransaction(connection, companyId, invoiceId).first { it.id == creditMemoId.toString() }
    }

    suspend fun deleteCreditMemo(companyId: UUID, creditMemoId: UUID): Boolean = dbQuery {
        currentConnection().prepareStatement(
            """
            DELETE FROM credit_memos
            WHERE id = ? AND company_id = ? AND status IN ('DRAFT','VOID')
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, creditMemoId)
            statement.setObject(2, companyId)
            statement.executeUpdate() == 1
        }
    }

    suspend fun findRunDetail(
        companyId: UUID,
        runId: UUID,
        invoices: List<InvoiceListItemResponse>,
    ): InvoiceRunDetailResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            SELECT ir.*, CONCAT_WS(' ', e.first_name, e.last_name) AS created_by_name
            FROM invoice_runs ir
            LEFT JOIN employees e ON e.id = ir.created_by_employee_id
            WHERE ir.company_id = ? AND ir.id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, runId)
            statement.executeQuery().use { result ->
                if (!result.next()) return@dbQuery null
                InvoiceRunDetailResponse(
                    id = result.getObject("id", UUID::class.java).toString(),
                    periodFrom = result.getObject("period_from", LocalDate::class.java).toString(),
                    periodTo = result.getObject("period_to", LocalDate::class.java).toString(),
                    status = result.getString("status"),
                    generatedInvoiceCount = result.getInt("generated_invoice_count"),
                    subtotal = result.getBigDecimal("subtotal").money().text(),
                    salesTaxTotal = result.getBigDecimal("sales_tax_total").money().text(),
                    total = result.getBigDecimal("total").money().text(),
                    createdByName = result.getString("created_by_name")?.takeIf { it.isNotBlank() },
                    failureMessage = result.getString("failure_message")?.takeIf { it.isNotBlank() },
                    createdAt = result.getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
                    invoices = invoices,
                )
            }
        }
    }


    suspend fun findPaymentDocumentSource(
        companyId: UUID,
        paymentId: UUID,
    ): InvoicePaymentDocumentSource? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            SELECT invoice_id, id, payment_date, amount, method, reference, notes, created_at
            FROM invoice_payments
            WHERE company_id = ? AND id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, paymentId)
            statement.executeQuery().use { result ->
                if (!result.next()) null
                else InvoicePaymentDocumentSource(
                    invoiceId = result.getObject("invoice_id", UUID::class.java),
                    payment = result.toPayment(),
                )
            }
        }
    }

    suspend fun findCreditMemo(
        companyId: UUID,
        creditMemoId: UUID,
    ): CreditMemoResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            "SELECT invoice_id FROM credit_memos WHERE company_id = ? AND id = ?"
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, creditMemoId)
            statement.executeQuery().use { result ->
                if (!result.next()) null
                else {
                    val invoiceId = result.getObject("invoice_id", UUID::class.java)
                    listCreditMemosInTransaction(connection, companyId, invoiceId)
                        .firstOrNull { it.id == creditMemoId.toString() }
                }
            }
        }
    }

    private fun summary(connection: Connection, companyId: UUID, invoiceId: UUID): InvoicePaymentSummaryResponse? =
        connection.prepareStatement(
            """
            SELECT
                i.total AS invoice_total,
                COALESCE((SELECT SUM(cm.total) FROM credit_memos cm WHERE cm.invoice_id = i.id AND cm.status = 'FINALIZED'), 0) AS credited_total,
                COALESCE((SELECT SUM(p.amount) FROM invoice_payments p WHERE p.invoice_id = i.id), 0) AS paid_total
            FROM invoices i
            WHERE i.company_id = ? AND i.id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)
            statement.executeQuery().use { result ->
                if (!result.next()) return@use null
                val invoiceTotal = result.getBigDecimal("invoice_total").money()
                val credits = result.getBigDecimal("credited_total").money()
                val paid = result.getBigDecimal("paid_total").money()
                val balance = invoiceTotal.subtract(credits).subtract(paid).max(BigDecimal.ZERO).money()
                val status = when {
                    balance == BigDecimal.ZERO.setScale(2) -> "PAID"
                    paid > BigDecimal.ZERO || credits > BigDecimal.ZERO -> "PARTIALLY_PAID"
                    else -> "UNPAID"
                }
                InvoicePaymentSummaryResponse(status, invoiceTotal.text(), credits.text(), paid.text(), balance.text())
            }
        }

    private fun lockInvoice(connection: Connection, companyId: UUID, invoiceId: UUID): String? =
        connection.prepareStatement(
            "SELECT status FROM invoices WHERE company_id = ? AND id = ? FOR UPDATE"
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)
            statement.executeQuery().use { result -> if (result.next()) result.getString(1) else null }
        }

    private fun lockDraftCreditMemo(connection: Connection, companyId: UUID, creditMemoId: UUID): UUID? =
        connection.prepareStatement(
            "SELECT invoice_id FROM credit_memos WHERE company_id = ? AND id = ? AND status = 'DRAFT' FOR UPDATE"
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, creditMemoId)
            statement.executeQuery().use { result -> if (result.next()) result.getObject(1, UUID::class.java) else null }
        }

    private fun listPaymentsInTransaction(connection: Connection, companyId: UUID, invoiceId: UUID): List<InvoicePaymentResponse> =
        connection.prepareStatement(
            "SELECT id, payment_date, amount, method, reference, notes, created_at FROM invoice_payments WHERE company_id = ? AND invoice_id = ? ORDER BY payment_date DESC, created_at DESC"
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toPayment()) } }
        }

    private fun listCreditMemosInTransaction(connection: Connection, companyId: UUID, invoiceId: UUID): List<CreditMemoResponse> =
        connection.prepareStatement(
            """
            SELECT cm.*, l.description, l.quantity, l.unit_price, l.sales_tax_rate
            FROM credit_memos cm
            JOIN credit_memo_lines l ON l.credit_memo_id = cm.id
            WHERE cm.company_id = ? AND cm.invoice_id = ?
            ORDER BY cm.created_at DESC
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            CreditMemoResponse(
                                id = result.getObject("id", UUID::class.java).toString(),
                                invoiceId = result.getObject("invoice_id", UUID::class.java).toString(),
                                creditNumber = result.getString("credit_number"),
                                status = result.getString("status"),
                                creditDate = result.getObject("credit_date", LocalDate::class.java).toString(),
                                reason = result.getString("reason"),
                                description = result.getString("description"),
                                quantity = result.getBigDecimal("quantity").stripTrailingZeros().toPlainString(),
                                unitPrice = result.getBigDecimal("unit_price").stripTrailingZeros().toPlainString(),
                                salesTaxRate = result.getBigDecimal("sales_tax_rate").stripTrailingZeros().toPlainString(),
                                subtotal = result.getBigDecimal("subtotal").money().text(),
                                salesTaxTotal = result.getBigDecimal("sales_tax_total").money().text(),
                                total = result.getBigDecimal("total").money().text(),
                                finalizedAt = result.getObject("finalized_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
                                voidedAt = result.getObject("voided_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
                                createdAt = result.getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
                            )
                        )
                    }
                }
            }
        }

    private fun insertCreditLine(
        connection: Connection,
        id: UUID,
        creditMemoId: UUID,
        description: String,
        quantity: BigDecimal,
        unitPrice: BigDecimal,
        subtotal: BigDecimal,
        salesTaxRate: BigDecimal,
        tax: BigDecimal,
        total: BigDecimal,
    ) {
        connection.prepareStatement(
            """
            INSERT INTO credit_memo_lines (
                id, credit_memo_id, description, quantity, unit_price, amount,
                sales_tax_rate, sales_tax_amount, total, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, creditMemoId)
            statement.setString(3, description)
            statement.setBigDecimal(4, quantity)
            statement.setBigDecimal(5, unitPrice)
            statement.setBigDecimal(6, subtotal)
            statement.setBigDecimal(7, salesTaxRate)
            statement.setBigDecimal(8, tax)
            statement.setBigDecimal(9, total)
            statement.executeUpdate()
        }
    }

    suspend fun listCollectionActivities(companyId: UUID, invoiceId: UUID): List<ArCollectionActivityResponse> = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            SELECT a.id, a.invoice_id, a.activity_type, a.note,
                   a.promised_payment_date, a.next_follow_up_date, a.created_at,
                   CONCAT_WS(' ', e.first_name, e.last_name) AS created_by_name
            FROM ar_collection_activities a
            LEFT JOIN employees e ON e.id = a.created_by_employee_id
            JOIN invoices i ON i.id = a.invoice_id AND i.company_id = a.company_id
            WHERE a.company_id = ? AND a.invoice_id = ?
            ORDER BY a.created_at DESC
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, invoiceId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            ArCollectionActivityResponse(
                                id = result.getObject("id", UUID::class.java).toString(),
                                invoiceId = result.getObject("invoice_id", UUID::class.java).toString(),
                                activityType = result.getString("activity_type"),
                                note = result.getString("note"),
                                promisedPaymentDate = result.getObject("promised_payment_date", LocalDate::class.java)?.toString(),
                                nextFollowUpDate = result.getObject("next_follow_up_date", LocalDate::class.java)?.toString(),
                                createdByName = result.getString("created_by_name")?.trim()?.takeIf { it.isNotBlank() },
                                createdAt = result.getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun createCollectionActivity(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
        activityType: String,
        note: String,
        promisedPaymentDate: LocalDate?,
        nextFollowUpDate: LocalDate?,
    ): ArCollectionActivityResponse? = dbQuery {
        val connection = currentConnection()
        val invoiceExists = connection.prepareStatement(
            "SELECT 1 FROM invoices WHERE id = ? AND company_id = ? AND status = 'FINALIZED'"
        ).use { statement ->
            statement.setObject(1, invoiceId)
            statement.setObject(2, companyId)
            statement.executeQuery().use { it.next() }
        }
        if (!invoiceExists) return@dbQuery null

        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO ar_collection_activities (
                id, company_id, invoice_id, activity_type, note,
                promised_payment_date, next_follow_up_date,
                created_by_employee_id, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, invoiceId)
            statement.setString(4, activityType)
            statement.setString(5, note)
            statement.setObject(6, promisedPaymentDate)
            statement.setObject(7, nextFollowUpDate)
            statement.setObject(8, employeeId)
            statement.executeUpdate()
        }

        connection.prepareStatement(
            """
            SELECT a.id, a.invoice_id, a.activity_type, a.note,
                   a.promised_payment_date, a.next_follow_up_date, a.created_at,
                   CONCAT_WS(' ', e.first_name, e.last_name) AS created_by_name
            FROM ar_collection_activities a
            LEFT JOIN employees e ON e.id = a.created_by_employee_id
            WHERE a.id = ? AND a.company_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.executeQuery().use { result ->
                if (!result.next()) return@dbQuery null
                ArCollectionActivityResponse(
                    id = result.getObject("id", UUID::class.java).toString(),
                    invoiceId = result.getObject("invoice_id", UUID::class.java).toString(),
                    activityType = result.getString("activity_type"),
                    note = result.getString("note"),
                    promisedPaymentDate = result.getObject("promised_payment_date", LocalDate::class.java)?.toString(),
                    nextFollowUpDate = result.getObject("next_follow_up_date", LocalDate::class.java)?.toString(),
                    createdByName = result.getString("created_by_name")?.trim()?.takeIf { it.isNotBlank() },
                    createdAt = result.getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
                )
            }
        }
    }

    private fun ResultSet.toPayment() = InvoicePaymentResponse(
        id = getObject("id", UUID::class.java).toString(),
        paymentDate = getObject("payment_date", LocalDate::class.java).toString(),
        amount = getBigDecimal("amount").money().text(),
        method = getString("method"),
        reference = getString("reference"),
        notes = getString("notes"),
        createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
    )

    private fun currentConnection(): Connection =
        TransactionManager.current().connection.connection as Connection
}

private fun BigDecimal.text(): String = money().toPlainString()
private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotBlank() }


data class InvoicePaymentDocumentSource(
    val invoiceId: UUID,
    val payment: InvoicePaymentResponse,
)
