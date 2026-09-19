package com.modules.training

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.utils.io.readRemaining
import io.ktor.utils.io.readByteArray
import kotlinx.io.readByteArray
import java.util.UUID

fun Route.trainingRoutes(service: TrainingService, authorizationService: AuthorizationService) {
    authenticate("auth-jwt") {
        route("/api/v1/training") {
            get("/courses") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.view"
            ); call.respond(service.listCourses(u.companyId))
            }
            post("/courses") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.manage"
            ); call.respond(
                HttpStatusCode.Created,
                service.createCourse(u.companyId, call.receive<CreateTrainingCourseRequest>())
            )
            }
            get("/employees/{employeeId}") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.view"
            ); call.respond(service.listEmployeeTraining(u.companyId, call.parameters["employeeId"].uuid("employeeId")))
            }
            post("/assignments") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.manage"
            ); call.respond(
                HttpStatusCode.Created,
                service.assign(u.companyId, u.employeeId, call.receive<AssignTrainingRequest>())
            )
            }
            put("/assignments/{assignmentId}") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.manage"
            ); call.respond(
                service.update(
                    u.companyId,
                    call.parameters["assignmentId"].uuid("assignmentId"),
                    call.receive<UpdateEmployeeTrainingRequest>()
                )
            )
            }
            get("/requirements") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.view"
            ); call.respond(service.listRequirements(u.companyId))
            }
            post("/requirements") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.manage"
            ); call.respond(
                HttpStatusCode.Created,
                service.createRequirement(u.companyId, u.employeeId, call.receive<CreateTrainingRequirementRequest>())
            )
            }
            get("/dashboard") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.view"
            ); call.respond(service.dashboard(u.companyId))
            }
            post("/assignments/{assignmentId}/document") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.manage"
            );
                val upload = call.receiveTrainingUpload(); call.respond(
                service.uploadDocument(
                    u.companyId,
                    call.parameters["assignmentId"].uuid("assignmentId"),
                    upload.fileName,
                    upload.contentType,
                    upload.bytes
                )
            )
            }
            get("/assignments/{assignmentId}/document") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(u.employeeId, "training.view");
                val d = service.downloadDocument(
                    u.companyId,
                    call.parameters["assignmentId"].uuid("assignmentId")
                ); call.response.header(
                HttpHeaders.ContentDisposition,
                ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, d.fileName)
                    .toString()
            ); call.respondBytes(
                d.bytes,
                runCatching { ContentType.parse(d.contentType) }.getOrDefault(ContentType.Application.OctetStream)
            )
            }
            delete("/assignments/{assignmentId}/document") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "training.manage"
            ); call.respond(service.removeDocument(u.companyId, call.parameters["assignmentId"].uuid("assignmentId")))
            }
        }
        get("/api/v1/mobile/me/training") {
            val u = call.authenticatedUser(); call.respond(
            service.listEmployeeTraining(
                u.companyId,
                u.employeeId
            )
        )
        }
    }
}

private fun String?.uuid(field: String) = try {
    UUID.fromString(this ?: "")
} catch (_: Exception) {
    throw ValidationException(message = "$field must be a valid UUID.")
}

private data class TrainingUpload(val fileName: String?, val contentType: String?, val bytes: ByteArray)

private suspend fun io.ktor.server.application.ApplicationCall.receiveTrainingUpload(): TrainingUpload {
    var upload: TrainingUpload? = null; receiveMultipart().forEachPart { part ->
        try {
            if (part is PartData.FileItem && part.name == "file") {
                if (upload != null) throw ValidationException(message = "Only one file is allowed."); upload =
                    TrainingUpload(
                        part.originalFileName,
                        part.contentType?.toString(),
                        part.provider().readRemaining().readByteArray()
                    )
            }
        } finally {
            part.dispose()
        }
    }; return upload ?: throw ValidationException(message = "file is required.")
}
