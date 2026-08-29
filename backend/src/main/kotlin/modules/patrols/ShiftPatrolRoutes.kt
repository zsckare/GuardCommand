package com.modules.patrols

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

/**
 * Admin assignment API for Patrol Templates -> Shift Patrol snapshots.
 *
 * Guard execution endpoints are intentionally not exposed here; those will be
 * added under /api/v1/mobile/me/shifts/... in the next implementation layer.
 */
fun Route.shiftPatrolRoutes(
    service:
    ShiftPatrolService,
    authorizationService:
    AuthorizationService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/schedule/shifts/{shiftId}/patrols"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "schedule.shift.view",
                    )

                call.respond(
                    HttpStatusCode.OK,
                    service.findOptions(
                        companyId =
                            user.companyId,
                        shiftId =
                            call.requirePatrolUuid(
                                "shiftId"
                            ),
                    ),
                )
            }

            post("/{templateId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "schedule.shift.update",
                    )

                call.respond(
                    HttpStatusCode.Created,
                    service.assign(
                        companyId =
                            user.companyId,
                        shiftId =
                            call.requirePatrolUuid(
                                "shiftId"
                            ),
                        templateId =
                            call.requirePatrolUuid(
                                "templateId"
                            ),
                        employeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    AssignShiftPatrolRequest
                                    >(),
                    ),
                )
            }

            delete("/{shiftPatrolId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "schedule.shift.update",
                    )

                service.unassign(
                    companyId =
                        user.companyId,
                    shiftId =
                        call.requirePatrolUuid(
                            "shiftId"
                        ),
                    shiftPatrolId =
                        call.requirePatrolUuid(
                            "shiftPatrolId"
                        ),
                )

                call.respond(
                    HttpStatusCode.NoContent,
                )
            }
        }
    }
}

private fun io.ktor.server.application.ApplicationCall
        .requirePatrolUuid(
    name: String,
): UUID {
    val raw =
        parameters[name]
            ?: throw ValidationException(
                message =
                    "Missing $name.",
            )

    return try {
        UUID.fromString(
            raw
        )
    } catch (
        _: IllegalArgumentException
    ) {
        throw ValidationException(
            message =
                "Invalid $name.",
        )
    }
}
