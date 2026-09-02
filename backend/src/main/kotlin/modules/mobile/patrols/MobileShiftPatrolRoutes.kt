package com.modules.patrols

import com.common.ValidationException
import com.security.authenticatedUser
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receiveMultipart
import io.ktor.server.request.receiveNullable
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import java.util.UUID

/** Employee self-service Patrol execution API. */
fun Route.mobileShiftPatrolRoutes(
    service: MobileShiftPatrolService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/mobile/me/shifts/{shiftId}/patrols") {
            get {
                val user = call.authenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    service.findForEmployee(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                    ),
                )
            }

            post("/{patrolId}/start") {
                val user = call.authenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    service.start(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                        patrolId = call.requireMobilePatrolUuid("patrolId"),
                    ),
                )
            }

            post("/{patrolId}/checkpoints/{checkpointId}/complete") {
                val user = call.authenticatedUser()
                val request =
                    call.receiveNullable<ShiftPatrolCheckpointResolutionRequest>()
                        ?: ShiftPatrolCheckpointResolutionRequest()

                call.respond(
                    HttpStatusCode.OK,
                    service.completeCheckpoint(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                        patrolId = call.requireMobilePatrolUuid("patrolId"),
                        checkpointId = call.requireMobilePatrolUuid("checkpointId"),
                        request = request,
                    ),
                )
            }

            post("/{patrolId}/checkpoints/{checkpointId}/skip") {
                val user = call.authenticatedUser()
                val request =
                    call.receiveNullable<ShiftPatrolCheckpointResolutionRequest>()
                        ?: ShiftPatrolCheckpointResolutionRequest()

                call.respond(
                    HttpStatusCode.OK,
                    service.skipCheckpoint(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                        patrolId = call.requireMobilePatrolUuid("patrolId"),
                        checkpointId = call.requireMobilePatrolUuid("checkpointId"),
                        request = request,
                    ),
                )
            }

            post("/{patrolId}/complete") {
                val user = call.authenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    service.complete(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                        patrolId = call.requireMobilePatrolUuid("patrolId"),
                    ),
                )
            }

            get("/{patrolId}/checkpoints/{checkpointId}/attachments") {
                val user = call.authenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    service.findCheckpointAttachments(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                        patrolId = call.requireMobilePatrolUuid("patrolId"),
                        checkpointId = call.requireMobilePatrolUuid("checkpointId"),
                    ),
                )
            }

            post("/{patrolId}/checkpoints/{checkpointId}/attachments") {
                val user = call.authenticatedUser()
                val upload = call.receivePatrolPhoto()

                call.respond(
                    HttpStatusCode.Created,
                    service.addCheckpointAttachment(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                        patrolId = call.requireMobilePatrolUuid("patrolId"),
                        checkpointId = call.requireMobilePatrolUuid("checkpointId"),
                        clientGeneratedId = upload.clientGeneratedId,
                        originalFileName = upload.fileName,
                        contentType = upload.contentType,
                        bytes = upload.bytes,
                    ),
                )
            }

            get("/{patrolId}/checkpoints/{checkpointId}/attachments/{attachmentId}/file") {
                val user = call.authenticatedUser()
                val (attachment, bytes) =
                    service.readCheckpointAttachment(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireMobilePatrolUuid("shiftId"),
                        patrolId = call.requireMobilePatrolUuid("patrolId"),
                        checkpointId = call.requireMobilePatrolUuid("checkpointId"),
                        attachmentId = call.requireMobilePatrolUuid("attachmentId"),
                    )

                call.response.headers.append(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"${attachment.originalFileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = bytes,
                    contentType = ContentType.parse(attachment.mimeType),
                    status = HttpStatusCode.OK,
                )
            }

            delete("/{patrolId}/checkpoints/{checkpointId}/attachments/{attachmentId}") {
                val user = call.authenticatedUser()
                service.deleteCheckpointAttachment(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = call.requireMobilePatrolUuid("shiftId"),
                    patrolId = call.requireMobilePatrolUuid("patrolId"),
                    checkpointId = call.requireMobilePatrolUuid("checkpointId"),
                    attachmentId = call.requireMobilePatrolUuid("attachmentId"),
                )
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

private data class PatrolPhotoUpload(
    val clientGeneratedId: String?,
    val fileName: String,
    val contentType: String?,
    val bytes: ByteArray,
)

private suspend fun io.ktor.server.application.ApplicationCall.receivePatrolPhoto(): PatrolPhotoUpload {
    var clientGeneratedId: String? = null
    var fileName: String? = null
    var contentType: String? = null
    var bytes: ByteArray? = null

    val multipart = receiveMultipart()
    multipart.forEachPart { part ->
        try {
            when {
                part is PartData.FormItem && part.name == "clientGeneratedId" ->
                    clientGeneratedId = part.value.trim().takeIf { it.isNotEmpty() }

                part is PartData.FileItem && part.name == "file" -> {
                    fileName = part.originalFileName
                    contentType = part.contentType?.toString()
                    bytes = part.provider()
                        .readRemaining(MobileShiftPatrolService.MAX_PHOTO_BYTES + 1L)
                        .readByteArray()
                }
            }
        } finally {
            part.dispose()
        }
    }

    return PatrolPhotoUpload(
        clientGeneratedId = clientGeneratedId,
        fileName = fileName
            ?: throw ValidationException(message = "Photo file is required."),
        contentType = contentType,
        bytes = bytes
            ?: throw ValidationException(message = "Photo file is required."),
    )
}

private fun io.ktor.server.application.ApplicationCall.requireMobilePatrolUuid(
    name: String,
): UUID {
    val raw = parameters[name]
        ?: throw ValidationException(message = "Missing $name.")

    return try {
        UUID.fromString(raw)
    } catch (_: IllegalArgumentException) {
        throw ValidationException(message = "Invalid $name.")
    }
}

private fun String.safeHeaderFileName(): String =
    replace("\"", "")
        .replace("\r", "")
        .replace("\n", "")
