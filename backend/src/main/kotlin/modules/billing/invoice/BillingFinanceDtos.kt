package com.modules.billing.invoice

import kotlinx.serialization.Serializable

@Serializable
data class InvoicePaymentResponse(
    val id: String,
    val paymentDate: String,
    val amount: String,
    val method: String,
    val reference: String?,
    val notes: String?,
    val createdAt: String,
)

@Serializable
data class CreateInvoicePaymentRequest(
    val paymentDate: String,
    val amount: String,
    val method: String,
    val reference: String? = null,
    val notes: String? = null,
)

@Serializable
data class InvoicePaymentSummaryResponse(
    val paymentStatus: String,
    val invoiceTotal: String,
    val creditedTotal: String,
    val paidTotal: String,
    val balanceDue: String,
)

@Serializable
data class AccountsReceivableInvoiceResponse(
    val invoiceId: String,
    val invoiceNumber: String,
    val clientId: String,
    val clientName: String,
    val invoiceDate: String,
    val dueDate: String?,
    val originalTotal: String,
    val creditedTotal: String,
    val paidTotal: String,
    val balanceDue: String,
    val daysOverdue: Int,
    val agingBucket: String,
)

@Serializable
data class AccountsReceivableResponse(
    val current: String,
    val days1To30: String,
    val days31To60: String,
    val days61To90: String,
    val days90Plus: String,
    val outstandingTotal: String,
    val overdueTotal: String,
    val outstandingInvoiceCount: Int,
    val invoices: List<AccountsReceivableInvoiceResponse>,
)

@Serializable
data class CreditMemoResponse(
    val id: String,
    val invoiceId: String,
    val creditNumber: String?,
    val status: String,
    val creditDate: String,
    val reason: String,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val salesTaxRate: String,
    val subtotal: String,
    val salesTaxTotal: String,
    val total: String,
    val finalizedAt: String?,
    val voidedAt: String?,
    val createdAt: String,
)

@Serializable
data class CreateCreditMemoRequest(
    val creditDate: String,
    val reason: String,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val salesTaxRate: String,
)

@Serializable
data class UpdateCreditMemoRequest(
    val creditDate: String,
    val reason: String,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val salesTaxRate: String,
)

@Serializable
data class InvoiceRunDetailResponse(
    val id: String,
    val periodFrom: String,
    val periodTo: String,
    val status: String,
    val generatedInvoiceCount: Int,
    val subtotal: String,
    val salesTaxTotal: String,
    val total: String,
    val createdByName: String?,
    val failureMessage: String?,
    val createdAt: String,
    val invoices: List<InvoiceListItemResponse>,
)

data class AccountsReceivableFilter(
    val clientId: java.util.UUID? = null,
    val periodFrom: java.time.LocalDate? = null,
    val periodTo: java.time.LocalDate? = null,
    val agingBucket: String? = null,
    val search: String? = null,
)

@Serializable
data class ArCollectionActivityResponse(
    val id: String,
    val invoiceId: String,
    val activityType: String,
    val note: String,
    val promisedPaymentDate: String?,
    val nextFollowUpDate: String?,
    val createdByName: String?,
    val createdAt: String,
)

@Serializable
data class CreateArCollectionActivityRequest(
    val activityType: String,
    val note: String,
    val promisedPaymentDate: String? = null,
    val nextFollowUpDate: String? = null,
)
