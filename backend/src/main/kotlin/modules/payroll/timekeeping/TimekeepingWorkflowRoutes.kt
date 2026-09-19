package com.modules.payroll.timekeeping

import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import java.time.LocalDate
import java.util.UUID

fun Route.timekeepingWorkflowRoutes(
    service: TimekeepingWorkflowService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService
) {
    authenticate("auth-jwt") {
        route("/api/v1/payroll/timekeeping") {
            get("/dashboard") {
                val user = call.authenticatedUser(); authorizationService.requirePermission(
                user.employeeId,
                "payroll.timekeeping.view"
            )
                val q = call.request.queryParameters
                val from =
                    q["from"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@get call.respond(
                        HttpStatusCode.BadRequest,
                        mapOf("message" to "from is required.")
                    )
                val to = q["to"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@get call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("message" to "to is required.")
                )
                val branch = q["branchId"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                val branches = branchScopeService.findAccessibleBranchIds(user.companyId, user.employeeId)
                call.respond(service.dashboard(user.companyId, branches, from, to, branch))
            }
            post("/shifts/{shiftId}/approve") {
                val user = call.authenticatedUser(); authorizationService.requirePermission(
                user.employeeId,
                "payroll.timekeeping.review"
            )
                val shiftId = call.parameters["shiftId"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                    ?: return@post call.respond(HttpStatusCode.BadRequest, mapOf("message" to "Invalid shiftId."))
                val branches = branchScopeService.findAccessibleBranchIds(user.companyId, user.employeeId)
                call.respond(
                    service.approve(
                        user.companyId,
                        branches,
                        shiftId,
                        user.employeeId,
                        call.receive<TimekeepingReviewRequest>()
                    )
                )
            }
            post("/shifts/{shiftId}/reopen") {
                val user = call.authenticatedUser(); authorizationService.requirePermission(
                user.employeeId,
                "payroll.timekeeping.review"
            )
                val shiftId = call.parameters["shiftId"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                    ?: return@post call.respond(HttpStatusCode.BadRequest, mapOf("message" to "Invalid shiftId."))
                call.respond(
                    service.reopen(
                        user.companyId,
                        shiftId,
                        user.employeeId,
                        call.receive<TimekeepingReopenRequest>()
                    )
                )
            }
            post("/locks") {
                val user = call.authenticatedUser(); authorizationService.requirePermission(
                user.employeeId,
                "payroll.timekeeping.lock"
            )
                val branches = branchScopeService.findAccessibleBranchIds(user.companyId, user.employeeId)
                call.respond(
                    HttpStatusCode.Created,
                    service.lock(
                        user.companyId,
                        branches,
                        user.employeeId,
                        call.receive<TimekeepingPeriodLockRequest>()
                    )
                )
            }
        }
    }
}
