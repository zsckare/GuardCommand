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
import io.ktor.server.routing.*
import java.util.UUID

fun Route.billingFinanceRoutes(
    service: BillingFinanceService,
    pdfService: BillingFinancePdfService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/billing") {
            get("/accounts-receivable") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.payment.view")
                call.respond(
                    HttpStatusCode.OK,
                    service.accountsReceivable(
                        companyId = user.companyId,
                        clientId = call.request.queryParameters["clientId"],
                        periodFrom = call.request.queryParameters["periodFrom"],
                        periodTo = call.request.queryParameters["periodTo"],
                        agingBucket = call.request.queryParameters["agingBucket"],
                        search = call.request.queryParameters["search"],
                    ),
                )
            }

            get("/invoice-runs/{runId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.invoice.view")
                call.respond(HttpStatusCode.OK, service.runDetail(user.companyId, call.parameters["runId"].uuid("runId")))
            }

            get("/invoices/{invoiceId}/payments") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.payment.view")
                call.respond(service.payments(user.companyId, call.parameters["invoiceId"].uuid("invoiceId")))
            }
            get("/invoices/{invoiceId}/payment-summary") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.payment.view")
                call.respond(service.summary(user.companyId, call.parameters["invoiceId"].uuid("invoiceId")))
            }
            post("/invoices/{invoiceId}/payments") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.payment.create")
                call.respond(HttpStatusCode.Created, service.createPayment(user.companyId, call.parameters["invoiceId"].uuid("invoiceId"), user.employeeId, call.receive<CreateInvoicePaymentRequest>()))
            }
            delete("/payments/{paymentId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.payment.delete")
                service.deletePayment(user.companyId, call.parameters["paymentId"].uuid("paymentId"))
                call.respond(HttpStatusCode.OK, mapOf("deleted" to true))
            }

            get("/payments/{paymentId}/receipt.pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.payment.view")
                val document = pdfService.renderPaymentReceipt(
                    companyId = user.companyId,
                    paymentId = call.parameters["paymentId"].uuid("paymentId"),
                )
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"${document.fileName.safeFileName()}\"",
                )
                call.respondBytes(
                    bytes = document.bytes,
                    contentType = ContentType.Application.Pdf,
                    status = HttpStatusCode.OK,
                )
            }

            get("/invoices/{invoiceId}/collection-activities") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.collections.view")
                call.respond(
                    service.collectionActivities(
                        user.companyId,
                        call.parameters["invoiceId"].uuid("invoiceId"),
                    )
                )
            }
            post("/invoices/{invoiceId}/collection-activities") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.collections.manage")
                call.respond(
                    HttpStatusCode.Created,
                    service.createCollectionActivity(
                        companyId = user.companyId,
                        invoiceId = call.parameters["invoiceId"].uuid("invoiceId"),
                        employeeId = user.employeeId,
                        request = call.receive<CreateArCollectionActivityRequest>(),
                    )
                )
            }

            get("/invoices/{invoiceId}/credit-memos") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.credit.view")
                call.respond(service.creditMemos(user.companyId, call.parameters["invoiceId"].uuid("invoiceId")))
            }
            post("/invoices/{invoiceId}/credit-memos") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.credit.create")
                call.respond(HttpStatusCode.Created, service.createCreditMemo(user.companyId, call.parameters["invoiceId"].uuid("invoiceId"), user.employeeId, call.receive<CreateCreditMemoRequest>()))
            }
            patch("/credit-memos/{creditMemoId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.credit.update")
                call.respond(service.updateCreditMemo(user.companyId, call.parameters["creditMemoId"].uuid("creditMemoId"), call.receive<UpdateCreditMemoRequest>()))
            }
            post("/credit-memos/{creditMemoId}/finalize") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.credit.finalize")
                call.respond(service.finalizeCreditMemo(user.companyId, call.parameters["creditMemoId"].uuid("creditMemoId"), user.employeeId))
            }
            post("/credit-memos/{creditMemoId}/void") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.credit.void")
                call.respond(service.voidCreditMemo(user.companyId, call.parameters["creditMemoId"].uuid("creditMemoId")))
            }
            delete("/credit-memos/{creditMemoId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.credit.update")
                service.deleteCreditMemo(user.companyId, call.parameters["creditMemoId"].uuid("creditMemoId"))
                call.respond(HttpStatusCode.OK, mapOf("deleted" to true))
            }

            get("/credit-memos/{creditMemoId}/pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.credit.view")
                val document = pdfService.renderCreditMemo(
                    companyId = user.companyId,
                    creditMemoId = call.parameters["creditMemoId"].uuid("creditMemoId"),
                )
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"${document.fileName.safeFileName()}\"",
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

private fun String?.uuid(field: String): UUID =
    try { UUID.fromString(this ?: "") }
    catch (_: IllegalArgumentException) { throw ValidationException(message = "Invalid $field.") }

private fun String.safeFileName(): String = replace("\"", "").replace("\r", "").replace("\n", "")
