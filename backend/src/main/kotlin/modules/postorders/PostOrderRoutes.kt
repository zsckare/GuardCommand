package com.modules.postorders

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import java.util.UUID

fun Route.postOrderRoutes(
    service: PostOrderService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        /*
         * Client-scoped collection.
         */
        route(
            "/api/v1/clients/{clientId}/post-orders"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "client.view",
                    )

                val clientId =
                    call.parameters["clientId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid client ID.",
                            details =
                                mapOf(
                                    "clientId" to
                                            "invalid_format",
                                ),
                        )

                val response =
                    service
                        .findAllByClient(
                            companyId =
                                user.companyId,
                            clientId =
                                clientId,
                        )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }

            /*
             * Multipart:
             * - locationId
             * - title
             * - notes (optional)
             * - file (PDF)
             */
            post {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "client.update",
                    )

                val clientId =
                    call.parameters["clientId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid client ID.",
                        )

                val upload =
                    call.receivePostOrderUpload()

                val response =
                    service.create(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        clientId =
                            clientId,
                        locationId =
                            upload.locationId
                                ?.toUuidOrNull()
                                ?: throw ValidationException(
                                    message =
                                        "Location is required.",
                                    details =
                                        mapOf(
                                            "locationId" to
                                                    "required",
                                        ),
                                ),
                        title =
                            upload.title.orEmpty(),
                        notes =
                            upload.notes,
                        originalFileName =
                            upload.fileName
                                ?: throw ValidationException(
                                    message =
                                        "PDF file is required.",
                                ),
                        contentType =
                            upload.contentType,
                        bytes =
                            upload.bytes
                                ?: throw ValidationException(
                                    message =
                                        "PDF file is required.",
                                ),
                    )

                call.respond(
                    HttpStatusCode.Created,
                    response.toResponse(),
                )
            }
        }

        route(
            "/api/v1/post-orders/{postOrderId}"
        ) {
            /*
             * Uploading a new file creates a new immutable version and makes
             * it the current version.
             */
            post("/versions") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "client.update",
                    )

                val postOrderId =
                    call.parameters["postOrderId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid Post Order ID.",
                        )

                val upload =
                    call.receivePostOrderUpload(
                        requireLocationAndTitle =
                            false,
                    )

                val response =
                    service.addVersion(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        postOrderId =
                            postOrderId,
                        notes =
                            upload.notes,
                        originalFileName =
                            upload.fileName
                                ?: throw ValidationException(
                                    message =
                                        "PDF file is required.",
                                ),
                        contentType =
                            upload.contentType,
                        bytes =
                            upload.bytes
                                ?: throw ValidationException(
                                    message =
                                        "PDF file is required.",
                                ),
                    )

                call.respond(
                    HttpStatusCode.Created,
                    response.toResponse(),
                )
            }

            get(
                "/versions/{versionId}/file"
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "client.view",
                    )

                val postOrderId =
                    call.parameters["postOrderId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid Post Order ID.",
                        )

                val versionId =
                    call.parameters["versionId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid Post Order version ID.",
                        )

                val (
                    version,
                    bytes,
                ) =
                    service.readVersionFile(
                        companyId =
                            user.companyId,
                        postOrderId =
                            postOrderId,
                        versionId =
                            versionId,
                    )

                val safeFileName =
                    version.originalFileName
                        .replace(
                            "\"",
                            "",
                        )
                        .replace(
                            "\r",
                            "",
                        )
                        .replace(
                            "\n",
                            "",
                        )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"$safeFileName\"",
                )

                call.respondBytes(
                    bytes =
                        bytes,
                    contentType =
                        ContentType.Application.Pdf,
                    status =
                        HttpStatusCode.OK,
                )
            }
        }
    }
}

private data class PostOrderUpload(
    var locationId: String? = null,
    var title: String? = null,
    var notes: String? = null,
    var fileName: String? = null,
    var contentType: String? = null,
    var bytes: ByteArray? = null,
)

private suspend fun io.ktor.server.application.ApplicationCall
        .receivePostOrderUpload(
    requireLocationAndTitle: Boolean = true,
): PostOrderUpload {
    val upload =
        PostOrderUpload()

    val multipart =
        receiveMultipart()

    multipart.forEachPart { part ->
        when (part) {
            is PartData.FormItem -> {
                when (part.name) {
                    "locationId" ->
                        upload.locationId =
                            part.value

                    "title" ->
                        upload.title =
                            part.value

                    "notes" ->
                        upload.notes =
                            part.value
                }
            }

            is PartData.FileItem -> {
                if (part.name == "file") {
                    if (upload.bytes != null) {
                        throw ValidationException(
                            message =
                                "Only one PDF file can be uploaded at a time.",
                        )
                    }

                    upload.fileName =
                        part.originalFileName

                    upload.contentType =
                        part.contentType
                            ?.toString()

                    upload.bytes =
                        part
                            .provider()
                            .readRemaining(
                                PostOrderService
                                    .MAX_PDF_BYTES +
                                        1L
                            )
                            .readByteArray()
                }
            }

            else -> Unit
        }

        part.dispose()
    }

    if (
        requireLocationAndTitle &&
        upload.locationId.isNullOrBlank()
    ) {
        throw ValidationException(
            message =
                "Location is required.",
        )
    }

    if (
        requireLocationAndTitle &&
        upload.title.isNullOrBlank()
    ) {
        throw ValidationException(
            message =
                "Post Order title is required.",
        )
    }

    return upload
}

private fun String.toUuidOrNull():
        UUID? =
    try {
        UUID.fromString(this)
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }
