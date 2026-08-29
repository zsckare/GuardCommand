package com.modules.clienttasks

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

fun Route.shiftTaskGroupAssignmentRoutes(
    service:
    ShiftTaskGroupAssignmentService,
    authorizationService:
    AuthorizationService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/schedule/shifts/{shiftId}/task-groups"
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
                            call.requireShiftGroupUuid(
                                "shiftId"
                            ),
                    ),
                )
            }

            post("/{groupId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "schedule.shift.update",
                    )

                service.assign(
                    companyId =
                        user.companyId,
                    shiftId =
                        call.requireShiftGroupUuid(
                            "shiftId"
                        ),
                    groupId =
                        call.requireShiftGroupUuid(
                            "groupId"
                        ),
                    employeeId =
                        user.employeeId,
                )

                call.respond(
                    HttpStatusCode.NoContent,
                )
            }

            delete("/{groupId}") {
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
                        call.requireShiftGroupUuid(
                            "shiftId"
                        ),
                    groupId =
                        call.requireShiftGroupUuid(
                            "groupId"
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
        .requireShiftGroupUuid(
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
