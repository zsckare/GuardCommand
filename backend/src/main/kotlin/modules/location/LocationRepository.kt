package com.modules.location

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class LocationRepository {

    suspend fun create(
        companyId: UUID,
        clientId: UUID,
        branchId: UUID,
        name: String,

        addressLine1: String?,
        addressLine2: String?,
        city: String?,
        state: String?,
        postalCode: String?,
        country: String?,
        timezone: String?,

        payRate: BigDecimal?,
        billRate: BigDecimal?,

        purchaseOrderNumber: String?,
        salesTaxRate: BigDecimal,

        supervisorEmployeeId: UUID?,

        geofenceActive: Boolean,
        geofenceRadius: BigDecimal?,
    ): Location = dbQuery {
        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        LocationsTable.insert {
            it[LocationsTable.id] =
                id

            it[LocationsTable.companyId] =
                companyId

            it[LocationsTable.clientId] =
                clientId

            it[LocationsTable.branchId] =
                branchId

            it[LocationsTable.name] =
                name

            it[LocationsTable.addressLine1] =
                addressLine1

            it[LocationsTable.addressLine2] =
                addressLine2

            it[LocationsTable.city] =
                city

            it[LocationsTable.state] =
                state

            it[LocationsTable.postalCode] =
                postalCode

            it[LocationsTable.country] =
                country

            it[LocationsTable.timezone] =
                timezone

            it[LocationsTable.status] =
                LocationStatus.ACTIVE.name

            it[LocationsTable.payRate] =
                payRate

            it[LocationsTable.billRate] =
                billRate

            it[LocationsTable.purchaseOrderNumber] =
                purchaseOrderNumber

            it[LocationsTable.salesTaxRate] =
                salesTaxRate

            it[
                LocationsTable
                    .supervisorEmployeeId
            ] =
                supervisorEmployeeId

            it[
                LocationsTable
                    .geofenceActive
            ] =
                geofenceActive

            it[
                LocationsTable
                    .geofenceRadius
            ] =
                geofenceRadius

            it[LocationsTable.createdAt] =
                now

            it[LocationsTable.updatedAt] =
                now
        }

        Location(
            id =
                id,

            companyId =
                companyId,

            clientId =
                clientId,

            branchId =
                branchId,

            name =
                name,

            addressLine1 =
                addressLine1,

            addressLine2 =
                addressLine2,

            city =
                city,

            state =
                state,

            postalCode =
                postalCode,

            country =
                country,

            timezone =
                timezone,

            status =
                LocationStatus.ACTIVE,

            payRate =
                payRate,

            billRate =
                billRate,

            purchaseOrderNumber =
                purchaseOrderNumber,

            salesTaxRate =
                salesTaxRate,

            supervisorEmployeeId =
                supervisorEmployeeId,

            geofenceActive =
                geofenceActive,

            geofenceRadius =
                geofenceRadius,

            createdAt =
                now.toInstant(),

            updatedAt =
                now.toInstant(),
        )
    }

    suspend fun findByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): Location? = dbQuery {
        LocationsTable
            .selectAll()
            .where {
                (
                        LocationsTable.id eq id
                        ) and
                        (
                                LocationsTable.companyId eq
                                        companyId
                                )
            }
            .singleOrNull()
            ?.toLocation()
    }

    suspend fun findAllByClient(
        companyId: UUID,
        clientId: UUID,
    ): List<Location> = dbQuery {
        LocationsTable
            .selectAll()
            .where {
                (
                        LocationsTable.companyId eq
                                companyId
                        ) and
                        (
                                LocationsTable.clientId eq
                                        clientId
                                )
            }
            .orderBy(
                LocationsTable.name to
                        SortOrder.ASC,
            )
            .map {
                it.toLocation()
            }
    }

    suspend fun findAllByBranch(
        companyId: UUID,
        branchId: UUID,
    ): List<Location> =
        dbQuery {
            LocationsTable
                .selectAll()
                .where {
                    (
                            LocationsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    LocationsTable.branchId eq
                                            branchId
                                    )
                }
                .orderBy(
                    LocationsTable.name to
                            SortOrder.ASC,
                )
                .map {
                    it.toLocation()
                }
        }

    suspend fun findAllByClientAndBranches(
        companyId: UUID,
        clientId: UUID,
        branchIds: List<UUID>,
    ): List<Location> = dbQuery {
        if (branchIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        LocationsTable
            .selectAll()
            .where {
                (
                        LocationsTable.companyId eq
                                companyId
                        ) and
                        (
                                LocationsTable.clientId eq
                                        clientId
                                ) and
                        (
                                LocationsTable.branchId inList
                                        branchIds
                                )
            }
            .orderBy(
                LocationsTable.name to
                        SortOrder.ASC,
            )
            .map {
                it.toLocation()
            }
    }

    suspend fun update(
        id: UUID,
        companyId: UUID,

        branchId: UUID?,

        name: String?,

        addressLine1: String?,
        addressLine2: String?,
        city: String?,
        state: String?,
        postalCode: String?,
        country: String?,
        timezone: String?,

        status: LocationStatus?,

        payRate: BigDecimal?,
        billRate: BigDecimal?,

        purchaseOrderNumber: String?,
        salesTaxRate: BigDecimal?,

        supervisorEmployeeId: UUID?,

        geofenceActive: Boolean?,
        geofenceRadius: BigDecimal?,
    ): Location? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updatedRows =
            LocationsTable.update(
                where = {
                    (
                            LocationsTable.id eq
                                    id
                            ) and
                            (
                                    LocationsTable.companyId eq
                                            companyId
                                    )
                },
            ) {

                branchId?.let { value ->
                    it[
                        LocationsTable.branchId
                    ] =
                        value
                }

                name?.let { value ->
                    it[
                        LocationsTable.name
                    ] =
                        value
                }

                addressLine1?.let { value ->
                    it[
                        LocationsTable
                            .addressLine1
                    ] =
                        value
                }

                addressLine2?.let { value ->
                    it[
                        LocationsTable
                            .addressLine2
                    ] =
                        value
                }

                city?.let { value ->
                    it[
                        LocationsTable.city
                    ] =
                        value
                }

                state?.let { value ->
                    it[
                        LocationsTable.state
                    ] =
                        value
                }

                postalCode?.let { value ->
                    it[
                        LocationsTable
                            .postalCode
                    ] =
                        value
                }

                country?.let { value ->
                    it[
                        LocationsTable.country
                    ] =
                        value
                }

                timezone?.let { value ->
                    it[
                        LocationsTable.timezone
                    ] =
                        value
                }

                status?.let { value ->
                    it[
                        LocationsTable.status
                    ] =
                        value.name
                }

                payRate?.let { value ->
                    it[
                        LocationsTable.payRate
                    ] =
                        value
                }

                billRate?.let { value ->
                    it[
                        LocationsTable.billRate
                    ] =
                        value
                }

                purchaseOrderNumber?.let { value ->
                    it[
                        LocationsTable.purchaseOrderNumber
                    ] =
                        if (value.isBlank()) null else value
                }

                salesTaxRate?.let { value ->
                    it[
                        LocationsTable.salesTaxRate
                    ] =
                        value
                }

                supervisorEmployeeId
                    ?.let { value ->
                        it[
                            LocationsTable
                                .supervisorEmployeeId
                        ] =
                            value
                    }

                /*
                 * Geofence is updated as one unit.
                 *
                 * This is important because when
                 * geofence is disabled we need to
                 * explicitly write:
                 *
                 * geofence_active = false
                 * geofence_radius = NULL
                 */
                if (
                    geofenceActive != null
                ) {
                    it[
                        LocationsTable
                            .geofenceActive
                    ] =
                        geofenceActive

                    it[
                        LocationsTable
                            .geofenceRadius
                    ] =
                        geofenceRadius
                }

                it[
                    LocationsTable.updatedAt
                ] =
                    now
            }

        if (updatedRows == 0) {
            null
        } else {
            LocationsTable
                .selectAll()
                .where {
                    (
                            LocationsTable.id eq
                                    id
                            ) and
                            (
                                    LocationsTable.companyId eq
                                            companyId
                                    )
                }
                .singleOrNull()
                ?.toLocation()
        }
    }

    private fun ResultRow.toLocation():
            Location =
        Location(
            id =
                this[
                    LocationsTable.id
                ],

            companyId =
                this[
                    LocationsTable.companyId
                ],

            clientId =
                this[
                    LocationsTable.clientId
                ],

            branchId =
                this[
                    LocationsTable.branchId
                ],

            name =
                this[
                    LocationsTable.name
                ],

            addressLine1 =
                this[
                    LocationsTable
                        .addressLine1
                ],

            addressLine2 =
                this[
                    LocationsTable
                        .addressLine2
                ],

            city =
                this[
                    LocationsTable.city
                ],

            state =
                this[
                    LocationsTable.state
                ],

            postalCode =
                this[
                    LocationsTable
                        .postalCode
                ],

            country =
                this[
                    LocationsTable.country
                ],

            timezone =
                this[
                    LocationsTable.timezone
                ],

            status =
                LocationStatus.valueOf(
                    this[
                        LocationsTable.status
                    ],
                ),

            payRate =
                this[
                    LocationsTable.payRate
                ],

            billRate =
                this[
                    LocationsTable.billRate
                ],

            purchaseOrderNumber =
                this[
                    LocationsTable.purchaseOrderNumber
                ],

            salesTaxRate =
                this[
                    LocationsTable.salesTaxRate
                ],

            supervisorEmployeeId =
                this[
                    LocationsTable
                        .supervisorEmployeeId
                ],

            geofenceActive =
                this[
                    LocationsTable
                        .geofenceActive
                ],

            geofenceRadius =
                this[
                    LocationsTable
                        .geofenceRadius
                ],

            createdAt =
                this[
                    LocationsTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    LocationsTable.updatedAt
                ].toInstant(),
        )
}