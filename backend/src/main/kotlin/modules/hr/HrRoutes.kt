package com.modules.hr

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import java.util.UUID

fun Route.hrRoutes(service: HrService, auth: AuthorizationService) {
    authenticate("auth-jwt") {
        route("/api/v1/hr") {
            get("/dashboard") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.dashboard.view"
            ); call.respond(service.dashboard(u.companyId))
            }
            get("/employees/{employeeId}/emergency-contacts") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.emergency_contacts.view"
            ); call.respond(service.contacts(u.companyId, call.parameters["employeeId"].uuid()))
            }
            post("/employees/{employeeId}/emergency-contacts") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.emergency_contacts.manage"
            ); call.respond(
                HttpStatusCode.Created,
                mapOf(
                    "id" to service.addContact(
                        u.companyId,
                        call.parameters["employeeId"].uuid(),
                        u.employeeId,
                        call.receive<SaveEmergencyContactRequest>()
                    )
                )
            )
            }
            delete("/emergency-contacts/{id}") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.emergency_contacts.manage"
            ); service.deleteContact(u.companyId, call.parameters["id"].uuid()); call.respond(HttpStatusCode.NoContent)
            }
            get("/employees/{employeeId}/documents") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.documents.view"
            ); call.respond(
                service.documents(u.companyId, call.parameters["employeeId"].uuid())
            )
            }
            post("/employees/{employeeId}/documents") {
                val u = call.authenticatedUser(); auth.requirePermission(u.employeeId, "hr.documents.manage");
                val p = call.request.queryParameters;
                val f = call.receiveFile(); call.respond(
                HttpStatusCode.Created,
                mapOf(
                    "id" to service.uploadDocument(
                        u.companyId,
                        call.parameters["employeeId"].uuid(),
                        u.employeeId,
                        p["category"] ?: "OTHER",
                        p["title"] ?: f.name,
                        p["description"],
                        p["issuedDate"],
                        p["signedDate"],
                        p["expirationDate"],
                        f.name,
                        f.contentType,
                        f.bytes
                    )
                )
            )
            }
            get("/documents/{id}/file") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.documents.view"
            );
                val f = service.download(
                    u.companyId,
                    call.parameters["id"].uuid()
                ); call.response.header(
                HttpHeaders.ContentDisposition,
                ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, f.fileName)
                    .toString()
            ); call.respondBytes(
                f.bytes,
                runCatching { ContentType.parse(f.contentType) }.getOrDefault(ContentType.Application.OctetStream)
            )
            }
            post("/documents/{id}/archive") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.documents.manage"
            ); service.archive(u.companyId, call.parameters["id"].uuid()); call.respond(HttpStatusCode.NoContent)
            }
            get("/employees/{employeeId}/employment-history") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.employment_history.view"
            ); call.respond(service.history(u.companyId, call.parameters["employeeId"].uuid()))
            }
            post("/employees/{employeeId}/employment-history") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.employment_history.manage"
            ); call.respond(
                HttpStatusCode.Created,
                mapOf(
                    "id" to service.addHistory(
                        u.companyId,
                        call.parameters["employeeId"].uuid(),
                        u.employeeId,
                        call.receive<CreateEmploymentHistoryRequest>()
                    )
                )
            )
            }
            get("/employees/{employeeId}/notes") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.notes.view"
            ); call.respond(service.notes(u.companyId, call.parameters["employeeId"].uuid()))
            }
            post("/employees/{employeeId}/notes") {
                val u = call.authenticatedUser(); auth.requirePermission(u.employeeId, "hr.notes.manage"); call.respond(
                HttpStatusCode.Created,
                mapOf(
                    "id" to service.addNote(
                        u.companyId,
                        call.parameters["employeeId"].uuid(),
                        u.employeeId,
                        call.receive<CreateHrNoteRequest>()
                    )
                )
            )
            }
            get("/employees/{employeeId}/corrective-actions") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.corrective_actions.view"
            ); call.respond(service.actions(u.companyId, call.parameters["employeeId"].uuid()))
            }
            post("/employees/{employeeId}/corrective-actions") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.corrective_actions.manage"
            ); call.respond(
                HttpStatusCode.Created,
                mapOf(
                    "id" to service.addAction(
                        u.companyId,
                        call.parameters["employeeId"].uuid(),
                        u.employeeId,
                        call.receive<CreateCorrectiveActionRequest>()
                    )
                )
            )
            }
            put("/corrective-actions/{id}") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "hr.corrective_actions.manage"
            ); service.updateAction(
                u.companyId,
                call.parameters["id"].uuid(),
                call.receive<UpdateCorrectiveActionRequest>()
            ); call.respond(HttpStatusCode.NoContent)
            }
            get("/employees/{employeeId}/timeline") {
                val u = call.authenticatedUser(); auth.requirePermission(
                u.employeeId,
                "employee.view"
            ); call.respond(service.timeline(u.companyId, call.parameters["employeeId"].uuid()))
            }
        }
    }
}

private fun String?.uuid() = try {
    UUID.fromString(this ?: "")
} catch (_: Exception) {
    throw ValidationException(message = "Invalid UUID.")
}

private data class Upload(val name: String, val contentType: String?, val bytes: ByteArray)

private suspend fun io.ktor.server.application.ApplicationCall.receiveFile(): Upload {
    var x: Upload? = null; receiveMultipart().forEachPart { p ->
        try {
            if (p is PartData.FileItem && p.name == "file") x = Upload(
                p.originalFileName ?: "document",
                p.contentType?.toString(),
                p.provider().readRemaining().readByteArray()
            )
        } finally {
            p.dispose()
        }
    }; return x ?: throw ValidationException(message = "file is required.")
}
