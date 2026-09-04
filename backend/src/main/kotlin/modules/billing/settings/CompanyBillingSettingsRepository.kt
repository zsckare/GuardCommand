package com.modules.billing.settings

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.sql.ResultSet
import java.util.UUID

data class CompanyBillingSettingsSnapshot(
    val id: UUID,
    val companyId: UUID,
    val legalName: String?,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,
    val phone: String?,
    val billingEmail: String?,
    val logoStorageKey: String?,
    val logoFileName: String?,
    val logoMimeType: String?,
    val logoFileSizeBytes: Long?,
    val invoicePrefix: String,
    val defaultDueDays: Int,
    val invoiceFooter: String?,
    val paymentInstructions: String?,
) {
    fun toResponse() = CompanyBillingSettingsResponse(
        id = id.toString(),
        companyId = companyId.toString(),
        legalName = legalName,
        addressLine1 = addressLine1,
        addressLine2 = addressLine2,
        city = city,
        state = state,
        postalCode = postalCode,
        country = country,
        phone = phone,
        billingEmail = billingEmail,
        hasLogo = !logoStorageKey.isNullOrBlank(),
        logoFileName = logoFileName,
        logoMimeType = logoMimeType,
        logoFileSizeBytes = logoFileSizeBytes,
        invoicePrefix = invoicePrefix,
        defaultDueDays = defaultDueDays,
        invoiceFooter = invoiceFooter,
        paymentInstructions = paymentInstructions,
    )
}

class CompanyBillingSettingsRepository {

    suspend fun getOrCreate(companyId: UUID): CompanyBillingSettingsSnapshot = dbQuery {
        val connection = currentConnection()
        find(connection, companyId) ?: run {
            createDefaults(connection, companyId)
            find(connection, companyId)
                ?: error("Company Billing Settings could not be created.")
        }
    }

    suspend fun update(
        companyId: UUID,
        request: UpdateCompanyBillingSettingsRequest,
    ): CompanyBillingSettingsSnapshot = dbQuery {
        val connection = currentConnection()
        if (find(connection, companyId) == null) {
            createDefaults(connection, companyId)
        }

        connection.prepareStatement(
            """
            UPDATE company_billing_settings
            SET
                legal_name = ?,
                address_line_1 = ?,
                address_line_2 = ?,
                city = ?,
                state = ?,
                postal_code = ?,
                country = ?,
                phone = ?,
                billing_email = ?,
                invoice_prefix = ?,
                default_due_days = ?,
                invoice_footer = ?,
                payment_instructions = ?,
                updated_at = NOW()
            WHERE company_id = ?
            """.trimIndent()
        ).use { statement ->
            var index = 1
            statement.setString(index++, request.legalName.clean())
            statement.setString(index++, request.addressLine1.clean())
            statement.setString(index++, request.addressLine2.clean())
            statement.setString(index++, request.city.clean())
            statement.setString(index++, request.state.clean())
            statement.setString(index++, request.postalCode.clean())
            statement.setString(index++, request.country.clean())
            statement.setString(index++, request.phone.clean())
            statement.setString(index++, request.billingEmail.clean())
            statement.setString(index++, request.invoicePrefix.trim().uppercase())
            statement.setInt(index++, request.defaultDueDays)
            statement.setString(index++, request.invoiceFooter.clean())
            statement.setString(index++, request.paymentInstructions.clean())
            statement.setObject(index++, companyId)
            check(statement.executeUpdate() == 1) {
                "Company Billing Settings could not be updated."
            }
        }

        find(connection, companyId)
            ?: error("Company Billing Settings were not found after update.")
    }

    suspend fun updateLogo(
        companyId: UUID,
        storageKey: String,
        fileName: String,
        mimeType: String,
        fileSizeBytes: Long,
    ): CompanyBillingSettingsSnapshot = dbQuery {
        val connection = currentConnection()
        if (find(connection, companyId) == null) {
            createDefaults(connection, companyId)
        }

        connection.prepareStatement(
            """
            UPDATE company_billing_settings
            SET
                logo_storage_key = ?,
                logo_file_name = ?,
                logo_mime_type = ?,
                logo_file_size_bytes = ?,
                logo_url = NULL,
                updated_at = NOW()
            WHERE company_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, storageKey)
            statement.setString(2, fileName)
            statement.setString(3, mimeType)
            statement.setLong(4, fileSizeBytes)
            statement.setObject(5, companyId)
            check(statement.executeUpdate() == 1) {
                "Company Billing logo could not be updated."
            }
        }

        find(connection, companyId)
            ?: error("Company Billing Settings were not found after logo update.")
    }

    suspend fun clearLogo(companyId: UUID): CompanyBillingSettingsSnapshot = dbQuery {
        val connection = currentConnection()
        if (find(connection, companyId) == null) {
            createDefaults(connection, companyId)
        }

        connection.prepareStatement(
            """
            UPDATE company_billing_settings
            SET
                logo_storage_key = NULL,
                logo_file_name = NULL,
                logo_mime_type = NULL,
                logo_file_size_bytes = NULL,
                logo_url = NULL,
                updated_at = NOW()
            WHERE company_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            check(statement.executeUpdate() == 1) {
                "Company Billing logo could not be removed."
            }
        }

        find(connection, companyId)
            ?: error("Company Billing Settings were not found after logo removal.")
    }

    private fun createDefaults(connection: Connection, companyId: UUID) {
        connection.prepareStatement(
            """
            INSERT INTO company_billing_settings (
                id, company_id, legal_name, invoice_prefix, default_due_days
            )
            SELECT ?, c.id, c.name, 'INV', 30
            FROM companies c
            WHERE c.id = ?
            ON CONFLICT (company_id) DO NOTHING
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, UUID.randomUUID())
            statement.setObject(2, companyId)
            statement.executeUpdate()
        }
    }

    private fun find(
        connection: Connection,
        companyId: UUID,
    ): CompanyBillingSettingsSnapshot? =
        connection.prepareStatement(
            """
            SELECT
                s.*,
                COALESCE(s.legal_name, c.name) AS effective_legal_name
            FROM company_billing_settings s
            INNER JOIN companies c ON c.id = s.company_id
            WHERE s.company_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result ->
                if (result.next()) result.toSnapshot() else null
            }
        }

    private fun ResultSet.toSnapshot() = CompanyBillingSettingsSnapshot(
        id = getObject("id", UUID::class.java),
        companyId = getObject("company_id", UUID::class.java),
        legalName = getString("effective_legal_name"),
        addressLine1 = getString("address_line_1"),
        addressLine2 = getString("address_line_2"),
        city = getString("city"),
        state = getString("state"),
        postalCode = getString("postal_code"),
        country = getString("country"),
        phone = getString("phone"),
        billingEmail = getString("billing_email"),
        logoStorageKey = getString("logo_storage_key"),
        logoFileName = getString("logo_file_name"),
        logoMimeType = getString("logo_mime_type"),
        logoFileSizeBytes = getObject("logo_file_size_bytes", java.lang.Long::class.java)?.toLong(),
        invoicePrefix = getString("invoice_prefix"),
        defaultDueDays = getInt("default_due_days"),
        invoiceFooter = getString("invoice_footer"),
        paymentInstructions = getString("payment_instructions"),
    )

    private fun currentConnection(): Connection =
        TransactionManager.current().connection.connection as Connection
}

private fun String?.clean(): String? =
    this?.trim()?.takeIf { it.isNotBlank() }
