package com.modules.billing.settings

import com.common.ValidationException
import java.util.UUID

class CompanyBillingSettingsService(
    private val repository: CompanyBillingSettingsRepository =
        CompanyBillingSettingsRepository(),
) {
    suspend fun get(companyId: UUID): CompanyBillingSettingsResponse =
        repository.getOrCreate(companyId).toResponse()

    suspend fun update(
        companyId: UUID,
        request: UpdateCompanyBillingSettingsRequest,
    ): CompanyBillingSettingsResponse {
        val prefix = request.invoicePrefix.trim().uppercase()
        if (!prefix.matches(Regex("[A-Z0-9_-]{1,20}"))) {
            throw ValidationException(
                message = "Invoice prefix may only contain letters, numbers, underscore or dash.",
                details = mapOf("invoicePrefix" to "invalid_format"),
            )
        }

        if (request.defaultDueDays !in 0..365) {
            throw ValidationException(
                message = "Default due days must be between 0 and 365.",
                details = mapOf("defaultDueDays" to "out_of_range"),
            )
        }

        request.billingEmail
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { email ->
                if (!email.contains('@')) {
                    throw ValidationException(
                        message = "Billing email is invalid.",
                        details = mapOf("billingEmail" to "invalid_format"),
                    )
                }
            }

        return repository.update(
            companyId = companyId,
            request = request.copy(invoicePrefix = prefix),
        ).toResponse()
    }
}
