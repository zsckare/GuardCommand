package com.modules.operations.commandcenter

import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import java.time.LocalDate
import java.time.ZoneOffset

fun Route.commandCenterRoutes(
    service: CommandCenterService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/operations/command-center") {
            get {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "operations.command_center.view",
                )

                val date =
                    call.request.queryParameters["date"]
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        ?: LocalDate.now()

                val branches =
                    branchScopeService.findAccessibleBranchIds(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    service.get(
                        companyId = user.companyId,
                        accessibleBranchIds = branches,
                        date = date,
                        fallbackZoneId = ZoneOffset.UTC,
                    ),
                )
            }
        }
    }
}
