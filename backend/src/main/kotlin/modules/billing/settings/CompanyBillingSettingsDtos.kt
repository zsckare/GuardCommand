package com.modules.billing.settings

import kotlinx.serialization.Serializable

@Serializable
data class CompanyBillingSettingsResponse(
    val id: String,
    val companyId: String,
    val legalName: String?,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,
    val phone: String?,
    val billingEmail: String?,
    val hasLogo: Boolean,
    val logoFileName: String?,
    val logoMimeType: String?,
    val logoFileSizeBytes: Long?,
    val invoicePrefix: String,
    val defaultDueDays: Int,
    val invoiceFooter: String?,
    val paymentInstructions: String?,
)

@Serializable
data class UpdateCompanyBillingSettingsRequest(
    val legalName: String? = null,
    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val city: String? = null,
    val state: String? = null,
    val postalCode: String? = null,
    val country: String? = null,
    val phone: String? = null,
    val billingEmail: String? = null,
    val invoicePrefix: String,
    val defaultDueDays: Int,
    val invoiceFooter: String? = null,
    val paymentInstructions: String? = null,
)

data class CompanyBillingLogoDocument(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
)
