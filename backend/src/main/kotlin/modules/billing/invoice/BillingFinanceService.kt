package com.modules.billing.invoice

import com.common.NotFoundException
import com.common.ValidationException
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

class BillingFinanceService(
    private val repository: BillingFinanceRepository = BillingFinanceRepository(),
    private val invoiceService: InvoiceService,
) {
    suspend fun payments(companyId: UUID, invoiceId: UUID): List<InvoicePaymentResponse> {
        invoiceService.findDetail(companyId, invoiceId)
        return repository.listPayments(companyId, invoiceId)
    }

    suspend fun summary(companyId: UUID, invoiceId: UUID): InvoicePaymentSummaryResponse =
        repository.paymentSummary(companyId, invoiceId)
            ?: throw NotFoundException(message = "Invoice not found.")

    suspend fun createPayment(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
        request: CreateInvoicePaymentRequest,
    ): InvoicePaymentResponse {
        val amount = positiveDecimal(request.amount, "amount")
        val method = request.method.trim().uppercase()
        if (method !in setOf("CASH", "CHECK", "ACH", "WIRE", "CREDIT_CARD", "OTHER")) {
            throw ValidationException(message = "Invalid payment method.", details = mapOf("method" to "invalid_value"))
        }
        val paymentDate = parseDate(request.paymentDate, "paymentDate")
        return try {
            repository.createPayment(
                companyId, invoiceId, employeeId, paymentDate, amount, method,
                request.reference, request.notes,
            ) ?: throw ValidationException(
                message = "Payments can only be recorded against Finalized invoices.",
                details = mapOf("invoice" to "not_payable"),
            )
        } catch (error: IllegalArgumentException) {
            throw ValidationException(message = error.message ?: "Invalid payment.")
        }
    }

    suspend fun deletePayment(companyId: UUID, paymentId: UUID) {
        if (!repository.deletePayment(companyId, paymentId)) {
            throw ValidationException(message = "Payment could not be deleted.")
        }
    }

    suspend fun accountsReceivable(
        companyId: UUID,
        clientId: String?,
        periodFrom: String?,
        periodTo: String?,
        agingBucket: String?,
        search: String?,
    ): AccountsReceivableResponse {
        val bucket = agingBucket?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
        if (bucket != null && bucket !in setOf("CURRENT", "1_30", "31_60", "61_90", "90_PLUS")) {
            throw ValidationException(message = "Invalid agingBucket.")
        }

        val parsedClientId = clientId?.trim()?.takeIf { it.isNotBlank() }?.let {
            try { UUID.fromString(it) } catch (_: IllegalArgumentException) {
                throw ValidationException(message = "Invalid clientId.")
            }
        }

        val from = periodFrom?.trim()?.takeIf { it.isNotBlank() }?.let { parseDate(it, "periodFrom") }
        val to = periodTo?.trim()?.takeIf { it.isNotBlank() }?.let { parseDate(it, "periodTo") }
        if (from != null && to != null && to.isBefore(from)) {
            throw ValidationException(message = "periodTo cannot be before periodFrom.")
        }

        return repository.accountsReceivable(
            companyId,
            AccountsReceivableFilter(
                clientId = parsedClientId,
                periodFrom = from,
                periodTo = to,
                agingBucket = bucket,
                search = search?.trim()?.takeIf { it.isNotBlank() },
            ),
        )
    }

    suspend fun collectionActivities(companyId: UUID, invoiceId: UUID): List<ArCollectionActivityResponse> {
        invoiceService.findDetail(companyId, invoiceId)
        return repository.listCollectionActivities(companyId, invoiceId)
    }

    suspend fun createCollectionActivity(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
        request: CreateArCollectionActivityRequest,
    ): ArCollectionActivityResponse {
        val activityType = request.activityType.trim().uppercase()
        if (activityType !in setOf("NOTE", "EMAIL", "PHONE_CALL", "PAYMENT_PROMISE", "DISPUTE", "OTHER")) {
            throw ValidationException(message = "Invalid collection activity type.")
        }
        val note = request.note.trim()
        if (note.isBlank()) throw ValidationException(message = "Collection note is required.")
        if (note.length > 4000) throw ValidationException(message = "Collection note cannot exceed 4000 characters.")

        val promised = request.promisedPaymentDate?.trim()?.takeIf { it.isNotBlank() }?.let { parseDate(it, "promisedPaymentDate") }
        val followUp = request.nextFollowUpDate?.trim()?.takeIf { it.isNotBlank() }?.let { parseDate(it, "nextFollowUpDate") }

        return repository.createCollectionActivity(
            companyId = companyId,
            invoiceId = invoiceId,
            employeeId = employeeId,
            activityType = activityType,
            note = note,
            promisedPaymentDate = promised,
            nextFollowUpDate = followUp,
        ) ?: throw ValidationException(message = "Collection activity can only be recorded against a Finalized invoice.")
    }

    suspend fun creditMemos(companyId: UUID, invoiceId: UUID): List<CreditMemoResponse> {
        invoiceService.findDetail(companyId, invoiceId)
        return repository.listCreditMemos(companyId, invoiceId)
    }

    suspend fun createCreditMemo(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
        request: CreateCreditMemoRequest,
    ): CreditMemoResponse {
        val values = validateCredit(request.creditDate, request.reason, request.description, request.quantity, request.unitPrice, request.salesTaxRate)
        return try {
            repository.createCreditMemo(companyId, invoiceId, employeeId, values.date, values.reason, values.description, values.quantity, values.unitPrice, values.taxRate)
                ?: throw ValidationException(message = "Credit Memos can only be created for Finalized invoices.")
        } catch (error: IllegalArgumentException) {
            throw ValidationException(message = error.message ?: "Invalid credit memo.")
        }
    }

    suspend fun updateCreditMemo(
        companyId: UUID,
        creditMemoId: UUID,
        request: UpdateCreditMemoRequest,
    ): CreditMemoResponse {
        val values = validateCredit(request.creditDate, request.reason, request.description, request.quantity, request.unitPrice, request.salesTaxRate)
        return try {
            repository.updateCreditMemo(companyId, creditMemoId, values.date, values.reason, values.description, values.quantity, values.unitPrice, values.taxRate)
                ?: throw ValidationException(message = "Only Draft Credit Memos can be edited.")
        } catch (error: IllegalArgumentException) {
            throw ValidationException(message = error.message ?: "Invalid credit memo.")
        }
    }

    suspend fun finalizeCreditMemo(companyId: UUID, creditMemoId: UUID, employeeId: UUID): CreditMemoResponse =
        try {
            repository.finalizeCreditMemo(companyId, creditMemoId, employeeId)
                ?: throw ValidationException(message = "Only Draft Credit Memos can be finalized.")
        } catch (error: IllegalArgumentException) {
            throw ValidationException(message = error.message ?: "Credit Memo cannot be finalized.")
        }

    suspend fun voidCreditMemo(companyId: UUID, creditMemoId: UUID): CreditMemoResponse =
        repository.voidCreditMemo(companyId, creditMemoId)
            ?: throw ValidationException(message = "Only Draft or Finalized Credit Memos can be voided.")

    suspend fun deleteCreditMemo(companyId: UUID, creditMemoId: UUID) {
        if (!repository.deleteCreditMemo(companyId, creditMemoId)) {
            throw ValidationException(message = "Only Draft or Void Credit Memos can be deleted.")
        }
    }

    suspend fun runDetail(companyId: UUID, runId: UUID): InvoiceRunDetailResponse {
        val invoices = invoiceService.listByRun(companyId, runId)
        return repository.findRunDetail(companyId, runId, invoices)
            ?: throw NotFoundException(message = "Invoice Run not found.")
    }

    private data class CreditValues(
        val date: LocalDate,
        val reason: String,
        val description: String,
        val quantity: BigDecimal,
        val unitPrice: BigDecimal,
        val taxRate: BigDecimal,
    )

    private fun validateCredit(date: String, reason: String, description: String, quantity: String, unitPrice: String, taxRate: String): CreditValues {
        val cleanReason = reason.trim()
        val cleanDescription = description.trim()
        if (cleanReason.isBlank()) throw ValidationException(message = "Credit Memo reason is required.")
        if (cleanDescription.isBlank()) throw ValidationException(message = "Credit Memo description is required.")
        val qty = positiveDecimal(quantity, "quantity")
        val price = nonNegativeDecimal(unitPrice, "unitPrice")
        val tax = nonNegativeDecimal(taxRate, "salesTaxRate")
        if (tax > BigDecimal("100")) throw ValidationException(message = "Sales tax rate cannot exceed 100%.")
        return CreditValues(parseDate(date, "creditDate"), cleanReason, cleanDescription, qty, price, tax)
    }

    private fun positiveDecimal(value: String, field: String): BigDecimal {
        val decimal = nonNegativeDecimal(value, field)
        if (decimal <= BigDecimal.ZERO) throw ValidationException(message = "$field must be greater than zero.")
        return decimal
    }

    private fun nonNegativeDecimal(value: String, field: String): BigDecimal =
        try {
            BigDecimal(value.trim()).also {
                if (it < BigDecimal.ZERO) throw ValidationException(message = "$field cannot be negative.")
            }
        } catch (error: ValidationException) {
            throw error
        } catch (_: Exception) {
            throw ValidationException(message = "Invalid $field.")
        }

    private fun parseDate(value: String, field: String): LocalDate =
        try { LocalDate.parse(value) } catch (_: Exception) { throw ValidationException(message = "Invalid $field.") }
}
