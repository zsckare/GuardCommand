package com.modules.mobile.postorders

import com.common.ValidationException
import com.security.authenticatedUser
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

fun Route.mobilePostOrderRoutes(
    service: MobilePostOrderService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/mobile/me/shifts/{shiftId}/post-orders"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.parameters["shiftId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid shift ID.",
                        )

                call.respond(
                    HttpStatusCode.OK,
                    service.findForShift(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                    ),
                )
            }

            post(
                "/{versionId}/acknowledge"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.parameters["shiftId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid shift ID.",
                        )

                val versionId =
                    call.parameters["versionId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid Post Order version ID.",
                        )

                call.respond(
                    HttpStatusCode.OK,
                    service.acknowledge(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        versionId =
                            versionId,
                    ),
                )
            }

            get(
                "/{versionId}/file"
            ) {
                val user =
                    call.authenticatedUser()

                val shiftId =
                    call.parameters["shiftId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid shift ID.",
                        )

                val versionId =
                    call.parameters["versionId"]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Invalid Post Order version ID.",
                        )

                val (
                    version,
                    bytes,
                ) =
                    service.readPdf(
                        companyId =
                            user.companyId,
                        employeeId =
                            user.employeeId,
                        shiftId =
                            shiftId,
                        versionId =
                            versionId,
                    )

                val safeFileName =
                    version.originalFileName
                        .replace(
                            "\"",
                            "",
                        )
                        .replace(
                            "\r",
                            "",
                        )
                        .replace(
                            "\n",
                            "",
                        )

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "inline; filename=\"$safeFileName\"",
                )

                call.respondBytes(
                    bytes =
                        bytes,
                    contentType =
                        ContentType.Application.Pdf,
                    status =
                        HttpStatusCode.OK,
                )
            }
        }
    }
}

private fun String.toUuidOrNull():
        UUID? =
    try {
        UUID.fromString(this)
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }
