package com.modules.authorization

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.util.UUID

class AuthorizationRepository {

    suspend fun getPermissionsForRole(
        roleId: UUID,
    ): List<Permission> = dbQuery {

        val permissionIds =
            RolePermissionsTable
                .selectAll()
                .where {
                    RolePermissionsTable.roleId eq roleId
                }
                .map { row ->
                    row[RolePermissionsTable.permissionId]
                }

        if (permissionIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        PermissionsTable
            .selectAll()
            .where {
                PermissionsTable.id inList permissionIds
            }
            .map { row ->
                Permission(
                    id = row[PermissionsTable.id],
                    code = row[PermissionsTable.code],
                    name = row[PermissionsTable.name],
                    description = row[PermissionsTable.description],
                    module = row[PermissionsTable.module],
                )
            }
    }

    suspend fun replaceRolePermissions(
        roleId: UUID,
        permissionIds: List<UUID>,
    ) = dbQuery {
        replaceRolePermissionsInTransaction(
            roleId = roleId,
            permissionIds = permissionIds,
        )
    }

    suspend fun replaceRolePermissionsInTransaction(
        roleId: UUID,
        permissionIds: List<UUID>,
    ) {
        RolePermissionsTable.deleteWhere {
            RolePermissionsTable.roleId eq roleId
        }

        if (permissionIds.isNotEmpty()) {
            RolePermissionsTable.batchInsert(
                permissionIds.distinct(),
            ) { permissionId ->

                this[RolePermissionsTable.roleId] =
                    roleId

                this[RolePermissionsTable.permissionId] =
                    permissionId
            }
        }
    }

    suspend fun getPermissionCodesForEmployee(
        employeeId: UUID,
    ): Set<String> = dbQuery {

        val roleIds =
            EmployeeRolesTable
                .selectAll()
                .where {
                    EmployeeRolesTable.employeeId eq employeeId
                }
                .map { row ->
                    row[EmployeeRolesTable.roleId]
                }

        if (roleIds.isEmpty()) {
            return@dbQuery emptySet()
        }

        val permissionIds =
            RolePermissionsTable
                .selectAll()
                .where {
                    RolePermissionsTable.roleId inList roleIds
                }
                .map { row ->
                    row[RolePermissionsTable.permissionId]
                }
                .distinct()

        if (permissionIds.isEmpty()) {
            return@dbQuery emptySet()
        }

        PermissionsTable
            .selectAll()
            .where {
                PermissionsTable.id inList permissionIds
            }
            .map { row ->
                row[PermissionsTable.code]
            }
            .toSet()
    }
}