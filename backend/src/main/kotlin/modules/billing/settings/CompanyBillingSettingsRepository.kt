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
    val logoUrl: String?,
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
        logoUrl = logoUrl,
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

            find(connection, companyId)
                ?: error("Company Billing Settings could not be created.")
        }
    }

    suspend fun update(
        companyId: UUID,
        request: UpdateCompanyBillingSettingsRequest,
    ): CompanyBillingSettingsSnapshot = dbQuery {
        val connection = currentConnection()

        // Make sure the row exists for companies provisioned before V100.
        find(connection, companyId) ?: run {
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
                logo_url = ?,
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
            statement.setString(index++, request.logoUrl.clean())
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
        logoUrl = getString("logo_url"),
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
