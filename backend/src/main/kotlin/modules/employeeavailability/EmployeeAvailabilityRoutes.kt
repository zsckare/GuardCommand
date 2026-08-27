package com.modules.employeeavailability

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
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.UUID

fun Route.employeeAvailabilityRoutes(
    service:
    EmployeeAvailabilityManagementService,
    availabilityService:
    EmployeeAvailabilityService,

    authorizationService:
    AuthorizationService,
) {

    authenticate(
        "auth-jwt",
    ) {

        route(
            "/api/v1/employees/{employeeId}/availability",
        ) {

            /*
 * ------------------------------------------------
 * Check Availability
 * ------------------------------------------------
 *
 * GET
 * /api/v1/employees/{employeeId}/availability/check
 *
 * Query:
 *
 * ?startLocalDateTime=2026-08-27T09:00:00
 * &endLocalDateTime=2026-08-27T17:00:00
 */
            get("/check") {

                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "employee.view",
                    )

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",

                            details =
                                mapOf(
                                    "employeeId" to
                                            "invalid_format",
                                ),
                        )

                val startLocalDateTime =
                    call.request
                        .queryParameters[
                        "startLocalDateTime"
                    ]
                        ?.toLocalDateTime(
                            field =
                                "startLocalDateTime",
                        )
                        ?: throw ValidationException(
                            message =
                                "Availability check start date and time is required.",

                            details =
                                mapOf(
                                    "startLocalDateTime" to
                                            "required",
                                ),
                        )

                val endLocalDateTime =
                    call.request
                        .queryParameters[
                        "endLocalDateTime"
                    ]
                        ?.toLocalDateTime(
                            field =
                                "endLocalDateTime",
                        )
                        ?: throw ValidationException(
                            message =
                                "Availability check end date and time is required.",

                            details =
                                mapOf(
                                    "endLocalDateTime" to
                                            "required",
                                ),
                        )

                if (
                    !startLocalDateTime.isBefore(
                        endLocalDateTime,
                    )
                ) {
                    throw ValidationException(
                        message =
                            "Availability check end date and time must be after start date and time.",

                        details =
                            mapOf(
                                "endLocalDateTime" to
                                        "must_be_after_start",
                            ),
                    )
                }

                val available =
                    availabilityService
                        .isAvailable(
                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,

                            startLocalDateTime =
                                startLocalDateTime,

                            endLocalDateTime =
                                endLocalDateTime,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    EmployeeAvailabilityCheckResponse(
                        employeeId =
                            employeeId.toString(),

                        startLocalDateTime =
                            startLocalDateTime.toString(),

                        endLocalDateTime =
                            endLocalDateTime.toString(),

                        available =
                            available,
                    ),
                )
            }

            /*
             * ------------------------------------------------
             * GET Recurring Availability
             * ------------------------------------------------
             *
             * GET
             * /api/v1/employees/{employeeId}/availability
             */
            get {

                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "employee.view",
                    )

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",

                            details =
                                mapOf(
                                    "employeeId" to
                                            "invalid_format",
                                ),
                        )

                val availability =
                    service
                        .getRecurringAvailability(
                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    availability,
                )
            }

            /*
             * ------------------------------------------------
             * PUT Recurring Availability
             * ------------------------------------------------
             *
             * Replaces the Employee's complete
             * recurring Availability configuration.
             *
             * PUT
             * /api/v1/employees/{employeeId}/availability
             */
            put {

                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "employee.update",
                    )

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",

                            details =
                                mapOf(
                                    "employeeId" to
                                            "invalid_format",
                                ),
                        )

                val request =
                    call.receive<
                            UpdateEmployeeAvailabilityRequest
                            >()

                val availability =
                    service
                        .replaceRecurringAvailability(
                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,

                            request =
                                request,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    availability,
                )
            }

            /*
             * ------------------------------------------------
             * Availability Exceptions
             * ------------------------------------------------
             */
            route(
                "/exceptions",
            ) {

                /*
                 * GET Exceptions
                 *
                 * GET
                 * /api/v1/employees/{employeeId}/availability/exceptions
                 *
                 * Query:
                 *
                 * ?from=2026-09-01&to=2026-09-30
                 */
                get {

                    val user =
                        call.authenticatedUser()

                    authorizationService
                        .requirePermission(
                            employeeId =
                                user.employeeId,

                            permission =
                                "employee.view",
                        )

                    val employeeId =
                        call.parameters[
                            "employeeId"
                        ]
                            ?.toUUID()
                            ?: throw ValidationException(
                                message =
                                    "Invalid employee ID.",

                                details =
                                    mapOf(
                                        "employeeId" to
                                                "invalid_format",
                                    ),
                            )

                    val from =
                        call.request
                            .queryParameters[
                            "from"
                        ]
                            ?.toLocalDate()
                            ?: throw ValidationException(
                                message =
                                    "Availability exception start date is required.",

                                details =
                                    mapOf(
                                        "from" to
                                                "required",
                                    ),
                            )

                    val to =
                        call.request
                            .queryParameters[
                            "to"
                        ]
                            ?.toLocalDate()
                            ?: throw ValidationException(
                                message =
                                    "Availability exception end date is required.",

                                details =
                                    mapOf(
                                        "to" to
                                                "required",
                                    ),
                            )

                    val exceptions =
                        service
                            .getExceptions(
                                companyId =
                                    user.companyId,

                                employeeId =
                                    employeeId,

                                from =
                                    from,

                                to =
                                    to,
                            )

                    call.respond(
                        HttpStatusCode.OK,
                        exceptions,
                    )
                }

                /*
                 * ------------------------------------------------
                 * Exception for a specific date
                 * ------------------------------------------------
                 */
                route(
                    "/{date}",
                ) {

                    /*
                     * GET
                     *
                     * /api/v1/employees/{employeeId}/availability/exceptions/2026-09-10
                     */
                    get {

                        val user =
                            call.authenticatedUser()

                        authorizationService
                            .requirePermission(
                                employeeId =
                                    user.employeeId,

                                permission =
                                    "employee.view",
                            )

                        val employeeId =
                            call.parameters[
                                "employeeId"
                            ]
                                ?.toUUID()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid employee ID.",

                                    details =
                                        mapOf(
                                            "employeeId" to
                                                    "invalid_format",
                                        ),
                                )

                        val date =
                            call.parameters[
                                "date"
                            ]
                                ?.toLocalDate()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid availability exception date.",

                                    details =
                                        mapOf(
                                            "date" to
                                                    "invalid_format",
                                        ),
                                )

                        val exception =
                            service
                                .getException(
                                    companyId =
                                        user.companyId,

                                    employeeId =
                                        employeeId,

                                    date =
                                        date,
                                )

                        /*
                         * No exception means the date
                         * falls back to recurring/default
                         * Availability.
                         */
                        if (
                            exception == null
                        ) {
                            call.respond(
                                HttpStatusCode.NoContent,
                            )

                            return@get
                        }

                        call.respond(
                            HttpStatusCode.OK,
                            exception,
                        )
                    }

                    /*
                     * PUT
                     *
                     * Replaces the complete Availability
                     * Exception for this date.
                     */
                    put {

                        val user =
                            call.authenticatedUser()

                        authorizationService
                            .requirePermission(
                                employeeId =
                                    user.employeeId,

                                permission =
                                    "employee.update",
                            )

                        val employeeId =
                            call.parameters[
                                "employeeId"
                            ]
                                ?.toUUID()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid employee ID.",

                                    details =
                                        mapOf(
                                            "employeeId" to
                                                    "invalid_format",
                                        ),
                                )

                        val date =
                            call.parameters[
                                "date"
                            ]
                                ?.toLocalDate()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid availability exception date.",

                                    details =
                                        mapOf(
                                            "date" to
                                                    "invalid_format",
                                        ),
                                )

                        val request =
                            call.receive<
                                    UpdateEmployeeAvailabilityExceptionRequest
                                    >()

                        val exception =
                            service
                                .replaceException(
                                    companyId =
                                        user.companyId,

                                    employeeId =
                                        employeeId,

                                    date =
                                        date,

                                    request =
                                        request,
                                )

                        call.respond(
                            HttpStatusCode.OK,
                            exception,
                        )
                    }

                    /*
                     * DELETE
                     *
                     * Removing the Exception restores
                     * recurring/default Availability
                     * for this date.
                     */
                    delete {

                        val user =
                            call.authenticatedUser()

                        authorizationService
                            .requirePermission(
                                employeeId =
                                    user.employeeId,

                                permission =
                                    "employee.update",
                            )

                        val employeeId =
                            call.parameters[
                                "employeeId"
                            ]
                                ?.toUUID()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid employee ID.",

                                    details =
                                        mapOf(
                                            "employeeId" to
                                                    "invalid_format",
                                        ),
                                )

                        val date =
                            call.parameters[
                                "date"
                            ]
                                ?.toLocalDate()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid availability exception date.",

                                    details =
                                        mapOf(
                                            "date" to
                                                    "invalid_format",
                                        ),
                                )

                        service
                            .deleteException(
                                companyId =
                                    user.companyId,

                                employeeId =
                                    employeeId,

                                date =
                                    date,
                            )

                        call.respond(
                            HttpStatusCode.NoContent,
                        )
                    }
                }
            }
        }
    }
}

private fun String.toUUID():
        UUID? =
    try {

        UUID.fromString(
            this,
        )

    } catch (
        _: IllegalArgumentException,
    ) {

        null
    }

private fun String.toLocalDate():
        LocalDate? =
    try {

        LocalDate.parse(
            this,
        )

    } catch (
        _: DateTimeParseException,
    ) {

        null
    }

private fun String.toLocalDateTime(
    field: String,
): LocalDateTime =
    try {

        LocalDateTime.parse(
            this,
        )

    } catch (
        _: DateTimeParseException,
    ) {

        throw ValidationException(
            message =
                "Invalid $field.",

            details =
                mapOf(
                    field to
                            "invalid_format",
                ),
        )
    }