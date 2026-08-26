package com.modules.company

import kotlinx.serialization.Serializable


@Serializable
data class UpdateCompanyRequest(
    val name: String? = null,
    val status: String? = null,
)


@Serializable
data class CompanyResponse(
    val id: String,
    val name: String,
    val slug: String,
    val tenantCode: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
)


/*
 * Used when creating the first administrator
 * during Company provisioning.
 *
 * This flow creates the initial credentials
 * because no invitation flow exists yet for
 * the first administrator.
 */
@Serializable
data class InitialCompanyAdministratorRequest(
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
)


/*
 * Used when a PLATFORM administrator adds
 * another TENANT_ADMINISTRATOR to an
 * existing Company.
 *
 * Credentials are NOT created here.
 * The Employee starts as PENDING and will
 * activate through the invitation flow.
 */
@Serializable
data class CreateCompanyAdministratorRequest(
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String,
)


@Serializable
data class CreateCompanyRequest(
    val name: String,
    val slug: String,
    val tenantCode: String,
    val administrator:
    InitialCompanyAdministratorRequest,
)


fun Company.toResponse(): CompanyResponse =
    CompanyResponse(
        id =
            id.toString(),

        name =
            name,

        slug =
            slug,

        status =
            status.name,

        tenantCode =
            tenantCode,

        createdAt =
            createdAt.toString(),

        updatedAt =
            updatedAt.toString(),
    )