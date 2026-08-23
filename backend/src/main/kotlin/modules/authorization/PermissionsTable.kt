package com.modules.authorization

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID

object PermissionsTable : Table("permissions") {

    val id =
        javaUUID("id")

    val code =
        varchar("code", 150)

    val name =
        varchar("name", 150)

    val description =
        text("description")
            .nullable()

    val module =
        varchar("module", 80)

    override val primaryKey =
        PrimaryKey(id)
}