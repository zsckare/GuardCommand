package com.modules.authorization

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.notLike
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.util.UUID

class PermissionRepository {

    suspend fun findAll(): List<Permission> =
        dbQuery {
            PermissionsTable
                .selectAll()
                .orderBy(
                    PermissionsTable.module to
                            SortOrder.ASC,

                    PermissionsTable.code to
                            SortOrder.ASC,
                )
                .map {
                    it.toPermission()
                }
        }

    suspend fun findById(
        id: UUID,
    ): Permission? =
        dbQuery {
            PermissionsTable
                .selectAll()
                .where {
                    PermissionsTable.id eq id
                }
                .singleOrNull()
                ?.toPermission()
        }

    suspend fun findByCodes(
        codes: List<String>,
    ): List<Permission> =
        dbQuery {
            findByCodesInTransaction(
                codes
            )
        }

    suspend fun findTenantPermissions():
            List<Permission> =
        dbQuery {
            findTenantPermissionsInTransaction()
        }

    /*
     * Transaction-aware variant used during
     * Company provisioning.
     *
     * Tenant administrators receive every
     * permission except platform permissions.
     */
    suspend fun findTenantPermissionsInTransaction():
            List<Permission> {

        return PermissionsTable
            .selectAll()
            .where {
                PermissionsTable.code notLike
                        "platform.%"
            }
            .orderBy(
                PermissionsTable.module to
                        SortOrder.ASC,

                PermissionsTable.code to
                        SortOrder.ASC,
            )
            .map {
                it.toPermission()
            }
    }

    suspend fun findByCodesInTransaction(
        codes: List<String>,
    ): List<Permission> {

        if (codes.isEmpty()) {
            return emptyList()
        }

        return PermissionsTable
            .selectAll()
            .where {
                PermissionsTable.code inList
                        codes
            }
            .map { row ->
                row.toPermission()
            }
    }

    suspend fun findByCode(
        code: String,
    ): Permission? =
        dbQuery {
            PermissionsTable
                .selectAll()
                .where {
                    PermissionsTable.code eq
                            code
                }
                .singleOrNull()
                ?.toPermission()
        }

    suspend fun findByIds(
        ids: List<UUID>,
    ): List<Permission> =
        dbQuery {

            if (ids.isEmpty()) {
                return@dbQuery emptyList()
            }

            PermissionsTable
                .selectAll()
                .where {
                    PermissionsTable.id inList
                            ids
                }
                .map {
                    it.toPermission()
                }
        }

    private fun ResultRow.toPermission():
            Permission =
        Permission(
            id =
                this[
                    PermissionsTable.id
                ],

            code =
                this[
                    PermissionsTable.code
                ],

            name =
                this[
                    PermissionsTable.name
                ],

            description =
                this[
                    PermissionsTable.description
                ],

            module =
                this[
                    PermissionsTable.module
                ],
        )
}