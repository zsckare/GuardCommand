package com.modules.payroll.core

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.*
import java.util.UUID

fun Route.payrollCoreRoutes(
    service: PayrollService,
    authorizationService: AuthorizationService,
    pdfService: PayrollRegisterPdfService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/payroll") {
            get("/pay-rates") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.rate.view")
                val employeeId = call.request.queryParameters["employeeId"].uuid("employeeId")
                call.respond(service.listPayRates(user.companyId, employeeId))
            }
            post("/pay-rates") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.rate.update")
                call.respond(
                    HttpStatusCode.Created,
                    service.createPayRate(user.companyId, user.employeeId, call.receive<CreatePayRateRequest>())
                )
            }
            get("/settings") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.period.view")
                call.respond(service.getSettings(user.companyId))
            }
            put("/settings") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.period.create")
                call.respond(service.updateSettings(user.companyId, call.receive<UpdatePayrollSettingsRequest>()))
            }
            get("/periods") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.period.view")
                call.respond(service.listPeriods(user.companyId))
            }
            get("/periods/{periodId}/readiness") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.view")
                call.respond(service.readiness(user.companyId, call.parameters["periodId"].uuid("periodId")))
            }
            post("/periods") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.period.create")
                call.respond(
                    HttpStatusCode.Created,
                    service.createPeriod(user.companyId, user.employeeId, call.receive<CreatePayrollPeriodRequest>())
                )
            }
            get("/dashboard") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.view")
                call.respond(service.dashboard(user.companyId))
            }
            get("/runs") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.view")
                call.respond(service.listRuns(user.companyId))
            }
            post("/runs") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.create")
                call.respond(
                    HttpStatusCode.Created,
                    service.generateRun(user.companyId, user.employeeId, call.receive<GeneratePayrollRunRequest>())
                )
            }
            get("/runs/{runId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.view")
                call.respond(service.findRun(user.companyId, call.parameters["runId"].uuid("runId")))
            }
            post("/runs/{runId}/review") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.update")
                call.respond(service.review(user.companyId, call.parameters["runId"].uuid("runId"), user.employeeId))
            }
            post("/runs/{runId}/employees/{employeeId}/adjustments") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.update")
                call.respond(
                    HttpStatusCode.Created,
                    service.addAdjustment(
                        user.companyId,
                        call.parameters["runId"].uuid("runId"),
                        call.parameters["employeeId"].uuid("employeeId"),
                        user.employeeId,
                        call.receive<CreatePayrollAdjustmentRequest>(),
                    ),
                )
            }
            get("/runs/{runId}/validation") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.view")
                call.respond(service.validateRun(user.companyId, call.parameters["runId"].uuid("runId")))
            }
            get("/runs/{runId}/finalization-summary") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.view")
                call.respond(service.finalizationSummary(user.companyId, call.parameters["runId"].uuid("runId")))
            }
            get("/employees/{employeeId}/history") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.view")
                call.respond(service.employeeHistory(user.companyId, call.parameters["employeeId"].uuid("employeeId")))
            }
            post("/runs/{runId}/finalize") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.finalize")
                call.respond(service.finalize(user.companyId, call.parameters["runId"].uuid("runId"), user.employeeId))
            }
            post("/runs/{runId}/void") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.run.finalize")
                call.respond(service.void(user.companyId, call.parameters["runId"].uuid("runId"), user.employeeId, call.receive<VoidPayrollRunRequest>()))
            }
            get("/runs/{runId}/register.pdf") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.export")
                val document = service.exportRegisterPdf(
                    user.companyId,
                    call.parameters["runId"].uuid("runId"),
                    pdfService,
                )
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment
                        .withParameter(ContentDisposition.Parameters.FileName, document.fileName)
                        .toString(),
                )
                call.respondBytes(document.bytes, ContentType.Application.Pdf, HttpStatusCode.OK)
            }
            get("/runs/{runId}/export.csv") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "payroll.export")
                val runId = call.parameters["runId"].uuid("runId")
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    ContentDisposition.Attachment.withParameter(
                        ContentDisposition.Parameters.FileName,
                        "payroll-$runId.csv"
                    ).toString()
                )
                call.respondText(
                    service.exportCsv(user.companyId, runId),
                    ContentType.parse("text/csv"),
                    HttpStatusCode.OK
                )
            }
        }
    }
}

private fun String?.uuid(field: String): UUID = try {
    UUID.fromString(this ?: "")
} catch (_: Exception) {
    throw ValidationException(message = "$field must be a valid UUID.")
}
