package com.modules.mobile.experience

import com.common.ValidationException
import com.modules.compliance.ComplianceService
import com.modules.employeeavailability.EmployeeAvailabilityManagementService
import com.modules.employeeavailability.UpdateEmployeeAvailabilityExceptionRequest
import com.modules.employeeavailability.UpdateEmployeeAvailabilityRequest
import com.security.authenticatedUser
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import java.time.LocalDate

fun Route.mobileExperienceRoutes(
    repository: MobileExperienceRepository,
    complianceService: ComplianceService,
    availabilityManagementService: EmployeeAvailabilityManagementService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/mobile/me") {
            get("/hours") {
                val user = call.authenticatedUser()
                val from = call.request.queryParameters["from"].date("from")
                val to = call.request.queryParameters["to"].date("to")
                if (to.isBefore(from)) throw ValidationException(message = "to cannot be before from.")
                call.respond(repository.hoursPreview(user.companyId, user.employeeId, from, to))
            }
            get("/credentials") {
                val user = call.authenticatedUser()
                call.respond(complianceService.listEmployeeCredentials(user.companyId, user.employeeId))
            }
            get("/availability") {
                val user = call.authenticatedUser()
                call.respond(availabilityManagementService.getRecurringAvailability(user.companyId, user.employeeId))
            }
            put("/availability") {
                val user = call.authenticatedUser()
                call.respond(availabilityManagementService.replaceRecurringAvailability(user.companyId, user.employeeId, call.receive<UpdateEmployeeAvailabilityRequest>()))
            }
            get("/availability/exceptions") {
                val user = call.authenticatedUser()
                val from = call.request.queryParameters["from"].date("from")
                val to = call.request.queryParameters["to"].date("to")
                call.respond(availabilityManagementService.getExceptions(user.companyId, user.employeeId, from, to))
            }
            put("/availability/exceptions/{date}") {
                val user = call.authenticatedUser()
                val date = call.parameters["date"].date("date")
                call.respond(availabilityManagementService.replaceException(user.companyId, user.employeeId, date, call.receive<UpdateEmployeeAvailabilityExceptionRequest>()))
            }
            delete("/availability/exceptions/{date}") {
                val user = call.authenticatedUser()
                val date = call.parameters["date"].date("date")
                availabilityManagementService.deleteException(
                    user.companyId,
                    user.employeeId,
                    date,
                )
                call.respond(
                    mapOf(
                        "date" to date.toString(),
                        "deleted" to true,
                    ),
                )
            }
        }
    }
}

private fun String?.date(field: String): LocalDate = try { LocalDate.parse(this ?: "") } catch (_: Exception) { throw ValidationException(message = "$field must use YYYY-MM-DD format.") }
