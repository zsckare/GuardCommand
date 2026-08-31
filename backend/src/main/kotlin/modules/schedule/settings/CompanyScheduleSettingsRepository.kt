package com.modules.schedule.settings

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class CompanyScheduleSettingsRepository {

    suspend fun findByCompany(
        companyId: UUID,
    ): CompanyScheduleSettings? =
        dbQuery {
            findByCompanyInTransaction(
                companyId
            )
        }

    fun findByCompanyInTransaction(
        companyId: UUID,
    ): CompanyScheduleSettings? =
        CompanyScheduleSettingsTable
            .selectAll()
            .where {
                CompanyScheduleSettingsTable.companyId eq
                        companyId
            }
            .singleOrNull()
            ?.toCompanyScheduleSettings()

    suspend fun create(
        companyId: UUID,
    ): CompanyScheduleSettings =
        dbQuery {
            createInTransaction(
                companyId
            )
        }

    fun createInTransaction(
        companyId: UUID,
    ): CompanyScheduleSettings {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        val weekStartDay =
            ScheduleWeekDay.MONDAY

        val weekStartTime =
            LocalTime.MIDNIGHT

        /*
         * Default attendance tolerances for newly-created companies.
         *
         * These values match the database defaults introduced by
         * the schedule settings migration.
         */
        val clockInGraceMinutes =
            5

        val clockOutGraceMinutes =
            15

        CompanyScheduleSettingsTable
            .insert {
                it[CompanyScheduleSettingsTable.id] =
                    id

                it[CompanyScheduleSettingsTable.companyId] =
                    companyId

                it[CompanyScheduleSettingsTable.weekStartDay] =
                    weekStartDay.name

                it[CompanyScheduleSettingsTable.weekStartTime] =
                    weekStartTime

                it[CompanyScheduleSettingsTable.payrollSplitDay] =
                    false

                it[CompanyScheduleSettingsTable.billingSplitDay] =
                    false

                it[CompanyScheduleSettingsTable.useMilitaryTime] =
                    false

                it[CompanyScheduleSettingsTable.clockInGraceMinutes] =
                    clockInGraceMinutes

                it[CompanyScheduleSettingsTable.clockOutGraceMinutes] =
                    clockOutGraceMinutes

                it[CompanyScheduleSettingsTable.createdAt] =
                    now

                it[CompanyScheduleSettingsTable.updatedAt] =
                    now
            }

        return CompanyScheduleSettings(
            id = id,
            companyId = companyId,
            weekStartDay = weekStartDay,
            weekStartTime = weekStartTime,
            payrollSplitDay = false,
            billingSplitDay = false,
            useMilitaryTime = false,
            clockInGraceMinutes =
                clockInGraceMinutes,
            clockOutGraceMinutes =
                clockOutGraceMinutes,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun update(
        companyId: UUID,
        weekStartDay: ScheduleWeekDay,
        weekStartTime: LocalTime,
        payrollSplitDay: Boolean,
        billingSplitDay: Boolean,
        useMilitaryTime: Boolean,
        clockInGraceMinutes: Int,
        clockOutGraceMinutes: Int,
    ): CompanyScheduleSettings? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updated =
                CompanyScheduleSettingsTable
                    .update(
                        where = {
                            CompanyScheduleSettingsTable.companyId eq
                                    companyId
                        }
                    ) {
                        it[CompanyScheduleSettingsTable.weekStartDay] =
                            weekStartDay.name

                        it[CompanyScheduleSettingsTable.weekStartTime] =
                            weekStartTime

                        it[CompanyScheduleSettingsTable.payrollSplitDay] =
                            payrollSplitDay

                        it[CompanyScheduleSettingsTable.billingSplitDay] =
                            billingSplitDay

                        it[CompanyScheduleSettingsTable.useMilitaryTime] =
                            useMilitaryTime

                        it[CompanyScheduleSettingsTable.clockInGraceMinutes] =
                            clockInGraceMinutes

                        it[CompanyScheduleSettingsTable.clockOutGraceMinutes] =
                            clockOutGraceMinutes

                        it[CompanyScheduleSettingsTable.updatedAt] =
                            now
                    }

            if (updated == 0) {
                null
            } else {
                findByCompanyInTransaction(
                    companyId
                )
            }
        }

    private fun ResultRow.toCompanyScheduleSettings():
            CompanyScheduleSettings =
        CompanyScheduleSettings(
            id =
                this[
                    CompanyScheduleSettingsTable.id
                ],

            companyId =
                this[
                    CompanyScheduleSettingsTable.companyId
                ],

            weekStartDay =
                ScheduleWeekDay.valueOf(
                    this[
                        CompanyScheduleSettingsTable.weekStartDay
                    ]
                ),

            weekStartTime =
                this[
                    CompanyScheduleSettingsTable.weekStartTime
                ],

            payrollSplitDay =
                this[
                    CompanyScheduleSettingsTable.payrollSplitDay
                ],

            billingSplitDay =
                this[
                    CompanyScheduleSettingsTable.billingSplitDay
                ],

            useMilitaryTime =
                this[
                    CompanyScheduleSettingsTable.useMilitaryTime
                ],

            clockInGraceMinutes =
                this[
                    CompanyScheduleSettingsTable.clockInGraceMinutes
                ],

            clockOutGraceMinutes =
                this[
                    CompanyScheduleSettingsTable.clockOutGraceMinutes
                ],

            createdAt =
                this[
                    CompanyScheduleSettingsTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    CompanyScheduleSettingsTable.updatedAt
                ].toInstant(),
        )
}