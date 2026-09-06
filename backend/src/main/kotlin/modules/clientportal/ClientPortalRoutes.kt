package com.modules.clientportal

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedClientPortalUser
import com.security.authenticatedUser
import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import java.util.UUID

fun Route.clientPortalRoutes(
    authService: ClientPortalAuthService,
    service: ClientPortalService,
) {
    route("/api/v1/client-portal") {
        post("/auth/login") {
            val request =
                call.receive<
                        ClientPortalLoginRequest
                        >()

            call.respond(
                authService.login(
                    request =
                        request,
                    ipAddress =
                        null,
                    userAgent =
                        call.request.headers[
                            HttpHeaders.UserAgent
                        ],
                ),
            )
        }

        authenticate(
            "client-portal-jwt",
        ) {
            get("/me") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    authService.me(
                        user.portalUserId,
                    ),
                )
            }

            post("/auth/logout") {
                val user =
                    call.authenticatedClientPortalUser()

                authService.logout(
                    user.sessionId,
                )

                call.respond(
                    mapOf(
                        "loggedOut" to true,
                    ),
                )
            }

            get("/dashboard") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.dashboard(
                        user.portalUserId,
                    ),
                )
            }

            get("/schedule") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.schedule(
                        user.portalUserId,
                        call.request
                            .queryParameters[
                            "from"
                        ],
                        call.request
                            .queryParameters[
                            "to"
                        ],
                    ),
                )
            }

            get("/live") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.live(
                        user.portalUserId,
                    ),
                )
            }

            get("/dar") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.dar(
                        user.portalUserId,
                        call.request
                            .queryParameters[
                            "from"
                        ],
                        call.request
                            .queryParameters[
                            "to"
                        ],
                    ),
                )
            }

            get("/dar/{entryId}/attachments") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.darAttachments(
                        user.portalUserId,
                        call.parameters[
                            "entryId"
                        ].uuid("entryId"),
                    ),
                )
            }

            get("/dar/{entryId}/attachments/{attachmentId}") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respondBinary(
                    service.darAttachment(
                        user.portalUserId,
                        call.parameters[
                            "entryId"
                        ].uuid("entryId"),
                        call.parameters[
                            "attachmentId"
                        ].uuid("attachmentId"),
                    ),
                )
            }

            get("/incidents") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.incidents(
                        user.portalUserId,
                        call.request
                            .queryParameters[
                            "from"
                        ],
                        call.request
                            .queryParameters[
                            "to"
                        ],
                    ),
                )
            }

            get("/incidents/{reportId}/attachments") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.incidentAttachments(
                        user.portalUserId,
                        call.parameters[
                            "reportId"
                        ].uuid("reportId"),
                    ),
                )
            }

            get("/incidents/{reportId}/attachments/{attachmentId}") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respondBinary(
                    service.incidentAttachment(
                        user.portalUserId,
                        call.parameters[
                            "reportId"
                        ].uuid("reportId"),
                        call.parameters[
                            "attachmentId"
                        ].uuid("attachmentId"),
                    ),
                )
            }

            get("/patrols") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.patrols(
                        user.portalUserId,
                        call.request
                            .queryParameters[
                            "from"
                        ],
                        call.request
                            .queryParameters[
                            "to"
                        ],
                    ),
                )
            }

            get("/patrols/{patrolId}") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.patrolDetail(
                        user.portalUserId,
                        call.parameters[
                            "patrolId"
                        ].uuid("patrolId"),
                    ),
                )
            }

            get("/post-orders") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.postOrders(
                        user.portalUserId,
                    ),
                )
            }

            get("/post-orders/{postOrderId}/versions/{versionId}/file") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respondBinary(
                    service.postOrderDocument(
                        user.portalUserId,
                        call.parameters[
                            "postOrderId"
                        ].uuid("postOrderId"),
                        call.parameters[
                            "versionId"
                        ].uuid("versionId"),
                    ),
                )
            }

            get("/invoices") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.invoices(
                        user.portalUserId,
                    ),
                )
            }

            get("/invoices/{invoiceId}/pdf") {
                val user =
                    call.authenticatedClientPortalUser()

                val pdf =
                    service.invoicePdf(
                        user.portalUserId,
                        call.parameters[
                            "invoiceId"
                        ].uuid("invoiceId"),
                    )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment
                        .withParameter(
                            ContentDisposition.Parameters.FileName,
                            pdf.fileName,
                        )
                        .toString(),
                )

                call.respondBytes(
                    bytes = pdf.bytes,
                    contentType =
                        ContentType.Application.Pdf,
                )
            }

            get("/documents") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respond(
                    service.documents(
                        user.portalUserId,
                    ),
                )
            }

            get("/documents/{documentId}/file") {
                val user =
                    call.authenticatedClientPortalUser()

                call.respondBinary(
                    service.document(
                        user.portalUserId,
                        call.parameters[
                            "documentId"
                        ].uuid("documentId"),
                    ),
                )
            }
        }
    }
}

fun Route.clientPortalAdminRoutes(
    adminService: ClientPortalAdminService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/clients/{clientId}/portal",
        ) {
            get("/users") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        user.employeeId,
                        "client.portal.manage",
                    )

                call.respond(
                    adminService.users(
                        user.companyId,
                        call.parameters[
                            "clientId"
                        ].uuid("clientId"),
                    ),
                )
            }

            post("/users") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        user.employeeId,
                        "client.portal.manage",
                    )

                call.respond(
                    HttpStatusCode.Created,
                    adminService.createUser(
                        companyId =
                            user.companyId,
                        clientId =
                            call.parameters[
                                "clientId"
                            ].uuid("clientId"),
                        employeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    CreateClientPortalUserRequest
                                    >(),
                    ),
                )
            }

            patch("/users/{portalUserId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        user.employeeId,
                        "client.portal.manage",
                    )

                call.respond(
                    adminService.updateUser(
                        companyId =
                            user.companyId,
                        clientId =
                            call.parameters[
                                "clientId"
                            ].uuid("clientId"),
                        userId =
                            call.parameters[
                                "portalUserId"
                            ].uuid("portalUserId"),
                        request =
                            call.receive<
                                    UpdateClientPortalUserRequest
                                    >(),
                    ),
                )
            }

            get("/documents") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        user.employeeId,
                        "client.portal.manage",
                    )

                call.respond(
                    adminService.documents(
                        user.companyId,
                        call.parameters[
                            "clientId"
                        ].uuid("clientId"),
                    ),
                )
            }

            post("/documents") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        user.employeeId,
                        "client.portal.manage",
                    )

                val upload =
                    call.receivePortalDocumentUpload()

                call.respond(
                    HttpStatusCode.Created,
                    adminService.uploadDocument(
                        companyId =
                            user.companyId,
                        clientId =
                            call.parameters[
                                "clientId"
                            ].uuid("clientId"),
                        employeeId =
                            user.employeeId,
                        titleRaw =
                            upload.title,
                        descriptionRaw =
                            upload.description,
                        categoryRaw =
                            upload.category,
                        originalFileNameRaw =
                            upload.fileName,
                        contentTypeRaw =
                            upload.contentType,
                        bytes =
                            upload.bytes,
                    ),
                )
            }

            delete("/documents/{documentId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        user.employeeId,
                        "client.portal.manage",
                    )

                adminService.archiveDocument(
                    companyId =
                        user.companyId,
                    clientId =
                        call.parameters[
                            "clientId"
                        ].uuid("clientId"),
                    documentId =
                        call.parameters[
                            "documentId"
                        ].uuid("documentId"),
                )

                call.respond(
                    mapOf(
                        "deleted" to true,
                    ),
                )
            }
        }
    }
}

private suspend fun io.ktor.server.application.ApplicationCall
        .respondBinary(
    document: ClientPortalBinaryDocument,
) {
    response.header(
        HttpHeaders.ContentDisposition,
        ContentDisposition.Attachment
            .withParameter(
                ContentDisposition.Parameters.FileName,
                document.fileName,
            )
            .toString(),
    )

    respondBytes(
        bytes =
            document.bytes,
        contentType =
            runCatching {
                ContentType.parse(
                    document.mimeType,
                )
            }.getOrDefault(
                ContentType.Application.OctetStream,
            ),
    )
}

private data class PortalDocumentUpload(
    val title: String?,
    val description: String?,
    val category: String?,
    val fileName: String?,
    val contentType: String?,
    val bytes: ByteArray,
)

private suspend fun io.ktor.server.application.ApplicationCall
        .receivePortalDocumentUpload(): PortalDocumentUpload {
    var title: String? = null
    var description: String? = null
    var category: String? = null
    var fileName: String? = null
    var contentType: String? = null
    var bytes: ByteArray? = null

    receiveMultipart().forEachPart {
            part ->
        try {
            when (part) {
                is PartData.FormItem ->
                    when (part.name) {
                        "title" ->
                            title =
                                part.value
                        "description" ->
                            description =
                                part.value
                        "category" ->
                            category =
                                part.value
                    }

                is PartData.FileItem ->
                    if (
                        part.name ==
                        "file"
                    ) {
                        if (
                            bytes !=
                            null
                        ) {
                            throw ValidationException(
                                message =
                                    "Only one Client Portal document can be uploaded at a time.",
                            )
                        }

                        fileName =
                            part.originalFileName
                        contentType =
                            part.contentType
                                ?.toString()
                        bytes =
                            part.provider()
                                .readRemaining(
                                    ClientPortalAdminService
                                        .MAX_DOCUMENT_BYTES +
                                            1L,
                                )
                                .readByteArray()
                    }

                else -> Unit
            }
        } finally {
            part.dispose()
        }
    }

    return PortalDocumentUpload(
        title = title,
        description =
            description,
        category =
            category,
        fileName =
            fileName,
        contentType =
            contentType,
        bytes =
            bytes ?: throw ValidationException(
                message =
                    "Client Portal document file is required.",
            ),
    )
}

private fun String?.uuid(
    field: String,
): UUID =
    try {
        UUID.fromString(
            this ?: "",
        )
    } catch (_: Exception) {
        throw ValidationException(
            message =
                "$field must be a valid UUID.",
        )
    }
