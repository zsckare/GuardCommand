package com.modules.employeeavailability

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.DayOfWeek
import java.time.ZoneOffset
import java.util.UUID
import java.time.LocalDateTime

class EmployeeAvailabilityRuleRepository {

    suspend fun findAllByEmployee(
        companyId: UUID,
        employeeId: UUID,
    ): List<EmployeeAvailabilityRule> =
        dbQuery {
            findAllByEmployeeInTransaction(
                companyId = companyId,
                employeeId = employeeId,
            )
        }

    fun findAllByEmployeeInTransaction(
        companyId: UUID,
        employeeId: UUID,
    ): List<EmployeeAvailabilityRule> =
        EmployeeAvailabilityRulesTable
            .selectAll()
            .where {
                (
                        EmployeeAvailabilityRulesTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeeAvailabilityRulesTable.employeeId eq
                                        employeeId
                                )
            }
            .map {
                it.toEmployeeAvailabilityRule()
            }

    fun replaceAllForEmployeeInTransaction(
        companyId: UUID,
        employeeId: UUID,
        rules: List<NewEmployeeAvailabilityRule>,
    ): List<EmployeeAvailabilityRule> {

        EmployeeAvailabilityRulesTable
            .deleteWhere {
                (
                        EmployeeAvailabilityRulesTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeeAvailabilityRulesTable.employeeId eq
                                        employeeId
                                )
            }

        val now =
            LocalDateTime.now(
                ZoneOffset.UTC,
            )

        for (rule in rules) {

            EmployeeAvailabilityRulesTable
                .insert {
                    it[id] =
                        UUID.randomUUID()

                    it[
                        EmployeeAvailabilityRulesTable.companyId
                    ] =
                        companyId

                    it[
                        EmployeeAvailabilityRulesTable.employeeId
                    ] =
                        employeeId

                    it[dayOfWeek] =
                        rule.dayOfWeek.name

                    it[startTime] =
                        rule.startTime

                    it[endTime] =
                        rule.endTime

                    it[createdAt] =
                        now

                    it[updatedAt] =
                        now
                }
        }

        return findAllByEmployeeInTransaction(
            companyId = companyId,
            employeeId = employeeId,
        )
    }

    private fun ResultRow.toEmployeeAvailabilityRule():
            EmployeeAvailabilityRule =
        EmployeeAvailabilityRule(
            id =
                this[
                    EmployeeAvailabilityRulesTable.id
                ],

            companyId =
                this[
                    EmployeeAvailabilityRulesTable.companyId
                ],

            employeeId =
                this[
                    EmployeeAvailabilityRulesTable.employeeId
                ],

            dayOfWeek =
                DayOfWeek.valueOf(
                    this[
                        EmployeeAvailabilityRulesTable.dayOfWeek
                    ],
                ),

            startTime =
                this[
                    EmployeeAvailabilityRulesTable.startTime
                ],

            endTime =
                this[
                    EmployeeAvailabilityRulesTable.endTime
                ],

            createdAt =
                this[
                    EmployeeAvailabilityRulesTable.createdAt
                ]
                    .toInstant(
                        ZoneOffset.UTC,
                    ),

            updatedAt =
                this[
                    EmployeeAvailabilityRulesTable.updatedAt
                ]
                    .toInstant(
                        ZoneOffset.UTC,
                    ),
        )
}

data class NewEmployeeAvailabilityRule(
    val dayOfWeek: DayOfWeek,
    val startTime: java.time.LocalTime,
    val endTime: java.time.LocalTime,
)