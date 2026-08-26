package com.modules.schedule.breaktype

import kotlinx.serialization.Serializable

@Serializable
data class BreakTypeResponse(
    val id: String,
    val companyId: String,

    val code: String,
    val name: String,

    val payrollTreatment: String,
    val billingTreatment: String,

    val defaultDurationMinutes: Int?,

    val status: String,
)

@Serializable
data class CreateBreakTypeRequest(
    val code: String,
    val name: String,

    val payrollTreatment: String,
    val billingTreatment: String,

    val defaultDurationMinutes: Int? = null,
)

@Serializable
data class UpdateBreakTypeRequest(
    val code: String,
    val name: String,

    val payrollTreatment: String,
    val billingTreatment: String,

    val defaultDurationMinutes: Int? = null,

    val status: String,
)

fun BreakType.toResponse():
        BreakTypeResponse =
    BreakTypeResponse(
        id =
            id.toString(),

        companyId =
            companyId.toString(),

        code =
            code,

        name =
            name,

        payrollTreatment =
            payrollTreatment.name,

        billingTreatment =
            billingTreatment.name,

        defaultDurationMinutes =
            defaultDurationMinutes,

        status =
            status.name,
    )