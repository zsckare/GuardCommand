package com.modules.dashboard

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
import java.util.UUID

/**
 * Routes for the application Home / Overview dashboard.
 */
fun Route.dashboardOverviewRoutes(
    service: DashboardOverviewService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/dashboard/overview") {

            /**
             * Returns the operational overview for one date.
             *
             * Query parameters:
             * - date: required ISO date (YYYY-MM-DD)
             * - branchId: optional Branch filter
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.view",
                )

                val query =
                    call.request.queryParameters

                val date =
                    query["date"]
                        ?.toLocalDateOrNull()
                        ?: return@get call.respond(
                            HttpStatusCode.BadRequest,
                            mapOf(
                                "message" to
                                        "Query parameter 'date' is required and must use YYYY-MM-DD format.",
                            ),
                        )

                val branchId =
                    query["branchId"]
                        ?.toUuidOrNull()
                        ?: query["branchId"]
                            ?.let {
                                return@get call.respond(
                                    HttpStatusCode.BadRequest,
                                    mapOf(
                                        "message" to
                                                "Query parameter 'branchId' must be a valid UUID.",
                                    ),
                                )
                            }

                /*
                 * Branch Scope is resolved once at the API boundary. The
                 * Dashboard service may only narrow this list.
                 */
                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId =
                                user.companyId,
                            employeeId =
                                user.employeeId,
                        )

                val result =
                    service.getOverview(
                        companyId =
                            user.companyId,
                        date =
                            date,
                        accessibleBranchIds =
                            accessibleBranchIds,
                        fallbackZoneId =
                            ZoneOffset.UTC,
                        branchId =
                            branchId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    result,
                )
            }
        }
    }
}

/**
 * Parses an ISO LocalDate without allowing malformed input to escape the route.
 */
private fun String.toLocalDateOrNull(): LocalDate? =
    runCatching {
        LocalDate.parse(this)
    }.getOrNull()

/**
 * Parses a UUID without allowing malformed input to escape the route.
 */
private fun String.toUuidOrNull(): UUID? =
    runCatching {
        UUID.fromString(this)
    }.getOrNull()
