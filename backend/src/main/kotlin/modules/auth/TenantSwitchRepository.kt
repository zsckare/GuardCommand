package com.modules.auth

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/** Immutable audit record / Registro inmutable de cambios de tenant. */
object TenantSwitchAuditTable : Table("auth_tenant_switch_audit") {
    val id = javaUUID("id")
    val sessionId = javaUUID("session_id")
    val employeeId = javaUUID("employee_id")
    val previousCompanyId = javaUUID("previous_company_id")
    val targetCompanyId = javaUUID("target_company_id")
    val createdAt = timestampWithTimeZone("created_at")
    override val primaryKey = PrimaryKey(id)
}

/**
 * Performs a tenant switch, refresh-token revocation, replacement and audit atomically.
 * Ejecuta el cambio de tenant, rotación del refresh y auditoría en una transacción.
 *
 * Authorization MUST be performed by AuthService before calling this method.
 * La autorización DEBE realizarse en AuthService antes de invocar este método.
 */
class TenantSwitchRepository {
    suspend fun switchAtomically(
        sessionId: UUID,
        employeeId: UUID,
        previousCompanyId: UUID,
        targetCompanyId: UUID,
        refreshTokenHash: String,
        refreshExpiresAt: OffsetDateTime,
    ): Boolean = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        // Serialize concurrent switches/refresh operations on the same session.
        // Serializa cambios simultáneos sobre la misma sesión.
        TransactionManager.current().exec(
            "SELECT id FROM auth_sessions WHERE id = '${sessionId}' FOR UPDATE"
        )

        val session = AuthSessionsTable.selectAll().where {
            (AuthSessionsTable.id eq sessionId) and
                (AuthSessionsTable.employeeId eq employeeId) and
                (AuthSessionsTable.revokedAt eq null) and
                (AuthSessionsTable.expiresAt greater now)
        }.singleOrNull() ?: return@dbQuery false

        // Detect stale contexts instead of silently overwriting another switch.
        // Rechaza un contexto obsoleto para evitar sobrescribir otro cambio.
        val currentCompanyId = session[AuthSessionsTable.activeCompanyId] ?: previousCompanyId
        if (currentCompanyId != previousCompanyId) return@dbQuery false

        AuthSessionsTable.update({ AuthSessionsTable.id eq sessionId }) {
            it[activeCompanyId] = targetCompanyId
            it[lastUsedAt] = now
        }
        RefreshTokensTable.update({
            (RefreshTokensTable.sessionId eq sessionId) and
                (RefreshTokensTable.revokedAt eq null)
        }) {
            it[revokedAt] = now
        }
        RefreshTokensTable.insert {
            it[id] = UUID.randomUUID()
            it[RefreshTokensTable.sessionId] = sessionId
            it[tokenHash] = refreshTokenHash
            it[expiresAt] = refreshExpiresAt
            it[usedAt] = null
            it[revokedAt] = null
            it[createdAt] = now
        }
        TenantSwitchAuditTable.insert {
            it[id] = UUID.randomUUID()
            it[TenantSwitchAuditTable.sessionId] = sessionId
            it[TenantSwitchAuditTable.employeeId] = employeeId
            it[TenantSwitchAuditTable.previousCompanyId] = previousCompanyId
            it[TenantSwitchAuditTable.targetCompanyId] = targetCompanyId
            it[createdAt] = now
        }
        true
    }
}
