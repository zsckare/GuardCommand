package com.modules.billing.invoice

import com.modules.billing.settings.CompanyBillingLogoFileStorage
import net.sf.jasperreports.engine.JRException
import net.sf.jasperreports.engine.JasperCompileManager
import net.sf.jasperreports.engine.JasperExportManager
import net.sf.jasperreports.engine.JasperFillManager
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource
import java.io.ByteArrayInputStream
import java.math.BigDecimal
import javax.imageio.ImageIO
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
    private val logoFileStorage: CompanyBillingLogoFileStorage,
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
                                locationAddress = locationAddress(location),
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
                            locationAddress = locationAddress(location),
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
                            locationAddress = locationAddress(location),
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

        val logoImage = loadLogoImage(invoice)

        val params =
            mapOf<String, Any?>(
                "COMPANY_NAME" to (invoice.sellerName ?: invoice.companyName),
                "COMPANY_LOGO" to logoImage,
                "SELLER_ADDRESS" to sellerAddress(invoice),
                "SELLER_CONTACT" to sellerContact(invoice),
                "CONTRACT" to "${invoice.contractNumber} • v${invoice.contractVersion}",
                "PAYMENT_INSTRUCTIONS" to (invoice.paymentInstructions ?: ""),
                "INVOICE_FOOTER" to (invoice.invoiceFooter ?: ""),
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
                "NOTES" to listOfNotNull(
                    invoice.notes?.takeIf { it.isNotBlank() },
                    invoice.paymentInstructions
                        ?.takeIf { it.isNotBlank() }
                        ?.let { "Payment instructions: $it" },
                ).joinToString("\n\n"),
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

    private fun locationAddress(
        location: InvoiceLocationDetailResponse,
    ): String =
        listOfNotNull(
            location.addressLine1,
            location.addressLine2,
            listOfNotNull(
                location.city,
                location.state,
                location.postalCode,
            )
                .takeIf { it.isNotEmpty() }
                ?.joinToString(", "),
            location.country,
        )
            .filter { it.isNotBlank() }
            .joinToString(" • ")

    /**
     * Returns the immutable logo snapshot stored on this invoice.
     * Used both by Jasper and by the authenticated Invoice Detail preview.
     */
    suspend fun readLogo(
        companyId: UUID,
        invoiceId: UUID,
    ): InvoiceLogoDocument? {
        val invoice = invoiceService.findDetail(companyId, invoiceId)
        val storageKey = invoice.sellerLogoStorageKey ?: return null
        val bytes = logoFileStorage.read(storageKey)

        return InvoiceLogoDocument(
            bytes = bytes,
            fileName = invoice.sellerLogoFileName ?: "invoice-logo",
            mimeType = invoice.sellerLogoMimeType ?: "application/octet-stream",
        )
    }

    private fun loadLogoImage(invoice: InvoiceDetailResponse): java.awt.Image? {
        val storageKey = invoice.sellerLogoStorageKey ?: return null
        val bytes = logoFileStorage.read(storageKey)

        return ImageIO.read(ByteArrayInputStream(bytes))
            ?: throw IllegalStateException(
                "Invoice logo '${invoice.sellerLogoFileName ?: storageKey}' could not be decoded by Java ImageIO. Use a PNG or JPEG logo.",
            )
    }

    private fun sellerAddress(
        invoice: InvoiceDetailResponse,
    ): String =
        listOfNotNull(
            invoice.sellerAddressLine1,
            invoice.sellerAddressLine2,
            listOfNotNull(
                invoice.sellerCity,
                invoice.sellerState,
                invoice.sellerPostalCode,
            )
                .takeIf { it.isNotEmpty() }
                ?.joinToString(", "),
            invoice.sellerCountry,
        )
            .filter { it.isNotBlank() }
            .joinToString("\n")

    private fun sellerContact(
        invoice: InvoiceDetailResponse,
    ): String =
        listOfNotNull(
            invoice.sellerPhone?.takeIf { it.isNotBlank() },
            invoice.sellerBillingEmail?.takeIf { it.isNotBlank() },
        ).joinToString(" • ")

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

data class InvoiceLogoDocument(
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String,
)

data class InvoicePdfDocument(
    val fileName: String,
    val bytes: ByteArray,
)

data class InvoicePdfRow(
    val locationLabel: String,
    val purchaseOrderNumber: String,
    val locationAddress: String,
    val description: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    val amount: BigDecimal,
)
