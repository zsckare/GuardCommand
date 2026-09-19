package com.modules.reports

import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
import com.security.authenticatedUser
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import java.time.LocalDate

fun Route.reportsRoutes(
    service: ReportsService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService
) {
    authenticate("auth-jwt") {
        route("/api/v1/reports") {
            fun io.ktor.server.application.ApplicationCall.dates(): Pair<LocalDate, LocalDate> {
                val to = request.queryParameters["to"]?.let(LocalDate::parse) ?: LocalDate.now();
                val from = request.queryParameters["from"]?.let(LocalDate::parse)
                    ?: to.minusDays(30); require(!from.isAfter(to)) { "from must be on or before to" }; return from to to
            }

            suspend fun io.ktor.server.application.ApplicationCall.branches(u: com.security.AuthenticatedUser) =
                branchScopeService.findAccessibleBranchIds(u.companyId, u.employeeId)
            get("/operations") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "reports.operations.view"
            ); val (f, t) = call.dates(); call.respond(service.operations(u.companyId, call.branches(u), f, t))
            }
            get("/labor") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "reports.labor.view"
            ); val (f, t) = call.dates(); call.respond(service.labor(u.companyId, call.branches(u), f, t))
            }
            get("/billing") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "reports.billing.view"
            ); val (f, t) = call.dates(); call.respond(service.billing(u.companyId, f, t))
            }
            get("/hr") {
                val u = call.authenticatedUser(); authorizationService.requirePermission(
                u.employeeId,
                "reports.hr.view"
            ); val (f, t) = call.dates(); call.respond(service.hr(u.companyId, f, t))
            }
        }
    }
}
