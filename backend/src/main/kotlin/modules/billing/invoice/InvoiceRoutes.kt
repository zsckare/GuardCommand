package com.modules.billing.invoice

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

fun Route.invoiceRoutes(
    service: InvoiceService,
    pdfService: InvoicePdfService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/billing") {

            get("/invoices") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.view",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.list(
                        companyId = user.companyId,
                        status = call.request.queryParameters["status"],
                        clientId = call.request.queryParameters["clientId"],
                        periodFrom = call.request.queryParameters["periodFrom"],
                        periodTo = call.request.queryParameters["periodTo"],
                    ),
                )
            }

            get("/invoice-runs") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.view",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.listRuns(user.companyId),
                )
            }

            post("/invoices/generate") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.generate",
                )

                val response =
                    service.generate(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        request = call.receive<GenerateInvoicesRequest>(),
                    )

                call.respond(
                    HttpStatusCode.Created,
                    response,
                )
            }

            get("/invoices/{invoiceId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.view",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.findDetail(
                        companyId = user.companyId,
                        invoiceId =
                            call.parameters["invoiceId"]
                                .toUuidOrThrow("invoiceId"),
                    ),
                )
            }

            patch("/invoices/{invoiceId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.update",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.updateDraft(
                        companyId = user.companyId,
                        invoiceId =
                            call.parameters["invoiceId"]
                                .toUuidOrThrow("invoiceId"),
                        request = call.receive<UpdateInvoiceRequest>(),
                    ),
                )
            }

            delete("/invoices/{invoiceId}/lines/{lineId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.update",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.deleteAdditionalItemLine(
                        companyId = user.companyId,
                        invoiceId =
                            call.parameters["invoiceId"]
                                .toUuidOrThrow("invoiceId"),
                        lineId =
                            call.parameters["lineId"]
                                .toUuidOrThrow("lineId"),
                    ),
                )
            }

            post("/invoices/{invoiceId}/finalize") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.finalize",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.finalize(
                        companyId = user.companyId,
                        invoiceId =
                            call.parameters["invoiceId"]
                                .toUuidOrThrow("invoiceId"),
                        employeeId = user.employeeId,
                    ),
                )
            }

            post("/invoices/{invoiceId}/void") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.void",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.void(
                        companyId = user.companyId,
                        invoiceId =
                            call.parameters["invoiceId"]
                                .toUuidOrThrow("invoiceId"),
                    ),
                )
            }

            get("/invoices/{invoiceId}/pdf") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.invoice.view",
                )

                val document =
                    pdfService.render(
                        companyId = user.companyId,
                        invoiceId =
                            call.parameters["invoiceId"]
                                .toUuidOrThrow("invoiceId"),
                    )

                val safeFileName =
                    document.fileName
                        .replace("\"", "")
                        .replace("\r", "")
                        .replace("\n", "")

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"$safeFileName\"",
                )

                call.respondBytes(
                    bytes = document.bytes,
                    contentType = ContentType.Application.Pdf,
                    status = HttpStatusCode.OK,
                )
            }
        }
    }
}

private fun String?.toUuidOrThrow(
    field: String,
): UUID =
    try {
        UUID.fromString(this ?: "")
    } catch (_: IllegalArgumentException) {
        throw ValidationException(
            message = "Invalid $field.",
            details = mapOf(
                field to "invalid_format"
            ),
        )
    }
