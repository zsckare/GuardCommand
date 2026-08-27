package com.modules.employeeavailability

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import java.time.LocalDateTime

class EmployeeAvailabilityExceptionRepository {

    suspend fun findByDate(
        companyId: UUID,
        employeeId: UUID,
        date: LocalDate,
    ): List<EmployeeAvailabilityException> =
        dbQuery {
            findByDateInTransaction(
                companyId = companyId,
                employeeId = employeeId,
                date = date,
            )
        }

    fun findByDateInTransaction(
        companyId: UUID,
        employeeId: UUID,
        date: LocalDate,
    ): List<EmployeeAvailabilityException> =
        EmployeeAvailabilityExceptionsTable
            .selectAll()
            .where {
                (
                        EmployeeAvailabilityExceptionsTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeeAvailabilityExceptionsTable.employeeId eq
                                        employeeId
                                ) and
                        (
                                EmployeeAvailabilityExceptionsTable.date eq
                                        date
                                )
            }
            .map {
                it.toEmployeeAvailabilityException()
            }

    suspend fun findByRange(
        companyId: UUID,
        employeeId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): List<EmployeeAvailabilityException> =
        dbQuery {
            EmployeeAvailabilityExceptionsTable
                .selectAll()
                .where {
                    (
                            EmployeeAvailabilityExceptionsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    EmployeeAvailabilityExceptionsTable.employeeId eq
                                            employeeId
                                    ) and
                            (
                                    EmployeeAvailabilityExceptionsTable.date greaterEq
                                            from
                                    ) and
                            (
                                    EmployeeAvailabilityExceptionsTable.date lessEq
                                            to
                                    )
                }
                .map {
                    it.toEmployeeAvailabilityException()
                }
        }

    fun replaceDateInTransaction(
        companyId: UUID,
        employeeId: UUID,
        date: LocalDate,
        exceptions: List<NewEmployeeAvailabilityException>,
    ): List<EmployeeAvailabilityException> {

        EmployeeAvailabilityExceptionsTable
            .deleteWhere {
                (
                        EmployeeAvailabilityExceptionsTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeeAvailabilityExceptionsTable.employeeId eq
                                        employeeId
                                ) and
                        (
                                EmployeeAvailabilityExceptionsTable.date eq
                                        date
                                )
            }

        val now =
            LocalDateTime.now(
                ZoneOffset.UTC,
            )
        for (exception in exceptions) {

            EmployeeAvailabilityExceptionsTable
                .insert {
                    it[id] =
                        UUID.randomUUID()

                    it[
                        EmployeeAvailabilityExceptionsTable.companyId
                    ] =
                        companyId

                    it[
                        EmployeeAvailabilityExceptionsTable.employeeId
                    ] =
                        employeeId

                    it[
                        EmployeeAvailabilityExceptionsTable.date
                    ] =
                        date

                    it[available] =
                        exception.available

                    it[startTime] =
                        exception.startTime

                    it[endTime] =
                        exception.endTime

                    it[createdAt] =
                        now

                    it[updatedAt] =
                        now
                }
        }

        return findByDateInTransaction(
            companyId = companyId,
            employeeId = employeeId,
            date = date,
        )
    }

    private fun ResultRow.toEmployeeAvailabilityException():
            EmployeeAvailabilityException =
        EmployeeAvailabilityException(
            id =
                this[
                    EmployeeAvailabilityExceptionsTable.id
                ],

            companyId =
                this[
                    EmployeeAvailabilityExceptionsTable.companyId
                ],

            employeeId =
                this[
                    EmployeeAvailabilityExceptionsTable.employeeId
                ],

            date =
                this[
                    EmployeeAvailabilityExceptionsTable.date
                ],

            available =
                this[
                    EmployeeAvailabilityExceptionsTable.available
                ],

            startTime =
                this[
                    EmployeeAvailabilityExceptionsTable.startTime
                ],

            endTime =
                this[
                    EmployeeAvailabilityExceptionsTable.endTime
                ],

            createdAt =
                this[
                    EmployeeAvailabilityExceptionsTable.createdAt
                ]
                    .toInstant(
                        ZoneOffset.UTC,
                    ),

            updatedAt =
                this[
                    EmployeeAvailabilityExceptionsTable.updatedAt
                ]
                    .toInstant(
                        ZoneOffset.UTC,
                    ),
        )
}

data class NewEmployeeAvailabilityException(
    val available: Boolean,
    val startTime: java.time.LocalTime?,
    val endTime: java.time.LocalTime?,
)