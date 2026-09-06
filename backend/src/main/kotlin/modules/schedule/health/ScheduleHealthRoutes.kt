package com.modules.schedule.health

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
import com.security.authenticatedUser
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import java.time.LocalDateTime
import java.util.UUID

fun Route.scheduleHealthRoutes(
    service: ScheduleHealthService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/schedule/health") {
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        user.employeeId,
                        "schedule.shift.view",
                    )

                val branchId =
                    call.request
                        .queryParameters[
                        "branchId"
                    ]
                        .uuid("branchId")

                branchScopeService
                    .requireAccess(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        branchId =
                            branchId,
                    )

                val from =
                    call.request
                        .queryParameters[
                        "from"
                    ]
                        .localDateTime(
                            "from",
                        )

                val to =
                    call.request
                        .queryParameters[
                        "to"
                    ]
                        .localDateTime(
                            "to",
                        )

                call.respond(
                    service.evaluate(
                        companyId =
                            user.companyId,
                        branchId =
                            branchId,
                        from = from,
                        to = to,
                    ),
                )
            }
        }
    }
}

private fun String?.uuid(
    field: String,
): UUID =
    try {
        UUID.fromString(
            this ?: "",
        )
    } catch (_: Exception) {
        throw ValidationException(
            message =
                "$field must be a valid UUID.",
        )
    }

private fun String?.localDateTime(
    field: String,
): LocalDateTime =
    try {
        LocalDateTime.parse(
            this ?: "",
        )
    } catch (_: Exception) {
        throw ValidationException(
            message =
                "$field must use ISO LocalDateTime format.",
        )
    }
