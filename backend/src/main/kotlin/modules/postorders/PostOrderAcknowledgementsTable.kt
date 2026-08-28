package com.modules.postorders

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object PostOrderAcknowledgementsTable :
    Table("post_order_acknowledgements") {

    val id =
        javaUUID("id")

    val postOrderVersionId =
        javaUUID("post_order_version_id")

    val shiftId =
        javaUUID("shift_id")

    val employeeId =
        javaUUID("employee_id")

    val acknowledgedAt =
        timestampWithTimeZone(
            "acknowledged_at"
        )

    override val primaryKey =
        PrimaryKey(id)
}
