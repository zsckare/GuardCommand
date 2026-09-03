package com.modules.notifications

import com.database.dbQuery
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Persistence boundary for employee notifications.
 *
 * Límite de persistencia para notificaciones de empleados.
 */
class NotificationRepository(
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        type: NotificationType,
        title: String,
        message: String,
        entityType: String?,
        entityId: UUID?,
        actionPath: String?,
        metadata: Map<String, String>,
    ): NotificationRecord = dbQuery {
        val connection = jdbcConnection()
        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO notifications (
                id, company_id, employee_id, type_code, title, message,
                entity_type, entity_id, action_path, metadata, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, NOW())
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            statement.setString(4, type.name)
            statement.setString(5, title)
            statement.setString(6, message)
            statement.setString(7, entityType)
            statement.setObject(8, entityId)
            statement.setString(9, actionPath)
            statement.setString(10, json.encodeToString(metadata))
            statement.executeUpdate()
        }
        requireNotNull(findByIdInTransaction(connection, companyId, employeeId, id))
    }

    suspend fun findPage(
        companyId: UUID,
        employeeId: UUID,
        page: Int,
        pageSize: Int,
        unreadOnly: Boolean,
    ): Pair<List<NotificationRecord>, Long> = dbQuery {
        val connection = jdbcConnection()
        val filter = if (unreadOnly) " AND read_at IS NULL" else ""
        val total = connection.prepareStatement(
            "SELECT COUNT(*) FROM notifications WHERE company_id = ? AND employee_id = ?$filter"
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.executeQuery().use { rs ->
                rs.next()
                rs.getLong(1)
            }
        }
        val items = connection.prepareStatement(
            """
            SELECT *
            FROM notifications
            WHERE company_id = ? AND employee_id = ?$filter
            ORDER BY created_at DESC, id DESC
            LIMIT ? OFFSET ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.setInt(3, pageSize)
            statement.setInt(4, (page - 1) * pageSize)
            statement.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(rs.toRecord())
                }
            }
        }
        items to total
    }

    suspend fun unreadCount(companyId: UUID, employeeId: UUID): Long = dbQuery {
        val connection = jdbcConnection()
        connection.prepareStatement(
            "SELECT COUNT(*) FROM notifications WHERE company_id = ? AND employee_id = ? AND read_at IS NULL"
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.executeQuery().use { rs ->
                rs.next()
                rs.getLong(1)
            }
        }
    }

    suspend fun markRead(
        companyId: UUID,
        employeeId: UUID,
        notificationId: UUID,
    ): NotificationRecord? = dbQuery {
        val connection = jdbcConnection()
        connection.prepareStatement(
            """
            UPDATE notifications
            SET read_at = COALESCE(read_at, NOW())
            WHERE id = ? AND company_id = ? AND employee_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, notificationId)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            statement.executeUpdate()
        }
        findByIdInTransaction(connection, companyId, employeeId, notificationId)
    }

    suspend fun markAllRead(companyId: UUID, employeeId: UUID): Int = dbQuery {
        val connection = jdbcConnection()
        connection.prepareStatement(
            """
            UPDATE notifications
            SET read_at = NOW()
            WHERE company_id = ? AND employee_id = ? AND read_at IS NULL
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.executeUpdate()
        }
    }

    private fun findByIdInTransaction(
        connection: Connection,
        companyId: UUID,
        employeeId: UUID,
        id: UUID,
    ): NotificationRecord? = connection.prepareStatement(
        "SELECT * FROM notifications WHERE id = ? AND company_id = ? AND employee_id = ?"
    ).use { statement ->
        statement.setObject(1, id)
        statement.setObject(2, companyId)
        statement.setObject(3, employeeId)
        statement.executeQuery().use { rs -> if (rs.next()) rs.toRecord() else null }
    }

    private fun ResultSet.toRecord() = NotificationRecord(
        id = getObject("id", UUID::class.java),
        companyId = getObject("company_id", UUID::class.java),
        employeeId = getObject("employee_id", UUID::class.java),
        type = NotificationType.valueOf(getString("type_code")),
        title = getString("title"),
        message = getString("message"),
        entityType = getString("entity_type"),
        entityId = getObject("entity_id", UUID::class.java),
        actionPath = getString("action_path"),
        metadata = getString("metadata")?.let {
            runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrDefault(emptyMap())
        } ?: emptyMap(),
        readAt = getObject("read_at", OffsetDateTime::class.java)?.toInstant(),
        createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant(),
    )

    private fun jdbcConnection(): Connection =
        org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager.current().connection.connection as Connection
}
