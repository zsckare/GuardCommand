package com.modules.billing.invoice

import com.common.NotFoundException
import com.modules.billing.settings.CompanyBillingLogoFileStorage
import net.sf.jasperreports.engine.JREmptyDataSource
import net.sf.jasperreports.engine.JRException
import net.sf.jasperreports.engine.JasperCompileManager
import net.sf.jasperreports.engine.JasperExportManager
import net.sf.jasperreports.engine.JasperFillManager
import java.io.ByteArrayInputStream
import java.util.UUID
import javax.imageio.ImageIO

/**
 * Renders finance documents that are derived exclusively from invoice/payment/
 * credit snapshots. These documents never recalculate billing.
 */
class BillingFinancePdfService(
    private val repository: BillingFinanceRepository,
    private val invoiceService: InvoiceService,
    private val logoFileStorage: CompanyBillingLogoFileStorage,
) {
    suspend fun renderPaymentReceipt(
        companyId: UUID,
        paymentId: UUID,
    ): BillingPdfDocument {
        val source = repository.findPaymentDocumentSource(companyId, paymentId)
            ?: throw NotFoundException(message = "Payment not found.")
        val invoice = invoiceService.findDetail(companyId, source.invoiceId)
        val summary = repository.paymentSummary(companyId, source.invoiceId)
            ?: throw NotFoundException(message = "Invoice not found.")

        val params = commonSellerParams(invoice) + mapOf<String, Any?>(
            "DOCUMENT_TITLE" to "PAYMENT RECEIPT",
            "DOCUMENT_NUMBER" to "RCPT-${source.payment.id.take(8).uppercase()}",
            "INVOICE_NUMBER" to (invoice.invoiceNumber ?: "DRAFT"),
            "CLIENT_NAME" to invoice.billingName,
            "PAYMENT_DATE" to source.payment.paymentDate,
            "PAYMENT_METHOD" to source.payment.method.replace("_", " "),
            "REFERENCE" to (source.payment.reference ?: "—"),
            "NOTES" to (source.payment.notes ?: ""),
            "AMOUNT" to source.payment.amount.toBigDecimal(),
            "BALANCE_DUE" to summary.balanceDue.toBigDecimal(),
        )

        return render(
            template = "/reports/billing/payment_receipt.jrxml",
            params = params,
            fileName = "receipt-${invoice.invoiceNumber ?: invoice.id}-${source.payment.id.take(8)}.pdf",
        )
    }

    suspend fun renderCreditMemo(
        companyId: UUID,
        creditMemoId: UUID,
    ): BillingPdfDocument {
        val memo = repository.findCreditMemo(companyId, creditMemoId)
            ?: throw NotFoundException(message = "Credit Memo not found.")
        val invoice = invoiceService.findDetail(companyId, UUID.fromString(memo.invoiceId))

        val params = commonSellerParams(invoice) + mapOf<String, Any?>(
            "DOCUMENT_TITLE" to "CREDIT MEMO",
            "CREDIT_NUMBER" to (memo.creditNumber ?: "DRAFT"),
            "STATUS" to memo.status,
            "INVOICE_NUMBER" to (invoice.invoiceNumber ?: "DRAFT"),
            "CLIENT_NAME" to invoice.billingName,
            "CLIENT_ADDRESS" to billingAddress(invoice),
            "CREDIT_DATE" to memo.creditDate,
            "REASON" to memo.reason,
            "DESCRIPTION" to memo.description,
            "QUANTITY" to memo.quantity.toBigDecimal(),
            "UNIT_PRICE" to memo.unitPrice.toBigDecimal(),
            "SUBTOTAL" to memo.subtotal.toBigDecimal(),
            "SALES_TAX_RATE" to memo.salesTaxRate.toBigDecimal(),
            "SALES_TAX_TOTAL" to memo.salesTaxTotal.toBigDecimal(),
            "TOTAL" to memo.total.toBigDecimal(),
        )

        val safeNumber = (memo.creditNumber ?: "draft-${memo.id}")
            .replace(Regex("[^A-Za-z0-9_-]"), "-")

        return render(
            template = "/reports/billing/credit_memo.jrxml",
            params = params,
            fileName = "$safeNumber.pdf",
        )
    }

    private fun commonSellerParams(invoice: InvoiceDetailResponse): Map<String, Any?> =
        mapOf(
            "COMPANY_NAME" to (invoice.sellerName ?: invoice.companyName),
            "COMPANY_LOGO" to loadLogoImage(invoice),
            "SELLER_ADDRESS" to sellerAddress(invoice),
            "SELLER_CONTACT" to sellerContact(invoice),
            "FOOTER" to (invoice.invoiceFooter ?: ""),
        )

    private fun render(
        template: String,
        params: Map<String, Any?>,
        fileName: String,
    ): BillingPdfDocument {
        val resource = checkNotNull(javaClass.getResourceAsStream(template)) {
            "Billing Jasper report resource '$template' was not found."
        }

        val report = try {
            resource.use { JasperCompileManager.compileReport(it) }
        } catch (error: JRException) {
            throw IllegalStateException("Billing Jasper report could not be compiled: $template", error)
        }

        val print = JasperFillManager.fillReport(report, params, JREmptyDataSource(1))

        return BillingPdfDocument(
            fileName = fileName,
            bytes = JasperExportManager.exportReportToPdf(print),
        )
    }

    private fun loadLogoImage(invoice: InvoiceDetailResponse): java.awt.Image? {
        val storageKey = invoice.sellerLogoStorageKey ?: return null
        val bytes = logoFileStorage.read(storageKey)
        return ImageIO.read(ByteArrayInputStream(bytes))
            ?: throw IllegalStateException(
                "Invoice logo '${invoice.sellerLogoFileName ?: storageKey}' could not be decoded. Use PNG or JPEG.",
            )
    }

    private fun sellerAddress(invoice: InvoiceDetailResponse): String =
        listOfNotNull(
            invoice.sellerAddressLine1,
            invoice.sellerAddressLine2,
            listOfNotNull(invoice.sellerCity, invoice.sellerState, invoice.sellerPostalCode)
                .takeIf { it.isNotEmpty() }?.joinToString(", "),
            invoice.sellerCountry,
        ).filter { it.isNotBlank() }.joinToString("\n")

    private fun sellerContact(invoice: InvoiceDetailResponse): String =
        listOfNotNull(
            invoice.sellerPhone?.takeIf { it.isNotBlank() },
            invoice.sellerBillingEmail?.takeIf { it.isNotBlank() },
        ).joinToString(" • ")

    private fun billingAddress(invoice: InvoiceDetailResponse): String =
        listOfNotNull(
            invoice.billingAddressLine1,
            invoice.billingAddressLine2,
            listOfNotNull(invoice.billingCity, invoice.billingState, invoice.billingPostalCode)
                .takeIf { it.isNotEmpty() }?.joinToString(", "),
            invoice.billingCountry,
        ).filter { it.isNotBlank() }.joinToString("\n")
}

data class BillingPdfDocument(
    val fileName: String,
    val bytes: ByteArray,
)
