package com.modules.analytics

import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.*

fun Route.profitabilityRoutes(service: ProfitabilityService, authorizationService: AuthorizationService) {
    authenticate("auth-jwt") {
        get("/api/v1/analytics/profitability") {
            val user = call.authenticatedUser()
            authorizationService.requirePermission(user.employeeId, "analytics.profitability.view")
            call.respond(
                service.report(
                    companyId = user.companyId,
                    fromRaw = call.request.queryParameters["from"],
                    toRaw = call.request.queryParameters["to"],
                    clientRaw = call.request.queryParameters["clientId"],
                    locationRaw = call.request.queryParameters["locationId"],
                ),
            )
        }
    }
}
