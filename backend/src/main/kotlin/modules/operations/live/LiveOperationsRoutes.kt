package com.modules.operations.live

import com.common.ValidationException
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
import java.time.format.DateTimeParseException

/**
 * Administrative Live Operations endpoints.
 *
 * Live Operations is a read-only projection over Schedule and
 * operational data. It does not mutate Shift state.
 */
fun Route.liveOperationsRoutes(
    service: LiveOperationsService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/operations/live") {

            /**
             * Returns the operational state for all visible Shifts
             * overlapping the requested local operational date.
             *
             * Example:
             *
             * GET /api/v1/operations/live?date=2026-08-30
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
                        ?.toLocalDate("date")
                        ?: required("date")

                /**
                 * Resolve Branch Scope before querying Live Operations.
                 *
                 * SUPER_ADMIN and TENANT_ADMINISTRATOR receive all
                 * Branches in the selected Company. Other users receive
                 * only explicitly assigned Branches.
                 */
                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId = user.companyId,
                            employeeId = user.employeeId,
                        )

                val result =
                    service.getLiveOperations(
                        companyId = user.companyId,
                        date = date,
                        accessibleBranchIds =
                            accessibleBranchIds,

                        /**
                         * Shift scheduling uses Location local time.
                         *
                         * The service prefers LocationsTable.timezone for
                         * each Shift. UTC is only used as a defensive
                         * fallback when a Location timezone is missing
                         * or invalid.
                         */
                        fallbackZoneId =
                            ZoneOffset.UTC,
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
 * Throws the standard API validation response for missing parameters.
 */
private fun required(
    field: String,
): Nothing =
    throw ValidationException(
        message = "$field is required.",
        details =
            mapOf(
                field to "required",
            ),
    )

/**
 * Parses an ISO local date.
 *
 * Expected format:
 * yyyy-MM-dd
 */
private fun String.toLocalDate(
    field: String,
): LocalDate =
    try {
        LocalDate.parse(this)
    } catch (_: DateTimeParseException) {
        throw ValidationException(
            message =
                "$field must be a valid date using yyyy-MM-dd.",
            details =
                mapOf(
                    field to "invalid",
                ),
        )
    }