package com.modules.billing.invoice

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.contract.InvoiceGenerationFrequency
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

    suspend fun findDetail(
        companyId: UUID,
        invoiceId: UUID,
    ): InvoiceDetailResponse =
        adminRepository.findDetail(
            companyId = companyId,
            invoiceId = invoiceId,
        ) ?: throw NotFoundException("Invoice not found.")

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

    suspend fun deleteAdditionalItemLine(
        companyId: UUID,
        invoiceId: UUID,
        lineId: UUID,
    ): InvoiceDetailResponse {
        val deleted =
            adminRepository
                .deleteDraftAdditionalItemLine(
                    companyId = companyId,
                    invoiceId = invoiceId,
                    lineId = lineId,
                )

        if (!deleted) {
            throw ValidationException(
                message = "Only Additional Item lines on Draft invoices can be removed.",
                details = mapOf(
                    "lineId" to "not_removable"
                ),
            )
        }

        return findDetail(
            companyId = companyId,
            invoiceId = invoiceId,
        )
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
