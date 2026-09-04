package com.modules.billing.invoice

import com.database.dbQuery
import com.modules.contract.InvoiceGenerationFrequency
import com.modules.contract.InvoiceGenerationMode
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Read-side repository for Invoice Generation.
 *
 * This repository replaces the data-retrieval responsibilities that existed in
 * the legacy Stored Procedures:
 *
 * - GetClientsForInvoices
 * - GetPostLocationsForClient
 * - GetInvoiceShifts
 * - GetAdditionalItemsForInvoice
 *
 * No invoice is created here and no Shift Hours period is marked processed.
 * Persistence happens later in InvoiceGenerationService inside one transaction.
 */
class InvoiceGenerationRepository {

    /**
     * Finds Client/Contract combinations whose active Contract Version matches
     * the requested Invoice Generation Frequency.
     *
     * GuardCommand currently treats Contract as Client-level configuration.
     */
    suspend fun findEligibleClients(
        companyId: UUID,
        frequency: InvoiceGenerationFrequency,
    ): List<InvoiceGenerationClient> = dbQuery {
        val connection = currentConnection()

        val sql =
            """
            SELECT
                c.id AS client_id,
                c.code AS client_code,
                c.name AS client_name,

                ct.id AS contract_id,
                ct.contract_number,
                ct.name AS contract_name,

                cv.id AS contract_version_id,
                cv.version AS contract_version,
                cv.invoice_generation_frequency,
                cv.invoice_generation_mode,
                cv.overtime_multiplier,
                cv.double_time_multiplier,
                cv.effective_date
            FROM clients c
            INNER JOIN contracts ct
                ON ct.client_id = c.id
               AND ct.company_id = c.company_id
            INNER JOIN contract_versions cv
                ON cv.contract_id = ct.id
               AND cv.company_id = ct.company_id
               AND cv.status = 'ACTIVE'
            WHERE c.company_id = ?
              AND c.status = 'ACTIVE'
              AND cv.invoice_generation_frequency = ?
            ORDER BY c.name, ct.contract_number
            """.trimIndent()

        connection.prepareStatement(sql).use { statement ->
            statement.setObject(1, companyId)
            statement.setString(2, frequency.name)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(result.toGenerationClient())
                    }
                }
            }
        }
    }

    /**
     * Finds Locations/Sites that currently have unprocessed BILLING hours for a
     * Client during the requested local Shift-date range.
     *
     * Location is the source of bill rate, PO number and sales tax.
     */
    suspend fun findBillableLocationSites(
        companyId: UUID,
        clientId: UUID,
        periodFrom: LocalDate,
        periodTo: LocalDate,
    ): List<InvoiceGenerationLocationSite> = dbQuery {
        require(!periodTo.isBefore(periodFrom)) {
            "periodTo cannot be before periodFrom."
        }

        val connection = currentConnection()

        val sql =
            """
            SELECT DISTINCT
                l.id AS location_id,
                l.name AS location_name,

                s.id AS site_id,
                s.name AS site_name,

                l.address_line_1,
                l.address_line_2,
                l.city,
                l.state,
                l.postal_code,
                l.country,

                l.bill_rate,
                l.purchase_order_number,
                l.sales_tax_rate
            FROM shift_hours_calculation shc
            INNER JOIN shift_hours_calculation_period p
                ON p.calculation_id = shc.id
               AND p.is_processed = FALSE
            INNER JOIN shifts sh
                ON sh.id = shc.shift_id
               AND sh.company_id = shc.company_id
            INNER JOIN locations l
                ON l.id = sh.location_id
               AND l.company_id = sh.company_id
            LEFT JOIN sites s
                ON s.id = sh.site_id
               AND s.company_id = sh.company_id
            WHERE shc.company_id = ?
              AND shc.timeline = 'BILLING'
              AND sh.client_id = ?
              AND sh.lifecycle_status <> 'CANCELLED'
              AND CAST(sh.start_local_datetime AS DATE) BETWEEN ? AND ?
            ORDER BY l.name, s.name NULLS FIRST
            """.trimIndent()

        connection.prepareStatement(sql).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, clientId)
            statement.setObject(3, periodFrom)
            statement.setObject(4, periodTo)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(result.toLocationSite())
                    }
                }
            }
        }
    }

    /**
     * Reads all billable Shifts for one Client and date range.
     *
     * Only BILLING timeline periods with is_processed = FALSE are included.
     * The query intentionally returns one row per Shift/period; Kotlin groups
     * those rows into InvoiceGenerationShift objects.
     */
    suspend fun findBillableShifts(
        companyId: UUID,
        clientId: UUID,
        periodFrom: LocalDate,
        periodTo: LocalDate,
        locationIds: Set<UUID> = emptySet(),
        siteIds: Set<UUID> = emptySet(),
    ): List<InvoiceGenerationShift> = dbQuery {
        require(!periodTo.isBefore(periodFrom)) {
            "periodTo cannot be before periodFrom."
        }

        val connection = currentConnection()

        val locationFilter =
            if (locationIds.isEmpty()) {
                ""
            } else {
                " AND sh.location_id IN (${placeholders(locationIds.size)})"
            }

        val siteFilter =
            if (siteIds.isEmpty()) {
                ""
            } else {
                " AND sh.site_id IN (${placeholders(siteIds.size)})"
            }

        val sql =
            """
            SELECT
                sh.id AS shift_id,
                sh.company_id,
                sh.client_id,

                sh.location_id,
                l.name AS location_name,

                sh.site_id,
                s.name AS site_name,

                l.address_line_1,
                l.address_line_2,
                l.city,
                l.state,
                l.postal_code,
                l.country,

                l.bill_rate,
                l.purchase_order_number,
                l.sales_tax_rate,

                sh.employee_id,
                CASE
                    WHEN e.id IS NULL THEN NULL
                    ELSE TRIM(CONCAT(e.first_name, ' ', e.last_name))
                END AS employee_name,

                sh.start_local_datetime,
                sh.end_local_datetime,
                sh.billing_clockin_utc,
                sh.billing_clockout_utc,
                sh.billable_ot,

                p.id AS period_id,
                p.sequence AS period_sequence,
                p.start_utc AS period_start_utc,
                p.end_utc AS period_end_utc,

                COALESCE(SUM(CASE WHEN h.type IN ('REGULAR', 'BASE') THEN h.hours ELSE 0 END), 0) AS regular_hours,
                COALESCE(SUM(CASE WHEN h.type = 'OT' THEN h.hours ELSE 0 END), 0) AS overtime_hours,
                COALESCE(SUM(CASE WHEN h.type = 'DBL' THEN h.hours ELSE 0 END), 0) AS double_time_hours,
                COALESCE(SUM(CASE WHEN h.type = 'HOLIDAY' THEN h.hours ELSE 0 END), 0) AS holiday_hours
            FROM shift_hours_calculation shc
            INNER JOIN shift_hours_calculation_period p
                ON p.calculation_id = shc.id
               AND p.is_processed = FALSE
            INNER JOIN shift_hours_calculation_period_hours h
                ON h.period_id = p.id
            INNER JOIN shifts sh
                ON sh.id = shc.shift_id
               AND sh.company_id = shc.company_id
            INNER JOIN locations l
                ON l.id = sh.location_id
               AND l.company_id = sh.company_id
            LEFT JOIN sites s
                ON s.id = sh.site_id
               AND s.company_id = sh.company_id
            LEFT JOIN employees e
                ON e.id = sh.employee_id
               AND e.company_id = sh.company_id
               AND e.is_deleted = FALSE
            WHERE shc.company_id = ?
              AND shc.timeline = 'BILLING'
              AND sh.client_id = ?
              AND sh.lifecycle_status <> 'CANCELLED'
              AND CAST(sh.start_local_datetime AS DATE) BETWEEN ? AND ?
              $locationFilter
              $siteFilter
            GROUP BY
                sh.id,
                sh.company_id,
                sh.client_id,

                sh.location_id,
                l.name,

                sh.site_id,
                s.name,

                l.address_line_1,
                l.address_line_2,
                l.city,
                l.state,
                l.postal_code,
                l.country,

                l.bill_rate,
                l.purchase_order_number,
                l.sales_tax_rate,

                sh.employee_id,
                e.id,
                e.first_name,
                e.last_name,

                sh.start_local_datetime,
                sh.end_local_datetime,
                sh.billing_clockin_utc,
                sh.billing_clockout_utc,
                sh.billable_ot,

                p.id,
                p.sequence,
                p.start_utc,
                p.end_utc
            ORDER BY
                l.name,
                s.name NULLS FIRST,
                sh.start_local_datetime,
                sh.id,
                p.sequence
            """.trimIndent()

        connection.prepareStatement(sql).use { statement ->
            var index = 1

            statement.setObject(index++, companyId)
            statement.setObject(index++, clientId)
            statement.setObject(index++, periodFrom)
            statement.setObject(index++, periodTo)

            locationIds.forEach {
                statement.setObject(index++, it)
            }

            siteIds.forEach {
                statement.setObject(index++, it)
            }

            statement.executeQuery().use { result ->
                val rows = mutableListOf<ShiftPeriodRow>()

                while (result.next()) {
                    rows += result.toShiftPeriodRow()
                }

                rows
                    .groupBy { it.shiftId }
                    .values
                    .map { shiftRows ->
                        shiftRows.toGenerationShift()
                    }
            }
        }
    }

    /**
     * Returns the Location-scoped Additional Items configured on one Contract
     * Version.
     *
     * Legacy rows without Location are intentionally excluded. They must be
     * assigned to a Location in the Contract Draft before they can be billed.
     */
    suspend fun findAdditionalItems(
        companyId: UUID,
        contractVersionId: UUID,
        locationIds: Set<UUID> = emptySet(),
    ): List<InvoiceGenerationAdditionalItem> = dbQuery {
        val connection = currentConnection()

        val locationFilter =
            if (locationIds.isEmpty()) {
                ""
            } else {
                " AND cai.location_id IN (${placeholders(locationIds.size)})"
            }

        val sql =
            """
            SELECT
                cai.id AS contract_additional_item_id,
                cai.contract_version_id,

                cai.location_id,
                cai.location_name,

                cai.additional_item_id,
                cai.item_name,
                cai.item_description,
                cai.quantity,
                cai.unit_price
            FROM contract_additional_items cai
            WHERE cai.company_id = ?
              AND cai.contract_version_id = ?
              AND cai.location_id IS NOT NULL
              $locationFilter
            ORDER BY cai.location_name, cai.item_name
            """.trimIndent()

        connection.prepareStatement(sql).use { statement ->
            var index = 1

            statement.setObject(index++, companyId)
            statement.setObject(index++, contractVersionId)

            locationIds.forEach {
                statement.setObject(index++, it)
            }

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(result.toAdditionalItem())
                    }
                }
            }
        }
    }

    private fun currentConnection(): Connection =
        TransactionManager.current()
            .connection
            .connection as Connection

    private fun placeholders(count: Int): String =
        List(count) { "?" }
            .joinToString(",")

    private fun ResultSet.toGenerationClient() =
        InvoiceGenerationClient(
            clientId = getObject("client_id", UUID::class.java),
            clientCode = getString("client_code"),
            clientName = getString("client_name"),
            contractId = getObject("contract_id", UUID::class.java),
            contractNumber = getString("contract_number"),
            contractName = getString("contract_name"),
            contractVersionId = getObject("contract_version_id", UUID::class.java),
            contractVersion = getInt("contract_version"),
            invoiceGenerationFrequency =
                InvoiceGenerationFrequency.valueOf(
                    getString("invoice_generation_frequency")
                ),
            invoiceGenerationMode =
                InvoiceGenerationMode.valueOf(
                    getString("invoice_generation_mode")
                ),
            overtimeMultiplier = getBigDecimal("overtime_multiplier"),
            doubleTimeMultiplier = getBigDecimal("double_time_multiplier"),
            effectiveDate = getObject("effective_date", LocalDate::class.java),
        )

    private fun ResultSet.toLocationSite() =
        InvoiceGenerationLocationSite(
            locationId = getObject("location_id", UUID::class.java),
            locationName = getString("location_name"),
            siteId = getObject("site_id", UUID::class.java),
            siteName = getString("site_name"),
            addressLine1 = getString("address_line_1"),
            addressLine2 = getString("address_line_2"),
            city = getString("city"),
            state = getString("state"),
            postalCode = getString("postal_code"),
            country = getString("country"),
            billRate = getBigDecimal("bill_rate"),
            purchaseOrderNumber = getString("purchase_order_number"),
            salesTaxRate =
                getBigDecimal("sales_tax_rate")
                    ?: BigDecimal.ZERO,
        )

    private fun ResultSet.toShiftPeriodRow() =
        ShiftPeriodRow(
            shiftId = getObject("shift_id", UUID::class.java),
            companyId = getObject("company_id", UUID::class.java),
            clientId = getObject("client_id", UUID::class.java),

            location =
                InvoiceGenerationLocationSite(
                    locationId = getObject("location_id", UUID::class.java),
                    locationName = getString("location_name"),
                    siteId = getObject("site_id", UUID::class.java),
                    siteName = getString("site_name"),
                    addressLine1 = getString("address_line_1"),
                    addressLine2 = getString("address_line_2"),
                    city = getString("city"),
                    state = getString("state"),
                    postalCode = getString("postal_code"),
                    country = getString("country"),
                    billRate = getBigDecimal("bill_rate"),
                    purchaseOrderNumber = getString("purchase_order_number"),
                    salesTaxRate =
                        getBigDecimal("sales_tax_rate")
                            ?: BigDecimal.ZERO,
                ),

            employeeId = getObject("employee_id", UUID::class.java),
            employeeName = getString("employee_name"),

            shiftStartLocal =
                getTimestamp("start_local_datetime")
                    .toLocalDateTime(),

            shiftEndLocal =
                getTimestamp("end_local_datetime")
                    .toLocalDateTime(),

            billingClockInUtc =
                getObject(
                    "billing_clockin_utc",
                    OffsetDateTime::class.java,
                )
                    ?.toInstant(),

            billingClockOutUtc =
                getObject(
                    "billing_clockout_utc",
                    OffsetDateTime::class.java,
                )
                    ?.toInstant(),

            billableOt = getBoolean("billable_ot"),

            period =
                InvoiceGenerationPeriod(
                    periodId =
                        getObject(
                            "period_id",
                            UUID::class.java,
                        ),
                    sequence =
                        getInt(
                            "period_sequence"
                        ),
                    startUtc =
                        getObject(
                            "period_start_utc",
                            OffsetDateTime::class.java,
                        )
                            .toInstant(),
                    endUtc =
                        getObject(
                            "period_end_utc",
                            OffsetDateTime::class.java,
                        )
                            .toInstant(),
                    regularHours =
                        getBigDecimal(
                            "regular_hours"
                        )
                            ?: BigDecimal.ZERO,
                    overtimeHours =
                        getBigDecimal(
                            "overtime_hours"
                        )
                            ?: BigDecimal.ZERO,
                    doubleTimeHours =
                        getBigDecimal(
                            "double_time_hours"
                        )
                            ?: BigDecimal.ZERO,
                    holidayHours =
                        getBigDecimal(
                            "holiday_hours"
                        )
                            ?: BigDecimal.ZERO,
                ),
        )

    private fun ResultSet.toAdditionalItem() =
        InvoiceGenerationAdditionalItem(
            contractAdditionalItemId =
                getObject(
                    "contract_additional_item_id",
                    UUID::class.java,
                ),
            contractVersionId =
                getObject(
                    "contract_version_id",
                    UUID::class.java,
                ),
            locationId =
                getObject(
                    "location_id",
                    UUID::class.java,
                ),
            locationName =
                getString(
                    "location_name"
                ),
            additionalItemId =
                getObject(
                    "additional_item_id",
                    UUID::class.java,
                ),
            itemName = getString("item_name"),
            itemDescription =
                getString(
                    "item_description"
                ),
            quantity = getInt("quantity"),
            unitPrice =
                getBigDecimal("unit_price"),
        )

    private fun List<ShiftPeriodRow>.toGenerationShift(): InvoiceGenerationShift {
        val first = first()

        return InvoiceGenerationShift(
            shiftId = first.shiftId,
            companyId = first.companyId,
            clientId = first.clientId,
            location = first.location,
            employeeId = first.employeeId,
            employeeName = first.employeeName,
            shiftStartLocal = first.shiftStartLocal,
            shiftEndLocal = first.shiftEndLocal,
            billingClockInUtc = first.billingClockInUtc,
            billingClockOutUtc = first.billingClockOutUtc,
            billableOt = first.billableOt,
            periods =
                sortedBy {
                    it.period.sequence
                }
                    .map {
                        it.period
                    },
        )
    }

    private data class ShiftPeriodRow(
        val shiftId: UUID,
        val companyId: UUID,
        val clientId: UUID,

        val location: InvoiceGenerationLocationSite,

        val employeeId: UUID?,
        val employeeName: String?,

        val shiftStartLocal: java.time.LocalDateTime,
        val shiftEndLocal: java.time.LocalDateTime,

        val billingClockInUtc: java.time.Instant?,
        val billingClockOutUtc: java.time.Instant?,

        val billableOt: Boolean,

        val period: InvoiceGenerationPeriod,
    )
}
