package com.modules.operations.coverage

import com.database.dbQuery
import com.modules.branch.BranchesTable
import com.modules.client.ClientsTable
import com.modules.employee.EmployeesTable
import com.modules.location.LocationsTable
import com.modules.schedule.shift.ShiftsTable
import com.modules.site.SitesTable
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.core.isNull
import java.time.Instant
import java.time.ZoneId
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Repository responsible for persisting and querying Coverage Cases.
 *
 * Coverage Cases represent the operational workflow around Shifts that
 * require assignment or replacement.
 *
 * The Shift remains the source of truth for the Employee currently assigned
 * to the Shift.
 */
class CoverageRepository {

    /**
     * Finds a Coverage Case by ID within a Company.
     */
    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): CoverageCase? =
        dbQuery {
            findByIdInTransaction(
                companyId = companyId,
                id = id,
            )
        }

    /**
     * Finds the currently OPEN Coverage Case for a Shift.
     *
     * The database also enforces that only one OPEN Coverage Case can exist
     * for the same Company + Shift.
     */
    suspend fun findOpenByShift(
        companyId: UUID,
        shiftId: UUID,
    ): CoverageCase? =
        dbQuery {
            findOpenByShiftInTransaction(
                companyId = companyId,
                shiftId = shiftId,
            )
        }

    /**
     * Returns all OPEN Coverage Cases for a Company.
     *
     * This method is kept for internal use. User-facing operational queries
     * should normally use findOpenByCompanyAndBranches() so Branch Scope is
     * applied directly in SQL.
     */
    suspend fun findOpenByCompany(
        companyId: UUID,
    ): List<CoverageCase> =
        dbQuery {
            findOpenByCompanyInTransaction(
                companyId = companyId,
            )
        }

    /**
     * Returns all OPEN Coverage Cases within the supplied Branch Scope.
     *
     * Branch filtering happens directly in SQL so Coverage Cases outside the
     * authenticated Employee's scope are never loaded into memory.
     */
    suspend fun findOpenByCompanyAndBranches(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CoverageCase> {

        if (branchIds.isEmpty()) {
            return emptyList()
        }

        return dbQuery {
            findOpenByCompanyAndBranchesInTransaction(
                companyId = companyId,
                branchIds = branchIds,
            )
        }
    }
    /**
     * Returns the complete Dispatch / Coverage Board.
     *
     * The board combines:
     *
     * 1. Persisted OPEN Coverage Cases.
     * 2. Published ACTIVE Shifts without an assigned Employee.
     *
     * If an unassigned Shift already has a persisted OPEN Coverage Case,
     * only the persisted Coverage Case is returned.
     */
    suspend fun findOpenBoardByCompanyAndBranches(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CoverageBoardItem> {

        if (branchIds.isEmpty()) {
            return emptyList()
        }

        return dbQuery {
            val persistedCoverage =
                findOpenBoardByCompanyAndBranchesInTransaction(
                    companyId = companyId,
                    branchIds = branchIds,
                )

            val persistedShiftIds =
                persistedCoverage
                    .map {
                        it.shiftId
                    }
                    .toSet()

            val implicitUnassigned =
                findImplicitUnassignedBoardByCompanyAndBranchesInTransaction(
                    companyId = companyId,
                    branchIds = branchIds,
                )
                    .filterNot {
                        it.shiftId in
                                persistedShiftIds
                    }

            (
                    persistedCoverage +
                            implicitUnassigned
                    )
                .sortedBy {
                    it.shiftStartLocalDateTime
                }
        }
    }

    /**
     * Transaction-scoped Dispatch / Coverage board query.
     *
     * Site and original Employee use LEFT JOIN because both relationships can
     * legitimately be NULL on a Shift.
     */
    fun findOpenBoardByCompanyAndBranchesInTransaction(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CoverageBoardItem> {

        if (branchIds.isEmpty()) {
            return emptyList()
        }

        val query =
            ShiftCoverageCasesTable
                .join(
                    otherTable = ShiftsTable,
                    joinType = JoinType.INNER,
                    onColumn = ShiftCoverageCasesTable.shiftId,
                    otherColumn = ShiftsTable.id,
                )
                .join(
                    otherTable = BranchesTable,
                    joinType = JoinType.INNER,
                    onColumn = ShiftsTable.branchId,
                    otherColumn = BranchesTable.id,
                )
                .join(
                    otherTable = ClientsTable,
                    joinType = JoinType.INNER,
                    onColumn = ShiftsTable.clientId,
                    otherColumn = ClientsTable.id,
                )
                .join(
                    otherTable = LocationsTable,
                    joinType = JoinType.INNER,
                    onColumn = ShiftsTable.locationId,
                    otherColumn = LocationsTable.id,
                )
                .join(
                    otherTable = SitesTable,
                    joinType = JoinType.LEFT,
                    onColumn = ShiftsTable.siteId,
                    otherColumn = SitesTable.id,
                )
                .join(
                    otherTable = EmployeesTable,
                    joinType = JoinType.LEFT,
                    onColumn = ShiftCoverageCasesTable.originalEmployeeId,
                    otherColumn = EmployeesTable.id,
                )

        return query
            .selectAll()
            .where {
                (ShiftCoverageCasesTable.companyId eq companyId) and
                        (
                                ShiftCoverageCasesTable.status eq
                                        CoverageStatus.OPEN.name
                                ) and
                        (
                                ShiftCoverageCasesTable.branchId inList
                                        branchIds
                                )
            }
            .orderBy(
                ShiftsTable.startLocalDateTime,
                SortOrder.ASC,
            )
            .map { row ->
                val coverageCase =
                    row.toCoverageCase()

                CoverageBoardItem(
                    coverageCaseId =
                        coverageCase.id,

                    shiftId =
                        coverageCase.shiftId,

                    reason =
                        coverageCase.reason,

                    status =
                        coverageCase.status,

                    shiftStartLocalDateTime =
                        row[
                            ShiftsTable
                                .startLocalDateTime
                        ],

                    shiftEndLocalDateTime =
                        row[
                            ShiftsTable
                                .endLocalDateTime
                        ],

                    branchId =
                        row[
                            BranchesTable.id
                        ],

                    branchCode =
                        row[
                            BranchesTable.code
                        ],

                    branchName =
                        row[
                            BranchesTable.name
                        ],

                    clientId =
                        row[
                            ClientsTable.id
                        ],

                    clientName =
                        row[
                            ClientsTable.name
                        ],

                    locationId =
                        row[
                            LocationsTable.id
                        ],

                    locationName =
                        row[
                            LocationsTable.name
                        ],

                    locationTimezone =
                        row[
                            LocationsTable.timezone
                        ],

                    siteId =
                        row.getOrNull(
                            SitesTable.id,
                        ),

                    siteName =
                        row.getOrNull(
                            SitesTable.name,
                        ),

                    originalEmployeeId =
                        row[
                            ShiftCoverageCasesTable
                                .originalEmployeeId
                        ],

                    originalEmployeeNumber =
                        row.getOrNull(
                            EmployeesTable
                                .employeeNumber,
                        ),

                    originalEmployeeFirstName =
                        row.getOrNull(
                            EmployeesTable
                                .firstName,
                        ),

                    originalEmployeeLastName =
                        row.getOrNull(
                            EmployeesTable
                                .lastName,
                        ),

                    openedAt =
                        coverageCase
                            .openedAt
                            .toString(),

                    notes =
                        coverageCase.notes,
                )
            }
    }

    /**
     * Transaction-scoped lookup by Coverage Case ID.
     */
    fun findByIdInTransaction(
        companyId: UUID,
        id: UUID,
    ): CoverageCase? =
        ShiftCoverageCasesTable
            .selectAll()
            .where {
                (ShiftCoverageCasesTable.companyId eq companyId) and
                        (ShiftCoverageCasesTable.id eq id)
            }
            .limit(1)
            .singleOrNull()
            ?.toCoverageCase()

    /**
     * Transaction-scoped lookup for an OPEN Coverage Case by Shift.
     */
    fun findOpenByShiftInTransaction(
        companyId: UUID,
        shiftId: UUID,
    ): CoverageCase? =
        ShiftCoverageCasesTable
            .selectAll()
            .where {
                (ShiftCoverageCasesTable.companyId eq companyId) and
                        (ShiftCoverageCasesTable.shiftId eq shiftId) and
                        (
                                ShiftCoverageCasesTable.status eq
                                        CoverageStatus.OPEN.name
                                )
            }
            .limit(1)
            .singleOrNull()
            ?.toCoverageCase()

    /**
     * Transaction-scoped lookup for every OPEN Coverage Case in a Company.
     */
    fun findOpenByCompanyInTransaction(
        companyId: UUID,
    ): List<CoverageCase> =
        ShiftCoverageCasesTable
            .selectAll()
            .where {
                (ShiftCoverageCasesTable.companyId eq companyId) and
                        (
                                ShiftCoverageCasesTable.status eq
                                        CoverageStatus.OPEN.name
                                )
            }
            .orderBy(
                ShiftCoverageCasesTable.openedAt,
                SortOrder.ASC,
            )
            .map {
                it.toCoverageCase()
            }

    /**
     * Transaction-scoped lookup for OPEN Coverage Cases restricted to the
     * supplied Branches.
     */
    fun findOpenByCompanyAndBranchesInTransaction(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CoverageCase> {

        if (branchIds.isEmpty()) {
            return emptyList()
        }

        return ShiftCoverageCasesTable
            .selectAll()
            .where {
                (ShiftCoverageCasesTable.companyId eq companyId) and
                        (
                                ShiftCoverageCasesTable.status eq
                                        CoverageStatus.OPEN.name
                                ) and
                        (
                                ShiftCoverageCasesTable.branchId inList
                                        branchIds
                                )
            }
            .orderBy(
                ShiftCoverageCasesTable.openedAt,
                SortOrder.ASC,
            )
            .map {
                it.toCoverageCase()
            }
    }

    /**
     * Creates an OPEN Coverage Case inside an existing transaction.
     *
     * The repository owns generation of the Coverage Case ID.
     */
    fun createInTransaction(
        companyId: UUID,
        branchId: UUID,
        shiftId: UUID,
        reason: CoverageReason,
        originalEmployeeId: UUID?,
        openedByEmployeeId: UUID,
        notes: String?,
    ): CoverageCase {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        ShiftCoverageCasesTable
            .insert {
                it[ShiftCoverageCasesTable.id] =
                    id

                it[ShiftCoverageCasesTable.companyId] =
                    companyId

                it[ShiftCoverageCasesTable.branchId] =
                    branchId

                it[ShiftCoverageCasesTable.shiftId] =
                    shiftId

                it[ShiftCoverageCasesTable.reason] =
                    reason.name

                it[ShiftCoverageCasesTable.status] =
                    CoverageStatus.OPEN.name

                it[
                    ShiftCoverageCasesTable
                        .originalEmployeeId
                ] =
                    originalEmployeeId

                it[
                    ShiftCoverageCasesTable
                        .replacementEmployeeId
                ] =
                    null

                it[ShiftCoverageCasesTable.openedAt] =
                    now

                it[
                    ShiftCoverageCasesTable
                        .openedByEmployeeId
                ] =
                    openedByEmployeeId

                it[ShiftCoverageCasesTable.coveredAt] =
                    null

                it[
                    ShiftCoverageCasesTable
                        .coveredByEmployeeId
                ] =
                    null

                it[ShiftCoverageCasesTable.cancelledAt] =
                    null

                it[
                    ShiftCoverageCasesTable
                        .cancelledByEmployeeId
                ] =
                    null

                it[ShiftCoverageCasesTable.notes] =
                    notes

                it[ShiftCoverageCasesTable.createdAt] =
                    now

                it[ShiftCoverageCasesTable.updatedAt] =
                    now
            }

        return findByIdInTransaction(
            companyId = companyId,
            id = id,
        )
            ?: error(
                "Failed to create Coverage Case.",
            )
    }

    /**
     * Marks an OPEN Coverage Case as COVERED.
     *
     * The actual Shift assignment is performed separately by ShiftRepository
     * inside the same database transaction.
     */
    fun markCoveredInTransaction(
        companyId: UUID,
        id: UUID,
        replacementEmployeeId: UUID,
        coveredByEmployeeId: UUID,
    ): CoverageCase? {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updatedRows =
            ShiftCoverageCasesTable
                .update(
                    where = {
                        (
                                ShiftCoverageCasesTable.companyId eq
                                        companyId
                                ) and
                                (
                                        ShiftCoverageCasesTable.id eq
                                                id
                                        ) and
                                (
                                        ShiftCoverageCasesTable.status eq
                                                CoverageStatus.OPEN.name
                                        )
                    },
                ) {
                    it[ShiftCoverageCasesTable.status] =
                        CoverageStatus.COVERED.name

                    it[
                        ShiftCoverageCasesTable
                            .replacementEmployeeId
                    ] =
                        replacementEmployeeId

                    it[ShiftCoverageCasesTable.coveredAt] =
                        now

                    it[
                        ShiftCoverageCasesTable
                            .coveredByEmployeeId
                    ] =
                        coveredByEmployeeId

                    it[ShiftCoverageCasesTable.updatedAt] =
                        now
                }

        if (updatedRows == 0) {
            return null
        }

        return findByIdInTransaction(
            companyId = companyId,
            id = id,
        )
    }

    /**
     * Cancels an OPEN Coverage Case.
     *
     * Cancelling the Coverage workflow does not modify the Shift's current
     * Employee assignment.
     */
    fun cancelInTransaction(
        companyId: UUID,
        id: UUID,
        cancelledByEmployeeId: UUID,
    ): CoverageCase? {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updatedRows =
            ShiftCoverageCasesTable
                .update(
                    where = {
                        (
                                ShiftCoverageCasesTable.companyId eq
                                        companyId
                                ) and
                                (
                                        ShiftCoverageCasesTable.id eq
                                                id
                                        ) and
                                (
                                        ShiftCoverageCasesTable.status eq
                                                CoverageStatus.OPEN.name
                                        )
                    },
                ) {
                    it[ShiftCoverageCasesTable.status] =
                        CoverageStatus.CANCELLED.name

                    it[
                        ShiftCoverageCasesTable
                            .cancelledAt
                    ] =
                        now

                    it[
                        ShiftCoverageCasesTable
                            .cancelledByEmployeeId
                    ] =
                        cancelledByEmployeeId

                    it[ShiftCoverageCasesTable.updatedAt] =
                        now
                }

        if (updatedRows == 0) {
            return null
        }

        return findByIdInTransaction(
            companyId = companyId,
            id = id,
        )
    }

    /**
     * Finds published ACTIVE Shifts that currently require Coverage because
     * they do not have an Employee assigned.
     *
     * These Shifts do not create a persisted Coverage Case simply by being
     * displayed on the Dispatch / Coverage Board.
     *
     * A Shift is considered operationally relevant while its scheduled
     * local end time has not passed in the Location's timezone.
     */
    fun findImplicitUnassignedBoardByCompanyAndBranchesInTransaction(
        companyId: UUID,
        branchIds: List<UUID>,
        now: Instant = Instant.now(),
    ): List<CoverageBoardItem> {

        if (branchIds.isEmpty()) {
            return emptyList()
        }

        val query =
            ShiftsTable
                .join(
                    otherTable = BranchesTable,
                    joinType = JoinType.INNER,
                    onColumn = ShiftsTable.branchId,
                    otherColumn = BranchesTable.id,
                )
                .join(
                    otherTable = ClientsTable,
                    joinType = JoinType.INNER,
                    onColumn = ShiftsTable.clientId,
                    otherColumn = ClientsTable.id,
                )
                .join(
                    otherTable = LocationsTable,
                    joinType = JoinType.INNER,
                    onColumn = ShiftsTable.locationId,
                    otherColumn = LocationsTable.id,
                )
                .join(
                    otherTable = SitesTable,
                    joinType = JoinType.LEFT,
                    onColumn = ShiftsTable.siteId,
                    otherColumn = SitesTable.id,
                )

        return query
            .selectAll()
            .where {
                (ShiftsTable.companyId eq companyId) and
                        (ShiftsTable.branchId inList branchIds) and
                        ShiftsTable.employeeId.isNull() and
                        (ShiftsTable.lifecycleStatus eq "ACTIVE") and
                        (ShiftsTable.publicationStatus eq "PUBLISHED")
            }
            .mapNotNull { row ->

                val locationTimezone =
                    row[LocationsTable.timezone]

                val zoneId =
                    try {
                        ZoneId.of(
                            locationTimezone,
                        )
                    } catch (_: Exception) {
                        /*
                         * A Shift without a valid Location timezone cannot be
                         * evaluated safely against its scheduled local time.
                         */
                        return@mapNotNull null
                    }

                val currentLocalDateTime =
                    now
                        .atZone(zoneId)
                        .toLocalDateTime()

                val shiftEndLocalDateTime =
                    row[
                        ShiftsTable
                            .endLocalDateTime
                    ]

                /*
                 * Historical Open Shifts should not remain indefinitely on
                 * the Dispatch / Coverage Board.
                 */
                if (
                    shiftEndLocalDateTime <
                    currentLocalDateTime
                ) {
                    return@mapNotNull null
                }

                CoverageBoardItem(
                    coverageCaseId = null,

                    shiftId =
                        row[
                            ShiftsTable.id
                        ],

                    reason =
                        CoverageReason.UNASSIGNED,

                    status =
                        CoverageStatus.OPEN,

                    shiftStartLocalDateTime =
                        row[
                            ShiftsTable
                                .startLocalDateTime
                        ],

                    shiftEndLocalDateTime =
                        shiftEndLocalDateTime,

                    branchId =
                        row[
                            BranchesTable.id
                        ],

                    branchCode =
                        row[
                            BranchesTable.code
                        ],

                    branchName =
                        row[
                            BranchesTable.name
                        ],

                    clientId =
                        row[
                            ClientsTable.id
                        ],

                    clientName =
                        row[
                            ClientsTable.name
                        ],

                    locationId =
                        row[
                            LocationsTable.id
                        ],

                    locationName =
                        row[
                            LocationsTable.name
                        ],

                    locationTimezone =
                        locationTimezone,

                    siteId =
                        row.getOrNull(
                            SitesTable.id,
                        ),

                    siteName =
                        row.getOrNull(
                            SitesTable.name,
                        ),

                    originalEmployeeId = null,
                    originalEmployeeNumber = null,
                    originalEmployeeFirstName = null,
                    originalEmployeeLastName = null,

                    openedAt = null,
                    notes =
                        row[
                            ShiftsTable.notes
                        ],
                )
            }
    }
    /**
     * Maps an Exposed ResultRow into the Coverage domain model.
     *
     * This mapper belongs exclusively to the repository layer.
     */
    private fun ResultRow.toCoverageCase():
            CoverageCase =
        CoverageCase(
            id =
                this[
                    ShiftCoverageCasesTable.id
                ],

            companyId =
                this[
                    ShiftCoverageCasesTable.companyId
                ],

            branchId =
                this[
                    ShiftCoverageCasesTable.branchId
                ],

            shiftId =
                this[
                    ShiftCoverageCasesTable.shiftId
                ],

            reason =
                CoverageReason.valueOf(
                    this[
                        ShiftCoverageCasesTable.reason
                    ],
                ),

            status =
                CoverageStatus.valueOf(
                    this[
                        ShiftCoverageCasesTable.status
                    ],
                ),

            originalEmployeeId =
                this[
                    ShiftCoverageCasesTable
                        .originalEmployeeId
                ],

            replacementEmployeeId =
                this[
                    ShiftCoverageCasesTable
                        .replacementEmployeeId
                ],

            openedAt =
                this[
                    ShiftCoverageCasesTable.openedAt
                ].toInstant(),

            openedByEmployeeId =
                this[
                    ShiftCoverageCasesTable
                        .openedByEmployeeId
                ],

            coveredAt =
                this[
                    ShiftCoverageCasesTable.coveredAt
                ]
                    ?.toInstant(),

            coveredByEmployeeId =
                this[
                    ShiftCoverageCasesTable
                        .coveredByEmployeeId
                ],

            cancelledAt =
                this[
                    ShiftCoverageCasesTable.cancelledAt
                ]
                    ?.toInstant(),

            cancelledByEmployeeId =
                this[
                    ShiftCoverageCasesTable
                        .cancelledByEmployeeId
                ],

            notes =
                this[
                    ShiftCoverageCasesTable.notes
                ],

            createdAt =
                this[
                    ShiftCoverageCasesTable.createdAt
                ].toInstant(),

            updatedAt =
                this[
                    ShiftCoverageCasesTable.updatedAt
                ].toInstant(),
        )
}