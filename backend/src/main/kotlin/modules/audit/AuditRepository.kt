package com.modules.audit

import com.database.dbQuery
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.sql.Connection
import java.sql.ResultSet
import java.sql.Types
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Append-only persistence for the Global Audit Log.
 *
 * Persistencia append-only para el Global Audit Log.
 */
class AuditRepository(
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun append(
        companyId: UUID,
        actorEmployeeId: UUID?,
        actorSessionId: UUID?,
        actionCode: String,
        entityType: String,
        entityId: UUID?,
        outcome: AuditOutcome,
        requestMethod: String,
        requestPath: String,
        requestId: String?,
        responseStatus: Int,
        ipAddress: String?,
        userAgent: String?,
        metadata: Map<String, String> = emptyMap(),
        beforeData: String? = null,
        afterData: String? = null,
    ) = dbQuery {
        val connection = jdbcConnection()

        connection.prepareStatement(
            """
            INSERT INTO audit_log (
                id, company_id, actor_employee_id, actor_session_id,
                action_code, entity_type, entity_id, outcome,
                request_method, request_path, request_id, response_status,
                ip_address, user_agent, metadata, before_data, after_data,
                created_at
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb,
                ?::jsonb, ?::jsonb, NOW()
            )
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, UUID.randomUUID())
            statement.setObject(2, companyId)
            statement.setNullableUuid(3, actorEmployeeId)
            statement.setNullableUuid(4, actorSessionId)
            statement.setString(5, actionCode)
            statement.setString(6, entityType)
            statement.setNullableUuid(7, entityId)
            statement.setString(8, outcome.name)
            statement.setString(9, requestMethod)
            statement.setString(10, requestPath)
            statement.setString(11, requestId)
            statement.setInt(12, responseStatus)
            statement.setString(13, ipAddress)
            statement.setString(14, userAgent)
            statement.setString(15, json.encodeToString(metadata))
            statement.setString(16, beforeData)
            statement.setString(17, afterData)
            statement.executeUpdate()
        }
    }

    suspend fun findPage(
        companyId: UUID,
        filters: AuditLogFilters,
        page: Int,
        pageSize: Int,
    ): Pair<List<AuditRecord>, Long> = dbQuery {
        val connection = jdbcConnection()
        val where = mutableListOf("a.company_id = ?")
        val values = mutableListOf<Any?>(companyId)

        filters.actorEmployeeId?.let {
            where += "a.actor_employee_id = ?"
            values += it
        }
        filters.actionCode?.takeIf { it.isNotBlank() }?.let {
            where += "a.action_code = ?"
            values += it
        }
        filters.entityType?.takeIf { it.isNotBlank() }?.let {
            where += "a.entity_type = ?"
            values += it
        }
        filters.entityId?.let {
            where += "a.entity_id = ?"
            values += it
        }
        filters.outcome?.let {
            where += "a.outcome = ?"
            values += it.name
        }
        filters.requestId?.takeIf { it.isNotBlank() }?.let {
            where += "a.request_id = ?"
            values += it
        }
        filters.from?.let {
            where += "a.created_at >= ?"
            values += OffsetDateTime.ofInstant(it, java.time.ZoneOffset.UTC)
        }
        filters.to?.let {
            where += "a.created_at < ?"
            values += OffsetDateTime.ofInstant(it, java.time.ZoneOffset.UTC)
        }

        val whereSql = where.joinToString(" AND ")

        val total = connection.prepareStatement(
            "SELECT COUNT(*) FROM audit_log a WHERE $whereSql"
        ).use { statement ->
            bind(statement, values)
            statement.executeQuery().use { rs ->
                rs.next()
                rs.getLong(1)
            }
        }

        val items = connection.prepareStatement(
            """
            SELECT
                a.*,
                e.first_name AS actor_first_name,
                e.last_name AS actor_last_name
            FROM audit_log a
            LEFT JOIN employees e ON e.id = a.actor_employee_id
            WHERE $whereSql
            ORDER BY a.created_at DESC, a.id DESC
            LIMIT ? OFFSET ?
            """.trimIndent()
        ).use { statement ->
            bind(statement, values)
            statement.setInt(values.size + 1, pageSize)
            statement.setInt(values.size + 2, (page - 1) * pageSize)
            statement.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(rs.toRecord())
                }
            }
        }

        items to total
    }

    private fun bind(
        statement: java.sql.PreparedStatement,
        values: List<Any?>,
    ) {
        values.forEachIndexed { index, value ->
            statement.setObject(index + 1, value)
        }
    }

    private fun java.sql.PreparedStatement.setNullableUuid(
        index: Int,
        value: UUID?,
    ) {
        if (value == null) {
            setNull(index, Types.OTHER)
        } else {
            setObject(index, value)
        }
    }

    private fun ResultSet.toRecord(): AuditRecord = AuditRecord(
        id = getObject("id", UUID::class.java),
        companyId = getObject("company_id", UUID::class.java),
        actorEmployeeId = getObject("actor_employee_id", UUID::class.java),
        actorFirstName = getString("actor_first_name"),
        actorLastName = getString("actor_last_name"),
        actorSessionId = getObject("actor_session_id", UUID::class.java),
        actionCode = getString("action_code"),
        entityType = getString("entity_type"),
        entityId = getObject("entity_id", UUID::class.java),
        outcome = AuditOutcome.valueOf(getString("outcome")),
        requestMethod = getString("request_method"),
        requestPath = getString("request_path"),
        requestId = getString("request_id"),
        responseStatus = getInt("response_status"),
        ipAddress = getString("ip_address"),
        userAgent = getString("user_agent"),
        metadata = getString("metadata")?.let {
            runCatching {
                json.decodeFromString<Map<String, String>>(it)
            }.getOrDefault(emptyMap())
        } ?: emptyMap(),
        beforeData = getString("before_data"),
        afterData = getString("after_data"),
        createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant(),
    )

    private fun jdbcConnection(): Connection =
        org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager.current()
            .connection.connection as Connection
}
