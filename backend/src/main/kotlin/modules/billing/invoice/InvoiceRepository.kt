package com.modules.billing.invoice

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.util.UUID

/**
 * Read repository for persisted invoices.
 *
 * Write operations used by generation/finalization will be added once the
 * generation transaction is implemented. Keeping reads here prevents
 * InvoiceGenerationRepository from becoming responsible for persisted Invoice
 * lifecycle behavior.
 */
class InvoiceRepository {

    suspend fun findByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): Invoice? = dbQuery {
        InvoicesTable
            .selectAll()
            .where {
                (InvoicesTable.id eq id) and
                        (InvoicesTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toModel()
    }

    suspend fun findByRun(
        companyId: UUID,
        invoiceRunId: UUID,
    ): List<Invoice> = dbQuery {
        InvoicesTable
            .selectAll()
            .where {
                (InvoicesTable.companyId eq companyId) and
                        (InvoicesTable.invoiceRunId eq invoiceRunId)
            }
            .orderBy(
                InvoicesTable.createdAt to SortOrder.ASC
            )
            .map {
                it.toModel()
            }
    }

    suspend fun findDraftsByRun(
        companyId: UUID,
        invoiceRunId: UUID,
    ): List<Invoice> = dbQuery {
        InvoicesTable
            .selectAll()
            .where {
                (InvoicesTable.companyId eq companyId) and
                        (InvoicesTable.invoiceRunId eq invoiceRunId) and
                        (InvoicesTable.status eq InvoiceStatus.DRAFT.name)
            }
            .orderBy(
                InvoicesTable.createdAt to SortOrder.ASC
            )
            .map {
                it.toModel()
            }
    }

    private fun ResultRow.toModel() =
        Invoice(
            id = this[InvoicesTable.id],
            companyId = this[InvoicesTable.companyId],
            invoiceRunId = this[InvoicesTable.invoiceRunId],
            clientId = this[InvoicesTable.clientId],
            contractId = this[InvoicesTable.contractId],
            contractVersionId = this[InvoicesTable.contractVersionId],
            invoiceNumber = this[InvoicesTable.invoiceNumber],
            periodFrom = this[InvoicesTable.periodFrom],
            periodTo = this[InvoicesTable.periodTo],
            invoiceDate = this[InvoicesTable.invoiceDate],
            dueDate = this[InvoicesTable.dueDate],
            status =
                InvoiceStatus.valueOf(
                    this[InvoicesTable.status]
                ),
            billingName = this[InvoicesTable.billingName],
            billingAddressLine1 =
                this[InvoicesTable.billingAddressLine1],
            billingAddressLine2 =
                this[InvoicesTable.billingAddressLine2],
            billingCity = this[InvoicesTable.billingCity],
            billingState = this[InvoicesTable.billingState],
            billingPostalCode =
                this[InvoicesTable.billingPostalCode],
            billingCountry = this[InvoicesTable.billingCountry],
            sellerName = this[InvoicesTable.sellerName],
            sellerAddressLine1 = this[InvoicesTable.sellerAddressLine1],
            sellerAddressLine2 = this[InvoicesTable.sellerAddressLine2],
            sellerCity = this[InvoicesTable.sellerCity],
            sellerState = this[InvoicesTable.sellerState],
            sellerPostalCode = this[InvoicesTable.sellerPostalCode],
            sellerCountry = this[InvoicesTable.sellerCountry],
            sellerPhone = this[InvoicesTable.sellerPhone],
            sellerBillingEmail = this[InvoicesTable.sellerBillingEmail],
            sellerLogoStorageKey = this[InvoicesTable.sellerLogoStorageKey],
            sellerLogoFileName = this[InvoicesTable.sellerLogoFileName],
            sellerLogoMimeType = this[InvoicesTable.sellerLogoMimeType],
            invoiceFooter = this[InvoicesTable.invoiceFooter],
            paymentInstructions = this[InvoicesTable.paymentInstructions],
            notes = this[InvoicesTable.notes],
            subtotal = this[InvoicesTable.subtotal],
            salesTaxTotal = this[InvoicesTable.salesTaxTotal],
            total = this[InvoicesTable.total],
            createdByEmployeeId =
                this[InvoicesTable.createdByEmployeeId],
            finalizedByEmployeeId =
                this[InvoicesTable.finalizedByEmployeeId],
            finalizedAt =
                this[InvoicesTable.finalizedAt]
                    ?.toInstant(),
            voidedAt =
                this[InvoicesTable.voidedAt]
                    ?.toInstant(),
            createdAt =
                this[InvoicesTable.createdAt]
                    .toInstant(),
            updatedAt =
                this[InvoicesTable.updatedAt]
                    .toInstant(),
        )
}
