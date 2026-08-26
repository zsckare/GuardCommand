package com.modules.schedule.shift

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ShiftBreakRepository {

    suspend fun findAllByShift(
        shiftId: UUID,
    ): List<ShiftBreak> =
        dbQuery {
            findAllByShiftInTransaction(
                shiftId
            )
        }

    fun findAllByShiftInTransaction(
        shiftId: UUID,
    ): List<ShiftBreak> =
        ShiftBreaksTable
            .selectAll()
            .where {
                ShiftBreaksTable.shiftId eq
                        shiftId
            }
            .map {
                it.toShiftBreak()
            }

    fun createInTransaction(
        shiftId: UUID,
        breakTypeId: UUID,

        startLocalDateTime:
        LocalDateTime?,

        endLocalDateTime:
        LocalDateTime?,

        durationMinutes: Int,
    ): ShiftBreak {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        ShiftBreaksTable
            .insert {
                it[ShiftBreaksTable.id] =
                    id

                it[ShiftBreaksTable.shiftId] =
                    shiftId

                it[ShiftBreaksTable.breakTypeId] =
                    breakTypeId

                it[
                    ShiftBreaksTable
                        .startLocalDateTime
                ] =
                    startLocalDateTime

                it[
                    ShiftBreaksTable
                        .endLocalDateTime
                ] =
                    endLocalDateTime

                it[
                    ShiftBreaksTable
                        .durationMinutes
                ] =
                    durationMinutes

                it[ShiftBreaksTable.createdAt] =
                    now

                it[ShiftBreaksTable.updatedAt] =
                    now
            }

        return ShiftBreak(
            id = id,
            shiftId = shiftId,
            breakTypeId = breakTypeId,
            startLocalDateTime =
                startLocalDateTime,
            endLocalDateTime =
                endLocalDateTime,
            durationMinutes =
                durationMinutes,
            createdAt =
                now.toInstant(),
            updatedAt =
                now.toInstant(),
        )
    }

    fun deleteAllByShiftInTransaction(
        shiftId: UUID,
    ): Int =
        ShiftBreaksTable
            .deleteWhere {
                ShiftBreaksTable.shiftId eq
                        shiftId
            }

    suspend fun findAllByShiftIds(
        shiftIds: List<UUID>,
    ): List<ShiftBreak> =
        dbQuery {
            findAllByShiftIdsInTransaction(
                shiftIds = shiftIds,
            )
        }

    fun findAllByShiftIdsInTransaction(
        shiftIds: List<UUID>,
    ): List<ShiftBreak> {

        if (shiftIds.isEmpty()) {
            return emptyList()
        }

        return ShiftBreaksTable
            .selectAll()
            .where {
                ShiftBreaksTable.shiftId inList
                        shiftIds
            }
            .map {
                it.toShiftBreak()
            }
    }

    private fun ResultRow.toShiftBreak() =
        ShiftBreak(
            id =
                this[
                    ShiftBreaksTable.id
                ],

            shiftId =
                this[
                    ShiftBreaksTable.shiftId
                ],

            breakTypeId =
                this[
                    ShiftBreaksTable.breakTypeId
                ],

            startLocalDateTime =
                this[
                    ShiftBreaksTable
                        .startLocalDateTime
                ],

            endLocalDateTime =
                this[
                    ShiftBreaksTable
                        .endLocalDateTime
                ],

            durationMinutes =
                this[
                    ShiftBreaksTable
                        .durationMinutes
                ],

            createdAt =
                this[
                    ShiftBreaksTable.createdAt
                ]
                    .toInstant(),

            updatedAt =
                this[
                    ShiftBreaksTable.updatedAt
                ]
                    .toInstant(),
        )
}