package com.modules.auth

import com.common.ValidationException
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID
fun Route.authRoutes(
    authService: AuthService,
    emailVerificationService: EmailVerificationService,
    isDevelopment: Boolean,
) {
    route("/api/v1/auth") {

        /*
         * POST /api/v1/auth/login
         */
        post("/login") {
            val request =
                call.receive<LoginRequest>()

            val response =
                authService.login(
                    request
                )

            call.respond(
                HttpStatusCode.OK,
                response,
            )
        }

        /*
         * POST /api/v1/auth/employee/login
         *
         * Mobile employee login using:
         * tenantCode + employeeNumber + password.
         */
        post("/employee/login") {
            val request =
                call.receive<
                        EmployeeLoginRequest
                        >()

            val response =
                authService.employeeLogin(
                    request
                )

            call.respond(
                HttpStatusCode.OK,
                response,
            )
        }

        /*
         * POST /api/v1/auth/refresh
         */
        post("/refresh") {
            val request =
                call.receive<RefreshRequest>()

            val response =
                authService.refresh(
                    request
                )

            call.respond(
                HttpStatusCode.OK,
                response,
            )
        }

        /*
         * POST /api/v1/auth/accept-invitation
         *
         * Public by design.
         * The invitation token authorizes
         * this operation.
         */
        post("/accept-invitation") {
            val request =
                call.receive<
                        AcceptInvitationRequest
                        >()

            emailVerificationService
                .acceptInvitation(
                    request
                )

            call.respond(
                HttpStatusCode.OK,
                EmailVerificationResponse(
                    message =
                        "Invitation accepted successfully.",
                ),
            )
        }

        /*
         * Development helper.
         *
         * IMPORTANT:
         * This route must NEVER exist
         * in production.
         */
        if (isDevelopment) {

            post(
                "/dev/email-verification/{employeeId}"
            ) {
                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                        )

                val token =
                    emailVerificationService
                        .generate(
                            employeeId
                        )

                call.respond(
                    HttpStatusCode.OK,
                    DevelopmentVerificationTokenResponse(
                        token =
                            token,
                    ),
                )
            }
        }

        /*
         * Authenticated Auth routes.
         */
        authenticate("auth-jwt") {

            // Platform tenant discovery / Descubrimiento de tenants globales.
            get("/tenants") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.OK, authService.listAvailableTenants(user.employeeId))
            }

            // The authenticated JWT supplies identity and session; the request
            // can select only the destination tenant.
            // La identidad y sesión provienen del JWT, nunca del body.
            post("/switch-tenant") {
                val user = call.authenticatedUser()
                val request = call.receive<SwitchTenantRequest>()
                val targetId = try {
                    UUID.fromString(request.companyId)
                } catch (_: IllegalArgumentException) {
                    throw ValidationException(message = "Invalid company ID.")
                }
                call.respond(HttpStatusCode.OK, authService.switchTenant(
                    employeeId = user.employeeId,
                    sessionId = user.sessionId,
                    companyId = targetId,
                ))
            }

            get(
                "/employee-access/{employeeId}"
            ) {
                val user =
                    call.authenticatedUser()

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                        )

                call.respond(
                    HttpStatusCode.OK,
                    authService
                        .getEmployeeLoginAccess(
                            currentEmployeeId =
                                user.employeeId,

                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,
                        ),
                )
            }

            put(
                "/employee-access/{employeeId}/password"
            ) {
                val user =
                    call.authenticatedUser()

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                        )

                val request =
                    call.receive<
                            SetPasswordRequest
                            >()

                call.respond(
                    HttpStatusCode.OK,
                    authService
                        .setEmployeePassword(
                            currentEmployeeId =
                                user.employeeId,

                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,

                            request =
                                request,
                        ),
                )
            }

            patch(
                "/employee-access/{employeeId}"
            ) {
                val user =
                    call.authenticatedUser()

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                        )

                val request =
                    call.receive<
                            UpdateEmployeeLoginAccessRequest
                            >()

                call.respond(
                    HttpStatusCode.OK,
                    authService
                        .updateEmployeeLoginAccess(
                            currentEmployeeId =
                                user.employeeId,

                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,

                            request =
                                request,
                        ),
                )
            }

            get("/me") {
                val user =
                    call.authenticatedUser()

                val response =
                    authService.me(
                        user.employeeId,
                        user.companyId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }

            post("/logout") {
                val user =
                    call.authenticatedUser()

                authService.logout(
                    user.sessionId
                )

                call.respond(
                    HttpStatusCode.NoContent,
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