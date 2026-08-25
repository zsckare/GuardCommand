package com.modules.contract

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

fun Route.contractRoutes(
    service: ContractService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/contracts") {

            /*
             * POST /api/v1/contracts
             */
            post {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "contract.create",
                    )

                val request =
                    call.receive<
                            CreateContractRequest
                            >()

                val contract =
                    service.create(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    contract,
                )
            }

            /*
             * GET /api/v1/contracts/{contractId}
             */
            get("/{contractId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "contract.view",
                    )

                val contractId =
                    call.parameters[
                        "contractId"
                    ].toUUIDOrThrow(
                        "contractId"
                    )

                val contract =
                    service.findById(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        contractId =
                            contractId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    contract,
                )
            }

            /*
             * GET /api/v1/contracts/{contractId}/versions
             */
            get(
                "/{contractId}/versions"
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "contract.view",
                    )

                val contractId =
                    call.parameters[
                        "contractId"
                    ].toUUIDOrThrow(
                        "contractId"
                    )

                val versions =
                    service.findVersions(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        contractId =
                            contractId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    versions,
                )
            }

            /*
             * POST /api/v1/contracts/{contractId}/versions
             *
             * Creates a new DRAFT revision.
             */
            post(
                "/{contractId}/versions"
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "contract.update",
                    )

                val contractId =
                    call.parameters[
                        "contractId"
                    ].toUUIDOrThrow(
                        "contractId"
                    )

                val request =
                    call.receive<
                            CreateContractVersionRequest
                            >()

                val version =
                    service.createRevision(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        contractId =
                            contractId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    version,
                )
            }
        }

        /*
         * Routes that work directly
         * with a Contract Version.
         */
        route(
            "/api/v1/contract-versions"
        ) {

            /*
             * GET /api/v1/contract-versions/{versionId}
             */
            get("/{versionId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "contract.view",
                    )

                val versionId =
                    call.parameters[
                        "versionId"
                    ].toUUIDOrThrow(
                        "versionId"
                    )

                val version =
                    service.findVersion(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        versionId =
                            versionId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    version,
                )
            }

            /*
             * PATCH /api/v1/contract-versions/{versionId}
             *
             * Only DRAFT versions can be edited.
             */
            patch("/{versionId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "contract.update",
                    )

                val versionId =
                    call.parameters[
                        "versionId"
                    ].toUUIDOrThrow(
                        "versionId"
                    )

                val request =
                    call.receive<
                            UpdateContractVersionRequest
                            >()

                val version =
                    service.updateDraft(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        versionId =
                            versionId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    version,
                )
            }

            /*
             * POST /api/v1/contract-versions/{versionId}/activate
             */
            post(
                "/{versionId}/activate"
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "contract.activate",
                    )

                val versionId =
                    call.parameters[
                        "versionId"
                    ].toUUIDOrThrow(
                        "versionId"
                    )

                val version =
                    service.activateVersion(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        versionId =
                            versionId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    version,
                )
            }
        }

        /*
         * Client -> Contract lookup.
         */
        get(
            "/api/v1/clients/{clientId}/contract"
        ) {
            val user =
                call.authenticatedUser()

            authorizationService
                .requirePermission(
                    employeeId =
                        user.employeeId,

                    permission =
                        "contract.view",
                )

            val clientId =
                call.parameters[
                    "clientId"
                ].toUUIDOrThrow(
                    "clientId"
                )

            val contract =
                service.findByClient(
                    companyId =
                        user.companyId,

                    employeeId =
                        user.employeeId,

                    clientId =
                        clientId,
                )

            call.respond(
                HttpStatusCode.OK,
                contract,
            )
        }
    }
}

private fun String?.toUUIDOrThrow(
    field: String,
): UUID {

    if (this == null) {
        throw ValidationException(
            message =
                "$field is required.",

            details =
                mapOf(
                    field to
                            "required",
                ),
        )
    }

    return try {
        UUID.fromString(this)
    } catch (
        _: IllegalArgumentException
    ) {
        throw ValidationException(
            message =
                "$field must be a valid UUID.",

            details =
                mapOf(
                    field to
                            "invalid_format",
                ),
        )
    }
}