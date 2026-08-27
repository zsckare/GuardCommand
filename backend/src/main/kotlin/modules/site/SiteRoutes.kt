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

        /*
         * Location-scoped Site collection.
         */
        route(
            "/api/v1/locations/{locationId}/sites"
        ) {

            /*
             * GET /api/v1/locations/{locationId}/sites
             */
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
                    service
                        .findAllByLocation(
                            companyId =
                                user.companyId,

                            employeeId =
                                user.employeeId,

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

            /*
             * POST /api/v1/locations/{locationId}/sites
             */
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

                /*
                 * URL is authoritative for
                 * the parent Location.
                 */
                val normalizedRequest =
                    request.copy(
                        locationId =
                            locationId.toString()
                    )

                val site =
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
                    site.toResponse(),
                )
            }
        }

        /*
         * Individual Site routes.
         */
        route(
            "/api/v1/sites/{siteId}"
        ) {

            /*
             * GET /api/v1/sites/{siteId}
             */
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

                        employeeId =
                            user.employeeId,

                        id =
                            siteId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    site.toResponse(),
                )
            }

            /*
             * PATCH /api/v1/sites/{siteId}
             */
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

                        employeeId =
                            user.employeeId,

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
        /*
* ------------------------------------------------
* Branch-scoped Site collection
* ------------------------------------------------
*
* GET
* /api/v1/branches/{branchId}/sites
*
* Used by Schedule and other Branch-scoped
* views that need all Sites belonging to
* Locations inside a Branch.
*/

        route(
            "/api/v1/branches/{branchId}/sites"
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

                val sites =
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
                    sites,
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