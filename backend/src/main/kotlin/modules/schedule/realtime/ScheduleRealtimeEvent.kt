package com.modules.schedule.realtime

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Serializable
data class ScheduleRealtimeAuthenticateRequest(
    val type: String,
    val accessToken: String,
    val branchId: String,
)

@Serializable
data class ScheduleRealtimeEvent(
    val type: String,
    val branchId: String,
    val shiftId: String? = null,
    val actorEmployeeId: String? = null,
    val occurredAt: String,
) {
    companion object {
        fun connected(
            branchId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "CONNECTED",
                branchId =
                    branchId,
            )

        fun shiftCreated(
            branchId: UUID,
            shiftId: UUID,
            actorEmployeeId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "SHIFT_CREATED",
                branchId =
                    branchId,
                shiftId =
                    shiftId,
                actorEmployeeId =
                    actorEmployeeId,
            )

        fun shiftUpdated(
            branchId: UUID,
            shiftId: UUID,
            actorEmployeeId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "SHIFT_UPDATED",
                branchId =
                    branchId,
                shiftId =
                    shiftId,
                actorEmployeeId =
                    actorEmployeeId,
            )

        fun shiftConfirmationUpdated(
            branchId: UUID,
            shiftId: UUID,
            actorEmployeeId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "SHIFT_CONFIRMATION_UPDATED",
                branchId =
                    branchId,
                shiftId =
                    shiftId,
                actorEmployeeId =
                    actorEmployeeId,
            )

        fun shiftBreakUpdated(
            branchId: UUID,
            shiftId: UUID,
            actorEmployeeId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "SHIFT_BREAK_UPDATED",
                branchId =
                    branchId,
                shiftId =
                    shiftId,
                actorEmployeeId =
                    actorEmployeeId,
            )

        fun shiftCancelled(
            branchId: UUID,
            shiftId: UUID,
            actorEmployeeId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "SHIFT_CANCELLED",
                branchId =
                    branchId,
                shiftId =
                    shiftId,
                actorEmployeeId =
                    actorEmployeeId,
            )

        fun weekPublished(
            branchId: UUID,
            actorEmployeeId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "SCHEDULE_WEEK_PUBLISHED",
                branchId =
                    branchId,
                actorEmployeeId =
                    actorEmployeeId,
            )

        fun weekUnpublished(
            branchId: UUID,
            actorEmployeeId: UUID,
        ): ScheduleRealtimeEvent =
            create(
                type =
                    "SCHEDULE_WEEK_UNPUBLISHED",
                branchId =
                    branchId,
                actorEmployeeId =
                    actorEmployeeId,
            )

        private fun create(
            type: String,
            branchId: UUID,
            shiftId: UUID? = null,
            actorEmployeeId: UUID? = null,
        ): ScheduleRealtimeEvent =
            ScheduleRealtimeEvent(
                type =
                    type,
                branchId =
                    branchId.toString(),
                shiftId =
                    shiftId?.toString(),
                actorEmployeeId =
                    actorEmployeeId
                        ?.toString(),
                occurredAt =
                    Instant.now().toString(),
            )
    }
}
