package com.modules.tasks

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
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.util.UUID

fun Route.shiftTaskRoutes(
    service: ShiftTaskService,
    authorizationService:
    AuthorizationService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/schedule/shifts/{shiftId}/tasks"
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
                    service.findForAdmin(
                        companyId =
                            user.companyId,
                        shiftId =
                            call.requireTaskUuid(
                                "shiftId"
                            ),
                    ),
                )
            }

            post {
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
                    service.createForAdmin(
                        companyId =
                            user.companyId,
                        shiftId =
                            call.requireTaskUuid(
                                "shiftId"
                            ),
                        actorEmployeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    ShiftTaskUpsertRequest
                                    >(),
                    ),
                )
            }

            put("/{taskId}") {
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
                    HttpStatusCode.OK,
                    service.updateForAdmin(
                        companyId =
                            user.companyId,
                        shiftId =
                            call.requireTaskUuid(
                                "shiftId"
                            ),
                        taskId =
                            call.requireTaskUuid(
                                "taskId"
                            ),
                        actorEmployeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    ShiftTaskUpsertRequest
                                    >(),
                    ),
                )
            }

            delete("/{taskId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "schedule.shift.update",
                    )

                service.deleteForAdmin(
                    companyId =
                        user.companyId,
                    shiftId =
                        call.requireTaskUuid(
                            "shiftId"
                        ),
                    taskId =
                        call.requireTaskUuid(
                            "taskId"
                        ),
                )

                call.respond(
                    HttpStatusCode.NoContent,
                )
            }
        }
    }
}

fun Route.mobileShiftTaskRoutes(
    service: ShiftTaskService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/mobile/me/shifts/{shiftId}/tasks"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                call.respond(
                    HttpStatusCode.OK,
                    service.findForEmployee(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            call.requireTaskUuid(
                                "shiftId"
                            ),
                    ),
                )
            }

            post("/{taskId}/complete") {
                val user =
                    call.authenticatedUser()

                call.respond(
                    HttpStatusCode.OK,
                    service.setEmployeeCompletion(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            call.requireTaskUuid(
                                "shiftId"
                            ),
                        taskId =
                            call.requireTaskUuid(
                                "taskId"
                            ),
                        completed = true,
                    ),
                )
            }

            post("/{taskId}/reopen") {
                val user =
                    call.authenticatedUser()

                call.respond(
                    HttpStatusCode.OK,
                    service.setEmployeeCompletion(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            call.requireTaskUuid(
                                "shiftId"
                            ),
                        taskId =
                            call.requireTaskUuid(
                                "taskId"
                            ),
                        completed = false,
                    ),
                )
            }
        }
    }
}

private fun io.ktor.server.application.ApplicationCall
        .requireTaskUuid(
    name: String,
): UUID {
    val raw =
        parameters[name]
            ?: throw ValidationException(
                message = "Missing $name.",
            )

    return try {
        UUID.fromString(raw)
    } catch (
        _: IllegalArgumentException
    ) {
        throw ValidationException(
            message = "Invalid $name.",
        )
    }
}
