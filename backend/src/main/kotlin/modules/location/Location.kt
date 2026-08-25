package com.modules.location

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class Location(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,

    val branchId: UUID?,

    val name: String,

    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,
    val timezone: String?,

    val status: LocationStatus,

    val payRate: BigDecimal?,
    val billRate: BigDecimal?,

    val supervisorEmployeeId: UUID?,

    val geofenceActive: Boolean,
    val geofenceRadius: BigDecimal?,

    val createdAt: Instant,
    val updatedAt: Instant,
)