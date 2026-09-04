package com.modules.compliance

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import java.util.UUID

fun Route.complianceRoutes(service: ComplianceService, authorizationService: AuthorizationService) {
    authenticate("auth-jwt") {
        route("/api/v1/compliance") {
            get("/credential-types") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                call.respond(service.listTypes(user.companyId))
            }
            post("/credential-types") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.update")
                call.respond(HttpStatusCode.Created, service.createType(user.companyId, call.receive<CreateCredentialTypeRequest>()))
            }
            get("/employees/{employeeId}/credentials") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                call.respond(service.listEmployeeCredentials(user.companyId, call.parameters["employeeId"].uuid("employeeId")))
            }
            post("/employee-credentials") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.update")
                call.respond(HttpStatusCode.Created, service.createEmployeeCredential(user.companyId, user.employeeId, call.receive<CreateEmployeeCredentialRequest>()))
            }
            get("/requirements") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                val location = call.request.queryParameters["locationId"]?.takeIf { it.isNotBlank() }?.uuid("locationId")
                val site = call.request.queryParameters["siteId"]?.takeIf { it.isNotBlank() }?.uuid("siteId")
                call.respond(service.listRequirements(user.companyId, location, site))
            }
            post("/requirements") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.update")
                call.respond(HttpStatusCode.Created, service.createRequirement(user.companyId, user.employeeId, call.receive<CreateAssignmentRequirementRequest>()))
            }
            get("/dashboard") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "compliance.credential.view")
                call.respond(service.dashboard(user.companyId))
            }
        }
    }
}

private fun String?.uuid(field: String): UUID = try { UUID.fromString(this ?: "") } catch (_: Exception) { throw ValidationException(message = "$field must be a valid UUID.") }
