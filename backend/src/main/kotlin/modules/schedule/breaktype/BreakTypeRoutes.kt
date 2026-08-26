package com.modules.schedule.breaktype

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.breakTypeRoutes(
    service: BreakTypeService,
    authorizationService:
    AuthorizationService,
) {
    authenticate("auth-jwt") {

        route(
            "/api/v1/schedule/break-types"
        ) {

            /*
             * GET /api/v1/schedule/break-types
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.break_type.view",
                    )

                val breakTypes =
                    service.findAll(
                        companyId =
                            user.companyId,
                    )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    breakTypes,
                )
            }

            /*
             * POST /api/v1/schedule/break-types
             */
            post {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.break_type.create",
                    )

                val request =
                    call.receive<
                            CreateBreakTypeRequest
                            >()

                val breakType =
                    service.create(
                        companyId =
                            user.companyId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    breakType.toResponse(),
                )
            }

            /*
             * GET /api/v1/schedule/break-types/{breakTypeId}
             */
            get("/{breakTypeId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.break_type.view",
                    )

                val breakTypeId =
                    call.parameters[
                        "breakTypeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid break type ID.",

                            details =
                                mapOf(
                                    "breakTypeId" to
                                            "invalid_format"
                                ),
                        )

                val breakType =
                    service.findById(
                        companyId =
                            user.companyId,

                        id =
                            breakTypeId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    breakType.toResponse(),
                )
            }

            /*
             * PUT /api/v1/schedule/break-types/{breakTypeId}
             */
            put("/{breakTypeId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.break_type.update",
                    )

                val breakTypeId =
                    call.parameters[
                        "breakTypeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid break type ID.",

                            details =
                                mapOf(
                                    "breakTypeId" to
                                            "invalid_format"
                                ),
                        )

                val request =
                    call.receive<
                            UpdateBreakTypeRequest
                            >()

                val breakType =
                    service.update(
                        companyId =
                            user.companyId,

                        id =
                            breakTypeId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    breakType.toResponse(),
                )
            }
        }
    }
}

private fun String.toUUID(): UUID? =
    try {
        UUID.fromString(
            this
        )
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }