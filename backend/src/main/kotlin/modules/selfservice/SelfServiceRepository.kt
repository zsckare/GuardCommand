package com.modules.selfservice

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.math.RoundingMode
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.util.UUID

class SelfServiceRepository {
    suspend fun listOpenShiftRows(companyId: UUID, employeeId: UUID): List<OpenShiftRow> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT s.id, s.branch_id, s.client_id, c.name AS client_name,
                   s.location_id, l.name AS location_name, s.site_id, si.name AS site_name,
                   s.start_local_datetime, s.end_local_datetime,
                   EXTRACT(EPOCH FROM (s.end_local_datetime - s.start_local_datetime)) / 3600.0 AS duration_hours,
                   r.status AS request_status
            FROM shifts s
            JOIN clients c ON c.id = s.client_id
            JOIN locations l ON l.id = s.location_id
            LEFT JOIN sites si ON si.id = s.site_id
            LEFT JOIN LATERAL (
                SELECT status FROM open_shift_requests osr
                WHERE osr.company_id = s.company_id AND osr.shift_id = s.id AND osr.employee_id = ?
                ORDER BY requested_at DESC LIMIT 1
            ) r ON TRUE
            WHERE s.company_id = ?
              AND s.employee_id IS NULL
              AND s.publication_status = 'PUBLISHED'
              AND s.lifecycle_status = 'ACTIVE'
              AND s.end_local_datetime > LOCALTIMESTAMP
            ORDER BY s.start_local_datetime
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, employeeId)
            statement.setObject(2, companyId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toOpenShiftRow()) } }
        }
    }

    suspend fun expireStaleOpenShiftRequests(
        companyId: UUID,
    ) = dbQuery {
        currentConnection().prepareStatement(
            """
            UPDATE open_shift_requests r
            SET status = 'EXPIRED',
                updated_at = NOW()
            FROM shifts sh
            JOIN locations l
              ON l.id = sh.location_id
            WHERE r.company_id = ?
              AND r.shift_id = sh.id
              AND r.status = 'REQUESTED'
              AND (
                  sh.employee_id IS NOT NULL OR
                  sh.lifecycle_status <> 'ACTIVE' OR
                  sh.publication_status <> 'PUBLISHED' OR
                  sh.start_local_datetime <=
                      (
                          NOW() AT TIME ZONE
                          COALESCE(
                              NULLIF(l.timezone, ''),
                              'UTC'
                          )
                      )
              )
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.executeUpdate()
        }
    }

    suspend fun findEmployeesWithPermission(
        companyId: UUID,
        permissionCode: String,
    ): List<UUID> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT DISTINCT e.id
            FROM employees e
            JOIN employee_roles er ON er.employee_id = e.id
            JOIN role_permissions rp ON rp.role_id = er.role_id
            JOIN permissions p ON p.id = rp.permission_id
            WHERE e.company_id = ?
              AND e.status = 'ACTIVE'
              AND e.is_deleted = FALSE
              AND p.code = ?
            ORDER BY e.id
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setString(2, permissionCode)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(result.getObject("id", UUID::class.java))
                    }
                }
            }
        }
    }

    suspend fun createOpenShiftRequest(companyId: UUID, shiftId: UUID, employeeId: UUID): OpenShiftRequestResponse = dbQuery {
        val connection = currentConnection()
        val id = UUID.randomUUID()
        connection.prepareStatement(
            "INSERT INTO open_shift_requests (id, company_id, shift_id, employee_id) VALUES (?, ?, ?, ?)",
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, shiftId)
            statement.setObject(4, employeeId)
            statement.executeUpdate()
        }
        findOpenShiftRequest(connection, companyId, id)!!
    }

    suspend fun cancelOwnOpenShiftRequest(companyId: UUID, requestId: UUID, employeeId: UUID): OpenShiftRequestResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            "UPDATE open_shift_requests SET status='CANCELLED', updated_at=NOW() WHERE id=? AND company_id=? AND employee_id=? AND status='REQUESTED'",
        ).use { statement ->
            statement.setObject(1, requestId)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            if (statement.executeUpdate() == 0) return@dbQuery null
        }
        findOpenShiftRequest(connection, companyId, requestId)
    }

    suspend fun listOpenShiftRequests(companyId: UUID): List<OpenShiftRequestResponse> = dbQuery {
        currentConnection().prepareStatement(openShiftRequestSql("WHERE r.company_id = ? ORDER BY r.requested_at DESC")).use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toOpenShiftRequest()) } }
        }
    }

    suspend fun findRequest(companyId: UUID, requestId: UUID): OpenShiftRequestResponse? = dbQuery {
        findOpenShiftRequest(currentConnection(), companyId, requestId)
    }

    suspend fun decideOpenShiftRequest(companyId: UUID, requestId: UUID, actorEmployeeId: UUID, status: String, note: String?): OpenShiftRequestResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            UPDATE open_shift_requests
            SET status=?, decided_by_employee_id=?, decided_at=NOW(), decision_note=?, updated_at=NOW()
            WHERE id=? AND company_id=? AND status='REQUESTED'
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, status)
            statement.setObject(2, actorEmployeeId)
            statement.setString(3, note)
            statement.setObject(4, requestId)
            statement.setObject(5, companyId)
            if (statement.executeUpdate() == 0) return@dbQuery null
        }
        if (status == "APPROVED") {
            // Expire competing requests after the assignment wins.
            val shiftId = findOpenShiftRequest(connection, companyId, requestId)?.shiftId?.let(UUID::fromString)
            if (shiftId != null) {
                connection.prepareStatement(
                    "UPDATE open_shift_requests SET status='EXPIRED', updated_at=NOW() WHERE company_id=? AND shift_id=? AND id<>? AND status='REQUESTED'",
                ).use { statement ->
                    statement.setObject(1, companyId)
                    statement.setObject(2, shiftId)
                    statement.setObject(3, requestId)
                    statement.executeUpdate()
                }
            }
        }
        findOpenShiftRequest(connection, companyId, requestId)
    }


    suspend fun expireStaleSwaps(
        companyId: UUID,
    ) = dbQuery {
        currentConnection().prepareStatement(
            """
            UPDATE shift_swap_requests s
            SET status = 'EXPIRED',
                updated_at = NOW()
            FROM shifts sh
            JOIN locations l ON l.id = sh.location_id
            WHERE s.company_id = ?
              AND s.shift_id = sh.id
              AND s.status IN ('REQUESTED', 'ACCEPTED')
              AND sh.start_local_datetime <=
                  (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.executeUpdate()
        }
    }

    suspend fun isShiftStartInFuture(
        companyId: UUID,
        shiftId: UUID,
    ): Boolean = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                sh.start_local_datetime >
                (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
                AS is_future
            FROM shifts sh
            JOIN locations l ON l.id = sh.location_id
            WHERE sh.company_id = ?
              AND sh.id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, shiftId)
            statement.executeQuery().use { result ->
                result.next() &&
                        result.getBoolean("is_future")
            }
        }
    }

    suspend fun listSwapCandidateRows(
        companyId: UUID,
        requesterEmployeeId: UUID,
    ): List<ShiftSwapCandidateRow> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT e.id,
                   CONCAT(e.first_name, ' ', e.last_name) AS employee_name
            FROM employees e
            WHERE e.company_id = ?
              AND e.id <> ?
              AND e.status = 'ACTIVE'
              AND e.is_deleted = FALSE
            ORDER BY e.first_name, e.last_name, e.id
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, requesterEmployeeId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            ShiftSwapCandidateRow(
                                employeeId = result.getObject("id", UUID::class.java),
                                employeeName = result.getString("employee_name"),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun hasActiveSwapForShift(
        companyId: UUID,
        shiftId: UUID,
    ): Boolean = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT 1
            FROM shift_swap_requests
            WHERE company_id = ?
              AND shift_id = ?
              AND status IN ('REQUESTED', 'ACCEPTED')
            LIMIT 1
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, shiftId)
            statement.executeQuery().use { result ->
                result.next()
            }
        }
    }

    suspend fun createSwap(companyId: UUID, shiftId: UUID, requester: UUID, proposed: UUID?, note: String?): ShiftSwapResponse = dbQuery {
        val connection = currentConnection()
        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO shift_swap_requests (
                id, company_id, shift_id, requested_by_employee_id, proposed_employee_id, employee_note
            ) VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, shiftId)
            statement.setObject(4, requester)
            statement.setObject(5, proposed)
            statement.setString(6, note)
            statement.executeUpdate()
        }
        findSwap(connection, companyId, id)!!
    }

    suspend fun listOwnSwaps(companyId: UUID, employeeId: UUID): List<ShiftSwapResponse> = dbQuery {
        currentConnection().prepareStatement(swapSql("WHERE s.company_id=? AND (s.requested_by_employee_id=? OR s.proposed_employee_id=? OR s.accepted_by_employee_id=? OR (s.proposed_employee_id IS NULL AND s.status='REQUESTED' AND s.requested_by_employee_id<>?)) ORDER BY s.created_at DESC")).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.setObject(3, employeeId)
            statement.setObject(4, employeeId)
            statement.setObject(5, employeeId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toSwap()) } }
        }
    }

    suspend fun listAllSwaps(companyId: UUID): List<ShiftSwapResponse> = dbQuery {
        currentConnection().prepareStatement(swapSql("WHERE s.company_id=? ORDER BY s.created_at DESC")).use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toSwap()) } }
        }
    }

    suspend fun acceptSwap(companyId: UUID, swapId: UUID, employeeId: UUID): ShiftSwapResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            UPDATE shift_swap_requests
            SET accepted_by_employee_id=?, status='ACCEPTED', updated_at=NOW()
            WHERE id=? AND company_id=? AND status='REQUESTED'
              AND requested_by_employee_id<>?
              AND (proposed_employee_id IS NULL OR proposed_employee_id=?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, employeeId)
            statement.setObject(2, swapId)
            statement.setObject(3, companyId)
            statement.setObject(4, employeeId)
            statement.setObject(5, employeeId)
            if (statement.executeUpdate() == 0) return@dbQuery null
        }
        findSwap(connection, companyId, swapId)
    }

    suspend fun cancelSwap(companyId: UUID, swapId: UUID, employeeId: UUID): ShiftSwapResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement("UPDATE shift_swap_requests SET status='CANCELLED', updated_at=NOW() WHERE id=? AND company_id=? AND requested_by_employee_id=? AND status IN ('REQUESTED','ACCEPTED')").use { statement ->
            statement.setObject(1, swapId)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            if (statement.executeUpdate() == 0) return@dbQuery null
        }
        findSwap(connection, companyId, swapId)
    }

    suspend fun findSwap(companyId: UUID, swapId: UUID): ShiftSwapResponse? = dbQuery { findSwap(currentConnection(), companyId, swapId) }

    suspend fun decideSwap(companyId: UUID, swapId: UUID, actor: UUID, status: String, note: String?): ShiftSwapResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            UPDATE shift_swap_requests
            SET status=?, supervisor_note=?, decided_by_employee_id=?, decided_at=NOW(), updated_at=NOW()
            WHERE id=? AND company_id=? AND status='ACCEPTED'
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, status)
            statement.setString(2, note)
            statement.setObject(3, actor)
            statement.setObject(4, swapId)
            statement.setObject(5, companyId)
            if (statement.executeUpdate() == 0) return@dbQuery null
        }
        findSwap(connection, companyId, swapId)
    }

    private fun findOpenShiftRequest(connection: Connection, companyId: UUID, id: UUID): OpenShiftRequestResponse? =
        connection.prepareStatement(openShiftRequestSql("WHERE r.company_id=? AND r.id=?")).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { result -> if (result.next()) result.toOpenShiftRequest() else null }
        }

    private fun findSwap(connection: Connection, companyId: UUID, id: UUID): ShiftSwapResponse? =
        connection.prepareStatement(swapSql("WHERE s.company_id=? AND s.id=?")).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { result -> if (result.next()) result.toSwap() else null }
        }

    private fun openShiftRequestSql(where: String) =
        """
        SELECT
            r.id,
            r.shift_id,
            r.employee_id,
            CONCAT(
                e.first_name,
                ' ',
                e.last_name
            ) AS employee_name,
            sh.client_id,
            c.name AS client_name,
            sh.location_id,
            l.name AS location_name,
            l.timezone AS location_timezone,
            sh.site_id,
            si.name AS site_name,
            sh.start_local_datetime,
            sh.end_local_datetime,
            r.status,
            r.requested_at,
            r.decision_note,
            r.decided_at,
            CASE
                WHEN decided.id IS NULL
                    THEN NULL
                ELSE CONCAT(
                    decided.first_name,
                    ' ',
                    decided.last_name
                )
            END AS decided_by_employee_name
        FROM open_shift_requests r
        JOIN employees e
          ON e.id = r.employee_id
        JOIN shifts sh
          ON sh.id = r.shift_id
         AND sh.company_id = r.company_id
        JOIN clients c
          ON c.id = sh.client_id
        JOIN locations l
          ON l.id = sh.location_id
        LEFT JOIN sites si
          ON si.id = sh.site_id
        LEFT JOIN employees decided
          ON decided.id = r.decided_by_employee_id
        $where
        """.trimIndent()

    private fun swapSql(where: String) =
        """
        SELECT
            s.id,
            s.shift_id,
            s.requested_by_employee_id,
            CONCAT(requester.first_name, ' ', requester.last_name) AS requested_by_employee_name,
            s.proposed_employee_id,
            CASE
                WHEN proposed.id IS NULL THEN NULL
                ELSE CONCAT(proposed.first_name, ' ', proposed.last_name)
            END AS proposed_employee_name,
            s.accepted_by_employee_id,
            CASE
                WHEN accepted.id IS NULL THEN NULL
                ELSE CONCAT(accepted.first_name, ' ', accepted.last_name)
            END AS accepted_by_employee_name,
            sh.client_id,
            c.name AS client_name,
            sh.location_id,
            l.name AS location_name,
            l.timezone AS location_timezone,
            sh.site_id,
            si.name AS site_name,
            sh.start_local_datetime,
            sh.end_local_datetime,
            s.status,
            s.employee_note,
            s.supervisor_note,
            s.created_at,
            s.decided_at,
            CASE
                WHEN decided_by.id IS NULL THEN NULL
                ELSE CONCAT(decided_by.first_name, ' ', decided_by.last_name)
            END AS decided_by_employee_name
        FROM shift_swap_requests s
        JOIN shifts sh ON sh.id = s.shift_id AND sh.company_id = s.company_id
        JOIN employees requester ON requester.id = s.requested_by_employee_id
        LEFT JOIN employees proposed ON proposed.id = s.proposed_employee_id
        LEFT JOIN employees accepted ON accepted.id = s.accepted_by_employee_id
        LEFT JOIN employees decided_by ON decided_by.id = s.decided_by_employee_id
        JOIN clients c ON c.id = sh.client_id
        JOIN locations l ON l.id = sh.location_id
        LEFT JOIN sites si ON si.id = sh.site_id
        $where
        """.trimIndent()

    private fun ResultSet.toOpenShiftRow() = OpenShiftRow(
        id = getObject("id", UUID::class.java),
        branchId = getObject("branch_id", UUID::class.java),
        clientId = getObject("client_id", UUID::class.java),
        clientName = getString("client_name"),
        locationId = getObject("location_id", UUID::class.java),
        locationName = getString("location_name"),
        siteId = getObject("site_id", UUID::class.java),
        siteName = getString("site_name"),
        start = getObject("start_local_datetime", LocalDateTime::class.java),
        end = getObject("end_local_datetime", LocalDateTime::class.java),
        durationHours = (getBigDecimal("duration_hours") ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
        requestStatus = getString("request_status"),
    )

    private fun ResultSet.toOpenShiftRequest() = OpenShiftRequestResponse(
        id = getObject("id", UUID::class.java).toString(),
        shiftId = getObject("shift_id", UUID::class.java).toString(),
        employeeId = getObject("employee_id", UUID::class.java).toString(),
        employeeName = getString("employee_name"),
        clientId = getObject("client_id", UUID::class.java).toString(),
        clientName = getString("client_name"),
        locationId = getObject("location_id", UUID::class.java).toString(),
        locationName = getString("location_name"),
        locationTimezone = getString("location_timezone"),
        siteId = getObject("site_id", UUID::class.java)?.toString(),
        siteName = getString("site_name"),
        startLocalDateTime = getObject("start_local_datetime", LocalDateTime::class.java).toString(),
        endLocalDateTime = getObject("end_local_datetime", LocalDateTime::class.java).toString(),
        status = getString("status"),
        requestedAt = getObject("requested_at", OffsetDateTime::class.java).toInstant().toString(),
        decisionNote = getString("decision_note"),
        decidedAt = getObject("decided_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
        decidedByEmployeeName = getString("decided_by_employee_name"),
    )

    private fun ResultSet.toSwap() = ShiftSwapResponse(
        id = getObject("id", UUID::class.java).toString(),
        shiftId = getObject("shift_id", UUID::class.java).toString(),
        requestedByEmployeeId = getObject("requested_by_employee_id", UUID::class.java).toString(),
        requestedByEmployeeName = getString("requested_by_employee_name"),
        proposedEmployeeId = getObject("proposed_employee_id", UUID::class.java)?.toString(),
        proposedEmployeeName = getString("proposed_employee_name"),
        acceptedByEmployeeId = getObject("accepted_by_employee_id", UUID::class.java)?.toString(),
        acceptedByEmployeeName = getString("accepted_by_employee_name"),
        clientId = getObject("client_id", UUID::class.java).toString(),
        clientName = getString("client_name"),
        locationId = getObject("location_id", UUID::class.java).toString(),
        locationName = getString("location_name"),
        locationTimezone = getString("location_timezone"),
        siteId = getObject("site_id", UUID::class.java)?.toString(),
        siteName = getString("site_name"),
        startLocalDateTime = getObject("start_local_datetime", LocalDateTime::class.java).toString(),
        endLocalDateTime = getObject("end_local_datetime", LocalDateTime::class.java).toString(),
        status = getString("status"),
        employeeNote = getString("employee_note"),
        supervisorNote = getString("supervisor_note"),
        createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
        decidedAt = getObject("decided_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
        decidedByEmployeeName = getString("decided_by_employee_name"),
    )

    private fun currentConnection(): Connection = TransactionManager.current().connection.connection as Connection
}

data class OpenShiftRow(
    val id: UUID,
    val branchId: UUID,
    val clientId: UUID,
    val clientName: String,
    val locationId: UUID,
    val locationName: String,
    val siteId: UUID?,
    val siteName: String?,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val durationHours: BigDecimal,
    val requestStatus: String?,
)


data class ShiftSwapCandidateRow(
    val employeeId: UUID,
    val employeeName: String,
)
