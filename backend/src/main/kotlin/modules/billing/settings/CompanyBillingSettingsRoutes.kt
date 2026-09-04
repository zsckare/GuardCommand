package com.modules.billing.settings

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
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.utils.io.readByteArray
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray

fun Route.companyBillingSettingsRoutes(
    service: CompanyBillingSettingsService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/billing/settings") {
            get {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.settings.view",
                )
                call.respond(HttpStatusCode.OK, service.get(user.companyId))
            }

            put {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.settings.update",
                )
                call.respond(
                    HttpStatusCode.OK,
                    service.update(
                        companyId = user.companyId,
                        request = call.receive<UpdateCompanyBillingSettingsRequest>(),
                    ),
                )
            }

            get("/logo") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.settings.view",
                )

                val logo = service.readLogo(user.companyId)
                val safeName = logo.fileName
                    .replace("\"", "")
                    .replace("\r", "")
                    .replace("\n", "")
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"$safeName\"",
                )
                call.respondBytes(
                    bytes = logo.bytes,
                    contentType = ContentType.parse(logo.mimeType),
                    status = HttpStatusCode.OK,
                )
            }

            post("/logo") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.settings.update",
                )

                val upload = call.receiveBillingLogoUpload()
                call.respond(
                    HttpStatusCode.OK,
                    service.uploadLogo(
                        companyId = user.companyId,
                        originalFileName = upload.fileName,
                        contentType = upload.contentType,
                        bytes = upload.bytes,
                    ),
                )
            }

            delete("/logo") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.settings.update",
                )
                call.respond(
                    HttpStatusCode.OK,
                    service.removeLogo(user.companyId),
                )
            }
        }
    }
}

private data class BillingLogoUpload(
    val fileName: String?,
    val contentType: String?,
    val bytes: ByteArray,
)

private suspend fun io.ktor.server.application.ApplicationCall
        .receiveBillingLogoUpload(): BillingLogoUpload {
    var upload: BillingLogoUpload? = null
    val multipart = receiveMultipart()

    multipart.forEachPart { part ->
        try {
            if (part is PartData.FileItem && part.name == "file") {
                if (upload != null) {
                    throw ValidationException(
                        message = "Only one logo image can be uploaded at a time.",
                    )
                }

                val bytes = part.provider()
                    .readRemaining(CompanyBillingSettingsService.MAX_LOGO_BYTES + 1L)
                    .readByteArray()

                upload = BillingLogoUpload(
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
        message = "Logo image is required.",
    )
}
