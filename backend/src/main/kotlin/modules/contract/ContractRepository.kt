package com.modules.contract

import com.database.dbQuery
import com.modules.payroll.holiday.HolidaysTable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ContractRepository {

    suspend fun createContract(
        companyId: UUID,
        clientId: UUID,
        contractNumber: String,
        name: String,
    ): Contract = dbQuery {
        val id = UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        ContractsTable.insert {
            it[ContractsTable.id] = id
            it[ContractsTable.companyId] = companyId
            it[ContractsTable.clientId] = clientId
            it[ContractsTable.contractNumber] =
                contractNumber
            it[ContractsTable.name] = name
            it[ContractsTable.createdAt] = now
            it[ContractsTable.updatedAt] = now
        }

        Contract(
            id = id,
            companyId = companyId,
            clientId = clientId,
            contractNumber = contractNumber,
            name = name,
            createdAt = now.toInstant(),
            updatedAt = now.toInstant(),
        )
    }

    suspend fun findContractByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): Contract? = dbQuery {
        ContractsTable
            .selectAll()
            .where {
                (ContractsTable.id eq id) and
                        (ContractsTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toContract()
    }

    suspend fun findByClientAndCompany(
        clientId: UUID,
        companyId: UUID,
    ): Contract? = dbQuery {
        ContractsTable
            .selectAll()
            .where {
                (ContractsTable.clientId eq clientId) and
                        (ContractsTable.companyId eq companyId)
            }
            .singleOrNull()
            ?.toContract()
    }

    suspend fun findByContractNumber(
        companyId: UUID,
        contractNumber: String,
    ): Contract? = dbQuery {
        ContractsTable
            .selectAll()
            .where {
                (ContractsTable.companyId eq companyId) and
                        (
                                ContractsTable.contractNumber eq
                                        contractNumber
                                )
            }
            .singleOrNull()
            ?.toContract()
    }

    suspend fun createVersion(
        companyId: UUID,
        contractId: UUID,
        version: Int,

        invoiceGenerationFrequency:
        InvoiceGenerationFrequency,

        invoiceGenerationMode:
        InvoiceGenerationMode,

        allowEarlyCheckIn: Boolean,

        overtimeMultiplier: BigDecimal,
        doubleTimeMultiplier: BigDecimal,

        effectiveDate: LocalDate?,
    ): ContractVersion = dbQuery {

        val id = UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        ContractVersionsTable.insert {
            it[ContractVersionsTable.id] =
                id

            it[ContractVersionsTable.companyId] =
                companyId

            it[ContractVersionsTable.contractId] =
                contractId

            it[ContractVersionsTable.version] =
                version

            it[ContractVersionsTable.status] =
                ContractVersionStatus.DRAFT.name

            it[
                ContractVersionsTable
                    .invoiceGenerationFrequency
            ] = invoiceGenerationFrequency.name

            it[
                ContractVersionsTable
                    .invoiceGenerationMode
            ] = invoiceGenerationMode.name

            it[
                ContractVersionsTable
                    .allowEarlyCheckIn
            ] = allowEarlyCheckIn

            it[
                ContractVersionsTable
                    .overtimeMultiplier
            ] = overtimeMultiplier

            it[
                ContractVersionsTable
                    .doubleTimeMultiplier
            ] = doubleTimeMultiplier

            it[
                ContractVersionsTable
                    .effectiveDate
            ] = effectiveDate

            it[
                ContractVersionsTable
                    .createdAt
            ] = now

            it[
                ContractVersionsTable
                    .updatedAt
            ] = now
        }

        ContractVersion(
            id = id,
            companyId = companyId,
            contractId = contractId,

            version = version,
            status =
                ContractVersionStatus.DRAFT,

            invoiceGenerationFrequency =
                invoiceGenerationFrequency,

            invoiceGenerationMode =
                invoiceGenerationMode,

            allowEarlyCheckIn =
                allowEarlyCheckIn,

            overtimeMultiplier =
                overtimeMultiplier,

            doubleTimeMultiplier =
                doubleTimeMultiplier,

            effectiveDate =
                effectiveDate,

            createdAt =
                now.toInstant(),

            updatedAt =
                now.toInstant(),
        )
    }

    suspend fun findVersionByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): ContractVersion? = dbQuery {
        ContractVersionsTable
            .selectAll()
            .where {
                (
                        ContractVersionsTable.id eq id
                        ) and
                        (
                                ContractVersionsTable.companyId eq
                                        companyId
                                )
            }
            .singleOrNull()
            ?.toContractVersion()
    }

    suspend fun findActiveVersion(
        contractId: UUID,
        companyId: UUID,
    ): ContractVersion? = dbQuery {
        ContractVersionsTable
            .selectAll()
            .where {
                (
                        ContractVersionsTable.contractId eq
                                contractId
                        ) and
                        (
                                ContractVersionsTable.companyId eq
                                        companyId
                                ) and
                        (
                                ContractVersionsTable.status eq
                                        ContractVersionStatus.ACTIVE.name
                                )
            }
            .singleOrNull()
            ?.toContractVersion()
    }

    suspend fun findVersions(
        contractId: UUID,
        companyId: UUID,
    ): List<ContractVersion> = dbQuery {
        ContractVersionsTable
            .selectAll()
            .where {
                (
                        ContractVersionsTable.contractId eq
                                contractId
                        ) and
                        (
                                ContractVersionsTable.companyId eq
                                        companyId
                                )
            }
            .orderBy(
                ContractVersionsTable.version to
                        SortOrder.DESC,
            )
            .map {
                it.toContractVersion()
            }
    }

    suspend fun findNextVersionNumber(
        contractId: UUID,
        companyId: UUID,
    ): Int {
        val versions =
            findVersions(
                contractId = contractId,
                companyId = companyId,
            )

        return (
                versions.maxOfOrNull {
                    it.version
                } ?: 0
                ) + 1
    }

    suspend fun updateVersion(
        id: UUID,
        companyId: UUID,

        invoiceGenerationFrequency:
        InvoiceGenerationFrequency?,

        invoiceGenerationMode:
        InvoiceGenerationMode?,

        allowEarlyCheckIn: Boolean?,

        overtimeMultiplier: BigDecimal?,
        doubleTimeMultiplier: BigDecimal?,

        effectiveDate: LocalDate?,
    ): ContractVersion? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updated =
            ContractVersionsTable.update(
                where = {
                    (
                            ContractVersionsTable.id eq id
                            ) and
                            (
                                    ContractVersionsTable.companyId eq
                                            companyId
                                    ) and
                            (
                                    ContractVersionsTable.status eq
                                            ContractVersionStatus.DRAFT.name
                                    )
                },
            ) {

                invoiceGenerationFrequency
                    ?.let { value ->
                        it[
                            ContractVersionsTable
                                .invoiceGenerationFrequency
                        ] = value.name
                    }

                invoiceGenerationMode
                    ?.let { value ->
                        it[
                            ContractVersionsTable
                                .invoiceGenerationMode
                        ] = value.name
                    }

                allowEarlyCheckIn
                    ?.let { value ->
                        it[
                            ContractVersionsTable
                                .allowEarlyCheckIn
                        ] = value
                    }

                overtimeMultiplier
                    ?.let { value ->
                        it[
                            ContractVersionsTable
                                .overtimeMultiplier
                        ] = value
                    }

                doubleTimeMultiplier
                    ?.let { value ->
                        it[
                            ContractVersionsTable
                                .doubleTimeMultiplier
                        ] = value
                    }

                effectiveDate
                    ?.let { value ->
                        it[
                            ContractVersionsTable
                                .effectiveDate
                        ] = value
                    }

                it[
                    ContractVersionsTable
                        .updatedAt
                ] = now
            }

        if (updated == 0) {
            null
        } else {
            ContractVersionsTable
                .selectAll()
                .where {
                    ContractVersionsTable.id eq id
                }
                .singleOrNull()
                ?.toContractVersion()
        }
    }

    suspend fun markActiveVersionAsSuperseded(
        contractId: UUID,
        companyId: UUID,
    ) = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        ContractVersionsTable.update(
            where = {
                (
                        ContractVersionsTable.contractId eq
                                contractId
                        ) and
                        (
                                ContractVersionsTable.companyId eq
                                        companyId
                                ) and
                        (
                                ContractVersionsTable.status eq
                                        ContractVersionStatus.ACTIVE.name
                                )
            },
        ) {
            it[
                ContractVersionsTable.status
            ] =
                ContractVersionStatus
                    .SUPERSEDED
                    .name

            it[
                ContractVersionsTable.updatedAt
            ] = now
        }
    }

    suspend fun activateVersion(
        id: UUID,
        companyId: UUID,
    ): ContractVersion? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updated =
            ContractVersionsTable.update(
                where = {
                    (
                            ContractVersionsTable.id eq id
                            ) and
                            (
                                    ContractVersionsTable.companyId eq
                                            companyId
                                    ) and
                            (
                                    ContractVersionsTable.status eq
                                            ContractVersionStatus.DRAFT.name
                                    )
                },
            ) {
                it[
                    ContractVersionsTable.status
                ] =
                    ContractVersionStatus
                        .ACTIVE
                        .name

                it[
                    ContractVersionsTable.updatedAt
                ] = now
            }

        if (updated == 0) {
            null
        } else {
            ContractVersionsTable
                .selectAll()
                .where {
                    ContractVersionsTable.id eq id
                }
                .singleOrNull()
                ?.toContractVersion()
        }
    }

    suspend fun replaceHolidays(
        companyId: UUID,
        contractVersionId: UUID,
        holidays:
        List<
                Pair<
                        UUID,
                        ContractHolidayRateType
                        >
                >,
    ): List<ContractHoliday> = dbQuery {

        ContractHolidaysTable.deleteWhere {
            ContractHolidaysTable.contractVersionId eq
                    contractVersionId
        }

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        holidays.map {
                (holidayId, rateType) ->

            val id =
                UUID.randomUUID()

            ContractHolidaysTable.insert {
                it[ContractHolidaysTable.id] =
                    id

                it[
                    ContractHolidaysTable.companyId
                ] = companyId

                it[
                    ContractHolidaysTable
                        .contractVersionId
                ] = contractVersionId

                it[
                    ContractHolidaysTable.holidayId
                ] = holidayId

                it[
                    ContractHolidaysTable.rateType
                ] = rateType.name

                it[
                    ContractHolidaysTable.createdAt
                ] = now

                it[
                    ContractHolidaysTable.updatedAt
                ] = now
            }

            ContractHoliday(
                id = id,
                companyId = companyId,
                contractVersionId =
                    contractVersionId,
                holidayId = holidayId,
                rateType = rateType,
                createdAt = now.toInstant(),
                updatedAt = now.toInstant(),
            )
        }
    }

    suspend fun activateVersionReplacingCurrent(
        contractId: UUID,
        versionId: UUID,
        companyId: UUID,
    ): ContractVersion? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val version =
            ContractVersionsTable
                .selectAll()
                .where {
                    (
                            ContractVersionsTable.id eq
                                    versionId
                            ) and
                            (
                                    ContractVersionsTable.contractId eq
                                            contractId
                                    ) and
                            (
                                    ContractVersionsTable.companyId eq
                                            companyId
                                    ) and
                            (
                                    ContractVersionsTable.status eq
                                            ContractVersionStatus.DRAFT.name
                                    )
                }
                .singleOrNull()
                ?: return@dbQuery null

        /*
         * First supersede the current version.
         *
         * Both operations happen inside the same
         * database transaction.
         */
        ContractVersionsTable.update(
            where = {
                (
                        ContractVersionsTable.contractId eq
                                contractId
                        ) and
                        (
                                ContractVersionsTable.companyId eq
                                        companyId
                                ) and
                        (
                                ContractVersionsTable.status eq
                                        ContractVersionStatus.ACTIVE.name
                                )
            },
        ) {
            it[ContractVersionsTable.status] =
                ContractVersionStatus
                    .SUPERSEDED
                    .name

            it[ContractVersionsTable.updatedAt] =
                now
        }

        ContractVersionsTable.update(
            where = {
                ContractVersionsTable.id eq
                        versionId
            },
        ) {
            it[ContractVersionsTable.status] =
                ContractVersionStatus
                    .ACTIVE
                    .name

            it[ContractVersionsTable.updatedAt] =
                now
        }

        ContractVersionsTable
            .selectAll()
            .where {
                ContractVersionsTable.id eq
                        versionId
            }
            .singleOrNull()
            ?.toContractVersion()
    }

    suspend fun findHolidaysByVersion(
        contractVersionId: UUID,
        companyId: UUID,
    ): List<ContractHoliday> = dbQuery {

        ContractHolidaysTable
            .selectAll()
            .where {
                (
                        ContractHolidaysTable
                            .contractVersionId eq
                                contractVersionId
                        ) and
                        (
                                ContractHolidaysTable.companyId eq
                                        companyId
                                )
            }
            .map {
                it.toContractHoliday()
            }
    }

    suspend fun findDraftVersion(
        contractId: UUID,
        companyId: UUID,
    ): ContractVersion? = dbQuery {
        ContractVersionsTable
            .selectAll()
            .where {
                (
                        ContractVersionsTable.contractId eq
                                contractId
                        ) and
                        (
                                ContractVersionsTable.companyId eq
                                        companyId
                                ) and
                        (
                                ContractVersionsTable.status eq
                                        ContractVersionStatus.DRAFT.name
                                )
            }
            .singleOrNull()
            ?.toContractVersion()
    }

    suspend fun findHolidayDetailsByVersion(
        contractVersionId: UUID,
        companyId: UUID,
    ): List<ContractHolidayDetail> = dbQuery {

        (
                ContractHolidaysTable innerJoin
                        HolidaysTable
                )
            .selectAll()
            .where {
                (
                        ContractHolidaysTable
                            .contractVersionId eq
                                contractVersionId
                        ) and
                        (
                                ContractHolidaysTable.companyId eq
                                        companyId
                                )
            }
            .orderBy(
                HolidaysTable.date to
                        SortOrder.ASC,
            )
            .map { row ->

                val contractHoliday =
                    row.toContractHoliday()

                ContractHolidayDetail(
                    contractHoliday =
                        contractHoliday,

                    holidayName =
                        row[
                            HolidaysTable.name
                        ],

                    holidayDate =
                        row[
                            HolidaysTable.date
                        ],
                )
            }
    }

    private fun ResultRow.toContract():
            Contract =
        Contract(
            id =
                this[ContractsTable.id],

            companyId =
                this[ContractsTable.companyId],

            clientId =
                this[ContractsTable.clientId],

            contractNumber =
                this[
                    ContractsTable.contractNumber
                ],

            name =
                this[ContractsTable.name],

            createdAt =
                this[
                    ContractsTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    ContractsTable.updatedAt
                ].toInstant(),
        )

    private fun ResultRow.toContractVersion():
            ContractVersion =
        ContractVersion(
            id =
                this[
                    ContractVersionsTable.id
                ],

            companyId =
                this[
                    ContractVersionsTable.companyId
                ],

            contractId =
                this[
                    ContractVersionsTable.contractId
                ],

            version =
                this[
                    ContractVersionsTable.version
                ],

            status =
                ContractVersionStatus.valueOf(
                    this[
                        ContractVersionsTable.status
                    ],
                ),

            invoiceGenerationFrequency =
                InvoiceGenerationFrequency.valueOf(
                    this[
                        ContractVersionsTable
                            .invoiceGenerationFrequency
                    ],
                ),

            invoiceGenerationMode =
                InvoiceGenerationMode.valueOf(
                    this[
                        ContractVersionsTable
                            .invoiceGenerationMode
                    ],
                ),

            allowEarlyCheckIn =
                this[
                    ContractVersionsTable
                        .allowEarlyCheckIn
                ],

            overtimeMultiplier =
                this[
                    ContractVersionsTable
                        .overtimeMultiplier
                ],

            doubleTimeMultiplier =
                this[
                    ContractVersionsTable
                        .doubleTimeMultiplier
                ],

            effectiveDate =
                this[
                    ContractVersionsTable
                        .effectiveDate
                ],

            createdAt =
                this[
                    ContractVersionsTable
                        .createdAt
                ].toInstant(),

            updatedAt =
                this[
                    ContractVersionsTable
                        .updatedAt
                ].toInstant(),
        )

    private fun ResultRow.toContractHoliday():
            ContractHoliday =
        ContractHoliday(
            id =
                this[
                    ContractHolidaysTable.id
                ],

            companyId =
                this[
                    ContractHolidaysTable.companyId
                ],

            contractVersionId =
                this[
                    ContractHolidaysTable
                        .contractVersionId
                ],

            holidayId =
                this[
                    ContractHolidaysTable.holidayId
                ],

            rateType =
                ContractHolidayRateType.valueOf(
                    this[
                        ContractHolidaysTable.rateType
                    ],
                ),

            createdAt =
                this[
                    ContractHolidaysTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    ContractHolidaysTable.updatedAt
                ].toInstant(),
        )
}