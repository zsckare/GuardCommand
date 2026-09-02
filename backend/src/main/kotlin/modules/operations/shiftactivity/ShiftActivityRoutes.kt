package com.modules.operations.shiftactivity

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.security.authenticatedUser
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.UUID

fun Route.shiftActivityRoutes(
    service: ShiftActivityService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/operations/shift-activity") {
            get {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.view",
                )

                val query = call.request.queryParameters

                val from = query["from"]?.toLocalDateTime("from")
                    ?: required("from")
                val to = query["to"]?.toLocalDateTime("to")
                    ?: required("to")

                val status = query["status"]?.let { raw ->
                    try {
                        ShiftLifecycleStatus.valueOf(raw.trim().uppercase())
                    } catch (_: IllegalArgumentException) {
                        throw ValidationException(
                            message = "Invalid Shift Activity status.",
                            details = mapOf("status" to "invalid"),
                        )
                    }
                }

                val result = service.find(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    from = from,
                    to = to,
                    branchId = query["branchId"]?.toUUID("branchId"),
                    clientId = query["clientId"]?.toUUID("clientId"),
                    locationId = query["locationId"]?.toUUID("locationId"),
                    siteId = query["siteId"]?.toUUID("siteId"),
                    employeeId = query["employeeId"]?.toUUID("employeeId"),
                    lifecycleStatus = status,
                    page = query["page"]?.toPositiveInt("page") ?: 1,
                    pageSize = query["pageSize"]?.toPositiveInt("pageSize") ?: 50,
                )

                call.respond(HttpStatusCode.OK, result)
            }


            /** Read-only DAR entries for one Shift Activity record. */
            get("/{shiftId}/dar") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.view",
                )

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId")
                    ?: required("shiftId")

                call.respond(
                    HttpStatusCode.OK,
                    service.findDar(
                        companyId = user.companyId,
                        requestingEmployeeId = user.employeeId,
                        shiftId = shiftId,
                    ),
                )
            }



            /** Downloads the complete DAR for this Shift as a PDF report. */
            get("/{shiftId}/dar/report.pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val report = service.generateDarPdfReport(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"${report.fileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = report.bytes,
                    contentType = ContentType.Application.Pdf,
                    status = HttpStatusCode.OK,
                )
            }

            /** Downloads all Incident reports for this Shift as one PDF. */
            get("/{shiftId}/incidents/report.pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val report = service.generateIncidentPdfReport(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"${report.fileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = report.bytes,
                    contentType = ContentType.Application.Pdf,
                    status = HttpStatusCode.OK,
                )
            }



            /** Downloads Patrol execution for this Shift as a PDF. */
            /** Descarga la ejecución de Patrols de este Shift como PDF. */
            get("/{shiftId}/patrols/report.pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val report = service.generatePatrolPdfReport(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"${report.fileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = report.bytes,
                    contentType = ContentType.Application.Pdf,
                    status = HttpStatusCode.OK,
                )
            }

            /** Downloads Task execution for this Shift as a PDF. */
            /** Descarga la ejecución de Tasks de este Shift como PDF. */
            get("/{shiftId}/tasks/report.pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val report = service.generateTaskPdfReport(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"${report.fileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = report.bytes,
                    contentType = ContentType.Application.Pdf,
                    status = HttpStatusCode.OK,
                )
            }

            /** Downloads the complete Shift Activity overview as a PDF. */
            /** Descarga el overview completo de Shift Activity como PDF. */
            get("/{shiftId}/overview/report.pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val report = service.generateOverviewPdfReport(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"${report.fileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = report.bytes,
                    contentType = ContentType.Application.Pdf,
                    status = HttpStatusCode.OK,
                )
            }

            /** Streams one DAR attachment inline for authenticated Operations users. */
            get("/{shiftId}/dar/attachments/{attachmentId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val attachmentId = call.parameters["attachmentId"]?.toUUID("attachmentId") ?: required("attachmentId")
                val attachment = service.readDarAttachment(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                    attachmentId = attachmentId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"${attachment.originalFileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = attachment.bytes,
                    contentType = ContentType.parse(attachment.mimeType),
                    status = HttpStatusCode.OK,
                )
            }

            /** Streams one Incident attachment inline for authenticated Operations users. */
            get("/{shiftId}/incidents/attachments/{attachmentId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val attachmentId = call.parameters["attachmentId"]?.toUUID("attachmentId") ?: required("attachmentId")
                val attachment = service.readIncidentAttachment(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                    attachmentId = attachmentId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"${attachment.originalFileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = attachment.bytes,
                    contentType = ContentType.parse(attachment.mimeType),
                    status = HttpStatusCode.OK,
                )
            }

            get("/{shiftId}/incidents") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")
                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                call.respond(HttpStatusCode.OK, service.findIncidents(user.companyId, user.employeeId, shiftId))
            }

            get("/{shiftId}/patrols") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")
                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                call.respond(HttpStatusCode.OK, service.findPatrols(user.companyId, user.employeeId, shiftId))
            }

            get("/{shiftId}/tasks") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")
                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                call.respond(HttpStatusCode.OK, service.findTasks(user.companyId, user.employeeId, shiftId))
            }

            /** Streams one Task execution photo inline for Operations users. */
            get("/{shiftId}/tasks/{taskId}/attachments/{attachmentId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val taskId = call.parameters["taskId"]?.toUUID("taskId") ?: required("taskId")
                val attachmentId = call.parameters["attachmentId"]?.toUUID("attachmentId") ?: required("attachmentId")

                val attachment = service.readTaskAttachment(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                    taskId = taskId,
                    attachmentId = attachmentId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"${attachment.originalFileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = attachment.bytes,
                    contentType = ContentType.parse(attachment.mimeType),
                    status = HttpStatusCode.OK,
                )
            }

            /** Streams one Patrol checkpoint execution photo inline. */
            get("/{shiftId}/patrols/{patrolId}/checkpoints/{checkpointId}/attachments/{attachmentId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.view")

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId") ?: required("shiftId")
                val patrolId = call.parameters["patrolId"]?.toUUID("patrolId") ?: required("patrolId")
                val checkpointId = call.parameters["checkpointId"]?.toUUID("checkpointId") ?: required("checkpointId")
                val attachmentId = call.parameters["attachmentId"]?.toUUID("attachmentId") ?: required("attachmentId")

                val attachment = service.readPatrolCheckpointAttachment(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                    patrolId = patrolId,
                    checkpointId = checkpointId,
                    attachmentId = attachmentId,
                )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"${attachment.originalFileName.safeHeaderFileName()}\"",
                )
                call.respondBytes(
                    bytes = attachment.bytes,
                    contentType = ContentType.parse(attachment.mimeType),
                    status = HttpStatusCode.OK,
                )
            }

            /** Read-only administrative detail for one operational Shift. */
            get("/{shiftId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.view",
                )

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId")
                    ?: required("shiftId")

                val result = service.findDetail(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.respond(HttpStatusCode.OK, result)
            }
        }
    }
}

private fun required(field: String): Nothing =
    throw ValidationException(
        message = "$field is required.",
        details = mapOf(field to "required"),
    )

private fun String.toLocalDateTime(field: String): LocalDateTime =
    try {
        LocalDateTime.parse(this)
    } catch (_: DateTimeParseException) {
        throw ValidationException(
            message = "$field must be a valid local date and time.",
            details = mapOf(field to "invalid"),
        )
    }

private fun String.toUUID(field: String): UUID =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        throw ValidationException(
            message = "$field must be a valid UUID.",
            details = mapOf(field to "invalid"),
        )
    }

private fun String.toPositiveInt(field: String): Int =
    toIntOrNull()?.takeIf { it > 0 }
        ?: throw ValidationException(
            message = "$field must be a positive integer.",
            details = mapOf(field to "invalid"),
        )


private fun String.safeHeaderFileName(): String =
    replace("\"", "")
        .replace("\r", "")
        .replace("\n", "")
