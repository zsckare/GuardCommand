package com.modules.employee.branchaccess

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class EmployeeBranchAccessRepository {

    suspend fun findBranchIdsByEmployee(
        companyId: UUID,
        employeeId: UUID,
    ): List<UUID> = dbQuery {
        EmployeeBranchAccessTable
            .selectAll()
            .where {
                (
                        EmployeeBranchAccessTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeeBranchAccessTable.employeeId eq
                                        employeeId
                                )
            }
            .orderBy(
                EmployeeBranchAccessTable.createdAt to
                        SortOrder.ASC,
            )
            .map {
                it[
                    EmployeeBranchAccessTable.branchId
                ]
            }
    }

    suspend fun findEmployeeIdsByBranches(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<UUID> = dbQuery {

        if (branchIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        EmployeeBranchAccessTable
            .selectAll()
            .where {
                (
                        EmployeeBranchAccessTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeeBranchAccessTable.branchId inList
                                        branchIds
                                )
            }
            .map {
                it[
                    EmployeeBranchAccessTable.employeeId
                ]
            }
            .distinct()
    }

    suspend fun replace(
        companyId: UUID,
        employeeId: UUID,
        branchIds: List<UUID>,
    ): List<UUID> = dbQuery {

        EmployeeBranchAccessTable
            .deleteWhere {
                (
                        EmployeeBranchAccessTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeeBranchAccessTable.employeeId eq
                                        employeeId
                                )
            }

        if (branchIds.isNotEmpty()) {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            EmployeeBranchAccessTable
                .batchInsert(
                    branchIds
                ) { branchId ->

                    this[
                        EmployeeBranchAccessTable.id
                    ] =
                        UUID.randomUUID()

                    this[
                        EmployeeBranchAccessTable.companyId
                    ] =
                        companyId

                    this[
                        EmployeeBranchAccessTable.employeeId
                    ] =
                        employeeId

                    this[
                        EmployeeBranchAccessTable.branchId
                    ] =
                        branchId

                    this[
                        EmployeeBranchAccessTable.createdAt
                    ] =
                        now
                }
        }

        branchIds
    }
}