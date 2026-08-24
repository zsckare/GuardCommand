package com.modules.company

import com.database.dbQuery
import com.modules.company.CompaniesTable.tenantCode
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.core.eq
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class CompanyRepository {

    suspend fun create(
        name: String,
        slug: String,
        tenantCode: String,
    ): Company = dbQuery {
        val id = UUID.randomUUID()
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        CompaniesTable.insert {
            it[CompaniesTable.id] = id
            it[CompaniesTable.name] = name
            it[CompaniesTable.slug] = slug
            it[CompaniesTable.status] = CompanyStatus.ACTIVE.name
            it[CompaniesTable.tenantCode] = tenantCode
            it[CompaniesTable.createdAt] = now
            it[CompaniesTable.updatedAt] = now
        }

        Company(
            id = id,
            name = name,
            slug = slug,
            tenantCode = tenantCode,
            status = CompanyStatus.ACTIVE,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }


    suspend fun createInTransaction(
        name: String,
        slug: String,
        tenantCode: String,
    ): Company {
        val id = UUID.randomUUID()
        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        CompaniesTable.insert {
            it[CompaniesTable.id] = id
            it[CompaniesTable.name] = name
            it[CompaniesTable.slug] = slug
            it[CompaniesTable.status] =
                CompanyStatus.ACTIVE.name
            it[CompaniesTable.tenantCode] =
                tenantCode
            it[CompaniesTable.createdAt] = now
            it[CompaniesTable.updatedAt] = now
        }

        return Company(
            id = id,
            name = name,
            slug = slug,
            tenantCode = tenantCode,
            status = CompanyStatus.ACTIVE,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun findById(id: UUID): Company? = dbQuery {
        CompaniesTable
            .selectAll()
            .where { CompaniesTable.id eq id }
            .singleOrNull()
            ?.toCompany()
    }

    suspend fun findBySlug(slug: String): Company? = dbQuery {
        CompaniesTable
            .selectAll()
            .where { CompaniesTable.slug eq slug }
            .singleOrNull()
            ?.toCompany()
    }

    suspend fun findAll(): List<Company> = dbQuery {
        CompaniesTable
            .selectAll()
            .map { it.toCompany() }
    }

    suspend fun update(
        id: UUID,
        name: String?,
        status: CompanyStatus?,
    ): Company? = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        val updatedRows = CompaniesTable.update(
            where = { CompaniesTable.id eq id }
        ) {
            name?.let { value ->
                it[CompaniesTable.name] = value
            }

            status?.let { value ->
                it[CompaniesTable.status] = value.name
            }

            it[updatedAt] = now
        }

        if (updatedRows == 0) {
            null
        } else {
            CompaniesTable
                .selectAll()
                .where { CompaniesTable.id eq id }
                .singleOrNull()
                ?.toCompany()
        }
    }

    suspend fun findByTenantCode(
        tenantCode: String,
    ): Company? = dbQuery {
        CompaniesTable
            .selectAll()
            .where {
                CompaniesTable.tenantCode eq tenantCode
            }
            .singleOrNull()
            ?.toCompany()
    }

    private fun ResultRow.toCompany(): Company =
        Company(
            id = this[CompaniesTable.id],
            name = this[CompaniesTable.name],
            slug = this[CompaniesTable.slug],
            status = CompanyStatus.valueOf(
                this[CompaniesTable.status]
            ),
            tenantCode = this[CompaniesTable.tenantCode],
            createdAt = this[CompaniesTable.createdAt].toInstant(),
            updatedAt = this[CompaniesTable.updatedAt].toInstant(),
        )
}