package com.modules.payroll.timekeeping

import com.database.dbQuery
import com.modules.client.ClientsTable
import com.modules.employee.EmployeesTable
import com.modules.location.LocationsTable
import com.modules.schedule.shift.ShiftsTable
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID
import java.time.ZoneId
/**
 * Database projection used only inside Timekeeping.
 */
data class TimekeepingShiftRecord(
    val shiftId: UUID,
    val version: Long,
    val branchId: UUID,

    val employeeId: UUID,
    val employeeNumber: String,
    val employeeName: String,

    val clientId: UUID,
    val clientName: String,

    val locationId: UUID,
    val locationName: String,
    val locationTimeZone: String?,

    val scheduledStartLocalDateTime: LocalDateTime,
    val scheduledEndLocalDateTime: LocalDateTime,

    val actualClockInUtc: Instant?,
    val actualClockOutUtc: Instant?,

    val payrollClockInUtc: Instant?,
    val payrollClockOutUtc: Instant?,

    val billingClockInUtc: Instant?,
    val billingClockOutUtc: Instant?,
)

/**
 * Minimal Shift state required when validating a correction.
 */
data class TimekeepingCorrectionShift(
    val shiftId: UUID,
    val version: Long,
    val branchId: UUID,
    val employeeId: UUID?,
    val publicationStatus: String,
    val lifecycleStatus: String,
    val actualClockInUtc: Instant?,
    val actualClockOutUtc: Instant?,
    val payrollClockInUtc: Instant?,
    val payrollClockOutUtc: Instant?,
    val billingClockInUtc: Instant?,
    val billingClockOutUtc: Instant?,
)

class TimekeepingRepository {
    suspend fun findForPeriod(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        from: LocalDateTime,
        toExclusive: LocalDateTime,
        branchId: UUID? = null,
    ): List<TimekeepingShiftRecord> =
        dbQuery {
            if (accessibleBranchIds.isEmpty()) {
                return@dbQuery emptyList()
            }

            val allowedBranchIds =
                if (branchId != null) {
                    if (branchId !in accessibleBranchIds) {
                        return@dbQuery emptyList()
                    }

                    listOf(branchId)
                } else {
                    accessibleBranchIds
                }

            /*
             * Capture the current instant once for the entire query.
             *
             * Shift schedule timestamps are stored as local date/time values, so
             * determining whether a Shift has actually ended requires the
             * Location timezone.
             */
            val nowUtc =
                Instant.now()

            val joined =
                ShiftsTable
                    .join(
                        EmployeesTable,
                        JoinType.INNER,
                        additionalConstraint = {
                            ShiftsTable.employeeId eq
                                    EmployeesTable.id
                        },
                    )
                    .join(
                        ClientsTable,
                        JoinType.INNER,
                        additionalConstraint = {
                            ShiftsTable.clientId eq
                                    ClientsTable.id
                        },
                    )
                    .join(
                        LocationsTable,
                        JoinType.INNER,
                        additionalConstraint = {
                            ShiftsTable.locationId eq
                                    LocationsTable.id
                        },
                    )

            joined
                .selectAll()
                .where {
                    (ShiftsTable.companyId eq companyId) and
                            (ShiftsTable.branchId inList allowedBranchIds) and
                            (ShiftsTable.publicationStatus eq "PUBLISHED") and
                            (ShiftsTable.lifecycleStatus neq "CANCELLED") and
                            (ShiftsTable.startLocalDateTime greaterEq from) and
                            (ShiftsTable.startLocalDateTime less toExclusive) and
                            (EmployeesTable.isDeleted eq false)
                }
                .orderBy(
                    ShiftsTable.startLocalDateTime to SortOrder.ASC,
                    EmployeesTable.lastName to SortOrder.ASC,
                    EmployeesTable.firstName to SortOrder.ASC,
                )
                .map(::toTimekeepingShiftRecord)
                .filter { record ->
                    hasScheduledShiftEnded(
                        record = record,
                        nowUtc = nowUtc,
                    )
                }
        }

    /**
     * Returns true when the Shift's scheduled end has already occurred.
     *
     * Schedule timestamps are stored as local date/time values. Therefore the
     * Location timezone must be applied before comparing the scheduled end
     * against the current UTC instant.
     *
     * A missing or invalid timezone falls back to UTC so that malformed Location
     * data does not cause the complete Timekeeping request to fail.
     */
    private fun hasScheduledShiftEnded(
        record: TimekeepingShiftRecord,
        nowUtc: Instant,
    ): Boolean {
        val zoneId =
            try {
                ZoneId.of(
                    record.locationTimeZone
                        ?: "UTC",
                )
            } catch (_: Exception) {
                ZoneOffset.UTC
            }

        val scheduledEndUtc =
            record
                .scheduledEndLocalDateTime
                .atZone(zoneId)
                .toInstant()

        return !scheduledEndUtc.isAfter(
            nowUtc,
        )
    }
    /**
     * Loads the state used to validate a correction before the atomic update.
     */
    suspend fun findCorrectionShift(
        companyId: UUID,
        shiftId: UUID,
    ): TimekeepingCorrectionShift? =
        dbQuery {
            ShiftsTable
                .selectAll()
                .where {
                    (ShiftsTable.companyId eq companyId) and
                            (ShiftsTable.id eq shiftId)
                }
                .singleOrNull()
                ?.let(::toCorrectionShift)
        }

    /**
     * Returns whether one Shift/timeline already contains processed hours.
     *
     * Processed calculation periods are immutable. A financial clock correction
     * must therefore be rejected before mutating the Shift, otherwise the source
     * clocks could diverge from frozen Payroll/Billing history.
     *
     * Retorna si un Shift/timeline ya contiene horas procesadas.
     *
     * Los períodos procesados son inmutables. Por ello una corrección de clocks
     * financieros debe rechazarse antes de modificar el Shift; de lo contrario
     * los clocks fuente podrían quedar distintos al historial congelado.
     */
    suspend fun hasProcessedHours(
        shiftId: UUID,
        timeline: ShiftHoursCalculationTimeline,
    ): Boolean =
        dbQuery {
            val connection =
                TransactionManager.current()
                    .connection
                    .connection as Connection

            connection
                .prepareStatement(
                    """
                    SELECT EXISTS (
                        SELECT 1
                        FROM shift_hours_calculation c
                        JOIN shift_hours_calculation_period p
                          ON p.calculation_id = c.id
                        WHERE c.shift_id = ?
                          AND c.timeline = ?
                          AND p.is_processed = TRUE
                    )
                    """.trimIndent(),
                )
                .use { statement ->
                    statement.setObject(1, shiftId)
                    statement.setString(2, timeline.name)

                    statement.executeQuery().use { resultSet ->
                        check(resultSet.next())
                        resultSet.getBoolean(1)
                    }
                }
        }

    /**
     * Updates Payroll clocks and writes the immutable audit entry in the same
     * database transaction.
     *
     * Returns null when optimistic concurrency detects a newer Shift version.
     */
    suspend fun correctPayrollTime(
        companyId: UUID,
        shiftId: UUID,
        expectedVersion: Long,
        employeeId: UUID,
        performedByEmployeeId: UUID,
        newClockInUtc: Instant,
        newClockOutUtc: Instant,
        reason: String,
    ): PayrollTimeCorrectionResponse? =
        dbQuery {
            val current =
                ShiftsTable
                    .selectAll()
                    .where {
                        (ShiftsTable.companyId eq companyId) and
                                (ShiftsTable.id eq shiftId)
                    }
                    .singleOrNull()
                    ?: return@dbQuery null

            if (current[ShiftsTable.version] != expectedVersion) {
                return@dbQuery null
            }

            val previousClockIn =
                current[ShiftsTable.payrollClockInUtc]
                    ?.toInstant()

            val previousClockOut =
                current[ShiftsTable.payrollClockOutUtc]
                    ?.toInstant()

            val branchId =
                current[ShiftsTable.branchId]

            val recordedAt =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val updatedRows =
                ShiftsTable.update(
                    where = {
                        (ShiftsTable.companyId eq companyId) and
                                (ShiftsTable.id eq shiftId) and
                                (ShiftsTable.version eq expectedVersion)
                    },
                ) {
                    it[ShiftsTable.payrollClockInUtc] =
                        newClockInUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[ShiftsTable.payrollClockOutUtc] =
                        newClockOutUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[ShiftsTable.updatedByEmployeeId] =
                        performedByEmployeeId
                    it[ShiftsTable.version] =
                        ShiftsTable.version + 1L
                    it[ShiftsTable.updatedAt] =
                        recordedAt
                }

            if (updatedRows == 0) {
                return@dbQuery null
            }

            val correctionId =
                UUID.randomUUID()

            PayrollTimeCorrectionsTable
                .insert {
                    it[PayrollTimeCorrectionsTable.id] =
                        correctionId
                    it[PayrollTimeCorrectionsTable.companyId] =
                        companyId
                    it[PayrollTimeCorrectionsTable.branchId] =
                        branchId
                    it[PayrollTimeCorrectionsTable.shiftId] =
                        shiftId
                    it[PayrollTimeCorrectionsTable.employeeId] =
                        employeeId
                    it[PayrollTimeCorrectionsTable.previousPayrollClockInUtc] =
                        previousClockIn
                            ?.atOffset(
                                ZoneOffset.UTC,
                            )
                    it[PayrollTimeCorrectionsTable.previousPayrollClockOutUtc] =
                        previousClockOut
                            ?.atOffset(
                                ZoneOffset.UTC,
                            )
                    it[PayrollTimeCorrectionsTable.newPayrollClockInUtc] =
                        newClockInUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[PayrollTimeCorrectionsTable.newPayrollClockOutUtc] =
                        newClockOutUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[PayrollTimeCorrectionsTable.reason] =
                        reason
                    it[PayrollTimeCorrectionsTable.performedByEmployeeId] =
                        performedByEmployeeId
                    it[PayrollTimeCorrectionsTable.recordedAt] =
                        recordedAt
                }

            PayrollTimeCorrectionResponse(
                id =
                    correctionId.toString(),
                shiftId =
                    shiftId.toString(),
                employeeId =
                    employeeId.toString(),
                previousPayrollClockInUtc =
                    previousClockIn?.toString(),
                previousPayrollClockOutUtc =
                    previousClockOut?.toString(),
                newPayrollClockInUtc =
                    newClockInUtc.toString(),
                newPayrollClockOutUtc =
                    newClockOutUtc.toString(),
                reason = reason,
                performedByEmployeeId =
                    performedByEmployeeId.toString(),
                recordedAtUtc =
                    recordedAt
                        .toInstant()
                        .toString(),
                shiftVersion =
                    expectedVersion + 1L,
            )
        }

    /**
     * Updates Billing clocks and writes the Billing audit entry atomically.
     */
    suspend fun correctBillingTime(
        companyId: UUID,
        shiftId: UUID,
        expectedVersion: Long,
        employeeId: UUID,
        performedByEmployeeId: UUID,
        newClockInUtc: Instant,
        newClockOutUtc: Instant,
        reason: String,
    ): BillingTimeCorrectionResponse? =
        dbQuery {
            val current =
                ShiftsTable
                    .selectAll()
                    .where {
                        (ShiftsTable.companyId eq companyId) and
                                (ShiftsTable.id eq shiftId)
                    }
                    .singleOrNull()
                    ?: return@dbQuery null

            if (current[ShiftsTable.version] != expectedVersion) {
                return@dbQuery null
            }

            val previousClockIn =
                current[ShiftsTable.billingClockInUtc]
                    ?.toInstant()

            val previousClockOut =
                current[ShiftsTable.billingClockOutUtc]
                    ?.toInstant()

            val branchId =
                current[ShiftsTable.branchId]

            val recordedAt =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val updatedRows =
                ShiftsTable.update(
                    where = {
                        (ShiftsTable.companyId eq companyId) and
                                (ShiftsTable.id eq shiftId) and
                                (ShiftsTable.version eq expectedVersion)
                    },
                ) {
                    it[ShiftsTable.billingClockInUtc] =
                        newClockInUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[ShiftsTable.billingClockOutUtc] =
                        newClockOutUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[ShiftsTable.updatedByEmployeeId] =
                        performedByEmployeeId
                    it[ShiftsTable.version] =
                        ShiftsTable.version + 1L
                    it[ShiftsTable.updatedAt] =
                        recordedAt
                }

            if (updatedRows == 0) {
                return@dbQuery null
            }

            val correctionId =
                UUID.randomUUID()

            BillingTimeCorrectionsTable
                .insert {
                    it[BillingTimeCorrectionsTable.id] =
                        correctionId
                    it[BillingTimeCorrectionsTable.companyId] =
                        companyId
                    it[BillingTimeCorrectionsTable.branchId] =
                        branchId
                    it[BillingTimeCorrectionsTable.shiftId] =
                        shiftId
                    it[BillingTimeCorrectionsTable.employeeId] =
                        employeeId
                    it[BillingTimeCorrectionsTable.previousBillingClockInUtc] =
                        previousClockIn
                            ?.atOffset(
                                ZoneOffset.UTC,
                            )
                    it[BillingTimeCorrectionsTable.previousBillingClockOutUtc] =
                        previousClockOut
                            ?.atOffset(
                                ZoneOffset.UTC,
                            )
                    it[BillingTimeCorrectionsTable.newBillingClockInUtc] =
                        newClockInUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[BillingTimeCorrectionsTable.newBillingClockOutUtc] =
                        newClockOutUtc.atOffset(
                            ZoneOffset.UTC,
                        )
                    it[BillingTimeCorrectionsTable.reason] =
                        reason
                    it[BillingTimeCorrectionsTable.performedByEmployeeId] =
                        performedByEmployeeId
                    it[BillingTimeCorrectionsTable.recordedAt] =
                        recordedAt
                }

            BillingTimeCorrectionResponse(
                id =
                    correctionId.toString(),
                shiftId =
                    shiftId.toString(),
                employeeId =
                    employeeId.toString(),
                previousBillingClockInUtc =
                    previousClockIn?.toString(),
                previousBillingClockOutUtc =
                    previousClockOut?.toString(),
                newBillingClockInUtc =
                    newClockInUtc.toString(),
                newBillingClockOutUtc =
                    newClockOutUtc.toString(),
                reason = reason,
                performedByEmployeeId =
                    performedByEmployeeId.toString(),
                recordedAtUtc =
                    recordedAt
                        .toInstant()
                        .toString(),
                shiftVersion =
                    expectedVersion + 1L,
            )
        }

    private fun toTimekeepingShiftRecord(
        row: ResultRow,
    ): TimekeepingShiftRecord =
        TimekeepingShiftRecord(
            shiftId =
                row[ShiftsTable.id],
            version =
                row[ShiftsTable.version],
            branchId =
                row[ShiftsTable.branchId],

            employeeId =
                row[EmployeesTable.id],
            employeeNumber =
                row[EmployeesTable.employeeNumber],
            employeeName =
                listOf(
                    row[EmployeesTable.firstName],
                    row[EmployeesTable.lastName],
                )
                    .joinToString(" ")
                    .trim(),

            clientId =
                row[ClientsTable.id],
            clientName =
                row[ClientsTable.name],

            locationId =
                row[LocationsTable.id],
            locationName =
                row[LocationsTable.name],
            locationTimeZone =
                row[LocationsTable.timezone],

            scheduledStartLocalDateTime =
                row[ShiftsTable.startLocalDateTime],
            scheduledEndLocalDateTime =
                row[ShiftsTable.endLocalDateTime],

            actualClockInUtc =
                row[ShiftsTable.employeeClockInUtc]
                    ?.toInstant(),
            actualClockOutUtc =
                row[ShiftsTable.employeeClockOutUtc]
                    ?.toInstant(),

            payrollClockInUtc =
                row[ShiftsTable.payrollClockInUtc]
                    ?.toInstant(),
            payrollClockOutUtc =
                row[ShiftsTable.payrollClockOutUtc]
                    ?.toInstant(),

            billingClockInUtc =
                row[ShiftsTable.billingClockInUtc]
                    ?.toInstant(),
            billingClockOutUtc =
                row[ShiftsTable.billingClockOutUtc]
                    ?.toInstant(),
        )

    private fun toCorrectionShift(
        row: ResultRow,
    ): TimekeepingCorrectionShift =
        TimekeepingCorrectionShift(
            shiftId =
                row[ShiftsTable.id],
            version =
                row[ShiftsTable.version],
            branchId =
                row[ShiftsTable.branchId],
            employeeId =
                row[ShiftsTable.employeeId],
            publicationStatus =
                row[ShiftsTable.publicationStatus],
            lifecycleStatus =
                row[ShiftsTable.lifecycleStatus],
            actualClockInUtc =
                row[ShiftsTable.employeeClockInUtc]
                    ?.toInstant(),
            actualClockOutUtc =
                row[ShiftsTable.employeeClockOutUtc]
                    ?.toInstant(),
            payrollClockInUtc =
                row[ShiftsTable.payrollClockInUtc]
                    ?.toInstant(),
            payrollClockOutUtc =
                row[ShiftsTable.payrollClockOutUtc]
                    ?.toInstant(),
            billingClockInUtc =
                row[ShiftsTable.billingClockInUtc]
                    ?.toInstant(),
            billingClockOutUtc =
                row[ShiftsTable.billingClockOutUtc]
                    ?.toInstant(),
        )
}
