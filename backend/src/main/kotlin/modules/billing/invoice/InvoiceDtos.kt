package com.modules.billing.invoice

import kotlinx.serialization.Serializable

@Serializable
data class GenerateInvoicesRequest(
    val frequency: String,
    val periodFrom: String,
    val periodTo: String,
    val invoiceDate: String? = null,
)

@Serializable
data class GenerateInvoicesResponse(
    val invoiceRunId: String,
    val generatedInvoiceIds: List<String>,
    val generatedInvoiceCount: Int,
    val subtotal: String,
    val salesTaxTotal: String,
    val total: String,
)

@Serializable
data class UpdateInvoiceRequest(
    val dueDate: String? = null,
    val notes: String? = null,
)

/**
 * Creates an ad-hoc financial line inside one persisted Draft invoice block.
 * Labor lines are never created through this request.
 */
@Serializable
data class CreateManualInvoiceLineRequest(
    val description: String,
    val quantity: String,
    val unitPrice: String,
)

/**
 * Updates an editable Draft line.
 *
 * MANUAL lines may change description, quantity and unit price.
 * ADDITIONAL_ITEM lines keep their snapshotted description/source and may only
 * change quantity and unit price.
 */
@Serializable
data class UpdateInvoiceLineRequest(
    val description: String? = null,
    val quantity: String,
    val unitPrice: String,
)

@Serializable
data class InvoiceRunListItemResponse(
    val id: String,
    val periodFrom: String,
    val periodTo: String,
    val status: String,
    val generatedInvoiceCount: Int,
    val subtotal: String,
    val salesTaxTotal: String,
    val total: String,
    val createdAt: String,
)

@Serializable
data class InvoiceListItemResponse(
    val id: String,
    val invoiceNumber: String?,
    val status: String,
    val clientId: String,
    val clientName: String,
    val contractNumber: String,
    val scopeLabel: String?,
    val periodFrom: String,
    val periodTo: String,
    val invoiceDate: String,
    val dueDate: String?,
    val subtotal: String,
    val salesTaxTotal: String,
    val total: String,
    val createdAt: String,
)

@Serializable
data class InvoiceDetailResponse(
    val id: String,
    val invoiceRunId: String,
    val invoiceNumber: String?,
    val status: String,

    val companyName: String,
    val clientId: String,
    val clientName: String,
    val contractId: String,
    val contractNumber: String,
    val contractName: String,
    val contractVersionId: String,
    val contractVersion: Int,

    val periodFrom: String,
    val periodTo: String,
    val invoiceDate: String,
    val dueDate: String?,

    val billingName: String,
    val billingAddressLine1: String?,
    val billingAddressLine2: String?,
    val billingCity: String?,
    val billingState: String?,
    val billingPostalCode: String?,
    val billingCountry: String?,

    // Seller snapshot copied from Company Billing Settings when generated.
    val sellerName: String?,
    val sellerAddressLine1: String?,
    val sellerAddressLine2: String?,
    val sellerCity: String?,
    val sellerState: String?,
    val sellerPostalCode: String?,
    val sellerCountry: String?,
    val sellerPhone: String?,
    val sellerBillingEmail: String?,
    val sellerLogoStorageKey: String?,
    val sellerLogoFileName: String?,
    val sellerLogoMimeType: String?,
    val invoiceFooter: String?,
    val paymentInstructions: String?,

    val notes: String?,

    val subtotal: String,
    val salesTaxTotal: String,
    val total: String,

    val finalizedAt: String?,
    val voidedAt: String?,
    val createdAt: String,
    val updatedAt: String,

    val locations: List<InvoiceLocationDetailResponse>,
)

@Serializable
data class InvoiceLocationDetailResponse(
    val id: String,
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,

    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,

    val purchaseOrderNumber: String?,
    val salesTaxRate: String,

    val subtotal: String,
    val salesTaxAmount: String,
    val total: String,

    val shifts: List<InvoiceShiftDetailResponse>,
    val additionalItems: List<InvoiceLineDetailResponse>,
    val manualItems: List<InvoiceLineDetailResponse>,
    val availableAdditionalItems: List<AvailableContractAdditionalItemResponse>,
)

@Serializable
data class AvailableContractAdditionalItemResponse(
    val sourceId: String,
    val itemName: String,
    val itemDescription: String?,
    val quantity: String,
    val unitPrice: String,
)

@Serializable
data class InvoiceShiftDetailResponse(
    val id: String,
    val shiftId: String,
    val employeeId: String?,
    val employeeName: String?,
    val shiftDate: String,
    val shiftStartUtc: String,
    val shiftEndUtc: String,

    val regularHours: String,
    val overtimeHours: String,
    val doubleTimeHours: String,
    val holidayHours: String,

    val baseBillRate: String,
    val overtimeMultiplier: String,
    val doubleTimeMultiplier: String,
    val holidayMultiplier: String,

    val subtotal: String,

    val lines: List<InvoiceLineDetailResponse>,
)

@Serializable
data class InvoiceLineDetailResponse(
    val id: String,
    val type: String,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val amount: String,
    val taxable: Boolean,
    val sourceType: String?,
    val sourceId: String?,
)


@Serializable
data class BillingReadinessIssueResponse(
    val code: String,
    val severity: String,
    val message: String,
    val clientId: String? = null,
    val clientName: String? = null,
    val locationId: String? = null,
    val locationName: String? = null,
    val shiftId: String? = null,
)

@Serializable
data class BillingReadinessResponse(
    val frequency: String,
    val periodFrom: String,
    val periodTo: String,
    val ready: Boolean,
    val eligibleClients: Int,
    val billableShifts: Int,
    val additionalItems: Int,
    val blockingIssues: Int,
    val warnings: Int,
    val issues: List<BillingReadinessIssueResponse>,
)
