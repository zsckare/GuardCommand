package com.modules.site

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class Site(
    val id: UUID,
    val companyId: UUID,
    val locationId: UUID,

    val name: String,

    val status: SiteStatus,

    val payRate: BigDecimal?,
    val billRate: BigDecimal?,

    val geofenceActive: Boolean,
    val geofenceRadius: BigDecimal?,

    val createdAt: Instant,
    val updatedAt: Instant,
)