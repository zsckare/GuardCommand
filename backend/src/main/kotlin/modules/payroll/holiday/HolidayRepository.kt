package com.modules.payroll.holiday

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.LocalDate
import java.util.UUID

class HolidayRepository {

    suspend fun create(
        companyId: UUID,
        name: String,
        date: LocalDate,
        year: Int,
    ): Holiday = dbQuery {
        val id = UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        HolidaysTable.insert {
            it[HolidaysTable.id] =
                id

            it[HolidaysTable.companyId] =
                companyId

            it[HolidaysTable.name] =
                name

            it[HolidaysTable.date] =
                date

            it[HolidaysTable.year] =
                year

            it[HolidaysTable.active] =
                true

            it[HolidaysTable.createdAt] =
                now

            it[HolidaysTable.updatedAt] =
                now
        }

        Holiday(
            id = id,
            companyId = companyId,
            name = name,
            date = date,
            year = year,
            active = true,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun findByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): Holiday? = dbQuery {
        HolidaysTable
            .selectAll()
            .where {
                (HolidaysTable.id eq id) and
                        (
                                HolidaysTable.companyId eq
                                        companyId
                                )
            }
            .singleOrNull()
            ?.toHoliday()
    }

    suspend fun findAllByCompanyAndYear(
        companyId: UUID,
        year: Int,
    ): List<Holiday> = dbQuery {
        HolidaysTable
            .selectAll()
            .where {
                (
                        HolidaysTable.companyId eq
                                companyId
                        ) and
                        (
                                HolidaysTable.year eq
                                        year
                                )
            }
            .orderBy(
                HolidaysTable.date to
                        SortOrder.ASC,
            )
            .map {
                it.toHoliday()
            }
    }

    suspend fun findYearsByCompany(
        companyId: UUID,
    ): List<Int> = dbQuery {
        HolidaysTable
            .selectAll()
            .where {
                HolidaysTable.companyId eq
                        companyId
            }
            .map {
                it[HolidaysTable.year]
            }
            .distinct()
            .sortedDescending()
    }

    suspend fun existsByCompanyDateName(
        companyId: UUID,
        date: LocalDate,
        name: String,
    ): Boolean = dbQuery {
        HolidaysTable
            .selectAll()
            .where {
                (
                        HolidaysTable.companyId eq
                                companyId
                        ) and
                        (
                                HolidaysTable.date eq
                                        date
                                ) and
                        (
                                HolidaysTable.name eq
                                        name
                                )
            }
            .limit(1)
            .any()
    }

    suspend fun update(
        id: UUID,
        companyId: UUID,
        name: String?,
        date: LocalDate?,
        year: Int?,
        active: Boolean?,
    ): Holiday? = dbQuery {
        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updatedRows =
            HolidaysTable.update(
                where = {
                    (
                            HolidaysTable.id eq id
                            ) and
                            (
                                    HolidaysTable.companyId eq
                                            companyId
                                    )
                },
            ) {
                name?.let { value ->
                    it[HolidaysTable.name] =
                        value
                }

                date?.let { value ->
                    it[HolidaysTable.date] =
                        value
                }

                year?.let { value ->
                    it[HolidaysTable.year] =
                        value
                }

                active?.let { value ->
                    it[HolidaysTable.active] =
                        value
                }

                it[HolidaysTable.updatedAt] =
                    now
            }

        if (updatedRows == 0) {
            null
        } else {
            HolidaysTable
                .selectAll()
                .where {
                    (
                            HolidaysTable.id eq id
                            ) and
                            (
                                    HolidaysTable.companyId eq
                                            companyId
                                    )
                }
                .singleOrNull()
                ?.toHoliday()
        }
    }

    private fun ResultRow.toHoliday():
            Holiday =
        Holiday(
            id =
                this[HolidaysTable.id],

            companyId =
                this[
                    HolidaysTable.companyId
                ],

            name =
                this[HolidaysTable.name],

            date =
                this[HolidaysTable.date],

            year =
                this[HolidaysTable.year],

            active =
                this[HolidaysTable.active],

            createdAt =
                this[
                    HolidaysTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    HolidaysTable.updatedAt
                ].toInstant(),
        )
}