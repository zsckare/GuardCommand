package com.modules.site

import com.database.dbQuery
import com.modules.location.LocationsTable
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class SiteRepository {

    suspend fun create(
        companyId: UUID,
        locationId: UUID,
        name: String,

        payRate: BigDecimal?,
        billRate: BigDecimal?,

        geofenceActive: Boolean,
        geofenceRadius: BigDecimal?,
    ): Site = dbQuery {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        SitesTable.insert {
            it[SitesTable.id] =
                id

            it[SitesTable.companyId] =
                companyId

            it[SitesTable.locationId] =
                locationId

            it[SitesTable.name] =
                name

            it[SitesTable.status] =
                SiteStatus.ACTIVE.name

            it[SitesTable.payRate] =
                payRate

            it[SitesTable.billRate] =
                billRate

            it[SitesTable.geofenceActive] =
                geofenceActive

            it[SitesTable.geofenceRadius] =
                geofenceRadius

            it[SitesTable.createdAt] =
                now

            it[SitesTable.updatedAt] =
                now
        }

        Site(
            id = id,
            companyId = companyId,
            locationId = locationId,

            name = name,

            status =
                SiteStatus.ACTIVE,

            payRate = payRate,
            billRate = billRate,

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
    ): Site? = dbQuery {
        SitesTable
            .selectAll()
            .where {
                (SitesTable.id eq id) and
                        (
                                SitesTable.companyId eq
                                        companyId
                                )
            }
            .singleOrNull()
            ?.toSite()
    }

    suspend fun findAllByLocation(
        companyId: UUID,
        locationId: UUID,
    ): List<Site> = dbQuery {
        SitesTable
            .selectAll()
            .where {
                (
                        SitesTable.companyId eq
                                companyId
                        ) and
                        (
                                SitesTable.locationId eq
                                        locationId
                                )
            }
            .orderBy(
                SitesTable.name to
                        SortOrder.ASC,
            )
            .map {
                it.toSite()
            }
    }

    suspend fun findAllByBranch(
        companyId: UUID,
        branchId: UUID,
    ): List<Site> =
        dbQuery {

            SitesTable
                .join(
                    otherTable =
                        LocationsTable,

                    joinType =
                        JoinType.INNER,

                    onColumn =
                        SitesTable.locationId,

                    otherColumn =
                        LocationsTable.id,
                )
                .selectAll()
                .where {
                    (
                            SitesTable.companyId eq
                                    companyId
                            ) and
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
                    SitesTable.name to
                            SortOrder.ASC,
                )
                .map {
                    it.toSite()
                }
        }

    suspend fun update(
        id: UUID,
        companyId: UUID,

        name: String?,
        status: SiteStatus?,

        payRate: BigDecimal?,
        billRate: BigDecimal?,

        geofenceActive: Boolean?,
        geofenceRadius: BigDecimal?,
    ): Site? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updatedRows =
            SitesTable.update(
                where = {
                    (
                            SitesTable.id eq id
                            ) and
                            (
                                    SitesTable.companyId eq
                                            companyId
                                    )
                },
            ) {

                name?.let { value ->
                    it[SitesTable.name] =
                        value
                }

                status?.let { value ->
                    it[SitesTable.status] =
                        value.name
                }

                payRate?.let { value ->
                    it[SitesTable.payRate] =
                        value
                }

                billRate?.let { value ->
                    it[SitesTable.billRate] =
                        value
                }

                if (geofenceActive != null) {
                    it[SitesTable.geofenceActive] =
                        geofenceActive

                    it[SitesTable.geofenceRadius] =
                        geofenceRadius
                }

                it[SitesTable.updatedAt] =
                    now
            }

        if (updatedRows == 0) {
            null
        } else {
            SitesTable
                .selectAll()
                .where {
                    (
                            SitesTable.id eq id
                            ) and
                            (
                                    SitesTable.companyId eq
                                            companyId
                                    )
                }
                .singleOrNull()
                ?.toSite()
        }
    }

    private fun ResultRow.toSite():
            Site =
        Site(
            id =
                this[SitesTable.id],

            companyId =
                this[SitesTable.companyId],

            locationId =
                this[SitesTable.locationId],

            name =
                this[SitesTable.name],

            status =
                SiteStatus.valueOf(
                    this[SitesTable.status],
                ),

            payRate =
                this[SitesTable.payRate],

            billRate =
                this[SitesTable.billRate],

            geofenceActive =
                this[
                    SitesTable.geofenceActive
                ],

            geofenceRadius =
                this[
                    SitesTable.geofenceRadius
                ],

            createdAt =
                this[
                    SitesTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    SitesTable.updatedAt
                ].toInstant(),
        )
}