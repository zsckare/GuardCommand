package com.modules.tasks

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.request.receiveNullable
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

fun Route.shiftTaskRoutes(
    service: ShiftTaskService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/schedule/shifts/{shiftId}/tasks") {
            get {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.view",
                )
                call.respond(
                    HttpStatusCode.OK,
                    service.findForAdmin(
                        companyId = user.companyId,
                        shiftId = call.requireTaskUuid("shiftId"),
                    ),
                )
            }

            post {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.update",
                )
                call.respond(
                    HttpStatusCode.Created,
                    service.createForAdmin(
                        companyId = user.companyId,
                        shiftId = call.requireTaskUuid("shiftId"),
                        actorEmployeeId = user.employeeId,
                        request = call.receive<ShiftTaskUpsertRequest>(),
                    ),
                )
            }

            put("/{taskId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.update",
                )
                call.respond(
                    HttpStatusCode.OK,
                    service.updateForAdmin(
                        companyId = user.companyId,
                        shiftId = call.requireTaskUuid("shiftId"),
                        taskId = call.requireTaskUuid("taskId"),
                        actorEmployeeId = user.employeeId,
                        request = call.receive<ShiftTaskUpsertRequest>(),
                    ),
                )
            }

            delete("/{taskId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.update",
                )
                service.deleteForAdmin(
                    companyId = user.companyId,
                    shiftId = call.requireTaskUuid("shiftId"),
                    taskId = call.requireTaskUuid("taskId"),
                )
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

/** Mobile Task execution API, including photo evidence. */
fun Route.mobileShiftTaskRoutes(
    service: ShiftTaskService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/mobile/me/shifts/{shiftId}/tasks") {
            get {
                val user = call.authenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    service.findForEmployee(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireTaskUuid("shiftId"),
                    ),
                )
            }

            post("/{taskId}/complete") {
                val user = call.authenticatedUser()
                val request =
                    call.receiveNullable<ShiftTaskCompletionRequest>()
                        ?: ShiftTaskCompletionRequest()

                call.respond(
                    HttpStatusCode.OK,
                    service.setEmployeeCompletion(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireTaskUuid("shiftId"),
                        taskId = call.requireTaskUuid("taskId"),
                        completed = true,
                        request = request,
                    ),
                )
            }

            post("/{taskId}/reopen") {
                val user = call.authenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    service.setEmployeeCompletion(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireTaskUuid("shiftId"),
                        taskId = call.requireTaskUuid("taskId"),
                        completed = false,
                    ),
                )
            }

            get("/{taskId}/attachments") {
                val user = call.authenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    service.findAttachmentsForEmployee(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireTaskUuid("shiftId"),
                        taskId = call.requireTaskUuid("taskId"),
                    ),
                )
            }

            post("/{taskId}/attachments") {
                val user = call.authenticatedUser()
                val upload = call.receiveTaskPhoto()

                call.respond(
                    HttpStatusCode.Created,
                    service.addAttachment(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireTaskUuid("shiftId"),
                        taskId = call.requireTaskUuid("taskId"),
                        clientGeneratedId = upload.clientGeneratedId,
                        originalFileName = upload.fileName,
                        contentType = upload.contentType,
                        bytes = upload.bytes,
                    ),
                )
            }

            get("/{taskId}/attachments/{attachmentId}/file") {
                val user = call.authenticatedUser()
                val (attachment, bytes) =
                    service.readAttachment(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        shiftId = call.requireTaskUuid("shiftId"),
                        taskId = call.requireTaskUuid("taskId"),
                        attachmentId = call.requireTaskUuid("attachmentId"),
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

            delete("/{taskId}/attachments/{attachmentId}") {
                val user = call.authenticatedUser()
                service.deleteAttachment(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = call.requireTaskUuid("shiftId"),
                    taskId = call.requireTaskUuid("taskId"),
                    attachmentId = call.requireTaskUuid("attachmentId"),
                )
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

private data class TaskPhotoUpload(
    val clientGeneratedId: String?,
    val fileName: String,
    val contentType: String?,
    val bytes: ByteArray,
)

private suspend fun io.ktor.server.application.ApplicationCall.receiveTaskPhoto(): TaskPhotoUpload {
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
                        .readRemaining(ShiftTaskService.MAX_PHOTO_BYTES + 1L)
                        .readByteArray()
                }
            }
        } finally {
            part.dispose()
        }
    }

    return TaskPhotoUpload(
        clientGeneratedId = clientGeneratedId,
        fileName = fileName
            ?: throw ValidationException(message = "Photo file is required."),
        contentType = contentType,
        bytes = bytes
            ?: throw ValidationException(message = "Photo file is required."),
    )
}

private fun io.ktor.server.application.ApplicationCall.requireTaskUuid(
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
