package com.modules.auth

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class EmailVerificationRepository {

    suspend fun create(
        employeeId: UUID,
        tokenHash: String,
        expiresAt: OffsetDateTime,
    ): EmailVerificationToken = dbQuery {

        val id = UUID.randomUUID()
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        EmailVerificationTokensTable.insert {
            it[EmailVerificationTokensTable.id] = id
            it[EmailVerificationTokensTable.employeeId] =
                employeeId
            it[EmailVerificationTokensTable.tokenHash] =
                tokenHash
            it[EmailVerificationTokensTable.expiresAt] =
                expiresAt
            it[EmailVerificationTokensTable.usedAt] = null
            it[EmailVerificationTokensTable.createdAt] =
                now
        }

        EmailVerificationToken(
            id = id,
            employeeId = employeeId,
            tokenHash = tokenHash,
            expiresAt = expiresAt.toInstant(),
            usedAt = null,
            createdAt = now.toInstant(),
        )
    }

    suspend fun findByHash(
        tokenHash: String,
    ): EmailVerificationToken? = dbQuery {

        EmailVerificationTokensTable
            .selectAll()
            .where {
                EmailVerificationTokensTable.tokenHash eq
                        tokenHash
            }
            .singleOrNull()
            ?.toEmailVerificationToken()
    }

    suspend fun markUsed(
        id: UUID,
    ): Boolean = dbQuery {

        val now = OffsetDateTime.now(ZoneOffset.UTC)

        EmailVerificationTokensTable.update(
            where = {
                EmailVerificationTokensTable.id eq id
            }
        ) {
            it[usedAt] = now
        } > 0
    }

    private fun ResultRow.toEmailVerificationToken() =
        EmailVerificationToken(
            id = this[EmailVerificationTokensTable.id],
            employeeId =
                this[EmailVerificationTokensTable.employeeId],
            tokenHash =
                this[EmailVerificationTokensTable.tokenHash],
            expiresAt =
                this[EmailVerificationTokensTable.expiresAt]
                    .toInstant(),
            usedAt =
                this[EmailVerificationTokensTable.usedAt]
                    ?.toInstant(),
            createdAt =
                this[EmailVerificationTokensTable.createdAt]
                    .toInstant(),
        )
}