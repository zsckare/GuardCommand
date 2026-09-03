package com.modules.location

import kotlinx.serialization.Serializable

@Serializable
data class CreateLocationRequest(
    val clientId: String,
    val branchId: String,

    val name: String,

    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val city: String? = null,
    val state: String? = null,
    val postalCode: String? = null,
    val country: String? = null,
    val timezone: String? = null,

    val payRate: String? = null,
    val billRate: String? = null,

    val purchaseOrderNumber: String? = null,
    val salesTaxRate: String = "0.0000",

    val supervisorEmployeeId: String? = null,

    val geofenceActive: Boolean = false,
    val geofenceRadius: String? = null,
)

@Serializable
data class UpdateLocationRequest(
    val branchId: String? = null,

    val name: String? = null,

    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val city: String? = null,
    val state: String? = null,
    val postalCode: String? = null,
    val country: String? = null,
    val timezone: String? = null,

    val status: String? = null,

    val payRate: String? = null,
    val billRate: String? = null,

    val purchaseOrderNumber: String? = null,
    val salesTaxRate: String? = null,

    val supervisorEmployeeId: String? = null,

    val geofenceActive: Boolean? = null,
    val geofenceRadius: String? = null,
)

@Serializable
data class LocationResponse(
    val id: String,
    val companyId: String,
    val clientId: String,

    val branchId: String?,

    val name: String,

    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,
    val timezone: String?,

    val status: String,

    val payRate: String?,
    val billRate: String?,

    val purchaseOrderNumber: String?,
    val salesTaxRate: String,

    val supervisorEmployeeId: String?,

    val geofenceActive: Boolean,
    val geofenceRadius: String?,
)

fun Location.toResponse(): LocationResponse =
    LocationResponse(
        id = id.toString(),

        companyId =
            companyId.toString(),

        clientId =
            clientId.toString(),

        branchId =
            branchId?.toString(),

        name = name,

        addressLine1 =
            addressLine1,

        addressLine2 =
            addressLine2,

        city = city,

        state = state,

        postalCode =
            postalCode,

        country = country,

        timezone = timezone,

        status =
            status.name,

        payRate =
            payRate?.toPlainString(),

        billRate =
            billRate?.toPlainString(),

        purchaseOrderNumber =
            purchaseOrderNumber,

        salesTaxRate =
            salesTaxRate.toPlainString(),

        supervisorEmployeeId =
            supervisorEmployeeId
                ?.toString(),

        geofenceActive =
            geofenceActive,

        geofenceRadius =
            geofenceRadius
                ?.toPlainString(),
    )