package com.modules.payroll.timekeeping

import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.time.LocalDate
import java.util.UUID

/**
 * Timekeeping review and administrative correction routes.
 */
fun Route.timekeepingRoutes(
    service: TimekeepingService,
    authorizationService:
    AuthorizationService,
    branchScopeService:
    BranchScopeService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/payroll/timekeeping"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "payroll.timekeeping.view",
                    )

                val query =
                    call.request
                        .queryParameters

                val from =
                    query["from"]
                        ?.toLocalDateOrNull()
                        ?: return@get call.respond(
                            HttpStatusCode.BadRequest,
                            mapOf(
                                "message" to
                                        "Query parameter 'from' is required and must use YYYY-MM-DD format.",
                            ),
                        )

                val to =
                    query["to"]
                        ?.toLocalDateOrNull()
                        ?: return@get call.respond(
                            HttpStatusCode.BadRequest,
                            mapOf(
                                "message" to
                                        "Query parameter 'to' is required and must use YYYY-MM-DD format.",
                            ),
                        )

                if (to.isBefore(from)) {
                    return@get call.respond(
                        HttpStatusCode.BadRequest,
                        mapOf(
                            "message" to
                                    "Query parameter 'to' cannot be before 'from'.",
                        ),
                    )
                }

                val branchIdRaw =
                    query["branchId"]

                val branchId =
                    branchIdRaw
                        ?.toUuidOrNull()

                if (
                    branchIdRaw != null &&
                    branchId == null
                ) {
                    return@get call.respond(
                        HttpStatusCode.BadRequest,
                        mapOf(
                            "message" to
                                    "Query parameter 'branchId' must be a valid UUID.",
                        ),
                    )
                }

                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId =
                                user.companyId,
                            employeeId =
                                user.employeeId,
                        )

                val response =
                    service.findForPeriod(
                        companyId =
                            user.companyId,
                        accessibleBranchIds =
                            accessibleBranchIds,
                        from = from,
                        to = to,
                        branchId =
                            branchId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }

            /**
             * Corrects Payroll Clock In / Clock Out for one completed
             * Attendance record.
             */
            put(
                "/shifts/{shiftId}/payroll-time"
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "payroll.timekeeping.update",
                    )

                val shiftId =
                    call.parameters["shiftId"]
                        ?.toUuidOrNull()
                        ?: return@put call.respond(
                            HttpStatusCode.BadRequest,
                            mapOf(
                                "message" to
                                        "shiftId must be a valid UUID.",
                            ),
                        )

                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId =
                                user.companyId,
                            employeeId =
                                user.employeeId,
                        )

                val request =
                    call.receive<
                            CorrectPayrollTimeRequest
                            >()

                val response =
                    service.correctPayrollTime(
                        companyId =
                            user.companyId,
                        accessibleBranchIds =
                            accessibleBranchIds,
                        shiftId = shiftId,
                        performedByEmployeeId =
                            user.employeeId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }

            /**
             * Corrects Billing Clock In / Clock Out independently from Payroll.
             */
            put(
                "/shifts/{shiftId}/billing-time"
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "billing.timekeeping.update",
                    )

                val shiftId =
                    call.parameters["shiftId"]
                        ?.toUuidOrNull()
                        ?: return@put call.respond(
                            HttpStatusCode.BadRequest,
                            mapOf(
                                "message" to
                                        "shiftId must be a valid UUID.",
                            ),
                        )

                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId =
                                user.companyId,
                            employeeId =
                                user.employeeId,
                        )

                val request =
                    call.receive<
                            CorrectBillingTimeRequest
                            >()

                val response =
                    service.correctBillingTime(
                        companyId =
                            user.companyId,
                        accessibleBranchIds =
                            accessibleBranchIds,
                        shiftId = shiftId,
                        performedByEmployeeId =
                            user.employeeId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }
        }
    }
}

private fun String.toLocalDateOrNull():
        LocalDate? =
    runCatching {
        LocalDate.parse(this)
    }.getOrNull()

private fun String.toUuidOrNull():
        UUID? =
    runCatching {
        UUID.fromString(this)
    }.getOrNull()
