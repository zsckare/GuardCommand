package com.modules.schedule.week

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ScheduleWeekStateRepository {

    suspend fun findByBranchAndWeek(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDate,
    ): ScheduleWeekState? =
        dbQuery {
            findByBranchAndWeekInTransaction(
                companyId = companyId,
                branchId = branchId,
                weekStart = weekStart,
            )
        }

    fun findByBranchAndWeekInTransaction(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDate,
    ): ScheduleWeekState? =
        ScheduleWeekStatesTable
            .selectAll()
            .where {
                (
                        ScheduleWeekStatesTable.companyId eq
                                companyId
                        ) and
                        (
                                ScheduleWeekStatesTable.branchId eq
                                        branchId
                                ) and
                        (
                                ScheduleWeekStatesTable.weekStart eq
                                        weekStart
                                )
            }
            .singleOrNull()
            ?.toScheduleWeekState()

    suspend fun isPublished(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDate,
    ): Boolean =
        dbQuery {
            findByBranchAndWeekInTransaction(
                companyId = companyId,
                branchId = branchId,
                weekStart = weekStart,
            )
                ?.published
                ?: false
        }

    fun createInTransaction(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDate,
    ): ScheduleWeekState {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        ScheduleWeekStatesTable
            .insert {
                it[ScheduleWeekStatesTable.id] =
                    id

                it[ScheduleWeekStatesTable.companyId] =
                    companyId

                it[ScheduleWeekStatesTable.branchId] =
                    branchId

                it[ScheduleWeekStatesTable.weekStart] =
                    weekStart

                it[ScheduleWeekStatesTable.published] =
                    false

                it[ScheduleWeekStatesTable.publishedAt] =
                    null

                it[
                    ScheduleWeekStatesTable
                        .publishedByEmployeeId
                ] =
                    null

                it[ScheduleWeekStatesTable.createdAt] =
                    now

                it[ScheduleWeekStatesTable.updatedAt] =
                    now
            }

        return ScheduleWeekState(
            id = id,
            companyId = companyId,
            branchId = branchId,
            weekStart = weekStart,
            published = false,
            publishedAt = null,
            publishedByEmployeeId = null,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    fun publishInTransaction(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDate,
        publishedByEmployeeId: UUID,
    ): ScheduleWeekState {

        val existing =
            findByBranchAndWeekInTransaction(
                companyId = companyId,
                branchId = branchId,
                weekStart = weekStart,
            )
                ?: createInTransaction(
                    companyId = companyId,
                    branchId = branchId,
                    weekStart = weekStart,
                )

        /*
         * Publishing is idempotent.
         *
         * If the week was already published,
         * preserve the original publication
         * metadata.
         */
        if (existing.published) {
            return existing
        }

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        /*
         * published = false is intentionally
         * included in the WHERE clause.
         *
         * This protects the publication metadata
         * if another operation published the week
         * before this UPDATE executes.
         */
        ScheduleWeekStatesTable
            .update(
                where = {
                    (
                            ScheduleWeekStatesTable.id eq
                                    existing.id
                            ) and
                            (
                                    ScheduleWeekStatesTable.published eq
                                            false
                                    )
                }
            ) {
                it[ScheduleWeekStatesTable.published] =
                    true

                it[ScheduleWeekStatesTable.publishedAt] =
                    now

                it[
                    ScheduleWeekStatesTable
                        .publishedByEmployeeId
                ] =
                    publishedByEmployeeId

                it[ScheduleWeekStatesTable.updatedAt] =
                    now
            }

        return findByBranchAndWeekInTransaction(
            companyId = companyId,
            branchId = branchId,
            weekStart = weekStart,
        )
            ?: error(
                "Failed to publish schedule week state."
            )
    }

    fun unpublishInTransaction(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDate,
    ): ScheduleWeekState {

        val existing =
            findByBranchAndWeekInTransaction(
                companyId = companyId,
                branchId = branchId,
                weekStart = weekStart,
            )
                ?: return createInTransaction(
                    companyId = companyId,
                    branchId = branchId,
                    weekStart = weekStart,
                )

        /*
         * Unpublishing is idempotent.
         *
         * If the week is already unpublished,
         * preserve the current state.
         */
        if (!existing.published) {
            return existing
        }

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        /*
         * published = true is intentionally
         * included in the WHERE clause.
         *
         * This protects the state if another
         * operation unpublished the week before
         * this UPDATE executes.
         */
        ScheduleWeekStatesTable
            .update(
                where = {
                    (
                            ScheduleWeekStatesTable.id eq
                                    existing.id
                            ) and
                            (
                                    ScheduleWeekStatesTable.published eq
                                            true
                                    )
                }
            ) {
                it[
                    ScheduleWeekStatesTable.published
                ] =
                    false

                it[
                    ScheduleWeekStatesTable.publishedAt
                ] =
                    null

                it[
                    ScheduleWeekStatesTable
                        .publishedByEmployeeId
                ] =
                    null

                it[
                    ScheduleWeekStatesTable.updatedAt
                ] =
                    now
            }

        return findByBranchAndWeekInTransaction(
            companyId = companyId,
            branchId = branchId,
            weekStart = weekStart,
        )
            ?: error(
                "Failed to unpublish schedule week state."
            )
    }

    private fun ResultRow.toScheduleWeekState():
            ScheduleWeekState =
        ScheduleWeekState(
            id =
                this[
                    ScheduleWeekStatesTable.id
                ],

            companyId =
                this[
                    ScheduleWeekStatesTable.companyId
                ],

            branchId =
                this[
                    ScheduleWeekStatesTable.branchId
                ],

            weekStart =
                this[
                    ScheduleWeekStatesTable.weekStart
                ],

            published =
                this[
                    ScheduleWeekStatesTable.published
                ],

            publishedAt =
                this[
                    ScheduleWeekStatesTable.publishedAt
                ]
                    ?.toInstant(),

            publishedByEmployeeId =
                this[
                    ScheduleWeekStatesTable
                        .publishedByEmployeeId
                ],

            createdAt =
                this[
                    ScheduleWeekStatesTable.createdAt
                ]
                    .toInstant(),

            updatedAt =
                this[
                    ScheduleWeekStatesTable.updatedAt
                ]
                    .toInstant(),
        )
}