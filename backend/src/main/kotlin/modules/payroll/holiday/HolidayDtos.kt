package com.modules.payroll.holiday

import kotlinx.serialization.Serializable

@Serializable
data class CreateHolidayRequest(
    val name: String,
    val date: String,
)

@Serializable
data class UpdateHolidayRequest(
    val name: String? = null,
    val date: String? = null,
    val active: Boolean? = null,
)

@Serializable
data class HolidayResponse(
    val id: String,
    val companyId: String,
    val name: String,
    val date: String,
    val year: Int,
    val active: Boolean,
)

fun Holiday.toResponse(): HolidayResponse =
    HolidayResponse(
        id = id.toString(),
        companyId = companyId.toString(),
        name = name,
        date = date.toString(),
        year = year,
        active = active,
    )