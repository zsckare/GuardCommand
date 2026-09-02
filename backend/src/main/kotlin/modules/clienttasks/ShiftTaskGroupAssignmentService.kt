package com.modules.clienttasks

import com.common.ConflictException
import com.common.NotFoundException
import com.modules.location.LocationRepository
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftRepository
import com.modules.tasks.ShiftTaskRepository
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

class ShiftTaskGroupAssignmentService(
    private val shiftRepository:
    ShiftRepository,
    private val shiftTaskRepository:
    ShiftTaskRepository,
    private val groupRepository:
    ClientTaskGroupRepository,
    private val catalogRepository:
    ClientTaskCatalogRepository,
    private val assignmentRepository:
    ShiftTaskGroupAssignmentRepository,
    private val locationRepository:
    LocationRepository,
) {

    /**
     * Returns all Task Groups relevant to the Shift's Client.
     *
     * `recommended` is derived from the Group's Location/Site scope while
     * `assigned` reflects the actual materialized checklist on this Shift.
     */
    suspend fun findOptions(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftTaskGroupOptionResponse> {
        val shift =
            requireShift(
                companyId = companyId,
                shiftId = shiftId,
            )

        val groups =
            groupRepository
                .findAllByClient(
                    companyId = companyId,
                    clientId = shift.clientId,
                )

        val assignments =
            assignmentRepository
                .findByShift(
                    companyId = companyId,
                    shiftId = shiftId,
                )

        val assignedIds =
            assignments
                .map {
                    it.taskGroupId
                }
                .toSet()

        return groups
            .filter {
                    group ->
                group.status ==
                        ClientTaskGroupStatus.ACTIVE ||
                        group.id in
                        assignedIds
            }
            .map {
                    group ->
                val groupItems =
                    groupRepository
                        .findItems(
                            companyId =
                                companyId,
                            groupId =
                                group.id,
                        )

                val scopes =
                    groupRepository
                        .findAssignments(
                            companyId =
                                companyId,
                            groupId =
                                group.id,
                        )

                ShiftTaskGroupOptionResponse(
                    id =
                        group.id
                            .toString(),
                    name =
                        group.name,
                    description =
                        group.description,
                    status =
                        group.status.name,
                    taskCount =
                        groupItems.size,
                    assigned =
                        group.id in
                                assignedIds,
                    recommended =
                        scopes.any {
                                scope ->
                            scope.locationId ==
                                    shift.locationId &&
                                    (
                                            scope.siteId ==
                                                    null ||
                                                    scope.siteId ==
                                                    shift.siteId
                                            )
                        },
                )
            }
            .sortedWith(
                compareByDescending<
                        ShiftTaskGroupOptionResponse
                        > {
                    it.assigned
                }
                    .thenByDescending {
                        it.recommended
                    }
                    .thenBy {
                        it.name
                    },
            )
    }

    suspend fun assign(
        companyId: UUID,
        shiftId: UUID,
        groupId: UUID,
        employeeId: UUID,
    ) {
        val shift =
            requireEditableShift(
                companyId = companyId,
                shiftId = shiftId,
            )

        val group =
            groupRepository
                .findById(
                    companyId = companyId,
                    clientId = shift.clientId,
                    groupId = groupId,
                )
                ?: throw groupNotFound()

        if (
            group.status !=
            ClientTaskGroupStatus.ACTIVE
        ) {
            throw ConflictException(
                code =
                    "TASK_GROUP_ARCHIVED",
                message =
                    "Archived Task Groups cannot be assigned to a Shift.",
            )
        }

        if (
            assignmentRepository
                .isAssigned(
                    companyId =
                        companyId,
                    shiftId =
                        shiftId,
                    groupId =
                        groupId,
                )
        ) {
            // Idempotent assignment keeps repeat clicks/retries harmless.
            return
        }

        val location =
            locationRepository
                .findByIdAndCompany(
                    id =
                        shift.locationId,
                    companyId =
                        companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "LOCATION_NOT_FOUND",
                    message =
                        "The Shift Location does not exist.",
                )

        val zoneId =
            location.timezone
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.let {
                        timezone ->
                    runCatching {
                        ZoneId.of(
                            timezone
                        )
                    }.getOrNull()
                }
                ?: ZoneOffset.UTC

        val shiftStart =
            shift.startLocalDateTime
                .atZone(
                    zoneId
                )
                .toInstant()

        val existingTasks =
            shiftTaskRepository
                .findByShift(
                    companyId =
                        companyId,
                    shiftId =
                        shiftId,
                )

        val firstSortOrder =
            (existingTasks.maxOfOrNull { it.sortOrder } ?: -1) + 1

        val groupItems =
            groupRepository
                .findItems(
                    companyId =
                        companyId,
                    groupId =
                        groupId,
                )

        val snapshots =
            groupItems.mapIndexed {
                    index,
                    item ->

                val catalogTask =
                    catalogRepository
                        .findById(
                            companyId =
                                companyId,
                            clientId =
                                shift.clientId,
                            taskId =
                                item.taskCatalogId,
                        )
                        ?: throw NotFoundException(
                            code =
                                "CLIENT_TASK_CATALOG_NOT_FOUND",
                            message =
                                "The Task Group references a missing catalog task.",
                        )

                ShiftTaskSnapshotInput(
                    sourceTaskCatalogId =
                        catalogTask.id,
                    sourceTaskGroupId =
                        group.id,
                    title =
                        catalogTask.name,
                    instructions =
                        catalogTask.instructions,
                    sortOrder =
                        firstSortOrder +
                                index,
                    dueAt =
                        item.dueOffsetMinutes
                            ?.let {
                                    minutes ->
                                shiftStart
                                    .plusSeconds(
                                        minutes
                                            .toLong() *
                                                60L,
                                    )
                            },
                    required =
                        item.required,

                    requireNote =
                        catalogTask.requireNote,

                    requirePhoto =
                        catalogTask.requirePhoto,

                    requireGps =
                        catalogTask.requireGps,
                )
            }

        assignmentRepository
            .assignWithSnapshots(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                groupId =
                    groupId,
                employeeId =
                    employeeId,
                snapshots =
                    snapshots,
            )
    }

    suspend fun unassign(
        companyId: UUID,
        shiftId: UUID,
        groupId: UUID,
    ) {
        val shift =
            requireEditableShift(
                companyId = companyId,
                shiftId = shiftId,
            )

        groupRepository
            .findById(
                companyId =
                    companyId,
                clientId =
                    shift.clientId,
                groupId =
                    groupId,
            )
            ?: throw groupNotFound()

        if (
            !assignmentRepository
                .isAssigned(
                    companyId =
                        companyId,
                    shiftId =
                        shiftId,
                    groupId =
                        groupId,
                )
        ) {
            return
        }

        val removed =
            assignmentRepository
                .unassignIfPending(
                    companyId =
                        companyId,
                    shiftId =
                        shiftId,
                    groupId =
                        groupId,
                )

        if (!removed) {
            throw ConflictException(
                code =
                    "TASK_GROUP_HAS_COMPLETED_TASKS",
                message =
                    "This Task Group cannot be removed because one or more tasks have already been completed.",
            )
        }
    }

    private suspend fun requireShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository
            .findById(
                companyId =
                    companyId,
                id =
                    shiftId,
            )
            ?: throw NotFoundException(
                code =
                    "SHIFT_NOT_FOUND",
                message =
                    "The requested Shift does not exist.",
            )

    private suspend fun requireEditableShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift =
            requireShift(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
            )

        if (
            shift.lifecycleStatus ==
            ShiftLifecycleStatus.COMPLETED ||
            shift.lifecycleStatus ==
            ShiftLifecycleStatus.CANCELLED
        ) {
            throw ConflictException(
                code =
                    "SHIFT_TASK_GROUPS_READ_ONLY",
                message =
                    "Task Groups cannot be changed on a completed or cancelled Shift.",
            )
        }

        return shift
    }

    private fun groupNotFound() =
        NotFoundException(
            code =
                "CLIENT_TASK_GROUP_NOT_FOUND",
            message =
                "The requested Task Group does not exist for this Shift's client.",
        )
}
