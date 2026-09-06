package com.modules.schedule.health

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.time.LocalDateTime
import java.util.UUID

data class ScheduleHealthRow(
    val shiftId: UUID,
    val employeeId: UUID?,
    val employeeName: String?,
    val clientName: String,
    val locationId: UUID,
    val locationName: String,
    val siteId: UUID?,
    val siteName: String?,
    val startLocalDateTime: LocalDateTime,
    val endLocalDateTime: LocalDateTime,
)

class ScheduleHealthRepository {
    suspend fun listRows(
        companyId: UUID,
        branchId: UUID,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<ScheduleHealthRow> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                sh.id AS shift_id,
                sh.employee_id,
                CASE
                    WHEN e.id IS NULL THEN NULL
                    ELSE CONCAT(e.first_name, ' ', e.last_name)
                END AS employee_name,
                c.name AS client_name,
                sh.location_id,
                l.name AS location_name,
                sh.site_id,
                si.name AS site_name,
                sh.start_local_datetime,
                sh.end_local_datetime
            FROM shifts sh
            JOIN clients c
              ON c.id = sh.client_id
            JOIN locations l
              ON l.id = sh.location_id
            LEFT JOIN sites si
              ON si.id = sh.site_id
            LEFT JOIN employees e
              ON e.id = sh.employee_id
            WHERE sh.company_id = ?
              AND sh.branch_id = ?
              AND sh.lifecycle_status <> 'CANCELLED'
              AND sh.start_local_datetime < ?
              AND sh.end_local_datetime > ?
            ORDER BY sh.start_local_datetime, sh.id
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, branchId)
            statement.setObject(3, to)
            statement.setObject(4, from)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            ScheduleHealthRow(
                                shiftId =
                                    result.getObject(
                                        "shift_id",
                                        UUID::class.java,
                                    ),
                                employeeId =
                                    result.getObject(
                                        "employee_id",
                                        UUID::class.java,
                                    ),
                                employeeName =
                                    result.getString(
                                        "employee_name",
                                    ),
                                clientName =
                                    result.getString(
                                        "client_name",
                                    ),
                                locationId =
                                    result.getObject(
                                        "location_id",
                                        UUID::class.java,
                                    ),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteId =
                                    result.getObject(
                                        "site_id",
                                        UUID::class.java,
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                startLocalDateTime =
                                    result.getObject(
                                        "start_local_datetime",
                                        LocalDateTime::class.java,
                                    ),
                                endLocalDateTime =
                                    result.getObject(
                                        "end_local_datetime",
                                        LocalDateTime::class.java,
                                    ),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun currentConnection(): Connection =
        TransactionManager.current()
            .connection
            .connection as Connection
}
