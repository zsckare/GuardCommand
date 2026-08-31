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
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.lessEq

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
     * Finds the latest COVERED Coverage Case for each supplied Shift.
     *
     * Live Operations uses this information to determine whether the Employee
     * currently assigned to a Shift was assigned through the Coverage workflow.
     *
     * A Shift may have more than one historical Coverage Case over time, so this
     * method returns only the most recently covered Case for each Shift.
     *
     * The caller must still verify that replacementEmployeeId matches the
     * Employee currently assigned to the Shift. This prevents an old Coverage
     * Case from affecting the Clock In grace period of a later assignment.
     */
    fun findLatestCoveredCasesByShiftIdsInTransaction(
        companyId: UUID,
        shiftIds: List<UUID>,
    ): Map<UUID, CoverageCase> {

        if (shiftIds.isEmpty()) {
            return emptyMap()
        }

        return ShiftCoverageCasesTable
            .selectAll()
            .where {
                (ShiftCoverageCasesTable.companyId eq companyId) and
                        (ShiftCoverageCasesTable.shiftId inList shiftIds) and
                        (
                                ShiftCoverageCasesTable.status eq
                                        CoverageStatus.COVERED.name
                                )
            }
            .orderBy(
                ShiftCoverageCasesTable.coveredAt,
                SortOrder.DESC,
            )
            .map {
                it.toCoverageCase()
            }
            /**
             * Results are ordered newest first.
             *
             * associateBy keeps the last value for duplicate keys, so using it
             * directly would accidentally preserve the oldest Coverage Case.
             *
             * Building the Map explicitly allows the first/newest Case for each
             * Shift to win.
             */
            .fold(
                mutableMapOf<UUID, CoverageCase>(),
            ) { result, coverageCase ->

                result.putIfAbsent(
                    coverageCase.shiftId,
                    coverageCase,
                )

                result
            }
    }
    /**
     * Finds the latest COVERED Coverage Case for each supplied Shift.
     *
     * This is primarily used by read-only operational projections such as
     * Live Operations to determine when the Employee currently assigned to a
     * Shift was assigned through the Coverage workflow.
     */
    suspend fun findLatestCoveredCasesByShiftIds(
        companyId: UUID,
        shiftIds: List<UUID>,
    ): Map<UUID, CoverageCase> {

        if (shiftIds.isEmpty()) {
            return emptyMap()
        }

        return dbQuery {
            findLatestCoveredCasesByShiftIdsInTransaction(
                companyId = companyId,
                shiftIds = shiftIds,
            )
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
     * Returns paginated Coverage History within the authenticated Branch Scope.
     *
     * By default, callers should request COVERED and CANCELLED cases because
     * OPEN Coverage belongs to the active Dispatch / Coverage Board.
     *
     * All Company and Branch restrictions are applied directly in SQL before
     * pagination occurs.
     */
    suspend fun findHistory(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        from: Instant? = null,
        to: Instant? = null,
        status: CoverageStatus? = null,
        branchId: UUID? = null,
        clientId: UUID? = null,
        locationId: UUID? = null,
        page: Int,
        pageSize: Int,
    ): CoverageHistoryPage =
        dbQuery {

            if (accessibleBranchIds.isEmpty()) {
                return@dbQuery CoverageHistoryPage(
                    items = emptyList(),
                    page = page,
                    pageSize = pageSize,
                    totalItems = 0L,
                )
            }

            /**
             * Apply an explicitly requested Branch on top of the authenticated
             * Employee's Branch Scope.
             *
             * Supplying a Branch outside that scope therefore produces no data
             * instead of bypassing authorization.
             */
            val branchIds =
                if (branchId == null) {
                    accessibleBranchIds
                } else {
                    accessibleBranchIds.filter {
                        it == branchId
                    }
                }

            if (branchIds.isEmpty()) {
                return@dbQuery CoverageHistoryPage(
                    items = emptyList(),
                    page = page,
                    pageSize = pageSize,
                    totalItems = 0L,
                )
            }

            findHistoryInTransaction(
                companyId = companyId,
                branchIds = branchIds,
                from = from,
                to = to,
                status = status,
                clientId = clientId,
                locationId = locationId,
                page = page,
                pageSize = pageSize,
            )
        }
    /**
     * Transaction-scoped Coverage History query.
     *
     * Coverage and Shift hierarchy data are paginated first. Employee details
     * are then loaded in one additional query for only the Employees referenced
     * by the current page.
     *
     * This avoids joining EmployeesTable multiple times for the original,
     * replacement and audit Employees.
     */
    fun findHistoryInTransaction(
        companyId: UUID,
        branchIds: List<UUID>,
        from: Instant?,
        to: Instant?,
        status: CoverageStatus?,
        clientId: UUID?,
        locationId: UUID?,
        page: Int,
        pageSize: Int,
    ): CoverageHistoryPage {

        if (branchIds.isEmpty()) {
            return CoverageHistoryPage(
                items = emptyList(),
                page = page,
                pageSize = pageSize,
                totalItems = 0L,
            )
        }

        val historyStatuses =
            if (status == null) {
                listOf(
                    CoverageStatus.COVERED.name,
                    CoverageStatus.CANCELLED.name,
                )
            } else {
                listOf(
                    status.name,
                )
            }

        var condition =
            (ShiftCoverageCasesTable.companyId eq companyId) and
                    (
                            ShiftCoverageCasesTable.branchId inList
                                    branchIds
                            ) and
                    (
                            ShiftCoverageCasesTable.status inList
                                    historyStatuses
                            )

        if (from != null) {
            condition =
                condition and
                        (
                                ShiftCoverageCasesTable.openedAt greaterEq
                                        OffsetDateTime.ofInstant(
                                            from,
                                            ZoneOffset.UTC,
                                        )
                                )
        }

        if (to != null) {
            condition =
                condition and
                        (
                                ShiftCoverageCasesTable.openedAt lessEq
                                        OffsetDateTime.ofInstant(
                                            to,
                                            ZoneOffset.UTC,
                                        )
                                )
        }

        if (clientId != null) {
            condition =
                condition and
                        (
                                ShiftsTable.clientId eq
                                        clientId
                                )
        }

        if (locationId != null) {
            condition =
                condition and
                        (
                                ShiftsTable.locationId eq
                                        locationId
                                )
        }

        val query =
            ShiftCoverageCasesTable
                .join(
                    otherTable = ShiftsTable,
                    joinType = JoinType.INNER,
                    onColumn =
                        ShiftCoverageCasesTable.shiftId,
                    otherColumn =
                        ShiftsTable.id,
                )
                .join(
                    otherTable = BranchesTable,
                    joinType = JoinType.INNER,
                    onColumn =
                        ShiftsTable.branchId,
                    otherColumn =
                        BranchesTable.id,
                )
                .join(
                    otherTable = ClientsTable,
                    joinType = JoinType.INNER,
                    onColumn =
                        ShiftsTable.clientId,
                    otherColumn =
                        ClientsTable.id,
                )
                .join(
                    otherTable = LocationsTable,
                    joinType = JoinType.INNER,
                    onColumn =
                        ShiftsTable.locationId,
                    otherColumn =
                        LocationsTable.id,
                )
                .join(
                    otherTable = SitesTable,
                    joinType = JoinType.LEFT,
                    onColumn =
                        ShiftsTable.siteId,
                    otherColumn =
                        SitesTable.id,
                )

        /**
         * Count is calculated before LIMIT/OFFSET so the API can expose the
         * complete number of matching Coverage Cases.
         */
        val totalItems =
            query
                .selectAll()
                .where {
                    condition
                }
                .count()

        val offset =
            (page - 1L) *
                    pageSize.toLong()

        val rows =
            query
                .selectAll()
                .where {
                    condition
                }
                .orderBy(
                    ShiftCoverageCasesTable.openedAt,
                    SortOrder.DESC,
                )
                .limit(
                    pageSize,
                )
                .offset(
                    offset,
                )
                .toList()

        if (rows.isEmpty()) {
            return CoverageHistoryPage(
                items = emptyList(),
                page = page,
                pageSize = pageSize,
                totalItems = totalItems,
            )
        }

        /**
         * Collect every Employee referenced by the current History page.
         *
         * One Employee may appear in several roles, so distinct() prevents
         * unnecessary duplicate IDs in the Employee query.
         */
        val employeeIds =
            rows
                .flatMap { row ->
                    listOfNotNull(
                        row[
                            ShiftCoverageCasesTable
                                .originalEmployeeId
                        ],

                        row[
                            ShiftCoverageCasesTable
                                .replacementEmployeeId
                        ],

                        row[
                            ShiftCoverageCasesTable
                                .openedByEmployeeId
                        ],

                        row[
                            ShiftCoverageCasesTable
                                .coveredByEmployeeId
                        ],

                        row[
                            ShiftCoverageCasesTable
                                .cancelledByEmployeeId
                        ],
                    )
                }
                .distinct()

        val employees =
            if (employeeIds.isEmpty()) {
                emptyMap()
            } else {
                EmployeesTable
                    .selectAll()
                    .where {
                        (EmployeesTable.companyId eq companyId) and
                                (
                                        EmployeesTable.id inList
                                                employeeIds
                                        )
                    }
                    .associate { row ->
                        row[EmployeesTable.id] to
                                CoverageHistoryEmployeeProjection(
                                    employeeNumber =
                                        row[
                                            EmployeesTable
                                                .employeeNumber
                                        ],

                                    firstName =
                                        row[
                                            EmployeesTable
                                                .firstName
                                        ],

                                    lastName =
                                        row[
                                            EmployeesTable
                                                .lastName
                                        ],
                                )
                    }
            }

        val items =
            rows.map { row ->

                val originalEmployeeId =
                    row[
                        ShiftCoverageCasesTable
                            .originalEmployeeId
                    ]

                val replacementEmployeeId =
                    row[
                        ShiftCoverageCasesTable
                            .replacementEmployeeId
                    ]

                val openedByEmployeeId =
                    row[
                        ShiftCoverageCasesTable
                            .openedByEmployeeId
                    ]

                val coveredByEmployeeId =
                    row[
                        ShiftCoverageCasesTable
                            .coveredByEmployeeId
                    ]

                val cancelledByEmployeeId =
                    row[
                        ShiftCoverageCasesTable
                            .cancelledByEmployeeId
                    ]

                val originalEmployee =
                    originalEmployeeId
                        ?.let(
                            employees::get,
                        )

                val replacementEmployee =
                    replacementEmployeeId
                        ?.let(
                            employees::get,
                        )

                val openedByEmployee =
                    employees[
                        openedByEmployeeId
                    ]

                val coveredByEmployee =
                    coveredByEmployeeId
                        ?.let(
                            employees::get,
                        )

                val cancelledByEmployee =
                    cancelledByEmployeeId
                        ?.let(
                            employees::get,
                        )

                CoverageHistoryItem(
                    id =
                        row[
                            ShiftCoverageCasesTable.id
                        ],

                    shiftId =
                        row[
                            ShiftCoverageCasesTable
                                .shiftId
                        ],

                    reason =
                        CoverageReason.valueOf(
                            row[
                                ShiftCoverageCasesTable
                                    .reason
                            ],
                        ),

                    status =
                        CoverageStatus.valueOf(
                            row[
                                ShiftCoverageCasesTable
                                    .status
                            ],
                        ),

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
                        originalEmployeeId,

                    originalEmployeeNumber =
                        originalEmployee
                            ?.employeeNumber,

                    originalEmployeeFirstName =
                        originalEmployee
                            ?.firstName,

                    originalEmployeeLastName =
                        originalEmployee
                            ?.lastName,

                    replacementEmployeeId =
                        replacementEmployeeId,

                    replacementEmployeeNumber =
                        replacementEmployee
                            ?.employeeNumber,

                    replacementEmployeeFirstName =
                        replacementEmployee
                            ?.firstName,

                    replacementEmployeeLastName =
                        replacementEmployee
                            ?.lastName,

                    openedAt =
                        row[
                            ShiftCoverageCasesTable
                                .openedAt
                        ].toInstant(),

                    openedByEmployeeId =
                        openedByEmployeeId,

                    openedByEmployeeNumber =
                        openedByEmployee
                            ?.employeeNumber,

                    openedByEmployeeFirstName =
                        openedByEmployee
                            ?.firstName,

                    openedByEmployeeLastName =
                        openedByEmployee
                            ?.lastName,

                    coveredAt =
                        row[
                            ShiftCoverageCasesTable
                                .coveredAt
                        ]?.toInstant(),

                    coveredByEmployeeId =
                        coveredByEmployeeId,

                    coveredByEmployeeNumber =
                        coveredByEmployee
                            ?.employeeNumber,

                    coveredByEmployeeFirstName =
                        coveredByEmployee
                            ?.firstName,

                    coveredByEmployeeLastName =
                        coveredByEmployee
                            ?.lastName,

                    cancelledAt =
                        row[
                            ShiftCoverageCasesTable
                                .cancelledAt
                        ]?.toInstant(),

                    cancelledByEmployeeId =
                        cancelledByEmployeeId,

                    cancelledByEmployeeNumber =
                        cancelledByEmployee
                            ?.employeeNumber,

                    cancelledByEmployeeFirstName =
                        cancelledByEmployee
                            ?.firstName,

                    cancelledByEmployeeLastName =
                        cancelledByEmployee
                            ?.lastName,

                    notes =
                        row[
                            ShiftCoverageCasesTable.notes
                        ],
                )
            }

        return CoverageHistoryPage(
            items = items,
            page = page,
            pageSize = pageSize,
            totalItems = totalItems,
        )
    }
    /**
     * Maps an Exposed ResultRow into the Coverage domain model.
     *
     * This mapper belongs exclusively to the repository layer.
     */

    /**
     * Minimal Employee projection used while building Coverage History.
     *
     * The same Employee table is referenced by several Coverage audit roles,
     * so History loads Employees once and resolves each role from this map.
     */
    private data class CoverageHistoryEmployeeProjection(
        val employeeNumber: String,
        val firstName: String,
        val lastName: String,
    )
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