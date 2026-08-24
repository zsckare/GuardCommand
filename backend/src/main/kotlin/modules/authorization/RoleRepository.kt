package com.modules.authorization

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class RoleRepository {

    suspend fun create(
        companyId: UUID?,
        name: String,
        scope: RoleScope,
        description: String?,
    ): Role = dbQuery {
        createInTransaction(
            companyId = companyId,
            name = name,
            scope = scope,
            description = description,
        )
    }

    suspend fun createInTransaction(
        companyId: UUID?,
        name: String,
        scope: RoleScope,
        description: String?,
    ): Role {
        val id = UUID.randomUUID()
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        RolesTable.insert {
            it[RolesTable.id] = id
            it[RolesTable.companyId] = companyId
            it[RolesTable.name] = name
            it[RolesTable.scope] = scope.name
            it[RolesTable.description] = description
            it[RolesTable.status] = RoleStatus.ACTIVE.name
            it[RolesTable.createdAt] = now
            it[RolesTable.updatedAt] = now
        }

        return Role(
            id = id,
            companyId = companyId,
            name = name,
            scope = scope,
            description = description,
            status = RoleStatus.ACTIVE,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun findTenantAdministrator(
        companyId: UUID,
    ): Role? =
        findByName(
            companyId = companyId,
            name = SystemRoles.TENANT_ADMINISTRATOR,
        )
    suspend fun findById(
        id: UUID,
    ): Role? = dbQuery {
        RolesTable
            .selectAll()
            .where {
                RolesTable.id eq id
            }
            .singleOrNull()
            ?.toRole()
    }

    suspend fun findAllByCompany(
        companyId: UUID,
    ): List<Role> = dbQuery {
        RolesTable
            .selectAll()
            .where {
                (RolesTable.companyId eq companyId) and
                        (RolesTable.scope eq RoleScope.TENANT.name)
            }
            .map { row ->
                row.toRole()
            }
    }

    suspend fun findByName(
        companyId: UUID,
        name: String,
    ): Role? = dbQuery {
        RolesTable
            .selectAll()
            .where {
                (RolesTable.companyId eq companyId) and
                        (RolesTable.scope eq RoleScope.TENANT.name) and
                        (RolesTable.name eq name)
            }
            .singleOrNull()
            ?.toRole()
    }

    suspend fun findPlatformRoleByName(
        name: String,
    ): Role? = dbQuery {
        RolesTable
            .selectAll()
            .where {
                (RolesTable.scope eq RoleScope.PLATFORM.name) and
                        (RolesTable.name eq name)
            }
            .singleOrNull()
            ?.toRole()
    }
    suspend fun update(
        id: UUID,
        name: String?,
        description: String?,
        status: RoleStatus?,
    ): Role? = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        val updatedRows =
            RolesTable.update(
                where = {
                    RolesTable.id eq id
                }
            ) {
                name?.let { value ->
                    it[RolesTable.name] = value
                }

                description?.let { value ->
                    it[RolesTable.description] = value
                }

                status?.let { value ->
                    it[RolesTable.status] = value.name
                }

                it[RolesTable.updatedAt] = now
            }

        if (updatedRows == 0) {
            null
        } else {
            RolesTable
                .selectAll()
                .where {
                    RolesTable.id eq id
                }
                .singleOrNull()
                ?.toRole()
        }
    }

    private fun ResultRow.toRole(): Role =
        Role(
            id = this[RolesTable.id],
            companyId = this[RolesTable.companyId],
            name = this[RolesTable.name],
            scope = RoleScope.valueOf(
                this[RolesTable.scope]
            ),
            description = this[RolesTable.description],
            status = RoleStatus.valueOf(
                this[RolesTable.status]
            ),
            createdAt = this[RolesTable.createdAt].toInstant(),
            updatedAt = this[RolesTable.updatedAt].toInstant(),
        )
}