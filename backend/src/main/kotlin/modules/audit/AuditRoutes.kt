package com.modules.audit

import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route

/**
 * Administrative read-only routes for the Global Audit Log.
 *
 * Rutas administrativas de solo lectura para el Global Audit Log.
 */
fun Route.auditRoutes(
    service: AuditService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/audit-log") {
            get {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "audit.view",
                )

                val q = call.request.queryParameters

                call.respond(
                    service.list(
                        companyId = user.companyId,
                        actorEmployeeId = q["actorEmployeeId"],
                        actionCode = q["actionCode"],
                        entityType = q["entityType"],
                        entityId = q["entityId"],
                        outcome = q["outcome"],
                        requestId = q["requestId"],
                        from = q["from"],
                        to = q["to"],
                        page = q["page"]?.toIntOrNull() ?: 1,
                        pageSize = q["pageSize"]?.toIntOrNull() ?: 50,
                    )
                )
            }
        }
    }
}
