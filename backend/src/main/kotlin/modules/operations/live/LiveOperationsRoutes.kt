package com.modules.operations.live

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
 * Routes for Operations -> Live Operations.
 *
 * Live Operations is a read-only operational projection. It never modifies
 * Shift, attendance, task, patrol or incident records.
 */
fun Route.liveOperationsRoutes(
    service: LiveOperationsService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/operations/live") {

            /**
             * Returns the Live Operations dashboard for one operational date.
             *
             * Optional filters:
             * - branchId
             * - clientId
             * - locationId
             *
             * Branch Scope is always resolved from the authenticated employee.
             * Supplying branchId never grants access to another Branch.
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

                val clientId =
                    query["clientId"]
                        ?.toUuidOrNull()
                        ?: query["clientId"]
                            ?.let {
                                return@get call.respond(
                                    HttpStatusCode.BadRequest,
                                    mapOf(
                                        "message" to
                                                "Query parameter 'clientId' must be a valid UUID.",
                                    ),
                                )
                            }

                val locationId =
                    query["locationId"]
                        ?.toUuidOrNull()
                        ?: query["locationId"]
                            ?.let {
                                return@get call.respond(
                                    HttpStatusCode.BadRequest,
                                    mapOf(
                                        "message" to
                                                "Query parameter 'locationId' must be a valid UUID.",
                                    ),
                                )
                            }

                /**
                 * Determine which Branches the authenticated employee is
                 * allowed to access before querying any operational data.
                 */
                val accessibleBranchIds =
                    branchScopeService.findAccessibleBranchIds(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                    )

                val result =
                    service.getLiveOperations(
                        companyId = user.companyId,
                        date = date,
                        accessibleBranchIds = accessibleBranchIds,
                        fallbackZoneId = ZoneOffset.UTC,
                        branchId = branchId,
                        clientId = clientId,
                        locationId = locationId,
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
 * Parses an ISO local date without throwing an exception into the route.
 */
private fun String.toLocalDateOrNull(): LocalDate? =
    runCatching {
        LocalDate.parse(this)
    }.getOrNull()

/**
 * Parses a UUID without throwing an exception into the route.
 */
private fun String.toUuidOrNull(): UUID? =
    runCatching {
        UUID.fromString(this)
    }.getOrNull()