package com.modules.selfservice

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import java.util.UUID

fun Route.selfServiceRoutes(service: SelfServiceService, authorizationService: AuthorizationService) {
    authenticate("auth-jwt") {
        // Employee-owned mobile self-service endpoints.
        route("/api/v1/mobile/me") {
            get("/open-shifts") {
                val user = call.authenticatedUser()
                call.respond(service.openShifts(user.companyId, user.employeeId))
            }
            post("/open-shifts/{shiftId}/request") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.Created, service.requestOpenShift(user.companyId, user.employeeId, call.parameters["shiftId"].uuid("shiftId")))
            }
            post("/open-shift-requests/{requestId}/cancel") {
                val user = call.authenticatedUser()
                call.respond(service.cancelOpenShiftRequest(user.companyId, user.employeeId, call.parameters["requestId"].uuid("requestId")))
            }
            get("/shift-swaps") {
                val user = call.authenticatedUser()
                call.respond(service.ownSwaps(user.companyId, user.employeeId))
            }
            post("/shift-swaps") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.Created, service.createSwap(user.companyId, user.employeeId, call.receive<CreateShiftSwapRequest>()))
            }
            get("/shift-swaps/candidates") {
                val user = call.authenticatedUser()
                val shiftId = call.request.queryParameters["shiftId"].uuid("shiftId")
                call.respond(service.swapCandidates(user.companyId, user.employeeId, shiftId))
            }
            post("/shift-swaps/{swapId}/accept") {
                val user = call.authenticatedUser()
                call.respond(service.acceptSwap(user.companyId, call.parameters["swapId"].uuid("swapId"), user.employeeId))
            }
            post("/shift-swaps/{swapId}/cancel") {
                val user = call.authenticatedUser()
                call.respond(service.cancelSwap(user.companyId, call.parameters["swapId"].uuid("swapId"), user.employeeId))
            }
        }

        // Supervisor/admin workflow endpoints.
        route("/api/v1/self-service") {
            get("/open-shift-requests") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.open_shift.view")
                call.respond(service.listOpenShiftRequests(user.companyId))
            }
            post("/open-shift-requests/{requestId}/approve") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.open_shift.approve")
                call.respond(service.approveOpenShiftRequest(user.companyId, call.parameters["requestId"].uuid("requestId"), user.employeeId, call.receive<OpenShiftDecisionRequest>().note))
            }
            post("/open-shift-requests/{requestId}/reject") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.open_shift.approve")
                call.respond(service.rejectOpenShiftRequest(user.companyId, call.parameters["requestId"].uuid("requestId"), user.employeeId, call.receive<OpenShiftDecisionRequest>().note))
            }
            get("/shift-swaps") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift_swap.view")
                call.respond(service.allSwaps(user.companyId))
            }
            post("/shift-swaps/{swapId}/approve") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift_swap.approve")
                call.respond(service.approveSwap(user.companyId, call.parameters["swapId"].uuid("swapId"), user.employeeId, call.receive<ShiftSwapDecisionRequest>().note))
            }
            post("/shift-swaps/{swapId}/reject") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift_swap.approve")
                call.respond(service.rejectSwap(user.companyId, call.parameters["swapId"].uuid("swapId"), user.employeeId, call.receive<ShiftSwapDecisionRequest>().note))
            }
        }
    }
}

private fun String?.uuid(field: String): UUID = try { UUID.fromString(this ?: "") } catch (_: Exception) { throw ValidationException(message = "$field must be a valid UUID.") }
