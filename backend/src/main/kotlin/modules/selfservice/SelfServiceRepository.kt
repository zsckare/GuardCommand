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
        SELECT r.id, r.shift_id, r.employee_id, CONCAT(e.first_name,' ',e.last_name) AS employee_name,
               r.status, r.requested_at, r.decision_note
        FROM open_shift_requests r
        JOIN employees e ON e.id=r.employee_id
        $where
        """.trimIndent()

    private fun swapSql(where: String) =
        """
        SELECT s.id, s.shift_id, s.requested_by_employee_id,
               CONCAT(e.first_name,' ',e.last_name) AS requested_by_employee_name,
               s.proposed_employee_id, s.accepted_by_employee_id, s.status,
               s.employee_note, s.supervisor_note, s.created_at
        FROM shift_swap_requests s
        JOIN employees e ON e.id=s.requested_by_employee_id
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
        status = getString("status"),
        requestedAt = getObject("requested_at", OffsetDateTime::class.java).toInstant().toString(),
        decisionNote = getString("decision_note"),
    )

    private fun ResultSet.toSwap() = ShiftSwapResponse(
        id = getObject("id", UUID::class.java).toString(),
        shiftId = getObject("shift_id", UUID::class.java).toString(),
        requestedByEmployeeId = getObject("requested_by_employee_id", UUID::class.java).toString(),
        requestedByEmployeeName = getString("requested_by_employee_name"),
        proposedEmployeeId = getObject("proposed_employee_id", UUID::class.java)?.toString(),
        acceptedByEmployeeId = getObject("accepted_by_employee_id", UUID::class.java)?.toString(),
        status = getString("status"),
        employeeNote = getString("employee_note"),
        supervisorNote = getString("supervisor_note"),
        createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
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
