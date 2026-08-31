package com.modules.operations.live

import com.database.dbQuery
import com.modules.client.ClientsTable
import com.modules.employee.EmployeesTable
import com.modules.incidents.IncidentReportsTable
import com.modules.incidents.IncidentReportStatus
import com.modules.incidents.IncidentSeverity
import com.modules.location.LocationsTable
import com.modules.patrols.ShiftPatrolStatus
import com.modules.patrols.ShiftPatrolsTable
import com.modules.schedule.shift.ShiftBreaksTable
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftsTable
import com.modules.site.SitesTable
import com.modules.tasks.ShiftTaskStatus
import com.modules.tasks.ShiftTasksTable
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Internal projection returned by the Live Operations repository.
 *
 * The service uses this record to calculate the final operational state,
 * attendance state and exception list exposed by the API.
 */
data class LiveOperationShiftRecord(
    val shiftId: String,

    // Employee
    val employeeId: String?,
    val employeeName: String?,
    val employeeNumber: String?,

    // Client hierarchy
    val clientId: String,
    val clientName: String,

    val locationId: String,
    val locationName: String,
    val locationTimeZone: String?,

    val siteId: String?,
    val siteName: String?,

    // Schedule
    val scheduledStartLocalDateTime: String,
    val scheduledEndLocalDateTime: String,
    val lifecycleStatus: String,

    // Attendance
    val actualClockInUtc: String?,
    val actualClockOutUtc: String?,

    // Breaks
    val activeBreakStartedAtUtc: String?,

    // Tasks
    val totalTasks: Int,
    val completedTasks: Int,
    val overdueTasks: Int,

    // Patrols
    val totalPatrols: Int,
    val completedPatrols: Int,
    val inProgressPatrols: Int,
    val missedPatrols: Int,

    // Incidents
    val totalIncidents: Int,
    val highestIncidentSeverity: String?,
)

/**
 * Read-only query repository for Operations -> Live Operations.
 *
 * Live Operations is a projection over existing operational tables and never
 * becomes a separate source of truth.
 */
class LiveOperationsRepository {

    /**
     * Returns shifts that overlap the requested operational date.
     *
     * Company isolation and Branch Scope are applied before any related
     * operational data is loaded. Cancelled shifts are hidden by default.
     *
     * Optional Branch, Client and Location filters further narrow the result.
     * They never replace the authenticated user's Branch Scope.
     */
    suspend fun findForDate(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        date: LocalDate,
        now: Instant,
        branchId: UUID? = null,
        clientId: UUID? = null,
        locationId: UUID? = null,
    ): List<LiveOperationShiftRecord> = dbQuery {
        if (accessibleBranchIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        val dayStart =
            date.atStartOfDay()

        val dayEnd =
            date
                .plusDays(1)
                .atStartOfDay()

        /**
         * Apply the optional requested Branch on top of Branch Scope.
         *
         * If a caller manually supplies a Branch ID outside the authenticated
         * employee's scope, this produces an empty set instead of exposing
         * shifts from that Branch.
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
            return@dbQuery emptyList()
        }

        var shiftCondition =
            (ShiftsTable.companyId eq companyId) and
                    (ShiftsTable.branchId inList branchIds) and
                    (ShiftsTable.startLocalDateTime less dayEnd) and
                    (ShiftsTable.endLocalDateTime greater dayStart) and
                    (
                            ShiftsTable.lifecycleStatus neq
                                    ShiftLifecycleStatus.CANCELLED.name
                            )

        if (clientId != null) {
            shiftCondition =
                shiftCondition and
                        (ShiftsTable.clientId eq clientId)
        }

        if (locationId != null) {
            shiftCondition =
                shiftCondition and
                        (ShiftsTable.locationId eq locationId)
        }

        val shifts =
            ShiftsTable
                .selectAll()
                .where {
                    shiftCondition
                }
                .map { row ->
                    ShiftBaseRecord(
                        id =
                            row[ShiftsTable.id],

                        employeeId =
                            row[ShiftsTable.employeeId],

                        clientId =
                            row[ShiftsTable.clientId],

                        locationId =
                            row[ShiftsTable.locationId],

                        siteId =
                            row[ShiftsTable.siteId],

                        startLocalDateTime =
                            row[
                                ShiftsTable.startLocalDateTime
                            ],

                        endLocalDateTime =
                            row[
                                ShiftsTable.endLocalDateTime
                            ],

                        employeeClockInUtc =
                            row[
                                ShiftsTable.employeeClockInUtc
                            ]?.toInstant(),

                        employeeClockOutUtc =
                            row[
                                ShiftsTable.employeeClockOutUtc
                            ]?.toInstant(),

                        lifecycleStatus =
                            row[
                                ShiftsTable.lifecycleStatus
                            ],
                    )
                }
                .sortedBy {
                    it.startLocalDateTime
                }

        if (shifts.isEmpty()) {
            return@dbQuery emptyList()
        }

        val shiftIds =
            shifts
                .map {
                    it.id
                }

        val employeeIds =
            shifts
                .mapNotNull {
                    it.employeeId
                }
                .distinct()

        val clientIds =
            shifts
                .map {
                    it.clientId
                }
                .distinct()

        val locationIds =
            shifts
                .map {
                    it.locationId
                }
                .distinct()

        val siteIds =
            shifts
                .mapNotNull {
                    it.siteId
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
                                EmployeeProjection(
                                    name =
                                        "${row[EmployeesTable.firstName]} ${row[EmployeesTable.lastName]}"
                                            .trim(),

                                    employeeNumber =
                                        row[
                                            EmployeesTable.employeeNumber
                                        ],
                                )
                    }
            }

        val clients =
            ClientsTable
                .selectAll()
                .where {
                    (ClientsTable.companyId eq companyId) and
                            (
                                    ClientsTable.id inList
                                            clientIds
                                    )
                }
                .associate { row ->
                    row[ClientsTable.id] to
                            row[ClientsTable.name]
                }

        val locations =
            LocationsTable
                .selectAll()
                .where {
                    (LocationsTable.companyId eq companyId) and
                            (
                                    LocationsTable.id inList
                                            locationIds
                                    )
                }
                .associate { row ->
                    row[LocationsTable.id] to
                            LocationProjection(
                                name =
                                    row[LocationsTable.name],

                                timeZone =
                                    row[LocationsTable.timezone],
                            )
                }

        val sites =
            if (siteIds.isEmpty()) {
                emptyMap()
            } else {
                SitesTable
                    .selectAll()
                    .where {
                        (SitesTable.companyId eq companyId) and
                                (
                                        SitesTable.id inList
                                                siteIds
                                        )
                    }
                    .associate { row ->
                        row[SitesTable.id] to
                                row[SitesTable.name]
                    }
            }

        /**
         * A Break is considered active when the employee has clocked into the
         * Break but has not clocked out of it yet.
         *
         * If malformed historical data contains multiple active Breaks, the
         * most recent Clock In is used for the Live Operations projection.
         */
        val activeBreaks =
            ShiftBreaksTable
                .selectAll()
                .where {
                    ShiftBreaksTable.shiftId inList
                            shiftIds
                }
                .mapNotNull { row ->
                    val clockIn =
                        row[
                            ShiftBreaksTable.employeeClockInUtc
                        ]?.toInstant()

                    val clockOut =
                        row[
                            ShiftBreaksTable.employeeClockOutUtc
                        ]?.toInstant()

                    if (
                        clockIn == null ||
                        clockOut != null
                    ) {
                        null
                    } else {
                        row[ShiftBreaksTable.shiftId] to
                                clockIn
                    }
                }
                .groupBy(
                    keySelector = {
                        it.first
                    },
                    valueTransform = {
                        it.second
                    },
                )
                .mapValues { (_, values) ->
                    values.maxOrNull()
                }

        val taskSummaries =
            shiftIds
                .associateWith {
                    MutableTaskSummary()
                }
                .toMutableMap()

        ShiftTasksTable
            .selectAll()
            .where {
                (ShiftTasksTable.companyId eq companyId) and
                        (
                                ShiftTasksTable.shiftId inList
                                        shiftIds
                                )
            }
            .forEach { row ->
                val summary =
                    taskSummaries.getValue(
                        row[ShiftTasksTable.shiftId],
                    )

                val status =
                    row[
                        ShiftTasksTable.status
                    ]

                val dueAt =
                    row[
                        ShiftTasksTable.dueAt
                    ]?.toInstant()

                summary.total++

                if (
                    status ==
                    ShiftTaskStatus.COMPLETED.name
                ) {
                    summary.completed++
                } else if (
                    dueAt != null &&
                    dueAt.isBefore(now)
                ) {
                    summary.overdue++
                }
            }

        val patrolSummaries =
            shiftIds
                .associateWith {
                    MutablePatrolSummary()
                }
                .toMutableMap()

        ShiftPatrolsTable
            .selectAll()
            .where {
                (ShiftPatrolsTable.companyId eq companyId) and
                        (
                                ShiftPatrolsTable.shiftId inList
                                        shiftIds
                                )
            }
            .forEach { row ->
                val summary =
                    patrolSummaries.getValue(
                        row[ShiftPatrolsTable.shiftId],
                    )

                val status =
                    row[
                        ShiftPatrolsTable.status
                    ]

                val scheduledAt =
                    row[
                        ShiftPatrolsTable.scheduledAt
                    ]?.toInstant()

                summary.total++

                when (status) {
                    ShiftPatrolStatus.COMPLETED.name ->
                        summary.completed++

                    ShiftPatrolStatus.IN_PROGRESS.name ->
                        summary.inProgress++

                    ShiftPatrolStatus.PENDING.name -> {
                        if (
                            scheduledAt != null &&
                            scheduledAt.isBefore(now)
                        ) {
                            summary.missed++
                        }
                    }
                }
            }

        val incidentSummaries =
            shiftIds
                .associateWith {
                    MutableIncidentSummary()
                }
                .toMutableMap()

        /**
         * Only submitted Incident Reports are operationally visible.
         *
         * A DRAFT is still being prepared by the employee. It must not affect
         * supervisor counters or the highest incident severity shown in Live
         * Operations until it has actually been submitted.
         */
        IncidentReportsTable
            .selectAll()
            .where {
                (IncidentReportsTable.companyId eq companyId) and
                        (
                                IncidentReportsTable.shiftId inList
                                        shiftIds
                                ) and
                        (
                                IncidentReportsTable.status eq
                                        IncidentReportStatus.SUBMITTED.name
                                )
            }
            .forEach { row ->
                val summary =
                    incidentSummaries.getValue(
                        row[IncidentReportsTable.shiftId],
                    )

                summary.total++

                val severity =
                    runCatching {
                        IncidentSeverity.valueOf(
                            row[
                                IncidentReportsTable.severity
                            ],
                        )
                    }.getOrNull()

                if (
                    severity != null &&
                    severityRank(severity) >
                    severityRank(
                        summary.highestSeverity,
                    )
                ) {
                    summary.highestSeverity =
                        severity
                }
            }

        shifts.map { shift ->
            val employee =
                shift.employeeId
                    ?.let(
                        employees::get,
                    )

            val location =
                locations[
                    shift.locationId
                ]

            val tasks =
                taskSummaries.getValue(
                    shift.id,
                )

            val patrols =
                patrolSummaries.getValue(
                    shift.id,
                )

            val incidents =
                incidentSummaries.getValue(
                    shift.id,
                )

            LiveOperationShiftRecord(
                shiftId =
                    shift.id.toString(),

                employeeId =
                    shift.employeeId
                        ?.toString(),

                employeeName =
                    employee?.name,

                employeeNumber =
                    employee?.employeeNumber,

                clientId =
                    shift.clientId
                        .toString(),

                clientName =
                    clients[
                        shift.clientId
                    ] ?: "Unknown client",

                locationId =
                    shift.locationId
                        .toString(),

                locationName =
                    location?.name
                        ?: "Unknown location",

                locationTimeZone =
                    location?.timeZone,

                siteId =
                    shift.siteId
                        ?.toString(),

                siteName =
                    shift.siteId
                        ?.let(
                            sites::get,
                        ),

                scheduledStartLocalDateTime =
                    shift.startLocalDateTime
                        .toString(),

                scheduledEndLocalDateTime =
                    shift.endLocalDateTime
                        .toString(),

                lifecycleStatus =
                    shift.lifecycleStatus,

                actualClockInUtc =
                    shift.employeeClockInUtc
                        ?.toString(),

                actualClockOutUtc =
                    shift.employeeClockOutUtc
                        ?.toString(),

                activeBreakStartedAtUtc =
                    activeBreaks[
                        shift.id
                    ]?.toString(),

                totalTasks =
                    tasks.total,

                completedTasks =
                    tasks.completed,

                overdueTasks =
                    tasks.overdue,

                totalPatrols =
                    patrols.total,

                completedPatrols =
                    patrols.completed,

                inProgressPatrols =
                    patrols.inProgress,

                missedPatrols =
                    patrols.missed,

                totalIncidents =
                    incidents.total,

                highestIncidentSeverity =
                    incidents
                        .highestSeverity
                        ?.name,
            )
        }
    }

    /**
     * Minimal Shift data needed before related operational projections
     * are loaded.
     */
    private data class ShiftBaseRecord(
        val id: UUID,
        val employeeId: UUID?,
        val clientId: UUID,
        val locationId: UUID,
        val siteId: UUID?,
        val startLocalDateTime: java.time.LocalDateTime,
        val endLocalDateTime: java.time.LocalDateTime,
        val employeeClockInUtc: Instant?,
        val employeeClockOutUtc: Instant?,
        val lifecycleStatus: String,
    )

    private data class EmployeeProjection(
        val name: String,
        val employeeNumber: String,
    )

    private data class LocationProjection(
        val name: String,
        val timeZone: String?,
    )

    private data class MutableTaskSummary(
        var total: Int = 0,
        var completed: Int = 0,
        var overdue: Int = 0,
    )

    private data class MutablePatrolSummary(
        var total: Int = 0,
        var completed: Int = 0,
        var inProgress: Int = 0,
        var missed: Int = 0,
    )

    private data class MutableIncidentSummary(
        var total: Int = 0,
        var highestSeverity: IncidentSeverity? = null,
    )

    /**
     * Defines incident severity ordering for the Live Operations summary.
     */
    private fun severityRank(
        severity: IncidentSeverity?,
    ): Int =
        when (severity) {
            IncidentSeverity.LOW ->
                1

            IncidentSeverity.MEDIUM ->
                2

            IncidentSeverity.HIGH ->
                3

            IncidentSeverity.CRITICAL ->
                4

            null ->
                0
        }
}