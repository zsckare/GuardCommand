package com.modules.billing.settings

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

fun Route.companyBillingSettingsRoutes(
    service: CompanyBillingSettingsService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/billing/settings") {
            get {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.settings.view",
                )
                call.respond(HttpStatusCode.OK, service.get(user.companyId))
            }

            put {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    user.employeeId,
                    "billing.settings.update",
                )
                call.respond(
                    HttpStatusCode.OK,
                    service.update(
                        companyId = user.companyId,
                        request = call.receive<UpdateCompanyBillingSettingsRequest>(),
                    ),
                )
            }
        }
    }
}
