package com.modules.client

import kotlinx.serialization.Serializable
@Serializable
data class CreateClientRequest(
    val branchId: String,

    val code: String,
    val name: String,

    val contactName: String? = null,
    val contactEmail: String? = null,
    val contactPhone: String? = null,

    val billingEmail: String? = null,

    val address: String? = null,
    val aptSuite: String? = null,
)

@Serializable
data class UpdateClientRequest(
    val branchId: String? = null,

    val code: String? = null,
    val name: String? = null,
    val status: String? = null,

    val contactName: String? = null,
    val contactEmail: String? = null,
    val contactPhone: String? = null,

    val billingEmail: String? = null,

    val address: String? = null,
    val aptSuite: String? = null,
)

@Serializable
data class ClientResponse(
    val id: String,
    val companyId: String,

    val branchId: String?,

    val code: String,
    val name: String,
    val status: String,

    val contactName: String?,
    val contactEmail: String?,
    val contactPhone: String?,

    val billingEmail: String?,

    val address: String?,
    val aptSuite: String?,
)

fun Client.toResponse(): ClientResponse =
    ClientResponse(
        id =
            id.toString(),

        companyId =
            companyId.toString(),

        branchId =
            branchId?.toString(),

        code =
            code,

        name =
            name,

        status =
            status.name,

        contactName =
            contactName,

        contactEmail =
            contactEmail,

        contactPhone =
            contactPhone,

        billingEmail =
            billingEmail,

        address =
            address,

        aptSuite =
            aptSuite,
    )