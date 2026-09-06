package com.modules.billing.invoice

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.contract.InvoiceGenerationFrequency
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/**
 * Administrative Billing facade used by HTTP routes.
 */
class InvoiceService(
    private val adminRepository: InvoiceAdminRepository =
        InvoiceAdminRepository(),

    private val generationService: InvoiceGenerationService =
        InvoiceGenerationService(),
) {

    suspend fun list(
        companyId: UUID,
        status: String?,
        clientId: String?,
        periodFrom: String?,
        periodTo: String?,
    ): List<InvoiceListItemResponse> {
        val parsedStatus =
            status
                ?.takeIf { it.isNotBlank() }
                ?.let {
                    parseStatus(it)
                }

        return adminRepository.listInvoices(
            companyId = companyId,
            status = parsedStatus,
            clientId =
                clientId
                    ?.takeIf { it.isNotBlank() }
                    ?.let {
                        parseUuid(it, "clientId")
                    },
            periodFrom =
                periodFrom
                    ?.takeIf { it.isNotBlank() }
                    ?.let {
                        parseDate(it, "periodFrom")
                    },
            periodTo =
                periodTo
                    ?.takeIf { it.isNotBlank() }
                    ?.let {
                        parseDate(it, "periodTo")
                    },
        )
    }

    suspend fun listRuns(
        companyId: UUID,
    ): List<InvoiceRunListItemResponse> =
        adminRepository.listRuns(companyId)

    suspend fun listByRun(
        companyId: UUID,
        runId: UUID,
    ): List<InvoiceListItemResponse> =
        adminRepository.listInvoicesByRun(
            companyId = companyId,
            runId = runId,
        )

    suspend fun findDetail(
        companyId: UUID,
        invoiceId: UUID,
    ): InvoiceDetailResponse =
        adminRepository.findDetail(
            companyId = companyId,
            invoiceId = invoiceId,
        ) ?: throw NotFoundException(message = "Invoice not found.")

    suspend fun readiness(
        companyId: UUID,
        request: GenerateInvoicesRequest,
    ): BillingReadinessResponse {
        val frequency =
            try {
                InvoiceGenerationFrequency.valueOf(
                    request.frequency
                        .trim()
                        .uppercase(),
                )
            } catch (_: IllegalArgumentException) {
                throw ValidationException(
                    message =
                        "Invalid invoice generation frequency.",
                )
            }

        val periodFrom =
            parseDate(
                request.periodFrom,
                "periodFrom",
            )

        val periodTo =
            parseDate(
                request.periodTo,
                "periodTo",
            )

        if (
            periodTo.isBefore(
                periodFrom,
            )
        ) {
            throw ValidationException(
                message =
                    "Invoice period is invalid.",
            )
        }

        return generationService.readiness(
            companyId = companyId,
            frequency = frequency,
            periodFrom = periodFrom,
            periodTo = periodTo,
        )
    }

    suspend fun generate(
        companyId: UUID,
        employeeId: UUID,
        request: GenerateInvoicesRequest,
    ): GenerateInvoicesResponse {
        val frequency =
            try {
                InvoiceGenerationFrequency.valueOf(
                    request.frequency
                        .trim()
                        .uppercase()
                )
            } catch (_: IllegalArgumentException) {
                throw ValidationException(
                    message = "Invalid invoice generation frequency.",
                    details = mapOf(
                        "frequency" to "invalid_value"
                    ),
                )
            }

        val periodFrom =
            parseDate(
                request.periodFrom,
                "periodFrom",
            )

        val periodTo =
            parseDate(
                request.periodTo,
                "periodTo",
            )

        if (periodTo.isBefore(periodFrom)) {
            throw ValidationException(
                message = "Invoice period is invalid.",
                details = mapOf(
                    "periodTo" to "before_period_from"
                ),
            )
        }

        val invoiceDate =
            request.invoiceDate
                ?.takeIf { it.isNotBlank() }
                ?.let {
                    parseDate(
                        it,
                        "invoiceDate",
                    )
                }
                ?: periodTo

        val result =
            generationService.generate(
                companyId = companyId,
                createdByEmployeeId = employeeId,
                frequency = frequency,
                periodFrom = periodFrom,
                periodTo = periodTo,
                invoiceDate = invoiceDate,
            )

        return GenerateInvoicesResponse(
            invoiceRunId =
                result.invoiceRunId.toString(),
            generatedInvoiceIds =
                result.generatedInvoiceIds
                    .map { it.toString() },
            generatedInvoiceCount =
                result.generatedInvoiceCount,
            subtotal =
                result.subtotal
                    .setScale(2)
                    .toPlainString(),
            salesTaxTotal =
                result.salesTaxTotal
                    .setScale(2)
                    .toPlainString(),
            total =
                result.total
                    .setScale(2)
                    .toPlainString(),
        )
    }

    suspend fun updateDraft(
        companyId: UUID,
        invoiceId: UUID,
        request: UpdateInvoiceRequest,
    ): InvoiceDetailResponse {
        val dueDate =
            request.dueDate
                ?.takeIf { it.isNotBlank() }
                ?.let {
                    parseDate(it, "dueDate")
                }

        val current =
            findDetail(
                companyId = companyId,
                invoiceId = invoiceId,
            )

        if (current.status != InvoiceStatus.DRAFT.name) {
            throw ValidationException(
                message = "Only Draft invoices can be edited.",
                details = mapOf(
                    "invoice" to "not_draft"
                ),
            )
        }

        if (
            dueDate != null &&
            dueDate.isBefore(
                LocalDate.parse(current.invoiceDate)
            )
        ) {
            throw ValidationException(
                message = "Due date cannot be before invoice date.",
                details = mapOf(
                    "dueDate" to "before_invoice_date"
                ),
            )
        }

        val updated =
            adminRepository.updateDraft(
                companyId = companyId,
                invoiceId = invoiceId,
                dueDate = dueDate,
                notes = request.notes,
            )

        if (!updated) {
            throw ValidationException(
                message = "Invoice can no longer be edited.",
                details = mapOf(
                    "invoice" to "not_draft"
                ),
            )
        }

        return findDetail(
            companyId = companyId,
            invoiceId = invoiceId,
        )
    }

    suspend fun restoreAdditionalItem(
        companyId: UUID,
        invoiceId: UUID,
        invoiceLocationId: UUID,
        sourceId: UUID,
    ): InvoiceDetailResponse {
        val current = findDetail(companyId, invoiceId)
        requireDraft(current)

        val restored =
            adminRepository.restoreDraftAdditionalItem(
                companyId = companyId,
                invoiceId = invoiceId,
                invoiceLocationId = invoiceLocationId,
                sourceId = sourceId,
            )

        if (!restored) {
            throw ValidationException(
                message = "Additional Item cannot be restored to this Draft invoice block.",
                details = mapOf("sourceId" to "not_restorable"),
            )
        }

        return findDetail(companyId, invoiceId)
    }

    suspend fun createManualLine(
        companyId: UUID,
        invoiceId: UUID,
        invoiceLocationId: UUID,
        request: CreateManualInvoiceLineRequest,
    ): InvoiceDetailResponse {
        val current = findDetail(companyId, invoiceId)
        requireDraft(current)

        val description =
            request.description
                .trim()
                .takeIf { it.isNotBlank() }
                ?: throw ValidationException(
                    message = "Manual line description is required.",
                    details = mapOf("description" to "required"),
                )

        if (description.length > 500) {
            throw ValidationException(
                message = "Manual line description is too long.",
                details = mapOf("description" to "max_500"),
            )
        }

        val quantity =
            parsePositiveDecimal(
                request.quantity,
                "quantity",
            )

        val unitPrice =
            parseNonNegativeDecimal(
                request.unitPrice,
                "unitPrice",
            )

        val created =
            adminRepository.createDraftManualLine(
                companyId = companyId,
                invoiceId = invoiceId,
                invoiceLocationId = invoiceLocationId,
                description = description,
                quantity = quantity,
                unitPrice = unitPrice,
            )

        if (!created) {
            throw ValidationException(
                message = "Manual line could not be added to this Draft invoice block.",
                details = mapOf("invoiceLocationId" to "not_editable"),
            )
        }

        return findDetail(companyId, invoiceId)
    }

    suspend fun updateEditableLine(
        companyId: UUID,
        invoiceId: UUID,
        lineId: UUID,
        request: UpdateInvoiceLineRequest,
    ): InvoiceDetailResponse {
        val current = findDetail(companyId, invoiceId)
        requireDraft(current)

        val description =
            request.description
                ?.trim()
                ?.takeIf { it.isNotBlank() }

        if (description != null && description.length > 500) {
            throw ValidationException(
                message = "Invoice line description is too long.",
                details = mapOf("description" to "max_500"),
            )
        }

        val quantity =
            parsePositiveDecimal(
                request.quantity,
                "quantity",
            )

        val unitPrice =
            parseNonNegativeDecimal(
                request.unitPrice,
                "unitPrice",
            )

        val updated =
            adminRepository.updateDraftEditableLine(
                companyId = companyId,
                invoiceId = invoiceId,
                lineId = lineId,
                description = description,
                quantity = quantity,
                unitPrice = unitPrice,
            )

        if (!updated) {
            throw ValidationException(
                message = "Only Additional Item or Manual lines on Draft invoices can be edited.",
                details = mapOf("lineId" to "not_editable"),
            )
        }

        return findDetail(companyId, invoiceId)
    }

    suspend fun deleteEditableLine(
        companyId: UUID,
        invoiceId: UUID,
        lineId: UUID,
    ): InvoiceDetailResponse {
        val deleted =
            adminRepository.deleteDraftEditableLine(
                companyId = companyId,
                invoiceId = invoiceId,
                lineId = lineId,
            )

        if (!deleted) {
            throw ValidationException(
                message = "Only Additional Item or Manual lines on Draft invoices can be removed.",
                details = mapOf("lineId" to "not_removable"),
            )
        }

        return findDetail(companyId, invoiceId)
    }

    suspend fun finalize(
        companyId: UUID,
        invoiceId: UUID,
        employeeId: UUID,
    ): InvoiceDetailResponse {
        val number =
            adminRepository.finalize(
                companyId = companyId,
                invoiceId = invoiceId,
                employeeId = employeeId,
            )

        if (number == null) {
            throw ValidationException(
                message = "Only Draft invoices can be finalized.",
                details = mapOf(
                    "invoice" to "not_draft"
                ),
            )
        }

        return findDetail(
            companyId = companyId,
            invoiceId = invoiceId,
        )
    }

    suspend fun void(
        companyId: UUID,
        invoiceId: UUID,
    ): InvoiceDetailResponse {
        val voided =
            adminRepository.void(
                companyId = companyId,
                invoiceId = invoiceId,
            )

        if (!voided) {
            throw ValidationException(
                message = "Only Draft or Finalized invoices can be voided.",
                details = mapOf(
                    "invoice" to "not_voidable"
                ),
            )
        }

        return findDetail(
            companyId = companyId,
            invoiceId = invoiceId,
        )
    }

    suspend fun deleteInvoice(
        companyId: UUID,
        invoiceId: UUID,
    ) {
        val deleted =
            adminRepository.deleteInvoice(
                companyId = companyId,
                invoiceId = invoiceId,
            )

        if (!deleted) {
            throw ValidationException(
                message = "Only Draft or Void invoices can be deleted.",
                details = mapOf(
                    "invoice" to "not_deletable"
                ),
            )
        }
    }

    private fun requireDraft(invoice: InvoiceDetailResponse) {
        if (invoice.status != InvoiceStatus.DRAFT.name) {
            throw ValidationException(
                message = "Only Draft invoices can be edited.",
                details = mapOf("invoice" to "not_draft"),
            )
        }
    }

    private fun parsePositiveDecimal(
        value: String,
        field: String,
    ): BigDecimal {
        val decimal = parseDecimal(value, field)

        if (decimal <= BigDecimal.ZERO) {
            throw ValidationException(
                message = "$field must be greater than zero.",
                details = mapOf(field to "must_be_positive"),
            )
        }

        return decimal
    }

    private fun parseNonNegativeDecimal(
        value: String,
        field: String,
    ): BigDecimal {
        val decimal = parseDecimal(value, field)

        if (decimal < BigDecimal.ZERO) {
            throw ValidationException(
                message = "$field cannot be negative.",
                details = mapOf(field to "must_be_non_negative"),
            )
        }

        return decimal
    }

    private fun parseDecimal(
        value: String,
        field: String,
    ): BigDecimal =
        try {
            BigDecimal(value.trim())
        } catch (_: Exception) {
            throw ValidationException(
                message = "Invalid $field.",
                details = mapOf(field to "invalid_decimal"),
            )
        }

    private fun parseStatus(value: String): InvoiceStatus =
        try {
            InvoiceStatus.valueOf(
                value.trim().uppercase()
            )
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                message = "Invalid invoice status.",
                details = mapOf(
                    "status" to "invalid_value"
                ),
            )
        }

    private fun parseUuid(
        value: String,
        field: String,
    ): UUID =
        try {
            UUID.fromString(value)
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                message = "Invalid $field.",
                details = mapOf(
                    field to "invalid_format"
                ),
            )
        }

    private fun parseDate(
        value: String,
        field: String,
    ): LocalDate =
        try {
            LocalDate.parse(value)
        } catch (_: Exception) {
            throw ValidationException(
                message = "Invalid $field.",
                details = mapOf(
                    field to "invalid_date"
                ),
            )
        }
}
