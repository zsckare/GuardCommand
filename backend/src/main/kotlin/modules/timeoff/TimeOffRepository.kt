package com.modules.timeoff

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Persistence boundary for Time Off.
 *
 * Límite de persistencia de Time Off.
 *
 * Shift conflicts are resolved in PostgreSQL because scheduled Shift values are
 * wall-clock values in the Location timezone. PostgreSQL converts those values
 * to real UTC instants before applying the overlap predicate.
 *
 * Los conflictos con Shifts se resuelven en PostgreSQL porque los horarios de
 * Schedule son valores locales de la Location. PostgreSQL los convierte a UTC
 * antes de evaluar el overlap.
 */
class TimeOffRepository {

    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        type: TimeOffType,
        startAt: Instant,
        endAt: Instant,
        reason: String?,
        createdBy: UUID,
    ): TimeOffRequestRecord = dbQuery {
        val connection = jdbcConnection()
        val id = UUID.randomUUID()
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        connection.prepareStatement(
            """
            INSERT INTO time_off (
                id, company_id, employee_id, type_code, start_at, end_at,
                status, reason, created_by, version, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, 'PENDING', ?, ?, 0, ?, ?)
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            statement.setString(4, type.name)
            statement.setObject(5, OffsetDateTime.ofInstant(startAt, ZoneOffset.UTC))
            statement.setObject(6, OffsetDateTime.ofInstant(endAt, ZoneOffset.UTC))
            statement.setString(7, reason)
            statement.setObject(8, createdBy)
            statement.setObject(9, now)
            statement.setObject(10, now)
            statement.executeUpdate()
        }

        requireNotNull(findByIdInTransaction(connection, companyId, id))
    }

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): TimeOffRequestRecord? = dbQuery {
        findByIdInTransaction(jdbcConnection(), companyId, id)
    }

    suspend fun findAll(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        fullCompanyAccess: Boolean,
        employeeId: UUID? = null,
        status: TimeOffStatus? = null,
        from: Instant? = null,
        to: Instant? = null,
    ): List<TimeOffRequestRecord> = dbQuery {
        val connection = jdbcConnection()
        val sql = buildString {
            append(
                """
                SELECT t.*, e.employee_number, e.first_name, e.last_name
                FROM time_off t
                JOIN employees e ON e.id = t.employee_id
                WHERE t.company_id = ?
                  AND e.is_deleted = FALSE
                """.trimIndent()
            )
            if (!fullCompanyAccess) {
                if (accessibleBranchIds.isEmpty()) {
                    append(" AND FALSE")
                } else {
                    append(
                        " AND EXISTS (SELECT 1 FROM employee_branch_access eba " +
                                "WHERE eba.company_id = t.company_id " +
                                "AND eba.employee_id = t.employee_id " +
                                "AND eba.branch_id = ANY (?))"
                    )
                }
            }
            if (employeeId != null) append(" AND t.employee_id = ?")
            if (status != null) append(" AND t.status = ?")
            if (from != null) append(" AND t.end_at > ?")
            if (to != null) append(" AND t.start_at < ?")
            append(" ORDER BY t.start_at DESC, t.created_at DESC")
        }

        connection.prepareStatement(sql).use { statement ->
            var index = 1
            statement.setObject(index++, companyId)
            if (!fullCompanyAccess && accessibleBranchIds.isNotEmpty()) {
                val array = connection.createArrayOf(
                    "uuid",
                    accessibleBranchIds.toTypedArray(),
                )
                statement.setArray(index++, array)
            }
            if (employeeId != null) statement.setObject(index++, employeeId)
            if (status != null) statement.setString(index++, status.name)
            if (from != null) {
                statement.setObject(index++, OffsetDateTime.ofInstant(from, ZoneOffset.UTC))
            }
            if (to != null) {
                statement.setObject(index, OffsetDateTime.ofInstant(to, ZoneOffset.UTC))
            }
            statement.executeQuery().use { resultSet ->
                buildList {
                    while (resultSet.next()) add(resultSet.toRecord())
                }
            }
        }
    }

    suspend fun findOwn(
        companyId: UUID,
        employeeId: UUID,
    ): List<TimeOffRequestRecord> = dbQuery {
        val connection = jdbcConnection()
        connection.prepareStatement(
            """
            SELECT t.*, e.employee_number, e.first_name, e.last_name
            FROM time_off t
            JOIN employees e ON e.id = t.employee_id
            WHERE t.company_id = ?
              AND t.employee_id = ?
            ORDER BY t.start_at DESC, t.created_at DESC
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.executeQuery().use { resultSet ->
                buildList {
                    while (resultSet.next()) add(resultSet.toRecord())
                }
            }
        }
    }

    suspend fun updatePending(
        companyId: UUID,
        id: UUID,
        type: TimeOffType,
        startAt: Instant,
        endAt: Instant,
        reason: String?,
        expectedVersion: Long,
    ): TimeOffRequestRecord? = dbQuery {
        val connection = jdbcConnection()
        val now = OffsetDateTime.now(ZoneOffset.UTC)
        val updated = connection.prepareStatement(
            """
            UPDATE time_off
            SET type_code = ?, start_at = ?, end_at = ?, reason = ?,
                version = version + 1, updated_at = ?
            WHERE company_id = ? AND id = ? AND status = 'PENDING' AND version = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, type.name)
            statement.setObject(2, OffsetDateTime.ofInstant(startAt, ZoneOffset.UTC))
            statement.setObject(3, OffsetDateTime.ofInstant(endAt, ZoneOffset.UTC))
            statement.setString(4, reason)
            statement.setObject(5, now)
            statement.setObject(6, companyId)
            statement.setObject(7, id)
            statement.setLong(8, expectedVersion)
            statement.executeUpdate()
        }
        if (updated == 0) null else findByIdInTransaction(connection, companyId, id)
    }

    suspend fun review(
        companyId: UUID,
        id: UUID,
        status: TimeOffStatus,
        note: String?,
        reviewedBy: UUID,
        expectedVersion: Long,
    ): TimeOffRequestRecord? = dbQuery {
        val connection = jdbcConnection()
        val now = OffsetDateTime.now(ZoneOffset.UTC)
        val updated = connection.prepareStatement(
            """
            UPDATE time_off
            SET status = ?, review_note = ?, reviewed_by = ?, reviewed_at = ?,
                version = version + 1, updated_at = ?
            WHERE company_id = ? AND id = ? AND status = 'PENDING' AND version = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, status.name)
            statement.setString(2, note)
            statement.setObject(3, reviewedBy)
            statement.setObject(4, now)
            statement.setObject(5, now)
            statement.setObject(6, companyId)
            statement.setObject(7, id)
            statement.setLong(8, expectedVersion)
            statement.executeUpdate()
        }
        if (updated == 0) null else findByIdInTransaction(connection, companyId, id)
    }

    suspend fun cancel(
        companyId: UUID,
        id: UUID,
        note: String?,
        reviewedBy: UUID,
        expectedVersion: Long,
    ): TimeOffRequestRecord? = dbQuery {
        val connection = jdbcConnection()
        val now = OffsetDateTime.now(ZoneOffset.UTC)
        val updated = connection.prepareStatement(
            """
            UPDATE time_off
            SET status = 'CANCELLED', review_note = COALESCE(?, review_note),
                reviewed_by = ?, reviewed_at = ?, version = version + 1,
                updated_at = ?
            WHERE company_id = ? AND id = ?
              AND status IN ('PENDING', 'APPROVED')
              AND version = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, note)
            statement.setObject(2, reviewedBy)
            statement.setObject(3, now)
            statement.setObject(4, now)
            statement.setObject(5, companyId)
            statement.setObject(6, id)
            statement.setLong(7, expectedVersion)
            statement.executeUpdate()
        }
        if (updated == 0) null else findByIdInTransaction(connection, companyId, id)
    }

    suspend fun employeeInScope(
        companyId: UUID,
        employeeId: UUID,
        accessibleBranchIds: List<UUID>,
        fullCompanyAccess: Boolean,
    ): Boolean = dbQuery {
        val connection = jdbcConnection()
        if (fullCompanyAccess) {
            connection.prepareStatement(
                "SELECT 1 FROM employees WHERE company_id = ? AND id = ? AND is_deleted = FALSE"
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, employeeId)
                statement.executeQuery().use { it.next() }
            }
        } else if (accessibleBranchIds.isEmpty()) {
            false
        } else {
            connection.prepareStatement(
                """
                SELECT 1
                FROM employees e
                WHERE e.company_id = ? AND e.id = ? AND e.is_deleted = FALSE
                  AND EXISTS (
                    SELECT 1 FROM employee_branch_access eba
                    WHERE eba.company_id = e.company_id
                      AND eba.employee_id = e.id
                      AND eba.branch_id = ANY (?)
                  )
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, employeeId)
                statement.setArray(
                    3,
                    connection.createArrayOf("uuid", accessibleBranchIds.toTypedArray()),
                )
                statement.executeQuery().use { it.next() }
            }
        }
    }

    suspend fun findShiftConflicts(
        companyId: UUID,
        employeeId: UUID,
        startAt: Instant,
        endAt: Instant,
    ): List<TimeOffShiftConflict> = dbQuery {
        val connection = jdbcConnection()
        connection.prepareStatement(
            """
            SELECT
                s.id AS shift_id,
                s.branch_id,
                b.name AS branch_name,
                c.name AS client_name,
                l.name AS location_name,
                si.name AS site_name,
                COALESCE(l.timezone, 'UTC') AS location_timezone,
                s.start_local_datetime AT TIME ZONE COALESCE(l.timezone, 'UTC') AS shift_start_at,
                s.end_local_datetime AT TIME ZONE COALESCE(l.timezone, 'UTC') AS shift_end_at
            FROM shifts s
            JOIN branches b ON b.id = s.branch_id
            JOIN clients c ON c.id = s.client_id
            JOIN locations l ON l.id = s.location_id
            LEFT JOIN sites si ON si.id = s.site_id
            WHERE s.company_id = ?
              AND s.employee_id = ?
              AND s.lifecycle_status <> 'CANCELLED'
              AND (s.start_local_datetime AT TIME ZONE COALESCE(l.timezone, 'UTC')) < ?
              AND (s.end_local_datetime AT TIME ZONE COALESCE(l.timezone, 'UTC')) > ?
            ORDER BY shift_start_at
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.setObject(3, OffsetDateTime.ofInstant(endAt, ZoneOffset.UTC))
            statement.setObject(4, OffsetDateTime.ofInstant(startAt, ZoneOffset.UTC))
            statement.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            TimeOffShiftConflict(
                                shiftId = rs.getObject("shift_id", UUID::class.java),
                                branchId = rs.getObject("branch_id", UUID::class.java),
                                branchName = rs.getString("branch_name"),
                                clientName = rs.getString("client_name"),
                                locationName = rs.getString("location_name"),
                                siteName = rs.getString("site_name"),
                                timezone = rs.getString("location_timezone"),
                                startAt = rs.getObject("shift_start_at", OffsetDateTime::class.java).toInstant(),
                                endAt = rs.getObject("shift_end_at", OffsetDateTime::class.java).toInstant(),
                            )
                        )
                    }
                }
            }
        }
    }

    private fun findByIdInTransaction(
        connection: Connection,
        companyId: UUID,
        id: UUID,
    ): TimeOffRequestRecord? =
        connection.prepareStatement(
            """
            SELECT t.*, e.employee_number, e.first_name, e.last_name
            FROM time_off t
            JOIN employees e ON e.id = t.employee_id
            WHERE t.company_id = ? AND t.id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { rs ->
                if (rs.next()) rs.toRecord() else null
            }
        }

    private fun ResultSet.toRecord(): TimeOffRequestRecord =
        TimeOffRequestRecord(
            id = getObject("id", UUID::class.java),
            companyId = getObject("company_id", UUID::class.java),
            employeeId = getObject("employee_id", UUID::class.java),
            employeeNumber = getString("employee_number"),
            employeeFirstName = getString("first_name"),
            employeeLastName = getString("last_name"),
            type = TimeOffType.valueOf(getString("type_code")),
            startAt = getObject("start_at", OffsetDateTime::class.java).toInstant(),
            endAt = getObject("end_at", OffsetDateTime::class.java).toInstant(),
            status = TimeOffStatus.valueOf(getString("status")),
            reason = getString("reason"),
            reviewNote = getString("review_note"),
            createdBy = getObject("created_by", UUID::class.java),
            reviewedBy = getObject("reviewed_by", UUID::class.java),
            reviewedAt = getObject("reviewed_at", OffsetDateTime::class.java)?.toInstant(),
            version = getLong("version"),
            createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant(),
            updatedAt = getObject("updated_at", OffsetDateTime::class.java).toInstant(),
        )

    private fun jdbcConnection(): Connection =
        TransactionManager.current().connection.connection as Connection
}
