package com.modules.location

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.locationRoutes(
    service: LocationService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        /*
         * Client-scoped location collection.
         */
        route(
            "/api/v1/clients/{clientId}/locations"
        ) {

            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "location.view",
                    )

                val clientId =
                    call.parameters[
                        "clientId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid client ID.",
                            details = mapOf(
                                "clientId" to
                                        "invalid_format"
                            ),
                        )

                val locations =
                    service.findAllByClient(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        clientId =
                            clientId,
                    )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    locations,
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
                            "location.create",
                    )

                val clientId =
                    call.parameters[
                        "clientId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid client ID.",
                            details = mapOf(
                                "clientId" to
                                        "invalid_format"
                            ),
                        )

                val request =
                    call.receive<
                            CreateLocationRequest
                            >()

                /*
                 * URL is authoritative for
                 * the parent Client.
                 */
                val normalizedRequest =
                    request.copy(
                        clientId =
                            clientId.toString()
                    )

                val location =
                    service.create(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        request =
                            normalizedRequest,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    location.toResponse(),
                )
            }
        }

        /*
         * Individual Location routes.
         */
        route(
            "/api/v1/locations/{locationId}"
        ) {

            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "location.view",
                    )

                val locationId =
                    call.parameters[
                        "locationId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid location ID.",
                            details = mapOf(
                                "locationId" to
                                        "invalid_format"
                            ),
                        )

                val location =
                    service.findById(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        id =
                            locationId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    location.toResponse(),
                )
            }

            patch {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "location.update",
                    )

                val locationId =
                    call.parameters[
                        "locationId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid location ID.",
                            details = mapOf(
                                "locationId" to
                                        "invalid_format"
                            ),
                        )

                val request =
                    call.receive<
                            UpdateLocationRequest
                            >()

                val location =
                    service.update(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        id =
                            locationId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    location.toResponse(),
                )
            }


        }
        /*
                * ------------------------------------------------
                * Branch-scoped Location collection
                * ------------------------------------------------
                *
                * GET
                * /api/v1/branches/{branchId}/locations
                *
                * Used by Schedule and other Branch-scoped
                * views that need all Locations belonging
                * to a Branch regardless of Client.
                */

        route(
            "/api/v1/branches/{branchId}/locations"
        ) {

            get {

                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "location.view",
                    )

                val branchId =
                    call.parameters[
                        "branchId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid branch ID.",

                            details =
                                mapOf(
                                    "branchId" to
                                            "invalid_format",
                                ),
                        )

                val locations =
                    service
                        .findAllByBranch(
                            companyId =
                                user.companyId,

                            employeeId =
                                user.employeeId,

                            branchId =
                                branchId,
                        )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    locations,
                )
            }
        }
    }
}

private fun String.toUUID(): UUID? =
    try {
        UUID.fromString(this)
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }