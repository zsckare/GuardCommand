package com.modules.payroll.overtime

import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser


import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import io.ktor.server.routing.route

fun Route.overtimeSettingsRoutes(
    service: OvertimeSettingsService,
    authorizationService: AuthorizationService,
) {

    authenticate("auth-jwt") {

        route(
            "/api/v1/payroll/overtime-settings"
        ) {

            /*
             * List all US States.
             *
             * States without Company-specific
             * settings are still returned.
             */
            get {

                val user =
                    call.authenticatedUser()


                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission =  "payroll.overtime.view",
                )

                val states =
                    service.findAll(
                        companyId =
                            user.companyId,
                    )

                call.respond(
                    states
                )
            }

            /*
             * Get the overtime configuration
             * for a specific State.
             *
             * Example:
             *
             * GET
             * /api/v1/payroll/overtime-settings/CA
             */
            get(
                "/{stateCode}"
            ) {


                val user =
                    call.authenticatedUser()


                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission =  "payroll.overtime.view",
                )
                val stateCode =
                    call.parameters[
                        "stateCode"
                    ]
                        ?.trim()
                        ?.uppercase()
                        ?: ""

                val settings =
                    service
                        .findByStateCode(
                            companyId =
                                user.companyId,

                            stateCode =
                                stateCode,
                        )

                call.respond(
                    settings
                )
            }

            /*
             * Create or replace the Company's
             * overtime configuration for the
             * requested State.
             *
             * Example:
             *
             * PUT
             * /api/v1/payroll/overtime-settings/CA
             */
            put(
                "/{stateCode}"
            ) {

                val user =
                    call.authenticatedUser()


                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission =  "payroll.overtime.update",
                )

                val stateCode =
                    call.parameters[
                        "stateCode"
                    ]
                        ?.trim()
                        ?.uppercase()
                        ?: ""

                val request =
                    call.receive<
                            UpdateOvertimeSettingsRequest
                            >()

                val settings =
                    service.update(
                        companyId =
                            user.companyId,

                        stateCode =
                            stateCode,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    settings,
                )
            }
        }
    }
}