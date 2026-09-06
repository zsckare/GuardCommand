package com.modules.clientportal

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.billing.invoice.InvoicePdfDocument
import com.modules.billing.invoice.InvoicePdfService
import com.modules.dar.DarFileStorage
import com.modules.incidents.IncidentReportFileStorage
import com.modules.postorders.PostOrderFileStorage
import java.time.LocalDate
import java.util.UUID

data class ClientPortalBinaryDocument(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
)

class ClientPortalService(
    private val repository: ClientPortalRepository,
    private val authService: ClientPortalAuthService,
    private val postOrderFileStorage: PostOrderFileStorage,
    private val darFileStorage: DarFileStorage,
    private val incidentFileStorage: IncidentReportFileStorage,
    private val documentFileStorage: ClientPortalDocumentFileStorage,
    private val invoicePdfService: InvoicePdfService,
) {
    suspend fun dashboard(
        portalUserId: UUID,
    ): ClientPortalDashboardResponse {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.DASHBOARD,
            )

        return repository.dashboard(
            user.companyId,
            user.clientId,
        )
    }

    suspend fun schedule(
        portalUserId: UUID,
        fromRaw: String?,
        toRaw: String?,
    ): List<ClientPortalScheduleShiftResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.SCHEDULE,
            )

        val (from, to) =
            dateRange(
                fromRaw,
                toRaw,
                31,
            )

        return repository.schedule(
            user.companyId,
            user.clientId,
            from,
            to,
        )
    }

    suspend fun live(
        portalUserId: UUID,
    ): List<ClientPortalLiveShiftResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.LIVE_OPERATIONS,
            )

        return repository.live(
            user.companyId,
            user.clientId,
        )
    }

    suspend fun dar(
        portalUserId: UUID,
        fromRaw: String?,
        toRaw: String?,
    ): List<ClientPortalDarResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.DAR,
            )

        val (from, to) =
            dateRange(
                fromRaw,
                toRaw,
                90,
            )

        return repository.dar(
            user.companyId,
            user.clientId,
            from,
            to,
        )
    }

    suspend fun darAttachments(
        portalUserId: UUID,
        entryId: UUID,
    ): List<ClientPortalAttachmentResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.DAR,
            )

        return repository.darAttachments(
            user.companyId,
            user.clientId,
            entryId,
        )
    }

    suspend fun darAttachment(
        portalUserId: UUID,
        entryId: UUID,
        attachmentId: UUID,
    ): ClientPortalBinaryDocument {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.DAR,
            )

        val file =
            repository.findDarAttachmentFile(
                user.companyId,
                user.clientId,
                entryId,
                attachmentId,
            ) ?: throw NotFoundException(
                code = "CLIENT_PORTAL_DAR_ATTACHMENT_NOT_FOUND",
                message = "DAR attachment was not found.",
            )

        return ClientPortalBinaryDocument(
            fileName = file.fileName,
            mimeType = file.mimeType,
            bytes =
                darFileStorage.read(
                    file.storageKey,
                ),
        )
    }

    suspend fun incidents(
        portalUserId: UUID,
        fromRaw: String?,
        toRaw: String?,
    ): List<ClientPortalIncidentResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.INCIDENTS,
            )

        val (from, to) =
            dateRange(
                fromRaw,
                toRaw,
                180,
            )

        return repository.incidents(
            user.companyId,
            user.clientId,
            from,
            to,
        )
    }

    suspend fun incidentAttachments(
        portalUserId: UUID,
        reportId: UUID,
    ): List<ClientPortalAttachmentResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.INCIDENTS,
            )

        return repository.incidentAttachments(
            user.companyId,
            user.clientId,
            reportId,
        )
    }

    suspend fun incidentAttachment(
        portalUserId: UUID,
        reportId: UUID,
        attachmentId: UUID,
    ): ClientPortalBinaryDocument {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.INCIDENTS,
            )

        val file =
            repository.findIncidentAttachmentFile(
                user.companyId,
                user.clientId,
                reportId,
                attachmentId,
            ) ?: throw NotFoundException(
                code = "CLIENT_PORTAL_INCIDENT_ATTACHMENT_NOT_FOUND",
                message = "Incident attachment was not found.",
            )

        return ClientPortalBinaryDocument(
            fileName = file.fileName,
            mimeType = file.mimeType,
            bytes =
                incidentFileStorage.read(
                    file.storageKey,
                ),
        )
    }

    suspend fun patrols(
        portalUserId: UUID,
        fromRaw: String?,
        toRaw: String?,
    ): List<ClientPortalPatrolResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.PATROLS,
            )

        val (from, to) =
            dateRange(
                fromRaw,
                toRaw,
                90,
            )

        return repository.patrols(
            user.companyId,
            user.clientId,
            from,
            to,
        )
    }

    suspend fun patrolDetail(
        portalUserId: UUID,
        patrolId: UUID,
    ): ClientPortalPatrolDetailResponse {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.PATROLS,
            )

        return repository.patrolDetail(
            user.companyId,
            user.clientId,
            patrolId,
        ) ?: throw NotFoundException(
            code = "CLIENT_PORTAL_PATROL_NOT_FOUND",
            message = "Patrol was not found.",
        )
    }

    suspend fun postOrders(
        portalUserId: UUID,
    ): List<ClientPortalPostOrderResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.POST_ORDERS,
            )

        return repository.postOrders(
            user.companyId,
            user.clientId,
        )
    }

    suspend fun postOrderDocument(
        portalUserId: UUID,
        postOrderId: UUID,
        versionId: UUID,
    ): ClientPortalBinaryDocument {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.POST_ORDERS,
            )

        val file =
            repository.findPostOrderFile(
                user.companyId,
                user.clientId,
                postOrderId,
                versionId,
            ) ?: throw NotFoundException(
                code = "CLIENT_PORTAL_POST_ORDER_NOT_FOUND",
                message = "Post Order document was not found.",
            )

        return ClientPortalBinaryDocument(
            fileName = file.fileName,
            mimeType = file.mimeType,
            bytes =
                postOrderFileStorage.read(
                    file.storageKey,
                ),
        )
    }

    suspend fun invoices(
        portalUserId: UUID,
    ): List<ClientPortalInvoiceResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.INVOICES,
            )

        return repository.invoices(
            user.companyId,
            user.clientId,
        )
    }

    suspend fun invoicePdf(
        portalUserId: UUID,
        invoiceId: UUID,
    ): InvoicePdfDocument {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.INVOICES,
            )

        if (
            !repository.ownsInvoice(
                user.companyId,
                user.clientId,
                invoiceId,
            )
        ) {
            throw NotFoundException(
                code = "CLIENT_PORTAL_INVOICE_NOT_FOUND",
                message = "Invoice was not found.",
            )
        }

        return invoicePdfService.render(
            user.companyId,
            invoiceId,
        )
    }

    suspend fun documents(
        portalUserId: UUID,
    ): List<ClientPortalDocumentResponse> {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.DOCUMENTS,
            )

        return repository.documents(
            user.companyId,
            user.clientId,
        )
    }

    suspend fun document(
        portalUserId: UUID,
        documentId: UUID,
    ): ClientPortalBinaryDocument {
        val user =
            authService.requirePermission(
                portalUserId,
                ClientPortalPermissions.DOCUMENTS,
            )

        val file =
            repository.findDocumentFile(
                user.companyId,
                user.clientId,
                documentId,
            ) ?: throw NotFoundException(
                code = "CLIENT_PORTAL_DOCUMENT_NOT_FOUND",
                message = "Portal document was not found.",
            )

        return ClientPortalBinaryDocument(
            fileName = file.fileName,
            mimeType = file.mimeType,
            bytes =
                documentFileStorage.read(
                    file.storageKey,
                ),
        )
    }

    private fun dateRange(
        fromRaw: String?,
        toRaw: String?,
        defaultDays: Long,
    ): Pair<LocalDate, LocalDate> {
        val today =
            LocalDate.now()

        val to =
            toRaw
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.date("to")
                ?: today

        val from =
            fromRaw
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.date("from")
                ?: to.minusDays(
                    defaultDays,
                )

        if (
            to.isBefore(from)
        ) {
            throw ValidationException(
                message = "to cannot be before from.",
            )
        }

        if (
            from.plusYears(1)
                .isBefore(to)
        ) {
            throw ValidationException(
                message = "Client Portal date ranges cannot exceed one year.",
            )
        }

        return Pair(from, to)
    }
}

private fun String.date(
    field: String,
): LocalDate =
    try {
        LocalDate.parse(this)
    } catch (_: Exception) {
        throw ValidationException(
            message = "$field must use YYYY-MM-DD format.",
        )
    }
