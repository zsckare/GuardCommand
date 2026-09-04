package com.modules.billing.invoice

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Persistence repository for invoice-generation runs.
 *
 * A run is the audit/batch container for a set of Draft invoices generated
 * together.
 */
class InvoiceRunRepository {

    suspend fun create(
        companyId: UUID,
        periodFrom: LocalDate,
        periodTo: LocalDate,
        createdByEmployeeId: UUID,
    ): InvoiceRun = dbQuery {
        require(!periodTo.isBefore(periodFrom)) {
            "periodTo cannot be before periodFrom."
        }

        val id = UUID.randomUUID()
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        InvoiceRunsTable.insert {
            it[InvoiceRunsTable.id] = id
            it[InvoiceRunsTable.companyId] = companyId
            it[InvoiceRunsTable.periodFrom] = periodFrom
            it[InvoiceRunsTable.periodTo] = periodTo
            it[InvoiceRunsTable.status] = InvoiceRunStatus.GENERATING.name
            it[InvoiceRunsTable.generatedInvoiceCount] = 0
            it[InvoiceRunsTable.subtotal] = BigDecimal.ZERO
            it[InvoiceRunsTable.salesTaxTotal] = BigDecimal.ZERO
            it[InvoiceRunsTable.total] = BigDecimal.ZERO
            it[InvoiceRunsTable.createdByEmployeeId] = createdByEmployeeId
            it[InvoiceRunsTable.createdAt] = now
            it[InvoiceRunsTable.updatedAt] = now
        }

        InvoiceRun(
            id = id,
            companyId = companyId,
            periodFrom = periodFrom,
            periodTo = periodTo,
            status = InvoiceRunStatus.GENERATING,
            generatedInvoiceCount = 0,
            subtotal = BigDecimal.ZERO,
            salesTaxTotal = BigDecimal.ZERO,
            total = BigDecimal.ZERO,
            failureMessage = null,
            createdByEmployeeId = createdByEmployeeId,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun findByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): InvoiceRun? = dbQuery {
        InvoiceRunsTable
            .selectAll()
            .where {
                (InvoiceRunsTable.id eq id) and
                        (InvoiceRunsTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toModel()
    }

    suspend fun complete(
        id: UUID,
        companyId: UUID,
        generatedInvoiceCount: Int,
        subtotal: BigDecimal,
        salesTaxTotal: BigDecimal,
        total: BigDecimal,
    ): InvoiceRun? = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        InvoiceRunsTable.update(
            where = {
                (InvoiceRunsTable.id eq id) and
                        (InvoiceRunsTable.companyId eq companyId)
            }
        ) {
            it[status] = InvoiceRunStatus.COMPLETED.name
            it[InvoiceRunsTable.generatedInvoiceCount] = generatedInvoiceCount
            it[InvoiceRunsTable.subtotal] = subtotal
            it[InvoiceRunsTable.salesTaxTotal] = salesTaxTotal
            it[InvoiceRunsTable.total] = total
            it[updatedAt] = now
        }

        InvoiceRunsTable
            .selectAll()
            .where {
                (InvoiceRunsTable.id eq id) and
                        (InvoiceRunsTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toModel()
    }

    suspend fun fail(
        id: UUID,
        companyId: UUID,
        failureMessage: String? = null,
    ): InvoiceRun? = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        InvoiceRunsTable.update(
            where = {
                (InvoiceRunsTable.id eq id) and
                        (InvoiceRunsTable.companyId eq companyId)
            }
        ) {
            it[status] = InvoiceRunStatus.FAILED.name
            it[InvoiceRunsTable.failureMessage] = failureMessage?.take(1000)
            it[updatedAt] = now
        }

        InvoiceRunsTable
            .selectAll()
            .where {
                (InvoiceRunsTable.id eq id) and
                        (InvoiceRunsTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toModel()
    }

    private fun ResultRow.toModel() =
        InvoiceRun(
            id = this[InvoiceRunsTable.id],
            companyId = this[InvoiceRunsTable.companyId],
            periodFrom = this[InvoiceRunsTable.periodFrom],
            periodTo = this[InvoiceRunsTable.periodTo],
            status =
                InvoiceRunStatus.valueOf(
                    this[InvoiceRunsTable.status]
                ),
            generatedInvoiceCount =
                this[InvoiceRunsTable.generatedInvoiceCount],
            subtotal = this[InvoiceRunsTable.subtotal],
            salesTaxTotal = this[InvoiceRunsTable.salesTaxTotal],
            total = this[InvoiceRunsTable.total],
            failureMessage = this[InvoiceRunsTable.failureMessage],
            createdByEmployeeId =
                this[InvoiceRunsTable.createdByEmployeeId],
            createdAt =
                this[InvoiceRunsTable.createdAt]
                    .toInstant(),
            updatedAt =
                this[InvoiceRunsTable.updatedAt]
                    .toInstant(),
        )
}
