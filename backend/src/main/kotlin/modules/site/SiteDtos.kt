package com.modules.site

import kotlinx.serialization.Serializable

@Serializable
data class CreateSiteRequest(
    val locationId: String,
    val name: String,

    val payRate: String? = null,
    val billRate: String? = null,

    val geofenceActive: Boolean = false,
    val geofenceRadius: String? = null,
)

@Serializable
data class UpdateSiteRequest(
    val name: String? = null,

    val status: String? = null,

    val payRate: String? = null,
    val billRate: String? = null,

    val geofenceActive: Boolean? = null,
    val geofenceRadius: String? = null,
)

@Serializable
data class SiteResponse(
    val id: String,
    val companyId: String,
    val locationId: String,

    val name: String,

    val status: String,

    val payRate: String?,
    val billRate: String?,

    val geofenceActive: Boolean,
    val geofenceRadius: String?,
)

fun Site.toResponse(): SiteResponse =
    SiteResponse(
        id = id.toString(),
        companyId = companyId.toString(),
        locationId = locationId.toString(),

        name = name,

        status = status.name,

        payRate =
            payRate?.toPlainString(),

        billRate =
            billRate?.toPlainString(),

        geofenceActive =
            geofenceActive,

        geofenceRadius =
            geofenceRadius?.toPlainString(),
    )