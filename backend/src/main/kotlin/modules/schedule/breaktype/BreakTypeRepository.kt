package com.modules.schedule.breaktype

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
import java.util.UUID

class BreakTypeRepository {

    suspend fun create(
        companyId: UUID,
        code: String,
        name: String,
        payrollTreatment: BreakTreatment,
        billingTreatment: BreakTreatment,
        defaultDurationMinutes: Int?,
    ): BreakType =
        dbQuery {
            createInTransaction(
                companyId = companyId,
                code = code,
                name = name,
                payrollTreatment =
                    payrollTreatment,
                billingTreatment =
                    billingTreatment,
                defaultDurationMinutes =
                    defaultDurationMinutes,
            )
        }

    fun createInTransaction(
        companyId: UUID,
        code: String,
        name: String,
        payrollTreatment: BreakTreatment,
        billingTreatment: BreakTreatment,
        defaultDurationMinutes: Int?,
    ): BreakType {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        BreakTypesTable.insert {
            it[BreakTypesTable.id] =
                id

            it[BreakTypesTable.companyId] =
                companyId

            it[BreakTypesTable.code] =
                code

            it[BreakTypesTable.name] =
                name

            it[BreakTypesTable.payrollTreatment] =
                payrollTreatment.name

            it[BreakTypesTable.billingTreatment] =
                billingTreatment.name

            it[BreakTypesTable.defaultDurationMinutes] =
                defaultDurationMinutes

            it[BreakTypesTable.status] =
                BreakTypeStatus.ACTIVE.name

            it[BreakTypesTable.createdAt] =
                now

            it[BreakTypesTable.updatedAt] =
                now
        }

        return BreakType(
            id = id,
            companyId = companyId,
            code = code,
            name = name,
            payrollTreatment =
                payrollTreatment,
            billingTreatment =
                billingTreatment,
            defaultDurationMinutes =
                defaultDurationMinutes,
            status =
                BreakTypeStatus.ACTIVE,
            createdAt =
                now.toInstant(),
            updatedAt =
                now.toInstant(),
        )
    }

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): BreakType? =
        dbQuery {
            BreakTypesTable
                .selectAll()
                .where {
                    (
                            BreakTypesTable.companyId eq
                                    companyId
                            ) and
                            (
                                    BreakTypesTable.id eq
                                            id
                                    )
                }
                .singleOrNull()
                ?.toBreakType()
        }

    suspend fun findByCode(
        companyId: UUID,
        code: String,
    ): BreakType? =
        dbQuery {
            BreakTypesTable
                .selectAll()
                .where {
                    (
                            BreakTypesTable.companyId eq
                                    companyId
                            ) and
                            (
                                    BreakTypesTable.code eq
                                            code
                                    )
                }
                .singleOrNull()
                ?.toBreakType()
        }

    suspend fun findAll(
        companyId: UUID,
    ): List<BreakType> =
        dbQuery {
            BreakTypesTable
                .selectAll()
                .where {
                    BreakTypesTable.companyId eq
                            companyId
                }
                .orderBy(
                    BreakTypesTable.name to
                            SortOrder.ASC
                )
                .map {
                    it.toBreakType()
                }
        }

    suspend fun update(
        companyId: UUID,
        id: UUID,

        code: String,
        name: String,

        payrollTreatment:
        BreakTreatment,

        billingTreatment:
        BreakTreatment,

        defaultDurationMinutes: Int?,

        status:
        BreakTypeStatus,
    ): BreakType? =
        dbQuery {

            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updated =
                BreakTypesTable
                    .update(
                        where = {
                            (
                                    BreakTypesTable.companyId eq
                                            companyId
                                    ) and
                                    (
                                            BreakTypesTable.id eq
                                                    id
                                            )
                        }
                    ) {
                        it[BreakTypesTable.code] =
                            code

                        it[BreakTypesTable.name] =
                            name

                        it[BreakTypesTable.payrollTreatment] =
                            payrollTreatment.name

                        it[BreakTypesTable.billingTreatment] =
                            billingTreatment.name

                        it[BreakTypesTable.defaultDurationMinutes] =
                            defaultDurationMinutes

                        it[BreakTypesTable.status] =
                            status.name

                        it[BreakTypesTable.updatedAt] =
                            now
                    }

            if (updated == 0) {
                null
            } else {
                BreakTypesTable
                    .selectAll()
                    .where {
                        (
                                BreakTypesTable.companyId eq
                                        companyId
                                ) and
                                (
                                        BreakTypesTable.id eq
                                                id
                                        )
                    }
                    .singleOrNull()
                    ?.toBreakType()
            }
        }

    private fun ResultRow.toBreakType():
            BreakType =
        BreakType(
            id =
                this[
                    BreakTypesTable.id
                ],

            companyId =
                this[
                    BreakTypesTable.companyId
                ],

            code =
                this[
                    BreakTypesTable.code
                ],

            name =
                this[
                    BreakTypesTable.name
                ],

            payrollTreatment =
                BreakTreatment.valueOf(
                    this[
                        BreakTypesTable.payrollTreatment
                    ]
                ),

            billingTreatment =
                BreakTreatment.valueOf(
                    this[
                        BreakTypesTable.billingTreatment
                    ]
                ),

            defaultDurationMinutes =
                this[
                    BreakTypesTable.defaultDurationMinutes
                ],

            status =
                BreakTypeStatus.valueOf(
                    this[
                        BreakTypesTable.status
                    ]
                ),

            createdAt =
                this[
                    BreakTypesTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    BreakTypesTable.updatedAt
                ].toInstant(),
        )
}