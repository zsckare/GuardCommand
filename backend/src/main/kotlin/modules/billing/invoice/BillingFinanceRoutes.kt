package com.modules.billing.invoice

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import java.util.UUID

fun Route.billingFinanceRoutes(
    service: BillingFinanceService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/billing") {
            get("/accounts-receivable") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "billing.payment.view")
                call.respond(HttpStatusCode.OK, service.accountsReceivable(user.companyId))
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
        }
    }
}

private fun String?.uuid(field: String): UUID =
    try { UUID.fromString(this ?: "") }
    catch (_: IllegalArgumentException) { throw ValidationException(message = "Invalid $field.") }
