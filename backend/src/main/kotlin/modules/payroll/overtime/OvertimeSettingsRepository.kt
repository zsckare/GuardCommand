package com.modules.payroll.overtime

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class OvertimeSettingsRepository {

    suspend fun findByCompanyAndState(
        companyId: UUID,
        stateId: UUID,
    ): OvertimeSettings? =
        dbQuery {
            findByCompanyAndStateInTransaction(
                companyId = companyId,
                stateId = stateId,
            )
        }

    suspend fun findAllByCompany(
        companyId: UUID,
    ): List<OvertimeSettings> =
        dbQuery {
            OvertimeSettingsTable
                .selectAll()
                .where {
                    OvertimeSettingsTable.companyId eq
                            companyId
                }
                .map {
                    it.toOvertimeSettings()
                }
        }

    suspend fun upsert(
        companyId: UUID,
        stateId: UUID,

        dailyOvertimeActive: Boolean,
        dailyOvertimeMinimumHours: BigDecimal,
        dailyOvertimeMultiplier: BigDecimal,

        dailyDoubleOvertimeActive: Boolean,
        dailyDoubleOvertimeMinimumHours: BigDecimal,
        dailyDoubleOvertimeMultiplier: BigDecimal,

        weeklyOvertimeActive: Boolean,
        weeklyOvertimeMinimumHours: BigDecimal,
        weeklyOvertimeMultiplier: BigDecimal,

        weeklyDoubleOvertimeActive: Boolean,
        weeklyDoubleOvertimeMinimumHours: BigDecimal,
        weeklyDoubleOvertimeMultiplier: BigDecimal,

        seventhDayOvertimeActive: Boolean,
        seventhDayOvertimeMultiplier: BigDecimal,

        seventhDayDoubleOvertimeActive: Boolean,
        seventhDayDoubleOvertimeMultiplier: BigDecimal,

        allowPyramidOvertime: Boolean,
    ): OvertimeSettings =
        dbQuery {

            val existing =
                findByCompanyAndStateInTransaction(
                    companyId = companyId,
                    stateId = stateId,
                )

            if (existing == null) {
                insertInTransaction(
                    companyId = companyId,
                    stateId = stateId,

                    dailyOvertimeActive =
                        dailyOvertimeActive,
                    dailyOvertimeMinimumHours =
                        dailyOvertimeMinimumHours,
                    dailyOvertimeMultiplier =
                        dailyOvertimeMultiplier,

                    dailyDoubleOvertimeActive =
                        dailyDoubleOvertimeActive,
                    dailyDoubleOvertimeMinimumHours =
                        dailyDoubleOvertimeMinimumHours,
                    dailyDoubleOvertimeMultiplier =
                        dailyDoubleOvertimeMultiplier,

                    weeklyOvertimeActive =
                        weeklyOvertimeActive,
                    weeklyOvertimeMinimumHours =
                        weeklyOvertimeMinimumHours,
                    weeklyOvertimeMultiplier =
                        weeklyOvertimeMultiplier,

                    weeklyDoubleOvertimeActive =
                        weeklyDoubleOvertimeActive,
                    weeklyDoubleOvertimeMinimumHours =
                        weeklyDoubleOvertimeMinimumHours,
                    weeklyDoubleOvertimeMultiplier =
                        weeklyDoubleOvertimeMultiplier,

                    seventhDayOvertimeActive =
                        seventhDayOvertimeActive,
                    seventhDayOvertimeMultiplier =
                        seventhDayOvertimeMultiplier,

                    seventhDayDoubleOvertimeActive =
                        seventhDayDoubleOvertimeActive,
                    seventhDayDoubleOvertimeMultiplier =
                        seventhDayDoubleOvertimeMultiplier,

                    allowPyramidOvertime =
                        allowPyramidOvertime,
                )
            } else {
                updateInTransaction(
                    existing = existing,

                    dailyOvertimeActive =
                        dailyOvertimeActive,
                    dailyOvertimeMinimumHours =
                        dailyOvertimeMinimumHours,
                    dailyOvertimeMultiplier =
                        dailyOvertimeMultiplier,

                    dailyDoubleOvertimeActive =
                        dailyDoubleOvertimeActive,
                    dailyDoubleOvertimeMinimumHours =
                        dailyDoubleOvertimeMinimumHours,
                    dailyDoubleOvertimeMultiplier =
                        dailyDoubleOvertimeMultiplier,

                    weeklyOvertimeActive =
                        weeklyOvertimeActive,
                    weeklyOvertimeMinimumHours =
                        weeklyOvertimeMinimumHours,
                    weeklyOvertimeMultiplier =
                        weeklyOvertimeMultiplier,

                    weeklyDoubleOvertimeActive =
                        weeklyDoubleOvertimeActive,
                    weeklyDoubleOvertimeMinimumHours =
                        weeklyDoubleOvertimeMinimumHours,
                    weeklyDoubleOvertimeMultiplier =
                        weeklyDoubleOvertimeMultiplier,

                    seventhDayOvertimeActive =
                        seventhDayOvertimeActive,
                    seventhDayOvertimeMultiplier =
                        seventhDayOvertimeMultiplier,

                    seventhDayDoubleOvertimeActive =
                        seventhDayDoubleOvertimeActive,
                    seventhDayDoubleOvertimeMultiplier =
                        seventhDayDoubleOvertimeMultiplier,

                    allowPyramidOvertime =
                        allowPyramidOvertime,
                )
            }
        }

    private fun findByCompanyAndStateInTransaction(
        companyId: UUID,
        stateId: UUID,
    ): OvertimeSettings? =
        OvertimeSettingsTable
            .selectAll()
            .where {
                (
                        OvertimeSettingsTable.companyId eq
                                companyId
                        ) and
                        (
                                OvertimeSettingsTable.stateId eq
                                        stateId
                                )
            }
            .singleOrNull()
            ?.toOvertimeSettings()

    private fun insertInTransaction(
        companyId: UUID,
        stateId: UUID,

        dailyOvertimeActive: Boolean,
        dailyOvertimeMinimumHours: BigDecimal,
        dailyOvertimeMultiplier: BigDecimal,

        dailyDoubleOvertimeActive: Boolean,
        dailyDoubleOvertimeMinimumHours: BigDecimal,
        dailyDoubleOvertimeMultiplier: BigDecimal,

        weeklyOvertimeActive: Boolean,
        weeklyOvertimeMinimumHours: BigDecimal,
        weeklyOvertimeMultiplier: BigDecimal,

        weeklyDoubleOvertimeActive: Boolean,
        weeklyDoubleOvertimeMinimumHours: BigDecimal,
        weeklyDoubleOvertimeMultiplier: BigDecimal,

        seventhDayOvertimeActive: Boolean,
        seventhDayOvertimeMultiplier: BigDecimal,

        seventhDayDoubleOvertimeActive: Boolean,
        seventhDayDoubleOvertimeMultiplier: BigDecimal,

        allowPyramidOvertime: Boolean,
    ): OvertimeSettings {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        OvertimeSettingsTable.insert {

            it[OvertimeSettingsTable.id] =
                id

            it[OvertimeSettingsTable.companyId] =
                companyId

            it[OvertimeSettingsTable.stateId] =
                stateId

            it[OvertimeSettingsTable.dailyOvertimeActive] =
                dailyOvertimeActive

            it[OvertimeSettingsTable.dailyOvertimeMinimumHours] =
                dailyOvertimeMinimumHours

            it[OvertimeSettingsTable.dailyOvertimeMultiplier] =
                dailyOvertimeMultiplier

            it[OvertimeSettingsTable.dailyDoubleOvertimeActive] =
                dailyDoubleOvertimeActive

            it[OvertimeSettingsTable.dailyDoubleOvertimeMinimumHours] =
                dailyDoubleOvertimeMinimumHours

            it[OvertimeSettingsTable.dailyDoubleOvertimeMultiplier] =
                dailyDoubleOvertimeMultiplier

            it[OvertimeSettingsTable.weeklyOvertimeActive] =
                weeklyOvertimeActive

            it[OvertimeSettingsTable.weeklyOvertimeMinimumHours] =
                weeklyOvertimeMinimumHours

            it[OvertimeSettingsTable.weeklyOvertimeMultiplier] =
                weeklyOvertimeMultiplier

            it[OvertimeSettingsTable.weeklyDoubleOvertimeActive] =
                weeklyDoubleOvertimeActive

            it[OvertimeSettingsTable.weeklyDoubleOvertimeMinimumHours] =
                weeklyDoubleOvertimeMinimumHours

            it[OvertimeSettingsTable.weeklyDoubleOvertimeMultiplier] =
                weeklyDoubleOvertimeMultiplier

            it[OvertimeSettingsTable.seventhDayOvertimeActive] =
                seventhDayOvertimeActive

            /*
             * These two values are fixed by
             * business rules.
             */
            it[OvertimeSettingsTable.seventhDayOvertimeMinimumHours] =
                BigDecimal.ZERO

            it[OvertimeSettingsTable.seventhDayOvertimeMultiplier] =
                seventhDayOvertimeMultiplier

            it[OvertimeSettingsTable.seventhDayDoubleOvertimeActive] =
                seventhDayDoubleOvertimeActive

            it[OvertimeSettingsTable.seventhDayDoubleOvertimeMinimumHours] =
                BigDecimal("8.00")

            it[OvertimeSettingsTable.seventhDayDoubleOvertimeMultiplier] =
                seventhDayDoubleOvertimeMultiplier

            it[OvertimeSettingsTable.allowPyramidOvertime] =
                allowPyramidOvertime

            it[OvertimeSettingsTable.createdAt] =
                now

            it[OvertimeSettingsTable.updatedAt] =
                now
        }

        return findByCompanyAndStateInTransaction(
            companyId = companyId,
            stateId = stateId,
        ) ?: error(
            "Failed to create overtime settings."
        )
    }

    private fun updateInTransaction(
        existing: OvertimeSettings,

        dailyOvertimeActive: Boolean,
        dailyOvertimeMinimumHours: BigDecimal,
        dailyOvertimeMultiplier: BigDecimal,

        dailyDoubleOvertimeActive: Boolean,
        dailyDoubleOvertimeMinimumHours: BigDecimal,
        dailyDoubleOvertimeMultiplier: BigDecimal,

        weeklyOvertimeActive: Boolean,
        weeklyOvertimeMinimumHours: BigDecimal,
        weeklyOvertimeMultiplier: BigDecimal,

        weeklyDoubleOvertimeActive: Boolean,
        weeklyDoubleOvertimeMinimumHours: BigDecimal,
        weeklyDoubleOvertimeMultiplier: BigDecimal,

        seventhDayOvertimeActive: Boolean,
        seventhDayOvertimeMultiplier: BigDecimal,

        seventhDayDoubleOvertimeActive: Boolean,
        seventhDayDoubleOvertimeMultiplier: BigDecimal,

        allowPyramidOvertime: Boolean,
    ): OvertimeSettings {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        OvertimeSettingsTable.update(
            where = {
                OvertimeSettingsTable.id eq
                        existing.id
            },
        ) {

            it[OvertimeSettingsTable.dailyOvertimeActive] =
                dailyOvertimeActive

            it[OvertimeSettingsTable.dailyOvertimeMinimumHours] =
                dailyOvertimeMinimumHours

            it[OvertimeSettingsTable.dailyOvertimeMultiplier] =
                dailyOvertimeMultiplier

            it[OvertimeSettingsTable.dailyDoubleOvertimeActive] =
                dailyDoubleOvertimeActive

            it[OvertimeSettingsTable.dailyDoubleOvertimeMinimumHours] =
                dailyDoubleOvertimeMinimumHours

            it[OvertimeSettingsTable.dailyDoubleOvertimeMultiplier] =
                dailyDoubleOvertimeMultiplier

            it[OvertimeSettingsTable.weeklyOvertimeActive] =
                weeklyOvertimeActive

            it[OvertimeSettingsTable.weeklyOvertimeMinimumHours] =
                weeklyOvertimeMinimumHours

            it[OvertimeSettingsTable.weeklyOvertimeMultiplier] =
                weeklyOvertimeMultiplier

            it[OvertimeSettingsTable.weeklyDoubleOvertimeActive] =
                weeklyDoubleOvertimeActive

            it[OvertimeSettingsTable.weeklyDoubleOvertimeMinimumHours] =
                weeklyDoubleOvertimeMinimumHours

            it[OvertimeSettingsTable.weeklyDoubleOvertimeMultiplier] =
                weeklyDoubleOvertimeMultiplier

            it[OvertimeSettingsTable.seventhDayOvertimeActive] =
                seventhDayOvertimeActive

            it[OvertimeSettingsTable.seventhDayOvertimeMinimumHours] =
                BigDecimal.ZERO

            it[OvertimeSettingsTable.seventhDayOvertimeMultiplier] =
                seventhDayOvertimeMultiplier

            it[OvertimeSettingsTable.seventhDayDoubleOvertimeActive] =
                seventhDayDoubleOvertimeActive

            it[OvertimeSettingsTable.seventhDayDoubleOvertimeMinimumHours] =
                BigDecimal("8.00")

            it[OvertimeSettingsTable.seventhDayDoubleOvertimeMultiplier] =
                seventhDayDoubleOvertimeMultiplier

            it[OvertimeSettingsTable.allowPyramidOvertime] =
                allowPyramidOvertime

            it[OvertimeSettingsTable.updatedAt] =
                now
        }

        return findByCompanyAndStateInTransaction(
            companyId =
                existing.companyId,

            stateId =
                existing.stateId,
        ) ?: error(
            "Failed to update overtime settings."
        )
    }

    private fun ResultRow.toOvertimeSettings() =
        OvertimeSettings(
            id =
                this[OvertimeSettingsTable.id],

            companyId =
                this[OvertimeSettingsTable.companyId],

            stateId =
                this[OvertimeSettingsTable.stateId],

            dailyOvertimeActive =
                this[OvertimeSettingsTable.dailyOvertimeActive],

            dailyOvertimeMinimumHours =
                this[OvertimeSettingsTable.dailyOvertimeMinimumHours],

            dailyOvertimeMultiplier =
                this[OvertimeSettingsTable.dailyOvertimeMultiplier],

            dailyDoubleOvertimeActive =
                this[OvertimeSettingsTable.dailyDoubleOvertimeActive],

            dailyDoubleOvertimeMinimumHours =
                this[OvertimeSettingsTable.dailyDoubleOvertimeMinimumHours],

            dailyDoubleOvertimeMultiplier =
                this[OvertimeSettingsTable.dailyDoubleOvertimeMultiplier],

            weeklyOvertimeActive =
                this[OvertimeSettingsTable.weeklyOvertimeActive],

            weeklyOvertimeMinimumHours =
                this[OvertimeSettingsTable.weeklyOvertimeMinimumHours],

            weeklyOvertimeMultiplier =
                this[OvertimeSettingsTable.weeklyOvertimeMultiplier],

            weeklyDoubleOvertimeActive =
                this[OvertimeSettingsTable.weeklyDoubleOvertimeActive],

            weeklyDoubleOvertimeMinimumHours =
                this[OvertimeSettingsTable.weeklyDoubleOvertimeMinimumHours],

            weeklyDoubleOvertimeMultiplier =
                this[OvertimeSettingsTable.weeklyDoubleOvertimeMultiplier],

            seventhDayOvertimeActive =
                this[OvertimeSettingsTable.seventhDayOvertimeActive],

            seventhDayOvertimeMinimumHours =
                this[OvertimeSettingsTable.seventhDayOvertimeMinimumHours],

            seventhDayOvertimeMultiplier =
                this[OvertimeSettingsTable.seventhDayOvertimeMultiplier],

            seventhDayDoubleOvertimeActive =
                this[OvertimeSettingsTable.seventhDayDoubleOvertimeActive],

            seventhDayDoubleOvertimeMinimumHours =
                this[OvertimeSettingsTable.seventhDayDoubleOvertimeMinimumHours],

            seventhDayDoubleOvertimeMultiplier =
                this[OvertimeSettingsTable.seventhDayDoubleOvertimeMultiplier],

            allowPyramidOvertime =
                this[OvertimeSettingsTable.allowPyramidOvertime],

            createdAt =
                this[OvertimeSettingsTable.createdAt]
                    .toInstant(),

            updatedAt =
                this[OvertimeSettingsTable.updatedAt]
                    .toInstant(),
        )
}