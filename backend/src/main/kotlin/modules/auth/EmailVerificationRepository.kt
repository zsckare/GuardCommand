package com.modules.auth

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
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

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        EmailVerificationTokensTable
            .insert {
                it[
                    EmailVerificationTokensTable.id
                ] =
                    id

                it[
                    EmailVerificationTokensTable.employeeId
                ] =
                    employeeId

                it[
                    EmailVerificationTokensTable.tokenHash
                ] =
                    tokenHash

                it[
                    EmailVerificationTokensTable.expiresAt
                ] =
                    expiresAt

                it[
                    EmailVerificationTokensTable.usedAt
                ] =
                    null

                it[
                    EmailVerificationTokensTable.createdAt
                ] =
                    now
            }

        EmailVerificationToken(
            id =
                id,

            employeeId =
                employeeId,

            tokenHash =
                tokenHash,

            expiresAt =
                expiresAt.toInstant(),

            usedAt =
                null,

            createdAt =
                now.toInstant(),
        )
    }

    suspend fun findByHash(
        tokenHash: String,
    ): EmailVerificationToken? =
        dbQuery {

            EmailVerificationTokensTable
                .selectAll()
                .where {
                    EmailVerificationTokensTable
                        .tokenHash eq
                            tokenHash
                }
                .singleOrNull()
                ?.toEmailVerificationToken()
        }

    /*
     * Invalidates every still-unused
     * invitation for an Employee.
     *
     * This is used before generating
     * a new invitation so only the
     * latest token remains valid.
     */
    suspend fun invalidateActiveByEmployee(
        employeeId: UUID,
    ): Int = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        EmailVerificationTokensTable
            .update(
                where = {
                    (
                            EmailVerificationTokensTable
                                .employeeId eq
                                    employeeId
                            ) and
                            (
                                    EmailVerificationTokensTable
                                        .usedAt eq
                                            null
                                    )
                }
            ) {
                it[
                    EmailVerificationTokensTable
                        .usedAt
                ] =
                    now
            }
    }

    suspend fun markUsed(
        id: UUID,
    ): Boolean = dbQuery {
        markUsedInTransaction(
            id = id,
        )
    }

    fun markUsedInTransaction(
        id: UUID,
    ): Boolean {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        return EmailVerificationTokensTable
            .update(
                where = {
                    (
                            EmailVerificationTokensTable.id eq
                                    id
                            ) and
                            (
                                    EmailVerificationTokensTable.usedAt eq
                                            null
                                    )
                }
            ) {
                it[
                    EmailVerificationTokensTable
                        .usedAt
                ] =
                    now
            } > 0
    }

    private fun ResultRow
            .toEmailVerificationToken() =
        EmailVerificationToken(
            id =
                this[
                    EmailVerificationTokensTable.id
                ],

            employeeId =
                this[
                    EmailVerificationTokensTable
                        .employeeId
                ],

            tokenHash =
                this[
                    EmailVerificationTokensTable
                        .tokenHash
                ],

            expiresAt =
                this[
                    EmailVerificationTokensTable
                        .expiresAt
                ]
                    .toInstant(),

            usedAt =
                this[
                    EmailVerificationTokensTable
                        .usedAt
                ]
                    ?.toInstant(),

            createdAt =
                this[
                    EmailVerificationTokensTable
                        .createdAt
                ]
                    .toInstant(),
        )
}