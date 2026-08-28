package com.modules.schedule.shift

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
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

    suspend fun findById(
        shiftId: UUID,
        breakId: UUID,
    ): ShiftBreak? =
        dbQuery {
            ShiftBreaksTable
                .selectAll()
                .where {
                    (
                            ShiftBreaksTable.shiftId eq shiftId
                            ) and
                            (
                                    ShiftBreaksTable.id eq breakId
                                    )
                }
                .singleOrNull()
                ?.toShiftBreak()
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

                it[
                    ShiftBreaksTable
                        .employeeClockInUtc
                ] =
                    null

                it[
                    ShiftBreaksTable
                        .employeeClockOutUtc
                ] =
                    null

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
            employeeClockInUtc = null,
            employeeClockOutUtc = null,
            createdAt =
                now.toInstant(),
            updatedAt =
                now.toInstant(),
        )
    }

    /**
     * Starts one scheduled break using authoritative server UTC.
     *
     * The WHERE clause protects against duplicate Clock In calls.
     */
    suspend fun clockIn(
        shiftId: UUID,
        breakId: UUID,
    ): ShiftBreak? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updatedRows =
                ShiftBreaksTable
                    .update(
                        where = {
                            (
                                    ShiftBreaksTable.shiftId eq
                                            shiftId
                                    ) and
                                    (
                                            ShiftBreaksTable.id eq
                                                    breakId
                                            ) and
                                    ShiftBreaksTable
                                        .employeeClockInUtc
                                        .isNull() and
                                    ShiftBreaksTable
                                        .employeeClockOutUtc
                                        .isNull()
                        }
                    ) {
                        it[
                            ShiftBreaksTable
                                .employeeClockInUtc
                        ] =
                            now

                        it[
                            ShiftBreaksTable.updatedAt
                        ] =
                            now
                    }

            if (updatedRows == 0) {
                null
            } else {
                ShiftBreaksTable
                    .selectAll()
                    .where {
                        (
                                ShiftBreaksTable.shiftId eq
                                        shiftId
                                ) and
                                (
                                        ShiftBreaksTable.id eq
                                                breakId
                                        )
                    }
                    .singleOrNull()
                    ?.toShiftBreak()
            }
        }

    /**
     * Ends one active break using authoritative server UTC.
     */
    suspend fun clockOut(
        shiftId: UUID,
        breakId: UUID,
    ): ShiftBreak? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updatedRows =
                ShiftBreaksTable
                    .update(
                        where = {
                            (
                                    ShiftBreaksTable.shiftId eq
                                            shiftId
                                    ) and
                                    (
                                            ShiftBreaksTable.id eq
                                                    breakId
                                            ) and
                                    ShiftBreaksTable
                                        .employeeClockOutUtc
                                        .isNull()
                        }
                    ) {
                        it[
                            ShiftBreaksTable
                                .employeeClockOutUtc
                        ] =
                            now

                        it[
                            ShiftBreaksTable.updatedAt
                        ] =
                            now
                    }

            if (updatedRows == 0) {
                null
            } else {
                ShiftBreaksTable
                    .selectAll()
                    .where {
                        (
                                ShiftBreaksTable.shiftId eq
                                        shiftId
                                ) and
                                (
                                        ShiftBreaksTable.id eq
                                                breakId
                                        )
                    }
                    .singleOrNull()
                    ?.toShiftBreak()
            }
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

            employeeClockInUtc =
                this[
                    ShiftBreaksTable
                        .employeeClockInUtc
                ]
                    ?.toInstant(),

            employeeClockOutUtc =
                this[
                    ShiftBreaksTable
                        .employeeClockOutUtc
                ]
                    ?.toInstant(),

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
