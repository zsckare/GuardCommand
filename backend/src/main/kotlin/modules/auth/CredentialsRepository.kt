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

class CredentialsRepository {

    suspend fun create(
        employeeId: UUID,
        passwordHash: String,
    ): EmployeeCredentials = dbQuery {
        createInTransaction(
            employeeId = employeeId,
            passwordHash = passwordHash,
        )
    }

    suspend fun findByEmployeeId(
        employeeId: UUID,
    ): EmployeeCredentials? = dbQuery {
        EmployeeCredentialsTable
            .selectAll()
            .where {
                EmployeeCredentialsTable.employeeId eq employeeId
            }
            .singleOrNull()
            ?.toCredentials()
    }

    suspend fun updatePassword(
        employeeId: UUID,
        passwordHash: String,
    ): Boolean = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        EmployeeCredentialsTable.update(
            where = {
                EmployeeCredentialsTable.employeeId eq employeeId
            }
        ) {
            it[EmployeeCredentialsTable.passwordHash] = passwordHash
            it[EmployeeCredentialsTable.passwordChangedAt] = now
            it[EmployeeCredentialsTable.updatedAt] = now
            it[EmployeeCredentialsTable.failedLoginAttempts] = 0
            it[EmployeeCredentialsTable.lockedUntil] = null
        } > 0
    }

    private fun ResultRow.toCredentials(): EmployeeCredentials =
        EmployeeCredentials(
            employeeId = this[EmployeeCredentialsTable.employeeId],
            passwordHash = this[EmployeeCredentialsTable.passwordHash],
            emailVerifiedAt = this[EmployeeCredentialsTable.emailVerifiedAt]
                ?.toInstant(),
            passwordChangedAt =
                this[EmployeeCredentialsTable.passwordChangedAt].toInstant(),
            failedLoginAttempts =
                this[EmployeeCredentialsTable.failedLoginAttempts],
            lockedUntil = this[EmployeeCredentialsTable.lockedUntil]
                ?.toInstant(),
            createdAt =
                this[EmployeeCredentialsTable.createdAt].toInstant(),
            updatedAt =
                this[EmployeeCredentialsTable.updatedAt].toInstant(),
        )

    suspend fun markEmailVerified(
        employeeId: UUID,
    ): Boolean = dbQuery {

        val now = OffsetDateTime.now(ZoneOffset.UTC)

        EmployeeCredentialsTable.update(
            where = {
                EmployeeCredentialsTable.employeeId eq
                        employeeId
            }
        ) {
            it[emailVerifiedAt] = now
            it[updatedAt] = now
        } > 0
    }

    suspend fun createInTransaction(
        employeeId: UUID,
        passwordHash: String,
        emailVerified: Boolean = false,
    ): EmployeeCredentials {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        val emailVerifiedAt =
            if (emailVerified) now else null

        EmployeeCredentialsTable.insert {
            it[EmployeeCredentialsTable.employeeId] = employeeId
            it[EmployeeCredentialsTable.passwordHash] = passwordHash
            it[EmployeeCredentialsTable.emailVerifiedAt] = emailVerifiedAt
            it[EmployeeCredentialsTable.passwordChangedAt] = now
            it[EmployeeCredentialsTable.failedLoginAttempts] = 0
            it[EmployeeCredentialsTable.lockedUntil] = null
            it[EmployeeCredentialsTable.createdAt] = now
            it[EmployeeCredentialsTable.updatedAt] = now
        }

        return EmployeeCredentials(
            employeeId = employeeId,
            passwordHash = passwordHash,
            emailVerifiedAt = emailVerifiedAt?.toInstant(),
            passwordChangedAt = now.toInstant(),
            failedLoginAttempts = 0,
            lockedUntil = null,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }
}