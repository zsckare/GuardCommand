package com.modules.payroll.overtime

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID

object UsStatesTable : Table("us_states") {

    val id =
        javaUUID("id")

    val code =
        varchar(
            name = "code",
            length = 2,
        )

    val name =
        varchar(
            name = "name",
            length = 100,
        )

    override val primaryKey =
        PrimaryKey(id)
}