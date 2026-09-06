package com.modules.compliance

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate
import java.util.UUID

class ComplianceRepository {
    suspend fun listTypes(companyId: UUID): List<CredentialTypeResponse> = dbQuery {
        currentConnection().prepareStatement(
            "SELECT * FROM compliance_credential_types WHERE company_id = ? ORDER BY name",
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toType()) } }
        }
    }

    suspend fun createType(
        companyId: UUID,
        name: String,
        description: String?,
        requiresExpiration: Boolean,
        warningDays: Int,
    ): CredentialTypeResponse = dbQuery {
        val connection = currentConnection()
        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO compliance_credential_types (
                id, company_id, name, description, requires_expiration, warning_days_before_expiration
            ) VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setString(3, name)
            statement.setString(4, description)
            statement.setBoolean(5, requiresExpiration)
            statement.setInt(6, warningDays)
            statement.executeUpdate()
        }
        findType(connection, companyId, id)!!
    }

    suspend fun listEmployeeCredentials(companyId: UUID, employeeId: UUID): List<EmployeeCredentialResponse> = dbQuery {
        currentConnection().prepareStatement(
            credentialSql("WHERE ec.company_id = ? AND ec.employee_id = ? ORDER BY ct.name"),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toCredential()) } }
        }
    }

    suspend fun createEmployeeCredential(
        companyId: UUID,
        actorEmployeeId: UUID,
        employeeId: UUID,
        credentialTypeId: UUID,
        credentialNumber: String?,
        issuedDate: LocalDate?,
        expirationDate: LocalDate?,
        issuingAuthority: String?,
        status: String,
        notes: String?,
    ): EmployeeCredentialResponse = dbQuery {
        val connection = currentConnection()
        val type = findType(connection, companyId, credentialTypeId)
            ?: throw IllegalArgumentException("Credential Type not found.")
        if (type.requiresExpiration && expirationDate == null) {
            throw IllegalArgumentException("${type.name} requires an expiration date.")
        }
        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO compliance_employee_credentials (
                id, company_id, employee_id, credential_type_id, credential_number,
                issued_date, expiration_date, issuing_authority, status, notes,
                created_by_employee_id
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            statement.setObject(4, credentialTypeId)
            statement.setString(5, credentialNumber)
            statement.setObject(6, issuedDate)
            statement.setObject(7, expirationDate)
            statement.setString(8, issuingAuthority)
            statement.setString(9, status)
            statement.setString(10, notes)
            statement.setObject(11, actorEmployeeId)
            statement.executeUpdate()
        }
        findCredential(connection, companyId, id)!!
    }

    suspend fun findCredentialDocument(
        companyId: UUID,
        credentialId: UUID,
    ): CredentialDocumentRecord? = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT id, storage_key, original_file_name, content_type
            FROM compliance_employee_credentials
            WHERE company_id = ?
              AND id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, credentialId)

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    CredentialDocumentRecord(
                        credentialId = result.getObject("id", UUID::class.java),
                        storageKey = result.getString("storage_key"),
                        originalFileName = result.getString("original_file_name"),
                        contentType = result.getString("content_type"),
                    )
                }
            }
        }
    }

    suspend fun attachCredentialDocument(
        companyId: UUID,
        credentialId: UUID,
        storageKey: String,
        originalFileName: String,
        contentType: String,
    ): EmployeeCredentialResponse? = dbQuery {
        val connection = currentConnection()

        connection.prepareStatement(
            """
            UPDATE compliance_employee_credentials
            SET storage_key = ?,
                original_file_name = ?,
                content_type = ?,
                updated_at = NOW()
            WHERE company_id = ?
              AND id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, storageKey)
            statement.setString(2, originalFileName)
            statement.setString(3, contentType)
            statement.setObject(4, companyId)
            statement.setObject(5, credentialId)

            if (statement.executeUpdate() == 0) {
                return@dbQuery null
            }
        }

        findCredential(connection, companyId, credentialId)
    }

    suspend fun clearCredentialDocument(
        companyId: UUID,
        credentialId: UUID,
    ): EmployeeCredentialResponse? = dbQuery {
        val connection = currentConnection()

        connection.prepareStatement(
            """
            UPDATE compliance_employee_credentials
            SET storage_key = NULL,
                original_file_name = NULL,
                content_type = NULL,
                updated_at = NOW()
            WHERE company_id = ?
              AND id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, credentialId)

            if (statement.executeUpdate() == 0) {
                return@dbQuery null
            }
        }

        findCredential(connection, companyId, credentialId)
    }

    suspend fun listRequirements(companyId: UUID, locationId: UUID?, siteId: UUID?): List<AssignmentRequirementResponse> = dbQuery {
        val connection = currentConnection()
        val sql = when {
            siteId != null -> requirementSql("WHERE ar.company_id = ? AND (ar.site_id = ? OR (ar.site_id IS NULL AND ar.location_id = (SELECT location_id FROM sites WHERE id = ? AND company_id = ?))) ORDER BY CASE WHEN ar.site_id IS NULL THEN 0 ELSE 1 END, ct.name")
            locationId != null -> requirementSql("WHERE ar.company_id = ? AND ar.location_id = ? AND ar.site_id IS NULL ORDER BY ct.name")
            else -> requirementSql("WHERE ar.company_id = ? ORDER BY ct.name")
        }
        connection.prepareStatement(sql).use { statement ->
            statement.setObject(1, companyId)
            if (siteId != null) {
                statement.setObject(2, siteId)
                statement.setObject(3, siteId)
                statement.setObject(4, companyId)
            } else if (locationId != null) {
                statement.setObject(2, locationId)
            }
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toRequirement()) } }
        }
    }

    suspend fun createRequirement(
        companyId: UUID,
        actorEmployeeId: UUID,
        credentialTypeId: UUID,
        locationId: UUID?,
        siteId: UUID?,
        level: String,
    ): AssignmentRequirementResponse = dbQuery {
        val connection = currentConnection()
        if (findType(connection, companyId, credentialTypeId) == null) throw IllegalArgumentException("Credential Type not found.")
        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO compliance_assignment_requirements (
                id, company_id, credential_type_id, location_id, site_id,
                requirement_level, created_by_employee_id
            ) VALUES (?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, credentialTypeId)
            statement.setObject(4, locationId)
            statement.setObject(5, siteId)
            statement.setString(6, level)
            statement.setObject(7, actorEmployeeId)
            statement.executeUpdate()
        }
        findRequirement(connection, companyId, id)!!
    }

    suspend fun missingRequiredCredentials(
        companyId: UUID,
        employeeId: UUID,
        locationId: UUID,
        siteId: UUID?,
        shiftDate: LocalDate,
    ): List<MissingCredentialReason> = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            WITH required AS (
                SELECT DISTINCT ar.credential_type_id
                FROM compliance_assignment_requirements ar
                WHERE ar.company_id = ?
                  AND ar.requirement_level = 'REQUIRED'
                  AND (
                    (ar.site_id IS NULL AND ar.location_id = ?)
                    OR ar.site_id = ?
                  )
            )
            SELECT r.credential_type_id, ct.name,
                   CASE
                     WHEN NOT EXISTS (
                       SELECT 1 FROM compliance_employee_credentials ec
                       WHERE ec.company_id = ? AND ec.employee_id = ?
                         AND ec.credential_type_id = r.credential_type_id
                         AND ec.status = 'ACTIVE'
                     ) THEN 'MISSING_CREDENTIAL'
                     ELSE 'CREDENTIAL_EXPIRED'
                   END AS reason
            FROM required r
            JOIN compliance_credential_types ct ON ct.id = r.credential_type_id
            WHERE NOT EXISTS (
                SELECT 1
                FROM compliance_employee_credentials ec
                WHERE ec.company_id = ?
                  AND ec.employee_id = ?
                  AND ec.credential_type_id = r.credential_type_id
                  AND ec.status = 'ACTIVE'
                  AND (ec.expiration_date IS NULL OR ec.expiration_date >= ?)
            )
            ORDER BY ct.name
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, locationId)
            statement.setObject(3, siteId)
            statement.setObject(4, companyId)
            statement.setObject(5, employeeId)
            statement.setObject(6, companyId)
            statement.setObject(7, employeeId)
            statement.setObject(8, shiftDate)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            MissingCredentialReason(
                                credentialTypeId = result.getObject("credential_type_id", UUID::class.java).toString(),
                                credentialTypeName = result.getString("name"),
                                reason = result.getString("reason"),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun dashboard(companyId: UUID): ComplianceDashboardResponse = dbQuery {
        val connection = currentConnection()
        val issues = connection.prepareStatement(
            """
            SELECT e.id AS employee_id, CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
                   ct.id AS credential_type_id, ct.name AS credential_type_name,
                   ec.expiration_date,
                   CASE
                     WHEN ec.expiration_date < CURRENT_DATE THEN 'EXPIRED'
                     WHEN ec.expiration_date <= CURRENT_DATE + 7 THEN 'EXPIRING_7_DAYS'
                     WHEN ec.expiration_date <= CURRENT_DATE + 30 THEN 'EXPIRING_30_DAYS'
                     WHEN ec.expiration_date <= CURRENT_DATE + 90 THEN 'EXPIRING_90_DAYS'
                     ELSE 'OK'
                   END AS issue
            FROM compliance_employee_credentials ec
            JOIN employees e ON e.id = ec.employee_id
            JOIN compliance_credential_types ct ON ct.id = ec.credential_type_id
            WHERE ec.company_id = ? AND ec.status = 'ACTIVE' AND ec.expiration_date IS NOT NULL
              AND ec.expiration_date <= CURRENT_DATE + 90
            ORDER BY ec.expiration_date, employee_name
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            ComplianceIssueResponse(
                                employeeId = result.getObject("employee_id", UUID::class.java).toString(),
                                employeeName = result.getString("employee_name"),
                                credentialTypeId = result.getObject("credential_type_id", UUID::class.java).toString(),
                                credentialTypeName = result.getString("credential_type_name"),
                                issue = result.getString("issue"),
                                expirationDate = result.getObject("expiration_date", LocalDate::class.java)?.toString(),
                            ),
                        )
                    }
                }
            }
        }
        ComplianceDashboardResponse(
            expiredCount = issues.count { it.issue == "EXPIRED" },
            expiring7DaysCount = issues.count { it.issue == "EXPIRING_7_DAYS" },
            expiring30DaysCount = issues.count { it.issue == "EXPIRING_30_DAYS" },
            expiring90DaysCount = issues.count { it.issue == "EXPIRING_90_DAYS" },
            issues = issues,
        )
    }

    private fun findType(connection: Connection, companyId: UUID, id: UUID): CredentialTypeResponse? =
        connection.prepareStatement("SELECT * FROM compliance_credential_types WHERE company_id = ? AND id = ?").use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { result -> if (result.next()) result.toType() else null }
        }

    private fun findCredential(connection: Connection, companyId: UUID, id: UUID): EmployeeCredentialResponse? =
        connection.prepareStatement(credentialSql("WHERE ec.company_id = ? AND ec.id = ?")).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { result -> if (result.next()) result.toCredential() else null }
        }

    private fun findRequirement(connection: Connection, companyId: UUID, id: UUID): AssignmentRequirementResponse? =
        connection.prepareStatement(requirementSql("WHERE ar.company_id = ? AND ar.id = ?")).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { result -> if (result.next()) result.toRequirement() else null }
        }

    private fun credentialSql(where: String) =
        """
        SELECT ec.*, ct.name AS credential_type_name, ct.warning_days_before_expiration
        FROM compliance_employee_credentials ec
        JOIN compliance_credential_types ct ON ct.id = ec.credential_type_id
        $where
        """.trimIndent()

    private fun requirementSql(where: String) =
        """
        SELECT ar.*, ct.name AS credential_type_name
        FROM compliance_assignment_requirements ar
        JOIN compliance_credential_types ct ON ct.id = ar.credential_type_id
        $where
        """.trimIndent()

    private fun ResultSet.toType() = CredentialTypeResponse(
        id = getObject("id", UUID::class.java).toString(),
        name = getString("name"),
        description = getString("description"),
        requiresExpiration = getBoolean("requires_expiration"),
        warningDaysBeforeExpiration = getInt("warning_days_before_expiration"),
        active = getBoolean("active"),
    )

    private fun ResultSet.toCredential(): EmployeeCredentialResponse {
        val persisted = getString("status")
        val expiration = getObject("expiration_date", LocalDate::class.java)
        val warningDays = getInt("warning_days_before_expiration")
        val derived = when {
            persisted == "SUSPENDED" -> "SUSPENDED"
            expiration != null && expiration.isBefore(LocalDate.now()) -> "EXPIRED"
            expiration != null && !expiration.isAfter(LocalDate.now().plusDays(warningDays.toLong())) -> "EXPIRING_SOON"
            else -> "ACTIVE"
        }
        return EmployeeCredentialResponse(
            id = getObject("id", UUID::class.java).toString(),
            employeeId = getObject("employee_id", UUID::class.java).toString(),
            credentialTypeId = getObject("credential_type_id", UUID::class.java).toString(),
            credentialTypeName = getString("credential_type_name"),
            credentialNumber = getString("credential_number"),
            issuedDate = getObject("issued_date", LocalDate::class.java)?.toString(),
            expirationDate = expiration?.toString(),
            issuingAuthority = getString("issuing_authority"),
            status = derived,
            notes = getString("notes"),
            originalFileName = getString("original_file_name"),
            documentContentType = getString("content_type"),
            hasDocument = !getString("storage_key").isNullOrBlank(),
        )
    }

    private fun ResultSet.toRequirement() = AssignmentRequirementResponse(
        id = getObject("id", UUID::class.java).toString(),
        credentialTypeId = getObject("credential_type_id", UUID::class.java).toString(),
        credentialTypeName = getString("credential_type_name"),
        locationId = getObject("location_id", UUID::class.java)?.toString(),
        siteId = getObject("site_id", UUID::class.java)?.toString(),
        requirementLevel = getString("requirement_level"),
    )

    private fun currentConnection(): Connection = TransactionManager.current().connection.connection as Connection
}
