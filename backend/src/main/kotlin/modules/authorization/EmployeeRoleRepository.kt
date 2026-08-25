package com.modules.authorization

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.util.UUID

class EmployeeRoleRepository {

    suspend fun getRolesForEmployee(
        employeeId: UUID,
    ): List<Role> = dbQuery {

        getRolesForEmployeeInTransaction(
            employeeId
        )
    }

    suspend fun getRolesForEmployeeInTransaction(
        employeeId: UUID,
    ): List<Role> {

        val roleIds =
            EmployeeRolesTable
                .selectAll()
                .where {
                    EmployeeRolesTable
                        .employeeId eq
                            employeeId
                }
                .map { row ->
                    row[
                        EmployeeRolesTable
                            .roleId
                    ]
                }

        if (roleIds.isEmpty()) {
            return emptyList()
        }

        return RolesTable
            .selectAll()
            .where {
                RolesTable.id inList
                        roleIds
            }
            .map { row ->
                Role(
                    id =
                        row[
                            RolesTable.id
                        ],

                    companyId =
                        row[
                            RolesTable
                                .companyId
                        ],

                    name =
                        row[
                            RolesTable.name
                        ],

                    description =
                        row[
                            RolesTable
                                .description
                        ],

                    status =
                        RoleStatus.valueOf(
                            row[
                                RolesTable
                                    .status
                            ]
                        ),

                    createdAt =
                        row[
                            RolesTable
                                .createdAt
                        ]
                            .toInstant(),

                    updatedAt =
                        row[
                            RolesTable
                                .updatedAt
                        ]
                            .toInstant(),

                    scope =
                        RoleScope.valueOf(
                            row[
                                RolesTable
                                    .scope
                            ]
                        ),
                )
            }
    }

    suspend fun replaceEmployeeRoles(
        employeeId: UUID,
        roleIds: List<UUID>,
    ) = dbQuery {

        replaceEmployeeRolesInTransaction(
            employeeId =
                employeeId,

            roleIds =
                roleIds,
        )
    }

    suspend fun replaceEmployeeRolesInTransaction(
        employeeId: UUID,
        roleIds: List<UUID>,
    ) {

        EmployeeRolesTable
            .deleteWhere {
                EmployeeRolesTable
                    .employeeId eq
                        employeeId
            }

        if (roleIds.isNotEmpty()) {
            EmployeeRolesTable
                .batchInsert(
                    roleIds.distinct()
                ) { roleId ->

                    this[
                        EmployeeRolesTable
                            .employeeId
                    ] =
                        employeeId

                    this[
                        EmployeeRolesTable
                            .roleId
                    ] =
                        roleId
                }
        }
    }

    /*
     * Used to protect the last
     * TENANT_ADMINISTRATOR of a Company.
     */
    suspend fun countEmployeesByRole(
        roleId: UUID,
    ): Long = dbQuery {

        EmployeeRolesTable
            .selectAll()
            .where {
                EmployeeRolesTable
                    .roleId eq
                        roleId
            }
            .count()
    }
}