package com.modules.schedule.settings

import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.companyScheduleSettingsRoutes(
    service: CompanyScheduleSettingsService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/schedule/settings") {

            /*
             * GET /api/v1/schedule/settings/general
             *
             * Returns the General Schedule Settings
             * for the authenticated user's Company.
             */
            get("/general") {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId =
                        user.employeeId,

                    permission =
                        "schedule.settings.view",
                )

                val settings =
                    service.getSettings(
                        companyId =
                            user.companyId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    settings,
                )
            }

            /*
             * PUT /api/v1/schedule/settings/general
             *
             * Replaces the General Schedule Settings
             * for the authenticated user's Company.
             */
            put("/general") {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId =
                        user.employeeId,

                    permission =
                        "schedule.settings.update",
                )

                val request =
                    call.receive<
                            UpdateCompanyScheduleSettingsRequest
                            >()

                val settings =
                    service.updateSettings(
                        companyId =
                            user.companyId,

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