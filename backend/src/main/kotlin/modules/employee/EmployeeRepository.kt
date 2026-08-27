package com.modules.employee

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class EmployeeRepository {

    suspend fun create(
        companyId: UUID,
        employeeNumber: String,
        firstName: String,
        lastName: String,
        email: String?,
        phone: String?,
        payType: EmployeePayType? = null,
        salaryAmount: BigDecimal? = null,
        payFrequency: EmployeePayFrequency? = null,
        hourlyRate: BigDecimal? = null,
        ssnEncrypted: String? = null,
        ssnLast4: String? = null,
    ): Employee = dbQuery {
        createInTransaction(
            companyId = companyId,
            employeeNumber = employeeNumber,
            firstName = firstName,
            lastName = lastName,
            email = email,
            phone = phone,
            payType = payType,
            salaryAmount = salaryAmount,
            payFrequency = payFrequency,
            hourlyRate = hourlyRate,
            ssnEncrypted = ssnEncrypted,
            ssnLast4 = ssnLast4,
        )
    }

    suspend fun createInTransaction(
        companyId: UUID,
        employeeNumber: String,
        firstName: String,
        lastName: String,
        email: String?,
        phone: String?,
        payType: EmployeePayType? = null,
        salaryAmount: BigDecimal? = null,
        payFrequency: EmployeePayFrequency? = null,
        hourlyRate: BigDecimal? = null,
        ssnEncrypted: String? = null,
        ssnLast4: String? = null,
        accessStatus: EmployeeAccessStatus =
            EmployeeAccessStatus.PENDING,
    ): Employee {

        val id =
            UUID.randomUUID()

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        EmployeesTable.insert {
            it[EmployeesTable.id] =
                id

            it[EmployeesTable.companyId] =
                companyId

            it[EmployeesTable.employeeNumber] =
                employeeNumber

            it[EmployeesTable.firstName] =
                firstName

            it[EmployeesTable.lastName] =
                lastName

            it[EmployeesTable.email] =
                email

            it[EmployeesTable.phone] =
                phone

            it[EmployeesTable.payType] =
                payType?.name

            it[EmployeesTable.salaryAmount] =
                salaryAmount

            it[EmployeesTable.payFrequency] =
                payFrequency?.name

            it[EmployeesTable.hourlyRate] =
                hourlyRate

            it[EmployeesTable.ssnEncrypted] =
                ssnEncrypted

            it[EmployeesTable.ssnLast4] =
                ssnLast4

            it[EmployeesTable.status] =
                EmployeeStatus.ACTIVE.name

            it[EmployeesTable.accessStatus] =
                accessStatus.name

            it[EmployeesTable.authSubject] =
                null

            it[EmployeesTable.version] =
                0

            it[EmployeesTable.isDeleted] =
                false

            it[EmployeesTable.createdAt] =
                now

            it[EmployeesTable.updatedAt] =
                now
        }

        return Employee(
            id =
                id,

            companyId =
                companyId,

            employeeNumber =
                employeeNumber,

            firstName =
                firstName,

            lastName =
                lastName,

            email =
                email,

            phone =
                phone,

            payType =
                payType,

            salaryAmount =
                salaryAmount,

            payFrequency =
                payFrequency,

            hourlyRate =
                hourlyRate,

            socialSecurityLast4 =
                ssnLast4,

            status =
                EmployeeStatus.ACTIVE,

            accessStatus =
                accessStatus,

            authSubject =
                null,

            version =
                0,

            isDeleted =
                false,

            createdAt =
                now.toInstant(),

            updatedAt =
                now.toInstant(),
        )
    }

    suspend fun findById(
        id: UUID,
    ): Employee? = dbQuery {

        EmployeesTable
            .selectAll()
            .where {
                (
                        EmployeesTable.id eq
                                id
                        ) and
                        (
                                EmployeesTable.isDeleted eq
                                        false
                                )
            }
            .singleOrNull()
            ?.toEmployee()
    }

    suspend fun findAllByCompany(
        companyId: UUID,
    ): List<Employee> = dbQuery {

        EmployeesTable
            .selectAll()
            .where {
                (
                        EmployeesTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeesTable.isDeleted eq
                                        false
                                )
            }
            .map {
                it.toEmployee()
            }
    }

    suspend fun findByEmployeeNumber(
        companyId: UUID,
        employeeNumber: String,
    ): Employee? = dbQuery {

        EmployeesTable
            .selectAll()
            .where {
                (
                        EmployeesTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeesTable.employeeNumber eq
                                        employeeNumber
                                ) and
                        (
                                EmployeesTable.isDeleted eq
                                        false
                                )
            }
            .singleOrNull()
            ?.toEmployee()
    }

    suspend fun findByEmail(
        companyId: UUID,
        email: String,
    ): Employee? = dbQuery {

        EmployeesTable
            .selectAll()
            .where {
                (
                        EmployeesTable.companyId eq
                                companyId
                        ) and
                        (
                                EmployeesTable.email eq
                                        email
                                ) and
                        (
                                EmployeesTable.isDeleted eq
                                        false
                                )
            }
            .singleOrNull()
            ?.toEmployee()
    }

    suspend fun update(
        id: UUID,
        employeeNumber: String?,
        firstName: String?,
        lastName: String?,
        email: String?,
        phone: String?,
        status: EmployeeStatus?,

        payType: EmployeePayType?,
        salaryAmount: BigDecimal?,
        payFrequency:
        EmployeePayFrequency?,
        hourlyRate: BigDecimal?,

        ssnEncrypted: String?,
        ssnLast4: String?,
    ): Employee? = dbQuery {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        val updatedRows =
            EmployeesTable.update(
                where = {
                    (
                            EmployeesTable.id eq
                                    id
                            ) and
                            (
                                    EmployeesTable.isDeleted eq
                                            false
                                    )
                }
            ) {
                employeeNumber
                    ?.let { value ->
                        it[
                            EmployeesTable
                                .employeeNumber
                        ] =
                            value
                    }

                firstName
                    ?.let { value ->
                        it[
                            EmployeesTable
                                .firstName
                        ] =
                            value
                    }

                lastName
                    ?.let { value ->
                        it[
                            EmployeesTable
                                .lastName
                        ] =
                            value
                    }

                email
                    ?.let { value ->
                        it[
                            EmployeesTable.email
                        ] =
                            value
                    }

                phone
                    ?.let { value ->
                        it[
                            EmployeesTable.phone
                        ] =
                            value
                    }

                status
                    ?.let { value ->
                        it[
                            EmployeesTable.status
                        ] =
                            value.name
                    }

                /*
                 * Compensation is always
                 * written as a unit.
                 */
                it[EmployeesTable.payType] =
                    payType?.name

                it[
                    EmployeesTable
                        .salaryAmount
                ] =
                    salaryAmount

                it[
                    EmployeesTable
                        .payFrequency
                ] =
                    payFrequency?.name

                it[
                    EmployeesTable
                        .hourlyRate
                ] =
                    hourlyRate

                /*
                 * SSN only changes if a new
                 * one was provided.
                 */
                if (
                    ssnEncrypted != null &&
                    ssnLast4 != null
                ) {
                    it[
                        EmployeesTable
                            .ssnEncrypted
                    ] =
                        ssnEncrypted

                    it[
                        EmployeesTable
                            .ssnLast4
                    ] =
                        ssnLast4
                }

                it[EmployeesTable.version] =
                    EmployeesTable.version +
                            1L

                it[EmployeesTable.updatedAt] =
                    now
            }

        if (updatedRows == 0) {
            null
        } else {
            EmployeesTable
                .selectAll()
                .where {
                    EmployeesTable.id eq
                            id
                }
                .singleOrNull()
                ?.toEmployee()
        }
    }

    private fun ResultRow.toEmployee():
            Employee =
        Employee(
            id =
                this[
                    EmployeesTable.id
                ],

            companyId =
                this[
                    EmployeesTable.companyId
                ],

            employeeNumber =
                this[
                    EmployeesTable
                        .employeeNumber
                ],

            firstName =
                this[
                    EmployeesTable.firstName
                ],

            lastName =
                this[
                    EmployeesTable.lastName
                ],

            email =
                this[
                    EmployeesTable.email
                ],

            phone =
                this[
                    EmployeesTable.phone
                ],

            status =
                EmployeeStatus.valueOf(
                    this[
                        EmployeesTable.status
                    ]
                ),

            accessStatus =
                EmployeeAccessStatus.valueOf(
                    this[
                        EmployeesTable
                            .accessStatus
                    ]
                ),

            authSubject =
                this[
                    EmployeesTable.authSubject
                ],

            version =
                this[
                    EmployeesTable.version
                ],

            isDeleted =
                this[
                    EmployeesTable.isDeleted
                ],

            payType =
                this[
                    EmployeesTable.payType
                ]
                    ?.let(
                        EmployeePayType::valueOf
                    ),

            salaryAmount =
                this[
                    EmployeesTable.salaryAmount
                ],

            payFrequency =
                this[
                    EmployeesTable.payFrequency
                ]
                    ?.let(
                        EmployeePayFrequency::valueOf
                    ),

            hourlyRate =
                this[
                    EmployeesTable.hourlyRate
                ],

            socialSecurityLast4 =
                this[
                    EmployeesTable.ssnLast4
                ],

            createdAt =
                this[
                    EmployeesTable.createdAt
                ]
                    .toInstant(),

            updatedAt =
                this[
                    EmployeesTable.updatedAt
                ]
                    .toInstant(),
        )

    suspend fun updateAccessStatus(
        id: UUID,
        accessStatus:
        EmployeeAccessStatus,
    ): Employee? = dbQuery {
        updateAccessStatusInTransaction(
            id = id,
            accessStatus = accessStatus,
        )
    }

    fun updateAccessStatusInTransaction(
        id: UUID,
        accessStatus:
        EmployeeAccessStatus,
    ): Employee? {

        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        val updatedRows =
            EmployeesTable.update(
                where = {
                    (
                            EmployeesTable.id eq
                                    id
                            ) and
                            (
                                    EmployeesTable.isDeleted eq
                                            false
                                    )
                }
            ) {
                it[
                    EmployeesTable
                        .accessStatus
                ] =
                    accessStatus.name

                it[
                    EmployeesTable.updatedAt
                ] =
                    now
            }

        if (updatedRows == 0) {
            return null
        }

        return EmployeesTable
            .selectAll()
            .where {
                EmployeesTable.id eq
                        id
            }
            .singleOrNull()
            ?.toEmployee()
    }

    suspend fun findAllByCompanyAndIds(
        companyId: UUID,
        employeeIds: List<UUID>,
        includeEmployeeId: UUID,
    ): List<Employee> = dbQuery {

        if (employeeIds.isEmpty()) {
            return@dbQuery EmployeesTable
                .selectAll()
                .where {
                    (
                            EmployeesTable.companyId eq
                                    companyId
                            ) and
                            (
                                    EmployeesTable.id eq
                                            includeEmployeeId
                                    ) and
                            (
                                    EmployeesTable.isDeleted eq
                                            false
                                    )
                }
                .map {
                    it.toEmployee()
                }
        }

        EmployeesTable
            .selectAll()
            .where {
                (
                        EmployeesTable.companyId eq
                                companyId
                        ) and
                        (
                                (
                                        EmployeesTable.id inList
                                                employeeIds
                                        ) or
                                        (
                                                EmployeesTable.id eq
                                                        includeEmployeeId
                                                )
                                ) and
                        (
                                EmployeesTable.isDeleted eq
                                        false
                                )
            }
            .map {
                it.toEmployee()
            }
    }
    
    suspend fun findAllByCompanyAndIds(
        companyId: UUID,
        employeeIds: List<UUID>,
    ): List<Employee> =
        dbQuery {

            if (employeeIds.isEmpty()) {
                return@dbQuery emptyList()
            }

            EmployeesTable
                .selectAll()
                .where {
                    (
                            EmployeesTable.companyId eq
                                    companyId
                            ) and
                            (
                                    EmployeesTable.id inList
                                            employeeIds
                                    ) and
                            (
                                    EmployeesTable.isDeleted eq
                                            false
                                    )
                }
                .map {
                    it.toEmployee()
                }
        }

    suspend fun findByIdAndCompany(
        id: UUID,
        companyId: UUID,
    ): Employee? =
        dbQuery {
            EmployeesTable
                .selectAll()
                .where {
                    (
                            EmployeesTable.id eq
                                    id
                            ) and
                            (
                                    EmployeesTable.companyId eq
                                            companyId
                                    ) and
                            (
                                    EmployeesTable.isDeleted eq
                                            false
                                    )
                }
                .singleOrNull()
                ?.toEmployee()
        }
}