package com.modules.billing.invoice

import net.sf.jasperreports.engine.JRException
import net.sf.jasperreports.engine.JasperCompileManager
import net.sf.jasperreports.engine.JasperExportManager
import net.sf.jasperreports.engine.JasperFillManager
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource
import java.math.BigDecimal
import java.util.UUID

/**
 * JasperReports renderer for the immutable invoice snapshot.
 *
 * Nothing in this service reloads Shifts, Locations or Contracts. Rendering is
 * based only on InvoiceDetailResponse, which itself comes from invoice snapshot
 * tables.
 */
class InvoicePdfService(
    private val invoiceService: InvoiceService,
) {

    suspend fun render(
        companyId: UUID,
        invoiceId: UUID,
    ): InvoicePdfDocument {
        val invoice =
            invoiceService.findDetail(
                companyId = companyId,
                invoiceId = invoiceId,
            )

        val rows =
            invoice.locations.flatMap { location ->
                val labor =
                    location.shifts.flatMap { shift ->
                        shift.lines.map { line ->
                            InvoicePdfRow(
                                locationLabel =
                                    listOfNotNull(
                                        location.locationName,
                                        location.siteName,
                                    )
                                        .joinToString(" / "),
                                purchaseOrderNumber =
                                    location.purchaseOrderNumber ?: "",
                                description =
                                    "${shift.shiftDate} • ${shift.employeeName ?: "Unassigned"} • ${line.description}",
                                quantity =
                                    line.quantity.toBigDecimal(),
                                unitPrice =
                                    line.unitPrice.toBigDecimal(),
                                amount =
                                    line.amount.toBigDecimal(),
                            )
                        }
                    }

                val additional =
                    location.additionalItems.map { line ->
                        InvoicePdfRow(
                            locationLabel =
                                listOfNotNull(
                                    location.locationName,
                                    location.siteName,
                                )
                                    .joinToString(" / "),
                            purchaseOrderNumber =
                                location.purchaseOrderNumber ?: "",
                            description =
                                line.description,
                            quantity =
                                line.quantity.toBigDecimal(),
                            unitPrice =
                                line.unitPrice.toBigDecimal(),
                            amount =
                                line.amount.toBigDecimal(),
                        )
                    }

                val manual =
                    location.manualItems.map { line ->
                        InvoicePdfRow(
                            locationLabel =
                                listOfNotNull(
                                    location.locationName,
                                    location.siteName,
                                )
                                    .joinToString(" / "),
                            purchaseOrderNumber =
                                location.purchaseOrderNumber ?: "",
                            description =
                                line.description,
                            quantity =
                                line.quantity.toBigDecimal(),
                            unitPrice =
                                line.unitPrice.toBigDecimal(),
                            amount =
                                line.amount.toBigDecimal(),
                        )
                    }

                labor + additional + manual
            }

        val resource =
            checkNotNull(
                javaClass.getResourceAsStream(
                    "/reports/billing/invoice.jrxml"
                )
            ) {
                "Invoice Jasper report resource was not found."
            }

        val report =
            try {
                resource.use {
                    JasperCompileManager
                        .compileReport(it)
                }
            } catch (error: JRException) {
                throw IllegalStateException(
                    "Invoice Jasper report could not be compiled.",
                    error,
                )
            }

        val params =
            mapOf<String, Any?>(
                "COMPANY_NAME" to invoice.companyName,
                "INVOICE_NUMBER" to (invoice.invoiceNumber ?: "DRAFT"),
                "INVOICE_STATUS" to invoice.status,
                "BILL_TO_NAME" to invoice.billingName,
                "BILL_TO_ADDRESS" to billingAddress(invoice),
                "PERIOD" to "${invoice.periodFrom} – ${invoice.periodTo}",
                "INVOICE_DATE" to invoice.invoiceDate,
                "DUE_DATE" to (invoice.dueDate ?: "—"),
                "SUBTOTAL" to invoice.subtotal.toBigDecimal(),
                "SALES_TAX_TOTAL" to invoice.salesTaxTotal.toBigDecimal(),
                "TOTAL" to invoice.total.toBigDecimal(),
                "NOTES" to (invoice.notes ?: ""),
            )

        val print =
            JasperFillManager.fillReport(
                report,
                params,
                JRBeanCollectionDataSource(rows),
            )

        val bytes =
            JasperExportManager
                .exportReportToPdf(print)

        val safeNumber =
            (invoice.invoiceNumber ?: "draft-${invoice.id}")
                .replace(
                    Regex("[^A-Za-z0-9_-]"),
                    "-",
                )

        return InvoicePdfDocument(
            fileName = "$safeNumber.pdf",
            bytes = bytes,
        )
    }

    private fun billingAddress(
        invoice: InvoiceDetailResponse,
    ): String =
        listOfNotNull(
            invoice.billingAddressLine1,
            invoice.billingAddressLine2,
            listOfNotNull(
                invoice.billingCity,
                invoice.billingState,
                invoice.billingPostalCode,
            )
                .takeIf { it.isNotEmpty() }
                ?.joinToString(", "),
            invoice.billingCountry,
        )
            .filter { it.isNotBlank() }
            .joinToString("\n")
}

data class InvoicePdfDocument(
    val fileName: String,
    val bytes: ByteArray,
)

data class InvoicePdfRow(
    val locationLabel: String,
    val purchaseOrderNumber: String,
    val description: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    val amount: BigDecimal,
)
