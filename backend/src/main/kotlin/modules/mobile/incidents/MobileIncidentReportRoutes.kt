package com.modules.mobile.incidents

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

fun Route.mobileIncidentReportRoutes(
    service: MobileIncidentReportService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/mobile/me/shifts/{shiftId}/incident-reports"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireIncidentUuid(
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
                    call.requireIncidentUuid(
                        "shiftId"
                    )

                val request =
                    call.receive<
                            MobileIncidentReportRequest
                            >()

                call.respond(
                    HttpStatusCode.Created,
                    service.createDraft(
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

            put("/{reportId}") {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireIncidentUuid(
                        "shiftId"
                    )

                val reportId =
                    call.requireIncidentUuid(
                        "reportId"
                    )

                val request =
                    call.receive<
                            MobileIncidentReportRequest
                            >()

                call.respond(
                    HttpStatusCode.OK,
                    service.updateDraft(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        reportId =
                            reportId,
                        request =
                            request,
                    ),
                )
            }

            post("/{reportId}/submit") {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireIncidentUuid(
                        "shiftId"
                    )

                val reportId =
                    call.requireIncidentUuid(
                        "reportId"
                    )

                call.respond(
                    HttpStatusCode.OK,
                    service.submit(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        reportId =
                            reportId,
                    ),
                )
            }

            post("/{reportId}/attachments") {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireIncidentUuid(
                        "shiftId"
                    )

                val reportId =
                    call.requireIncidentUuid(
                        "reportId"
                    )

                val upload =
                    call
                        .receiveIncidentAttachment()

                call.respond(
                    HttpStatusCode.Created,
                    service.addAttachment(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        reportId =
                            reportId,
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
                "/{reportId}/attachments/{attachmentId}/file"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireIncidentUuid(
                        "shiftId"
                    )

                val reportId =
                    call.requireIncidentUuid(
                        "reportId"
                    )

                val attachmentId =
                    call.requireIncidentUuid(
                        "attachmentId"
                    )

                val (attachment, bytes) =
                    service.readAttachment(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        reportId =
                            reportId,
                        attachmentId =
                            attachmentId,
                    )

                val safeFileName =
                    attachment.originalFileName
                        .replace(
                            "\"",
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
                "/{reportId}/attachments/{attachmentId}"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.requireIncidentUuid(
                        "shiftId"
                    )

                val reportId =
                    call.requireIncidentUuid(
                        "reportId"
                    )

                val attachmentId =
                    call.requireIncidentUuid(
                        "attachmentId"
                    )

                service.deleteAttachment(
                    companyId =
                        user.companyId,
                    employeeId =
                        user.employeeId,
                    shiftId =
                        shiftId,
                    reportId =
                        reportId,
                    attachmentId =
                        attachmentId,
                )

                call.respond(
                    HttpStatusCode.NoContent,
                )
            }
        }
    }
}

private data class IncidentAttachmentUpload(
    val clientGeneratedId: String?,
    val fileName: String,
    val contentType: String?,
    val bytes: ByteArray,
)

private suspend fun io.ktor.server.application.ApplicationCall
        .receiveIncidentAttachment():
        IncidentAttachmentUpload {
    val multipart =
        receiveMultipart()

    var clientGeneratedId:
            String? =
        null

    var upload:
            IncidentAttachmentUpload? =
        null

    multipart.forEachPart { part ->
        try {
            if (
                part is PartData.FormItem &&
                part.name == "clientGeneratedId"
            ) {
                clientGeneratedId =
                    part.value
                        .trim()
                        .takeIf {
                            it.isNotEmpty()
                        }
            } else if (
                part is PartData.FileItem &&
                part.name == "file"
            ) {
                val fileName =
                    part.originalFileName
                        ?: "attachment"

                val bytes =
                    part.provider()
                        .readRemaining()
                        .readByteArray()

                upload =
                    IncidentAttachmentUpload(
                        clientGeneratedId =
                            clientGeneratedId,
                        fileName =
                            fileName,
                        contentType =
                            part.contentType
                                ?.toString(),
                        bytes =
                            bytes,
                    )
            }
        } finally {
            part.dispose()
        }
    }

    return upload
        ?.copy(
            clientGeneratedId =
                clientGeneratedId,
        )
        ?: throw ValidationException(
            message =
                "A file attachment is required.",
        )
}

private fun io.ktor.server.application.ApplicationCall
        .requireIncidentUuid(
    name: String,
): UUID {
    val raw =
        parameters[name]
            ?: throw ValidationException(
                message =
                    "Missing $name.",
            )

    return try {
        UUID.fromString(raw)
    } catch (
        _: IllegalArgumentException
    ) {
        throw ValidationException(
            message =
                "Invalid $name.",
        )
    }
}
