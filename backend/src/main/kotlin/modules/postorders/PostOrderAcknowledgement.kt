package com.modules.postorders

import java.time.Instant
import java.util.UUID

data class PostOrderAcknowledgement(
    val id: UUID,
    val postOrderVersionId: UUID,
    val shiftId: UUID,
    val employeeId: UUID,
    val acknowledgedAt: Instant,
)
