package com.modules.attendance

import com.database.dbQuery
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftsTable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Persists Shift attendance state and its audit events atomically.
 */
class AttendanceRepository {

    /**
     * Returns the immutable attendance audit trail for one Shift.
     *
     * recordedAt is the real order in which GuardCommand received the actions.
     * effectiveAt is used as a deterministic secondary sort for historical
     * Confirm Shift events that share the same recordedAt timestamp.
     */
    suspend fun findByShift(
        companyId: UUID,
        shiftId: UUID,
    ): List<AttendanceEvent> =
        dbQuery {
            AttendanceEventsTable
                .selectAll()
                .where {
                    (AttendanceEventsTable.companyId eq companyId) and
                            (AttendanceEventsTable.shiftId eq shiftId)
                }
                .orderBy(
                    AttendanceEventsTable.recordedAt to SortOrder.ASC,
                    AttendanceEventsTable.effectiveAt to SortOrder.ASC,
                )
                .map { row ->
                    row.toAttendanceEvent()
                }
        }

    /**
     * Records a normal Clock In using authoritative server time.
     *
     * Employee, Payroll, and Billing Clock In values are initialized with the
     * exact same server timestamp. Payroll and Billing can later be adjusted
     * independently through Timekeeping without modifying actual Attendance.
     */
    suspend fun clockIn(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        performedByEmployeeId: UUID,
        source: AttendanceActionSource,
    ): Boolean =
        dbQuery {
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
                                    (ShiftsTable.employeeId eq employeeId) and
                                    (ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus.PUBLISHED.name) and
                                    (ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus.ACTIVE.name) and
                                    ShiftsTable.employeeClockInUtc.isNull() and
                                    ShiftsTable.employeeClockOutUtc.isNull()
                        },
                    ) {
                        it[ShiftsTable.employeeClockInUtc] =
                            now

                        /*
                         * Payroll starts equal to actual Attendance.
                         *
                         * Any later payroll correction is handled separately by
                         * the Timekeeping workflow.
                         */
                        it[ShiftsTable.payrollClockInUtc] =
                            now

                        /*
                         * Billing also starts equal to actual Attendance.
                         *
                         * Billing can later diverge independently from Payroll.
                         */
                        it[ShiftsTable.billingClockInUtc] =
                            now

                        it[ShiftsTable.lifecycleStatus] =
                            ShiftLifecycleStatus.IN_PROGRESS.name

                        it[ShiftsTable.updatedByEmployeeId] =
                            performedByEmployeeId

                        it[ShiftsTable.version] =
                            ShiftsTable.version + 1L

                        it[ShiftsTable.updatedAt] =
                            now
                    }

            if (updatedRows == 0) {
                return@dbQuery false
            }

            val branchId =
                findBranchIdInTransaction(
                    companyId = companyId,
                    shiftId = shiftId,
                )

            insertEventInTransaction(
                companyId = companyId,
                branchId = branchId,
                shiftId = shiftId,
                employeeId = employeeId,
                action = AttendanceAction.CLOCK_IN,
                source = source,
                performedByEmployeeId = performedByEmployeeId,
                effectiveAt = now,
                recordedAt = now,
            )

            true
        }

    /**
     * Records a normal Clock Out using authoritative server time.
     *
     * Employee, Payroll, and Billing Clock Out values are finalized with the
     * exact same server timestamp.
     */
    suspend fun clockOut(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        performedByEmployeeId: UUID,
        source: AttendanceActionSource,
    ): Boolean =
        dbQuery {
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
                                    (ShiftsTable.employeeId eq employeeId) and
                                    (ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus.PUBLISHED.name) and
                                    (ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus.IN_PROGRESS.name) and
                                    ShiftsTable.employeeClockInUtc.isNotNull() and
                                    ShiftsTable.employeeClockOutUtc.isNull()
                        },
                    ) {
                        it[ShiftsTable.employeeClockOutUtc] =
                            now

                        /*
                         * Payroll initially mirrors actual Attendance.
                         */
                        it[ShiftsTable.payrollClockOutUtc] =
                            now

                        /*
                         * Billing initially mirrors actual Attendance as well.
                         */
                        it[ShiftsTable.billingClockOutUtc] =
                            now

                        it[ShiftsTable.lifecycleStatus] =
                            ShiftLifecycleStatus.COMPLETED.name

                        it[ShiftsTable.updatedByEmployeeId] =
                            performedByEmployeeId

                        it[ShiftsTable.version] =
                            ShiftsTable.version + 1L

                        it[ShiftsTable.updatedAt] =
                            now
                    }

            if (updatedRows == 0) {
                return@dbQuery false
            }

            val branchId =
                findBranchIdInTransaction(
                    companyId = companyId,
                    shiftId = shiftId,
                )

            insertEventInTransaction(
                companyId = companyId,
                branchId = branchId,
                shiftId = shiftId,
                employeeId = employeeId,
                action = AttendanceAction.CLOCK_OUT,
                source = source,
                performedByEmployeeId = performedByEmployeeId,
                effectiveAt = now,
                recordedAt = now,
            )

            true
        }

    /**
     * Confirms a historical Shift using its scheduled start/end as the
     * effective Employee, Payroll, and Billing clocks.
     *
     * All Shift clocks and both Attendance audit events are written in one
     * transaction.
     *
     * recordedAt remains the real time the administrator performed Confirm
     * Shift, while effectiveAt contains the historical scheduled time.
     */
    suspend fun confirmShift(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        performedByEmployeeId: UUID,
        effectiveClockInAt: OffsetDateTime,
        effectiveClockOutAt: OffsetDateTime,
        recordedAt: OffsetDateTime,
    ): Boolean =
        dbQuery {
            val updatedRows =
                ShiftsTable
                    .update(
                        where = {
                            (ShiftsTable.companyId eq companyId) and
                                    (ShiftsTable.id eq shiftId) and
                                    (ShiftsTable.employeeId eq employeeId) and
                                    (ShiftsTable.publicationStatus eq
                                            ShiftPublicationStatus.PUBLISHED.name) and
                                    (ShiftsTable.lifecycleStatus eq
                                            ShiftLifecycleStatus.ACTIVE.name) and
                                    ShiftsTable.employeeClockInUtc.isNull() and
                                    ShiftsTable.employeeClockOutUtc.isNull()
                        },
                    ) {
                        /*
                         * Actual Attendance.
                         */
                        it[ShiftsTable.employeeClockInUtc] =
                            effectiveClockInAt

                        it[ShiftsTable.employeeClockOutUtc] =
                            effectiveClockOutAt

                        /*
                         * Payroll initially mirrors the confirmed scheduled
                         * Attendance values.
                         */
                        it[ShiftsTable.payrollClockInUtc] =
                            effectiveClockInAt

                        it[ShiftsTable.payrollClockOutUtc] =
                            effectiveClockOutAt

                        /*
                         * Billing also starts from the same confirmed values.
                         * It may later be adjusted independently in Timekeeping.
                         */
                        it[ShiftsTable.billingClockInUtc] =
                            effectiveClockInAt

                        it[ShiftsTable.billingClockOutUtc] =
                            effectiveClockOutAt

                        it[ShiftsTable.lifecycleStatus] =
                            ShiftLifecycleStatus.COMPLETED.name

                        it[ShiftsTable.updatedByEmployeeId] =
                            performedByEmployeeId

                        it[ShiftsTable.version] =
                            ShiftsTable.version + 1L

                        it[ShiftsTable.updatedAt] =
                            recordedAt
                    }

            if (updatedRows == 0) {
                return@dbQuery false
            }

            val branchId =
                findBranchIdInTransaction(
                    companyId = companyId,
                    shiftId = shiftId,
                )

            insertEventInTransaction(
                companyId = companyId,
                branchId = branchId,
                shiftId = shiftId,
                employeeId = employeeId,
                action = AttendanceAction.CLOCK_IN,
                source =
                    AttendanceActionSource
                        .WEB_SCHEDULE_CONFIRMATION,
                performedByEmployeeId =
                    performedByEmployeeId,
                effectiveAt =
                    effectiveClockInAt,
                recordedAt =
                    recordedAt,
            )

            insertEventInTransaction(
                companyId = companyId,
                branchId = branchId,
                shiftId = shiftId,
                employeeId = employeeId,
                action = AttendanceAction.CLOCK_OUT,
                source =
                    AttendanceActionSource
                        .WEB_SCHEDULE_CONFIRMATION,
                performedByEmployeeId =
                    performedByEmployeeId,
                effectiveAt =
                    effectiveClockOutAt,
                recordedAt =
                    recordedAt,
            )

            true
        }

    /**
     * Writes one immutable Attendance event inside the current transaction.
     */
    private fun insertEventInTransaction(
        companyId: UUID,
        branchId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        action: AttendanceAction,
        source: AttendanceActionSource,
        performedByEmployeeId: UUID,
        effectiveAt: OffsetDateTime,
        recordedAt: OffsetDateTime,
    ) {
        AttendanceEventsTable
            .insert {
                it[AttendanceEventsTable.id] =
                    UUID.randomUUID()

                it[AttendanceEventsTable.companyId] =
                    companyId

                it[AttendanceEventsTable.branchId] =
                    branchId

                it[AttendanceEventsTable.shiftId] =
                    shiftId

                it[AttendanceEventsTable.employeeId] =
                    employeeId

                it[AttendanceEventsTable.action] =
                    action.name

                it[AttendanceEventsTable.actionSource] =
                    source.name

                it[AttendanceEventsTable.performedByEmployeeId] =
                    performedByEmployeeId

                it[AttendanceEventsTable.effectiveAt] =
                    effectiveAt

                it[AttendanceEventsTable.recordedAt] =
                    recordedAt

                it[AttendanceEventsTable.createdAt] =
                    recordedAt
            }
    }

    /**
     * Resolves Branch inside the same transaction after the Shift update.
     */
    private fun findBranchIdInTransaction(
        companyId: UUID,
        shiftId: UUID,
    ): UUID =
        ShiftsTable
            .selectAll()
            .where {
                (ShiftsTable.companyId eq companyId) and
                        (ShiftsTable.id eq shiftId)
            }
            .single()[ShiftsTable.branchId]
}

/**
 * Maps one persisted Attendance audit row to the domain model.
 */
private fun ResultRow.toAttendanceEvent():
        AttendanceEvent =
    AttendanceEvent(
        id =
            this[
                AttendanceEventsTable.id
            ],
        companyId =
            this[
                AttendanceEventsTable.companyId
            ],
        branchId =
            this[
                AttendanceEventsTable.branchId
            ],
        shiftId =
            this[
                AttendanceEventsTable.shiftId
            ],
        employeeId =
            this[
                AttendanceEventsTable.employeeId
            ],
        action =
            AttendanceAction.valueOf(
                this[
                    AttendanceEventsTable.action
                ],
            ),
        source =
            AttendanceActionSource.valueOf(
                this[
                    AttendanceEventsTable.actionSource
                ],
            ),
        performedByEmployeeId =
            this[
                AttendanceEventsTable
                    .performedByEmployeeId
            ],
        effectiveAt =
            this[
                AttendanceEventsTable.effectiveAt
            ].toInstant(),
        recordedAt =
            this[
                AttendanceEventsTable.recordedAt
            ].toInstant(),
        createdAt =
            this[
                AttendanceEventsTable.createdAt
            ].toInstant(),
    )