package com.modules.postorders

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class PostOrderAcknowledgementRepository {

    suspend fun findForShift(
        shiftId: UUID,
        employeeId: UUID,
    ): List<PostOrderAcknowledgement> =
        dbQuery {
            PostOrderAcknowledgementsTable
                .selectAll()
                .where {
                    (
                            PostOrderAcknowledgementsTable.shiftId eq
                                    shiftId
                            ) and
                            (
                                    PostOrderAcknowledgementsTable.employeeId eq
                                            employeeId
                                    )
                }
                .map {
                    it.toAcknowledgement()
                }
        }

    /**
     * Idempotent insert. Repeated taps/retries cannot create duplicate
     * acknowledgements because the DB unique constraint is authoritative.
     */
    suspend fun acknowledge(
        postOrderVersionId: UUID,
        shiftId: UUID,
        employeeId: UUID,
    ): PostOrderAcknowledgement =
        dbQuery {
            val id =
                UUID.randomUUID()

            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            PostOrderAcknowledgementsTable
                .insertIgnore {
                    it[
                        PostOrderAcknowledgementsTable.id
                    ] =
                        id

                    it[
                        PostOrderAcknowledgementsTable
                            .postOrderVersionId
                    ] =
                        postOrderVersionId

                    it[
                        PostOrderAcknowledgementsTable.shiftId
                    ] =
                        shiftId

                    it[
                        PostOrderAcknowledgementsTable.employeeId
                    ] =
                        employeeId

                    it[
                        PostOrderAcknowledgementsTable
                            .acknowledgedAt
                    ] =
                        now
                }

            PostOrderAcknowledgementsTable
                .selectAll()
                .where {
                    (
                            PostOrderAcknowledgementsTable.shiftId eq
                                    shiftId
                            ) and
                            (
                                    PostOrderAcknowledgementsTable
                                        .postOrderVersionId eq
                                            postOrderVersionId
                                    ) and
                            (
                                    PostOrderAcknowledgementsTable.employeeId eq
                                            employeeId
                                    )
                }
                .single()
                .toAcknowledgement()
        }

    private fun ResultRow.toAcknowledgement() =
        PostOrderAcknowledgement(
            id =
                this[
                    PostOrderAcknowledgementsTable.id
                ],
            postOrderVersionId =
                this[
                    PostOrderAcknowledgementsTable
                        .postOrderVersionId
                ],
            shiftId =
                this[
                    PostOrderAcknowledgementsTable.shiftId
                ],
            employeeId =
                this[
                    PostOrderAcknowledgementsTable.employeeId
                ],
            acknowledgedAt =
                this[
                    PostOrderAcknowledgementsTable
                        .acknowledgedAt
                ].toInstant(),
        )
}
