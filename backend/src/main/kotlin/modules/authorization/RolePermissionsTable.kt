package com.modules.authorization

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID

object RolePermissionsTable : Table("role_permissions") {

    val roleId =
        javaUUID("role_id")
            .references(RolesTable.id)

    val permissionId =
        javaUUID("permission_id")
            .references(PermissionsTable.id)

    override val primaryKey =
        PrimaryKey(
            roleId,
            permissionId
        )
}