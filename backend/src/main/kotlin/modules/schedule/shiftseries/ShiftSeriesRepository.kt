package com.modules.schedule.shiftseries

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ShiftSeriesRepository {

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): ShiftSeries? =
        dbQuery {
            findByIdInTransaction(
                companyId = companyId,
                id = id,
            )
        }

    fun findByIdInTransaction(
        companyId: UUID,
        id: UUID,
    ): ShiftSeries? =
        ShiftSeriesTable
            .selectAll()
            .where {
                (ShiftSeriesTable.companyId eq companyId) and
                        (ShiftSeriesTable.id eq id)
            }
            .limit(1)
            .map {
                it.toShiftSeries()
            }
            .singleOrNull()

    fun createInTransaction(
        companyId: UUID,
        branchId: UUID,
        clientId: UUID,
        locationId: UUID,
        siteId: UUID?,
        employeeId: UUID?,
        startDate: LocalDate,
        endDate: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        daysOfWeek: Set<DayOfWeek>,
        billableOt: Boolean,
        billableOnly: Boolean,
        notes: String?,
        createdByEmployeeId: UUID,
    ): ShiftSeries {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val serializedDays =
            daysOfWeek
                .sortedBy {
                    it.value
                }
                .joinToString(
                    separator = ",",
                ) {
                    it.name
                }

        ShiftSeriesTable
            .insert {
                it[ShiftSeriesTable.id] =
                    id

                it[ShiftSeriesTable.companyId] =
                    companyId

                it[ShiftSeriesTable.branchId] =
                    branchId

                it[ShiftSeriesTable.clientId] =
                    clientId

                it[ShiftSeriesTable.locationId] =
                    locationId

                it[ShiftSeriesTable.siteId] =
                    siteId

                it[ShiftSeriesTable.employeeId] =
                    employeeId

                it[ShiftSeriesTable.startDate] =
                    startDate

                it[ShiftSeriesTable.endDate] =
                    endDate

                it[ShiftSeriesTable.startTime] =
                    startTime

                it[ShiftSeriesTable.endTime] =
                    endTime

                it[ShiftSeriesTable.daysOfWeek] =
                    serializedDays

                it[ShiftSeriesTable.billableOt] =
                    billableOt

                it[ShiftSeriesTable.billableOnly] =
                    billableOnly

                it[ShiftSeriesTable.notes] =
                    notes

                it[ShiftSeriesTable.status] =
                    ShiftSeriesStatus
                        .ACTIVE
                        .name

                it[
                    ShiftSeriesTable
                        .createdByEmployeeId
                ] =
                    createdByEmployeeId

                it[
                    ShiftSeriesTable
                        .updatedByEmployeeId
                ] =
                    createdByEmployeeId

                it[ShiftSeriesTable.createdAt] =
                    now

                it[ShiftSeriesTable.updatedAt] =
                    now
            }

        return findByIdInTransaction(
            companyId = companyId,
            id = id,
        )
            ?: error(
                "Failed to create Shift Series."
            )
    }


    fun closeBeforeInTransaction(
        companyId: UUID,
        id: UUID,
        splitDate: LocalDate,
        updatedByEmployeeId: UUID,
    ): ShiftSeries {

        val existing =
            findByIdInTransaction(
                companyId = companyId,
                id = id,
            )
                ?: error(
                    "Shift Series not found."
                )

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val newEndDate =
            if (
                splitDate.isAfter(
                    existing.startDate,
                )
            ) {
                splitDate.minusDays(
                    1,
                )
            } else {
                existing.startDate
            }

        ShiftSeriesTable
            .update(
                where = {
                    (
                            ShiftSeriesTable.companyId eq
                                    companyId
                            ) and
                            (
                                    ShiftSeriesTable.id eq
                                            id
                                    )
                }
            ) {
                it[
                    ShiftSeriesTable.endDate
                ] =
                    newEndDate

                it[
                    ShiftSeriesTable.status
                ] =
                    ShiftSeriesStatus
                        .ENDED
                        .name

                it[
                    ShiftSeriesTable
                        .updatedByEmployeeId
                ] =
                    updatedByEmployeeId

                it[
                    ShiftSeriesTable.updatedAt
                ] =
                    now
            }

        return findByIdInTransaction(
            companyId = companyId,
            id = id,
        )
            ?: error(
                "Failed to close Shift Series."
            )
    }

    private fun ResultRow.toShiftSeries() =
        ShiftSeries(
            id =
                this[ShiftSeriesTable.id],

            companyId =
                this[ShiftSeriesTable.companyId],

            branchId =
                this[ShiftSeriesTable.branchId],

            clientId =
                this[ShiftSeriesTable.clientId],

            locationId =
                this[ShiftSeriesTable.locationId],

            siteId =
                this[ShiftSeriesTable.siteId],

            employeeId =
                this[ShiftSeriesTable.employeeId],

            startDate =
                this[ShiftSeriesTable.startDate],

            endDate =
                this[ShiftSeriesTable.endDate],

            startTime =
                this[ShiftSeriesTable.startTime],

            endTime =
                this[ShiftSeriesTable.endTime],

            daysOfWeek =
                this[ShiftSeriesTable.daysOfWeek]
                    .split(",")
                    .filter {
                        it.isNotBlank()
                    }
                    .map {
                        DayOfWeek.valueOf(
                            it,
                        )
                    }
                    .toSet(),

            billableOt =
                this[ShiftSeriesTable.billableOt],

            billableOnly =
                this[ShiftSeriesTable.billableOnly],

            notes =
                this[ShiftSeriesTable.notes],

            status =
                ShiftSeriesStatus.valueOf(
                    this[
                        ShiftSeriesTable.status
                    ],
                ),

            createdByEmployeeId =
                this[
                    ShiftSeriesTable
                        .createdByEmployeeId
                ],

            updatedByEmployeeId =
                this[
                    ShiftSeriesTable
                        .updatedByEmployeeId
                ],

            createdAt =
                this[
                    ShiftSeriesTable.createdAt
                ]
                    .toInstant(),

            updatedAt =
                this[
                    ShiftSeriesTable.updatedAt
                ]
                    .toInstant(),
        )
}
