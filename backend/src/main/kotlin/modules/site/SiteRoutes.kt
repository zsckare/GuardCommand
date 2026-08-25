package com.modules.site

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.siteRoutes(
    service: SiteService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route(
            "/api/v1/locations/{locationId}/sites"
        ) {

            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "site.view",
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

                val sites =
                    service.findAllByLocation(
                        companyId =
                            user.companyId,
                        locationId =
                            locationId,
                    )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    sites,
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
                            "site.create",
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
                            CreateSiteRequest
                            >()

                val normalizedRequest =
                    request.copy(
                        locationId =
                            locationId.toString()
                    )

                val site =
                    service.create(
                        companyId =
                            user.companyId,
                        request =
                            normalizedRequest,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    site.toResponse(),
                )
            }
        }

        route(
            "/api/v1/sites/{siteId}"
        ) {

            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "site.view",
                    )

                val siteId =
                    call.parameters[
                        "siteId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid site ID.",
                            details = mapOf(
                                "siteId" to
                                        "invalid_format"
                            ),
                        )

                val site =
                    service.findById(
                        companyId =
                            user.companyId,
                        id =
                            siteId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    site.toResponse(),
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
                            "site.update",
                    )

                val siteId =
                    call.parameters[
                        "siteId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid site ID.",
                            details = mapOf(
                                "siteId" to
                                        "invalid_format"
                            ),
                        )

                val request =
                    call.receive<
                            UpdateSiteRequest
                            >()

                val site =
                    service.update(
                        companyId =
                            user.companyId,
                        id =
                            siteId,
                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    site.toResponse(),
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