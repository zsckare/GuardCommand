package com.modules.mobile.dar

import com.common.ValidationException
import com.security.authenticatedUser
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
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import java.util.UUID

fun Route.mobileDarRoutes(
    service: MobileDarService,
) {
    authenticate(
        "auth-jwt"
    ) {
        route(
            "/api/v1/mobile/me/shifts/{shiftId}/dar"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireUuid(
                        "shiftId"
                    )

                call.respond(
                    HttpStatusCode.OK,
                    service.findForShift(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                    ),
                )
            }

            post {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireUuid(
                        "shiftId"
                    )

                val request =
                    call.receive<MobileDarEntryRequest>()

                call.respond(
                    HttpStatusCode.Created,
                    service.create(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        request =
                            request,
                    ),
                )
            }

            put(
                "/{entryId}"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireUuid(
                        "shiftId"
                    )

                val entryId =
                    call.requireUuid(
                        "entryId"
                    )

                val request =
                    call.receive<MobileDarEntryRequest>()

                call.respond(
                    HttpStatusCode.OK,
                    service.update(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        entryId =
                            entryId,
                        request =
                            request,
                    ),
                )
            }

            post(
                "/{entryId}/attachments"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireUuid(
                        "shiftId"
                    )

                val entryId =
                    call.requireUuid(
                        "entryId"
                    )

                val upload =
                    call.receiveDarAttachment()

                call.respond(
                    HttpStatusCode.Created,
                    service.addAttachment(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        entryId =
                            entryId,
                        clientGeneratedId =
                            upload.clientGeneratedId,
                        originalFileName =
                            upload.fileName,
                        contentType =
                            upload.contentType,
                        bytes =
                            upload.bytes,
                    ),
                )
            }

            get(
                "/{entryId}/attachments/{attachmentId}/file"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireUuid(
                        "shiftId"
                    )

                val entryId =
                    call.requireUuid(
                        "entryId"
                    )

                val attachmentId =
                    call.requireUuid(
                        "attachmentId"
                    )

                val (
                    attachment,
                    bytes,
                ) =
                    service.readAttachment(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        entryId =
                            entryId,
                        attachmentId =
                            attachmentId,
                    )

                val safeFileName =
                    attachment.originalFileName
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
                        ContentType.parse(
                            attachment.mimeType
                        ),
                    status =
                        HttpStatusCode.OK,
                )
            }

            delete(
                "/{entryId}/attachments/{attachmentId}"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireUuid(
                        "shiftId"
                    )

                val entryId =
                    call.requireUuid(
                        "entryId"
                    )

                val attachmentId =
                    call.requireUuid(
                        "attachmentId"
                    )

                service.deleteAttachment(
                    companyId =
                        user.companyId,
                    employeeId =
                        user.employeeId,
                    shiftId =
                        shiftId,
                    entryId =
                        entryId,
                    attachmentId =
                        attachmentId,
                )

                call.respond(
                    HttpStatusCode.NoContent,
                    "",
                )
            }
        }
    }
}

private data class DarAttachmentUpload(
    val clientGeneratedId: String?,
    val fileName: String,
    val contentType: String?,
    val bytes: ByteArray,
)

private suspend fun io.ktor.server.application.ApplicationCall
        .receiveDarAttachment():
        DarAttachmentUpload {

    var clientGeneratedId:
            String? =
        null

    var fileName:
            String? =
        null

    var contentType:
            String? =
        null

    var bytes:
            ByteArray? =
        null

    val multipart =
        receiveMultipart()

    multipart.forEachPart {
            part ->

        try {
            if (
                part is
                        PartData.FormItem &&
                part.name ==
                "clientGeneratedId"
            ) {
                clientGeneratedId =
                    part.value
                        .trim()
                        .takeIf {
                            it.isNotEmpty()
                        }
            } else if (
                part is
                        PartData.FileItem &&
                part.name ==
                "file"
            ) {
                fileName =
                    part.originalFileName

                contentType =
                    part.contentType
                        ?.toString()

                /*
                 * Read at most 25 MB + 1 byte. This prevents a client from
                 * forcing an unbounded in-memory multipart allocation.
                 */
                bytes =
                    part.provider()
                        .readRemaining(
                            MobileDarService
                                .MAX_FILE_BYTES +
                                    1L
                        )
                        .readByteArray()
            }
        } finally {
            part.dispose()
        }
    }

    return DarAttachmentUpload(
        clientGeneratedId =
            clientGeneratedId,
        fileName =
            fileName
                ?: throw ValidationException(
                    message =
                        "Attachment file is required.",
                ),
        contentType =
            contentType,
        bytes =
            bytes
                ?: throw ValidationException(
                    message =
                        "Attachment file is required.",
                ),
    )
}

private fun io.ktor.server.application.ApplicationCall
        .requireUuid(
    name: String,
): UUID =
    parameters[
        name
    ]
        ?.let {
            try {
                UUID.fromString(
                    it
                )
            } catch (
                _: IllegalArgumentException
            ) {
                null
            }
        }
        ?: throw ValidationException(
            message =
                "Invalid $name.",
        )
