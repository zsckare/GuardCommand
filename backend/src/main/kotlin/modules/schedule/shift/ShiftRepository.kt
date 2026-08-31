package com.modules.schedule.shift

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ShiftRepository {

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): Shift? =
        dbQuery {
            findByIdInTransaction(
                companyId = companyId,
                id = id,
            )
        }

    fun findByIdInTransaction(
        companyId: UUID,
        id: UUID,
    ): Shift? =
        ShiftsTable
            .selectAll()
            .where {
                (
                        ShiftsTable.companyId eq
                                companyId
                        ) and
                        (
                                ShiftsTable.id eq
                                        id
                                )
            }
            .singleOrNull()
            ?.toShift()

    suspend fun findByRange(
        companyId: UUID,
        branchIds: List<UUID>,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<Shift> =
        dbQuery {

            if (branchIds.isEmpty()) {
                return@dbQuery emptyList()
            }

            ShiftsTable
                .selectAll()
                .where {
                    (
                            ShiftsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    ShiftsTable.branchId inList
                                            branchIds
                                    ) and
                            (
                                    ShiftsTable.startLocalDateTime less
                                            to
                                    ) and
                            (
                                    ShiftsTable.endLocalDateTime greater
                                            from
                                    )
                }
                .map {
                    it.toShift()
                }
        }

    /*
 * ------------------------------------------------
 * Employee Schedule Conflict
 * ------------------------------------------------
 *
 * Finds an ACTIVE Shift assigned to the same
 * Employee whose time range overlaps the
 * requested range.
 *
 * Overlap rule:
 *
 * existing.start < requested.end
 * existing.end   > requested.start
 *
 * Adjacent Shifts are therefore allowed:
 *
 * 08:00 - 16:00
 * 16:00 - 22:00
 *
 * excludeShiftId is used during Update so the
 * Shift being edited does not conflict with
 * itself.
 */

    /**
     * Returns only published, active Shifts assigned to one Employee.
     *
     * This query is used by the mobile self-service API. Keeping the employee
     * predicate in the repository means the service never loads the branch-wide
     * schedule and then filters it in memory.
     */
    suspend fun findPublishedByEmployeeRange(
        companyId: UUID,
        employeeId: UUID,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<Shift> =
        dbQuery {
            ShiftsTable
                .selectAll()
                .where {
                    (ShiftsTable.companyId eq companyId) and
                            (ShiftsTable.employeeId eq employeeId) and
                            (ShiftsTable.publicationStatus eq
                                    ShiftPublicationStatus.PUBLISHED.name) and
                            (ShiftsTable.lifecycleStatus neq
                                    ShiftLifecycleStatus.CANCELLED.name) and
                            (ShiftsTable.startLocalDateTime less to) and
                            (ShiftsTable.endLocalDateTime greater from)
                }
                .map { it.toShift() }
        }

    /**
     * Finds one published/active Shift only when it belongs to the authenticated
     * Employee. This is intentionally stricter than the administrative findById.
     */
    suspend fun findPublishedByIdAndEmployee(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift? =
        dbQuery {
            ShiftsTable
                .selectAll()
                .where {
                    (ShiftsTable.companyId eq companyId) and
                            (ShiftsTable.employeeId eq employeeId) and
                            (ShiftsTable.id eq shiftId) and
                            (ShiftsTable.publicationStatus eq
                                    ShiftPublicationStatus.PUBLISHED.name) and
                            (ShiftsTable.lifecycleStatus neq
                                    ShiftLifecycleStatus.CANCELLED.name)
                }
                .singleOrNull()
                ?.toShift()
        }


    /**
     * Confirms the exact current revision of one published Shift.
     *
     * Confirmation does not increment Shift.version because the employee is
     * acknowledging the revision, not editing it.
     */
    suspend fun confirmPublishedEmployeeShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updatedRows =
                ShiftsTable
                    .update(
                        where = {
                            (ShiftsTable.companyId eq companyId) and
                                    (ShiftsTable.employeeId eq employeeId) and
                                    (ShiftsTable.id eq shiftId) and
                                    (ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus.PUBLISHED.name) and
                                    (ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus.ACTIVE.name)
                        }
                    ) {
                        it[ShiftsTable.employeeConfirmedAt] =
                            now

                        /*
                         * Copy the revision being confirmed. Any later admin
                         * edit increments Shift.version and invalidates this.
                         */
                        it[ShiftsTable.employeeConfirmedVersion] =
                            ShiftsTable.version

                        it[ShiftsTable.updatedAt] =
                            now
                    }

            if (updatedRows == 0) {
                return@dbQuery null
            }

            ShiftsTable
                .selectAll()
                .where {
                    (ShiftsTable.companyId eq companyId) and
                            (ShiftsTable.employeeId eq employeeId) and
                            (ShiftsTable.id eq shiftId)
                }
                .singleOrNull()
                ?.toShift()
        }

    /**
     * Records the employee's actual Clock In for one published/active Shift.
     *
     * The UPDATE itself contains the ownership and state predicates so two
     * simultaneous requests cannot clock the same Shift in twice.
     */
    suspend fun clockInPublishedEmployeeShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updatedRows =
                ShiftsTable
                    .update(
                        where = {
                            (ShiftsTable.companyId eq companyId) and
                                    (ShiftsTable.employeeId eq employeeId) and
                                    (ShiftsTable.id eq shiftId) and
                                    (ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus.PUBLISHED.name) and
                                    (ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus.ACTIVE.name) and
                                    ShiftsTable.employeeClockInUtc.isNull() and
                                    ShiftsTable.employeeClockOutUtc.isNull()
                        }
                    ) {
                        it[ShiftsTable.employeeClockInUtc] =
                            now

                        // Payroll begins from the same authoritative server
                        // timestamp as the employee Clock In.
                        it[ShiftsTable.payrollClockInUtc] =
                            now

                        // Scheduled ACTIVE -> employee is now working.
                        it[ShiftsTable.lifecycleStatus] =
                            ShiftLifecycleStatus.IN_PROGRESS.name

                        it[ShiftsTable.updatedByEmployeeId] =
                            employeeId

                        /*
                         * Attendance changes are part of Shift state, so the
                         * optimistic-concurrency version must advance too.
                         */
                        it[ShiftsTable.version] =
                            ShiftsTable.version + 1L

                        it[ShiftsTable.updatedAt] =
                            now
                    }

            if (updatedRows == 0) {
                return@dbQuery null
            }

            ShiftsTable
                .selectAll()
                .where {
                    (ShiftsTable.companyId eq companyId) and
                            (ShiftsTable.employeeId eq employeeId) and
                            (ShiftsTable.id eq shiftId)
                }
                .singleOrNull()
                ?.toShift()
        }

    /**
     * Records the employee's actual Clock Out.
     *
     * Clock Out is accepted only when a Clock In exists and no Clock Out has
     * been recorded yet.
     */
    suspend fun clockOutPublishedEmployeeShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            val updatedRows =
                ShiftsTable
                    .update(
                        where = {
                            (ShiftsTable.companyId eq companyId) and
                                    (ShiftsTable.employeeId eq employeeId) and
                                    (ShiftsTable.id eq shiftId) and
                                    (ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus.PUBLISHED.name) and
                                    (ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus.IN_PROGRESS.name) and
                                    ShiftsTable.employeeClockInUtc.isNotNull() and
                                    ShiftsTable.employeeClockOutUtc.isNull()
                        }
                    ) {
                        it[ShiftsTable.employeeClockOutUtc] =
                            now

                        // Keep payroll Clock Out aligned with the employee's
                        // actual server-recorded Clock Out.
                        it[ShiftsTable.payrollClockOutUtc] =
                            now

                        // The attendance lifecycle is now complete.
                        it[ShiftsTable.lifecycleStatus] =
                            ShiftLifecycleStatus.COMPLETED.name

                        it[ShiftsTable.updatedByEmployeeId] =
                            employeeId

                        it[ShiftsTable.version] =
                            ShiftsTable.version + 1L

                        it[ShiftsTable.updatedAt] =
                            now
                    }

            if (updatedRows == 0) {
                return@dbQuery null
            }

            ShiftsTable
                .selectAll()
                .where {
                    (ShiftsTable.companyId eq companyId) and
                            (ShiftsTable.employeeId eq employeeId) and
                            (ShiftsTable.id eq shiftId)
                }
                .singleOrNull()
                ?.toShift()
        }

    suspend fun findEmployeeOverlap(
        companyId: UUID,
        employeeId: UUID,
        startLocalDateTime: LocalDateTime,
        endLocalDateTime: LocalDateTime,
        excludeShiftId: UUID? = null,
    ): Shift? =
        dbQuery {
            findEmployeeOverlapInTransaction(
                companyId = companyId,
                employeeId = employeeId,
                startLocalDateTime = startLocalDateTime,
                endLocalDateTime = endLocalDateTime,
                excludeShiftId = excludeShiftId,
            )
        }

    fun findEmployeeOverlapInTransaction(
        companyId: UUID,
        employeeId: UUID,

        startLocalDateTime:
        LocalDateTime,

        endLocalDateTime:
        LocalDateTime,

        excludeShiftId:
        UUID? = null,
    ): Shift? {

        var condition =
            (
                    ShiftsTable.companyId eq
                            companyId
                    ) and
                    (
                            ShiftsTable.employeeId eq
                                    employeeId
                            ) and
                    (
                            ShiftsTable.lifecycleStatus eq
                                    ShiftLifecycleStatus
                                        .ACTIVE
                                        .name
                            ) and
                    (
                            ShiftsTable.startLocalDateTime less
                                    endLocalDateTime
                            ) and
                    (
                            ShiftsTable.endLocalDateTime greater
                                    startLocalDateTime
                            )

        if (
            excludeShiftId != null
        ) {
            condition =
                condition and
                        (
                                ShiftsTable.id neq
                                        excludeShiftId
                                )
        }

        return ShiftsTable
            .selectAll()
            .where {
                condition
            }
            .limit(
                1,
            )
            .singleOrNull()
            ?.toShift()
    }


    /**
     * Finds one ACTIVE overlapping Shift for each Employee in the supplied list.
     *
     * This is used by Coverage candidate discovery so the UI can show schedule
     * conflicts without executing one database query per Employee. The overlap
     * rule intentionally matches findEmployeeOverlapInTransaction(): adjacent
     * Shifts are allowed, while actual time intersections are conflicts.
     *
     * The returned map contains only Employees that currently have a conflict.
     */
    fun findEmployeeOverlapsInTransaction(
        companyId: UUID,
        employeeIds: List<UUID>,
        startLocalDateTime: LocalDateTime,
        endLocalDateTime: LocalDateTime,
        excludeShiftId: UUID? = null,
    ): Map<UUID, Shift> {
        if (employeeIds.isEmpty()) {
            return emptyMap()
        }

        var condition =
            (ShiftsTable.companyId eq companyId) and
                    (ShiftsTable.employeeId inList employeeIds) and
                    (ShiftsTable.lifecycleStatus eq
                            ShiftLifecycleStatus.ACTIVE.name) and
                    (ShiftsTable.startLocalDateTime less endLocalDateTime) and
                    (ShiftsTable.endLocalDateTime greater startLocalDateTime)

        if (excludeShiftId != null) {
            condition =
                condition and
                        (ShiftsTable.id neq excludeShiftId)
        }

        return ShiftsTable
            .selectAll()
            .where {
                condition
            }
            .mapNotNull { row ->
                val employeeId =
                    row[ShiftsTable.employeeId]
                        ?: return@mapNotNull null

                employeeId to row.toShift()
            }
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second },
            )
            .mapValues { (_, shifts) ->
                shifts.first()
            }
    }

    suspend fun findEmployeeOverlapExcludingSeries(
        companyId: UUID,
        employeeId: UUID,
        startLocalDateTime: LocalDateTime,
        endLocalDateTime: LocalDateTime,
        excludeShiftSeriesId: UUID,
    ): Shift? =
        dbQuery {
            findEmployeeOverlapExcludingSeriesInTransaction(
                companyId = companyId,
                employeeId = employeeId,
                startLocalDateTime = startLocalDateTime,
                endLocalDateTime = endLocalDateTime,
                excludeShiftSeriesId = excludeShiftSeriesId,
            )
        }

    fun findEmployeeOverlapExcludingSeriesInTransaction(
        companyId: UUID,
        employeeId: UUID,
        startLocalDateTime: LocalDateTime,
        endLocalDateTime: LocalDateTime,
        excludeShiftSeriesId: UUID,
    ): Shift? =
        ShiftsTable
            .selectAll()
            .where {
                (
                        ShiftsTable.companyId eq
                                companyId
                        ) and
                        (
                                ShiftsTable.employeeId eq
                                        employeeId
                                ) and
                        (
                                ShiftsTable.lifecycleStatus eq
                                        ShiftLifecycleStatus
                                            .ACTIVE
                                            .name
                                ) and
                        (
                                ShiftsTable.startLocalDateTime less
                                        endLocalDateTime
                                ) and
                        (
                                ShiftsTable.endLocalDateTime greater
                                        startLocalDateTime
                                ) and
                        (
                                ShiftsTable.shiftSeriesId
                                    .isNull() or
                                        (
                                                ShiftsTable.shiftSeriesId neq
                                                        excludeShiftSeriesId
                                                )
                                )
            }
            .limit(
                1,
            )
            .singleOrNull()
            ?.toShift()

    suspend fun findActiveBySeriesFrom(
        companyId: UUID,
        shiftSeriesId: UUID,
        from: LocalDateTime,
    ): List<Shift> =
        dbQuery {
            findActiveBySeriesFromInTransaction(
                companyId = companyId,
                shiftSeriesId = shiftSeriesId,
                from = from,
            )
        }

    fun findActiveBySeriesFromInTransaction(
        companyId: UUID,
        shiftSeriesId: UUID,
        from: LocalDateTime,
    ): List<Shift> =
        ShiftsTable
            .selectAll()
            .where {
                (
                        ShiftsTable.companyId eq
                                companyId
                        ) and
                        (
                                ShiftsTable.shiftSeriesId eq
                                        shiftSeriesId
                                ) and
                        (
                                ShiftsTable.lifecycleStatus eq
                                        ShiftLifecycleStatus
                                            .ACTIVE
                                            .name
                                ) and
                        (
                                ShiftsTable.startLocalDateTime greaterEq
                                        from
                                )
            }
            .map {
                it.toShift()
            }

    /**
     * Assigns or reassigns an Employee to an ACTIVE Shift.
     *
     * This operation is intentionally narrower than the general Shift update.
     * Dispatch / Coverage only owns the Employee assignment and must not
     * accidentally modify schedule times, location, breaks, billing settings,
     * or other Shift configuration.
     *
     * Optimistic concurrency protects the Shift from being changed by another
     * scheduler between the Coverage read and this assignment.
     */
    fun assignEmployeeInTransaction(
        companyId: UUID,
        shiftId: UUID,
        expectedVersion: Long,
        employeeId: UUID,
        updatedByEmployeeId: UUID,
    ): Shift? {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            )

        val updatedRows =
            ShiftsTable
                .update(
                    where = {
                        (ShiftsTable.companyId eq companyId) and
                                (ShiftsTable.id eq shiftId) and
                                (ShiftsTable.version eq expectedVersion) and
                                (
                                        ShiftsTable.lifecycleStatus eq
                                                ShiftLifecycleStatus.ACTIVE.name
                                        )
                    },
                ) {
                    /*
                     * Coverage owns only the Employee assignment.
                     */
                    it[ShiftsTable.employeeId] =
                        employeeId

                    /*
                     * The Employee is being assigned to the current Shift
                     * revision, so any previous Employee confirmation is no
                     * longer valid.
                     */
                    it[ShiftsTable.employeeConfirmedAt] =
                        null

                    it[ShiftsTable.employeeConfirmedVersion] =
                        null

                    it[ShiftsTable.updatedByEmployeeId] =
                        updatedByEmployeeId

                    /*
                     * Employee assignment changes Shift state and therefore
                     * advances optimistic concurrency.
                     */
                    it[ShiftsTable.version] =
                        ShiftsTable.version + 1L

                    it[ShiftsTable.updatedAt] =
                        now
                }

        if (updatedRows == 0) {
            return null
        }

        return findByIdInTransaction(
            companyId = companyId,
            id = shiftId,
        )
    }


    fun createInTransaction(
        companyId: UUID,
        branchId: UUID,
        clientId: UUID,
        locationId: UUID,
        siteId: UUID?,
        employeeId: UUID?,

        shiftSeriesId:
        UUID? = null,

        startLocalDateTime:
        LocalDateTime,

        endLocalDateTime:
        LocalDateTime,

        publicationStatus:
        ShiftPublicationStatus,

        lifecycleStatus:
        ShiftLifecycleStatus =
            ShiftLifecycleStatus.ACTIVE,

        billableOt: Boolean,
        billableOnly: Boolean,

        notes: String?,

        createdByEmployeeId: UUID,
    ): Shift {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        ShiftsTable
            .insert {
                it[ShiftsTable.id] =
                    id

                it[ShiftsTable.companyId] =
                    companyId

                it[ShiftsTable.branchId] =
                    branchId

                it[ShiftsTable.clientId] =
                    clientId

                it[ShiftsTable.locationId] =
                    locationId

                it[ShiftsTable.siteId] =
                    siteId

                it[ShiftsTable.employeeId] =
                    employeeId

                it[ShiftsTable.shiftSeriesId] =
                    shiftSeriesId

                it[
                    ShiftsTable
                        .startLocalDateTime
                ] =
                    startLocalDateTime

                it[
                    ShiftsTable
                        .endLocalDateTime
                ] =
                    endLocalDateTime

                /*
                 * Timekeeping / Payroll / Billing
                 * clocks start empty.
                 */
                it[
                    ShiftsTable
                        .employeeClockInUtc
                ] =
                    null

                it[
                    ShiftsTable
                        .employeeClockOutUtc
                ] =
                    null

                it[
                    ShiftsTable
                        .payrollClockInUtc
                ] =
                    null

                it[
                    ShiftsTable
                        .payrollClockOutUtc
                ] =
                    null

                it[
                    ShiftsTable
                        .billingClockInUtc
                ] =
                    null

                it[
                    ShiftsTable
                        .billingClockOutUtc
                ] =
                    null

                it[
                    ShiftsTable.billableOt
                ] =
                    billableOt

                it[
                    ShiftsTable.billableOnly
                ] =
                    billableOnly

                it[
                    ShiftsTable
                        .publicationStatus
                ] =
                    publicationStatus.name

                it[
                    ShiftsTable
                        .lifecycleStatus
                ] =
                    lifecycleStatus.name

                it[ShiftsTable.notes] =
                    notes

                it[ShiftsTable.version] =
                    0L

                it[
                    ShiftsTable
                        .createdByEmployeeId
                ] =
                    createdByEmployeeId

                it[
                    ShiftsTable
                        .updatedByEmployeeId
                ] =
                    createdByEmployeeId

                /*
                 * A Shift created inside an
                 * already-published week starts
                 * as PUBLISHED immediately.
                 */
                if (
                    publicationStatus ==
                    ShiftPublicationStatus.PUBLISHED
                ) {
                    it[
                        ShiftsTable
                            .publishedByEmployeeId
                    ] =
                        createdByEmployeeId

                    it[
                        ShiftsTable.publishedAt
                    ] =
                        now
                } else {
                    it[
                        ShiftsTable
                            .publishedByEmployeeId
                    ] =
                        null

                    it[
                        ShiftsTable.publishedAt
                    ] =
                        null
                }

                it[
                    ShiftsTable.employeeConfirmedAt
                ] =
                    null

                it[
                    ShiftsTable.employeeConfirmedVersion
                ] =
                    null

                it[
                    ShiftsTable.cancelledAt
                ] =
                    null

                it[ShiftsTable.createdAt] =
                    now

                it[ShiftsTable.updatedAt] =
                    now
            }

        return findByIdInTransaction(
            companyId = companyId,
            id = id,
        )
            ?: error(
                "Failed to create Shift."
            )
    }

    fun updateInTransaction(
        companyId: UUID,
        id: UUID,
        expectedVersion: Long,

        branchId: UUID,
        clientId: UUID,
        locationId: UUID,
        siteId: UUID?,
        employeeId: UUID?,

        startLocalDateTime:
        LocalDateTime,

        endLocalDateTime:
        LocalDateTime,

        publicationStatus:
        ShiftPublicationStatus,

        /*
         * true ONLY when this operation is
         * actually transitioning:
         *
         * DRAFT -> PUBLISHED
         *
         * Editing an already-published Shift
         * must pass false.
         */
        publishNow: Boolean,

        billableOt: Boolean,
        billableOnly: Boolean,

        notes: String?,

        updatedByEmployeeId: UUID,
    ): Shift? {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        val updatedRows =
            ShiftsTable
                .update(
                    where = {
                        (
                                ShiftsTable.companyId eq
                                        companyId
                                ) and
                                (
                                        ShiftsTable.id eq
                                                id
                                        ) and
                                (
                                        ShiftsTable.version eq
                                                expectedVersion
                                        ) and
                                (
                                        ShiftsTable.lifecycleStatus eq
                                                ShiftLifecycleStatus
                                                    .ACTIVE
                                                    .name
                                        )
                    }
                ) {
                    it[ShiftsTable.branchId] =
                        branchId

                    it[ShiftsTable.clientId] =
                        clientId

                    it[ShiftsTable.locationId] =
                        locationId

                    it[ShiftsTable.siteId] =
                        siteId

                    it[ShiftsTable.employeeId] =
                        employeeId

                    it[
                        ShiftsTable
                            .startLocalDateTime
                    ] =
                        startLocalDateTime

                    it[
                        ShiftsTable
                            .endLocalDateTime
                    ] =
                        endLocalDateTime

                    it[
                        ShiftsTable
                            .publicationStatus
                    ] =
                        publicationStatus.name

                    /*
                     * Publication metadata changes
                     * ONLY during the actual
                     * DRAFT -> PUBLISHED transition.
                     *
                     * This preserves the original
                     * publishedAt value when an
                     * already-published Shift is
                     * later edited or moved.
                     */
                    if (publishNow) {
                        it[
                            ShiftsTable
                                .publishedByEmployeeId
                        ] =
                            updatedByEmployeeId

                        it[
                            ShiftsTable
                                .publishedAt
                        ] =
                            now
                    }

                    it[
                        ShiftsTable.billableOt
                    ] =
                        billableOt

                    it[
                        ShiftsTable.billableOnly
                    ] =
                        billableOnly

                    it[ShiftsTable.notes] =
                        notes

                    it[
                        ShiftsTable
                            .updatedByEmployeeId
                    ] =
                        updatedByEmployeeId

                    /*
                     * Optimistic concurrency.
                     */
                    it[ShiftsTable.version] =
                        ShiftsTable.version +
                                1L

                    it[ShiftsTable.updatedAt] =
                        now
                }

        /*
         * Zero rows means one of:
         *
         * - Shift does not exist.
         * - Company mismatch.
         * - Shift was cancelled.
         * - expectedVersion is stale.
         *
         * ShiftService will distinguish the
         * appropriate application-level error.
         */
        if (updatedRows == 0) {
            return null
        }

        return findByIdInTransaction(
            companyId = companyId,
            id = id,
        )
    }

    fun cancelInTransaction(
        companyId: UUID,
        id: UUID,
        expectedVersion: Long,
        updatedByEmployeeId: UUID,
    ): Shift? {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        val updatedRows =
            ShiftsTable
                .update(
                    where = {
                        (
                                ShiftsTable.companyId eq
                                        companyId
                                ) and
                                (
                                        ShiftsTable.id eq
                                                id
                                        ) and
                                (
                                        ShiftsTable.version eq
                                                expectedVersion
                                        ) and
                                /*
                                 * Administrative cancellation is always
                                 * allowed for any Shift that has not already
                                 * been cancelled.
                                 *
                                 * Existing employee/payroll/break clocks are
                                 * preserved as historical data.
                                 */
                                (
                                        ShiftsTable.lifecycleStatus neq
                                                ShiftLifecycleStatus
                                                    .CANCELLED
                                                    .name
                                        )
                    }
                ) {
                    it[
                        ShiftsTable
                            .lifecycleStatus
                    ] =
                        ShiftLifecycleStatus
                            .CANCELLED
                            .name

                    it[
                        ShiftsTable.cancelledAt
                    ] =
                        now

                    it[
                        ShiftsTable
                            .updatedByEmployeeId
                    ] =
                        updatedByEmployeeId

                    it[ShiftsTable.version] =
                        ShiftsTable.version +
                                1L

                    it[ShiftsTable.updatedAt] =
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

    fun publishDraftsInWeekInTransaction(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDateTime,
        weekEnd: LocalDateTime,
        publishedByEmployeeId: UUID,
    ): Int {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        return ShiftsTable
            .update(
                where = {
                    (
                            ShiftsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    ShiftsTable.branchId eq
                                            branchId
                                    ) and
                            (
                                    ShiftsTable.startLocalDateTime greaterEq
                                            weekStart
                                    ) and
                            (
                                    ShiftsTable.startLocalDateTime less
                                            weekEnd
                                    ) and
                            (
                                    ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus
                                                .DRAFT
                                                .name
                                    ) and
                            (
                                    ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus
                                                .ACTIVE
                                                .name
                                    )
                }
            ) {
                it[
                    ShiftsTable.publicationStatus
                ] =
                    ShiftPublicationStatus
                        .PUBLISHED
                        .name

                it[
                    ShiftsTable
                        .publishedByEmployeeId
                ] =
                    publishedByEmployeeId

                it[
                    ShiftsTable.publishedAt
                ] =
                    now

                /*
                 * Publishing changes the Shift,
                 * therefore optimistic concurrency
                 * must also see a new version.
                 */
                it[
                    ShiftsTable.version
                ] =
                    ShiftsTable.version + 1L

                it[
                    ShiftsTable
                        .updatedByEmployeeId
                ] =
                    publishedByEmployeeId

                it[
                    ShiftsTable.updatedAt
                ] =
                    now
            }
    }

    fun unpublishPublishedInWeekInTransaction(
        companyId: UUID,
        branchId: UUID,
        weekStart: LocalDateTime,
        weekEnd: LocalDateTime,
        updatedByEmployeeId: UUID,
    ): Int {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        return ShiftsTable
            .update(
                where = {
                    (
                            ShiftsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    ShiftsTable.branchId eq
                                            branchId
                                    ) and
                            (
                                    ShiftsTable.startLocalDateTime greaterEq
                                            weekStart
                                    ) and
                            (
                                    ShiftsTable.startLocalDateTime less
                                            weekEnd
                                    ) and
                            (
                                    ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus
                                                .PUBLISHED
                                                .name
                                    ) and
                            (
                                    ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus
                                                .ACTIVE
                                                .name
                                    )
                }
            ) {
                it[
                    ShiftsTable.publicationStatus
                ] =
                    ShiftPublicationStatus
                        .DRAFT
                        .name

                /*
                 * Once the Shift returns to DRAFT,
                 * publication metadata is cleared.
                 */

                it[
                    ShiftsTable
                        .publishedByEmployeeId
                ] =
                    null

                it[
                    ShiftsTable.publishedAt
                ] =
                    null

                /*
                 * Unpublishing changes the Shift,
                 * therefore optimistic concurrency
                 * must see a new version.
                 */

                it[
                    ShiftsTable.version
                ] =
                    ShiftsTable.version +
                            1L

                it[
                    ShiftsTable
                        .updatedByEmployeeId
                ] =
                    updatedByEmployeeId

                it[
                    ShiftsTable.updatedAt
                ] =
                    now
            }
    }

    private fun ResultRow.toShift():
            Shift =
        Shift(
            id =
                this[
                    ShiftsTable.id
                ],

            companyId =
                this[
                    ShiftsTable.companyId
                ],

            branchId =
                this[
                    ShiftsTable.branchId
                ],

            clientId =
                this[
                    ShiftsTable.clientId
                ],

            locationId =
                this[
                    ShiftsTable.locationId
                ],

            siteId =
                this[
                    ShiftsTable.siteId
                ],

            employeeId =
                this[
                    ShiftsTable.employeeId
                ],

            shiftSeriesId =
                this[
                    ShiftsTable.shiftSeriesId
                ],

            startLocalDateTime =
                this[
                    ShiftsTable
                        .startLocalDateTime
                ],

            endLocalDateTime =
                this[
                    ShiftsTable
                        .endLocalDateTime
                ],

            employeeClockInUtc =
                this[
                    ShiftsTable
                        .employeeClockInUtc
                ]
                    ?.toInstant(),

            employeeClockOutUtc =
                this[
                    ShiftsTable
                        .employeeClockOutUtc
                ]
                    ?.toInstant(),

            payrollClockInUtc =
                this[
                    ShiftsTable
                        .payrollClockInUtc
                ]
                    ?.toInstant(),

            payrollClockOutUtc =
                this[
                    ShiftsTable
                        .payrollClockOutUtc
                ]
                    ?.toInstant(),

            billingClockInUtc =
                this[
                    ShiftsTable
                        .billingClockInUtc
                ]
                    ?.toInstant(),

            billingClockOutUtc =
                this[
                    ShiftsTable
                        .billingClockOutUtc
                ]
                    ?.toInstant(),

            billableOt =
                this[
                    ShiftsTable.billableOt
                ],

            billableOnly =
                this[
                    ShiftsTable.billableOnly
                ],

            publicationStatus =
                ShiftPublicationStatus
                    .valueOf(
                        this[
                            ShiftsTable
                                .publicationStatus
                        ]
                    ),

            lifecycleStatus =
                ShiftLifecycleStatus
                    .valueOf(
                        this[
                            ShiftsTable
                                .lifecycleStatus
                        ]
                    ),

            notes =
                this[
                    ShiftsTable.notes
                ],

            version =
                this[
                    ShiftsTable.version
                ],

            createdByEmployeeId =
                this[
                    ShiftsTable
                        .createdByEmployeeId
                ],

            updatedByEmployeeId =
                this[
                    ShiftsTable
                        .updatedByEmployeeId
                ],

            publishedByEmployeeId =
                this[
                    ShiftsTable
                        .publishedByEmployeeId
                ],

            publishedAt =
                this[
                    ShiftsTable.publishedAt
                ]
                    ?.toInstant(),

            employeeConfirmedAt =
                this[
                    ShiftsTable.employeeConfirmedAt
                ]
                    ?.toInstant(),

            employeeConfirmedVersion =
                this[
                    ShiftsTable.employeeConfirmedVersion
                ],

            cancelledAt =
                this[
                    ShiftsTable.cancelledAt
                ]
                    ?.toInstant(),

            createdAt =
                this[
                    ShiftsTable.createdAt
                ]
                    .toInstant(),

            updatedAt =
                this[
                    ShiftsTable.updatedAt
                ]
                    .toInstant(),
        )
}