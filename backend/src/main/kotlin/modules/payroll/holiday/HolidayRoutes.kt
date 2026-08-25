package com.modules.payroll.holiday

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.time.LocalDate
import java.util.UUID

fun Route.holidayRoutes(
    service: HolidayService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/payroll/holidays") {

            /*
             * GET /api/v1/payroll/holidays?year=2026
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "payroll.holiday.view",
                )

                val year =
                    call.request
                        .queryParameters["year"]
                        ?.toIntOrNull()
                        ?: LocalDate.now().year

                val holidays =
                    service.findAllByYear(
                        companyId = user.companyId,
                        year = year,
                    )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    holidays,
                )
            }

            /*
             * POST /api/v1/payroll/holidays
             */
            post {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "payroll.holiday.create",
                )

                val request =
                    call.receive<CreateHolidayRequest>()

                val holiday =
                    service.create(
                        companyId = user.companyId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    holiday.toResponse(),
                )
            }

            /*
             * GET /api/v1/payroll/holidays/years
             *
             * IMPORTANTE:
             * Esta ruta debe declararse antes de /{holidayId}.
             */
            get("/years") {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "payroll.holiday.view",
                )

                val years =
                    service.findYears(
                        companyId = user.companyId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    years,
                )
            }

            /*
             * GET /api/v1/payroll/holidays/{holidayId}
             */
            get("/{holidayId}") {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "payroll.holiday.view",
                )

                val holidayId =
                    call.parameters["holidayId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid holiday ID.",
                            details = mapOf(
                                "holidayId" to
                                        "invalid_format",
                            ),
                        )

                val holiday =
                    service.findById(
                        companyId = user.companyId,
                        id = holidayId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    holiday.toResponse(),
                )
            }

            /*
             * PATCH /api/v1/payroll/holidays/{holidayId}
             */
            patch("/{holidayId}") {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "payroll.holiday.update",
                )

                val holidayId =
                    call.parameters["holidayId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid holiday ID.",
                            details = mapOf(
                                "holidayId" to
                                        "invalid_format",
                            ),
                        )

                val request =
                    call.receive<UpdateHolidayRequest>()

                val holiday =
                    service.update(
                        companyId = user.companyId,
                        id = holidayId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    holiday.toResponse(),
                )
            }
        }
    }
}

private fun String.toUUID(): UUID? =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        null
    }