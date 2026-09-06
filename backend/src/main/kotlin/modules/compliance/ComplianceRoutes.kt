package com.modules.compliance

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.*
import kotlinx.io.readByteArray
import io.ktor.utils.io.readRemaining
import io.ktor.utils.io.readByteArray
import java.util.UUID

fun Route.complianceRoutes(service: ComplianceService, authorizationService: AuthorizationService) {
    authenticate("auth-jwt") {
        route("/api/v1/compliance") {
            get("/credential-types") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                call.respond(service.listTypes(user.companyId))
            }
            post("/credential-types") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.update")
                call.respond(HttpStatusCode.Created, service.createType(user.companyId, call.receive<CreateCredentialTypeRequest>()))
            }
            get("/employees/{employeeId}/credentials") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                call.respond(service.listEmployeeCredentials(user.companyId, call.parameters["employeeId"].uuid("employeeId")))
            }
            post("/employee-credentials") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.update")
                call.respond(HttpStatusCode.Created, service.createEmployeeCredential(user.companyId, user.employeeId, call.receive<CreateEmployeeCredentialRequest>()))
            }
            post("/employee-credentials/{credentialId}/document") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "compliance.credential.update",
                )

                val credentialId =
                    call.parameters["credentialId"]
                        .uuid("credentialId")

                val upload =
                    call.receiveCredentialDocumentUpload()

                call.respond(
                    HttpStatusCode.OK,
                    service.uploadCredentialDocument(
                        companyId = user.companyId,
                        credentialId = credentialId,
                        originalFileName = upload.fileName,
                        contentType = upload.contentType,
                        bytes = upload.bytes,
                    ),
                )
            }

            get("/employee-credentials/{credentialId}/document") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "compliance.credential.view",
                )

                val document =
                    service.downloadCredentialDocument(
                        companyId = user.companyId,
                        credentialId =
                            call.parameters["credentialId"]
                                .uuid("credentialId"),
                    )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment
                        .withParameter(
                            ContentDisposition.Parameters.FileName,
                            document.fileName,
                        )
                        .toString(),
                )

                call.respondBytes(
                    bytes = document.bytes,
                    contentType =
                        runCatching {
                            ContentType.parse(
                                document.contentType,
                            )
                        }.getOrDefault(
                            ContentType.Application.OctetStream,
                        ),
                )
            }

            delete("/employee-credentials/{credentialId}/document") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "compliance.credential.update",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.removeCredentialDocument(
                        companyId = user.companyId,
                        credentialId =
                            call.parameters["credentialId"]
                                .uuid("credentialId"),
                    ),
                )
            }

            get("/requirements") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                val location = call.request.queryParameters["locationId"]?.takeIf { it.isNotBlank() }?.uuid("locationId")
                val site = call.request.queryParameters["siteId"]?.takeIf { it.isNotBlank() }?.uuid("siteId")
                call.respond(service.listRequirements(user.companyId, location, site))
            }
            post("/requirements") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.update")
                call.respond(HttpStatusCode.Created, service.createRequirement(user.companyId, user.employeeId, call.receive<CreateAssignmentRequirementRequest>()))
            }
            get("/dashboard") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                call.respond(service.dashboard(user.companyId))
            }
        }
    }
}

private fun String?.uuid(field: String): UUID = try { UUID.fromString(this ?: "") } catch (_: Exception) { throw ValidationException(message = "$field must be a valid UUID.") }


private data class CredentialDocumentUpload(
    val fileName: String?,
    val contentType: String?,
    val bytes: ByteArray,
)

private suspend fun io.ktor.server.application.ApplicationCall
        .receiveCredentialDocumentUpload(): CredentialDocumentUpload {
    var upload: CredentialDocumentUpload? = null
    val multipart = receiveMultipart()

    multipart.forEachPart { part ->
        try {
            if (
                part is PartData.FileItem &&
                part.name == "file"
            ) {
                if (upload != null) {
                    throw ValidationException(
                        message = "Only one Credential document can be uploaded at a time.",
                    )
                }

                val bytes =
                    part.provider()
                        .readRemaining(
                            ComplianceService.MAX_DOCUMENT_BYTES + 1L,
                        )
                        .readByteArray()

                upload =
                    CredentialDocumentUpload(
                        fileName = part.originalFileName,
                        contentType = part.contentType?.toString(),
                        bytes = bytes,
                    )
            }
        } finally {
            part.dispose()
        }
    }

    return upload ?: throw ValidationException(
        message = "Credential document file is required.",
    )
}
