package com.modules.analytics

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.math.RoundingMode
import java.sql.Connection
import java.time.LocalDate
import java.util.UUID

private fun formatMoney(value: BigDecimal): String =
    value.setScale(2, RoundingMode.HALF_UP).toPlainString()

private fun formatHours(value: BigDecimal): String =
    value.setScale(2, RoundingMode.HALF_UP).toPlainString()

class ProfitabilityRepository {
    suspend fun report(
        companyId: UUID,
        from: LocalDate,
        to: LocalDate,
        clientId: UUID?,
        locationId: UUID?,
    ): ProfitabilityResponse = dbQuery {
        val connection = TransactionManager.current().connection.connection as Connection
        val values = linkedMapOf<Key, MutableMetrics>()

        loadRevenue(connection, companyId, from, to, clientId, locationId).forEach { row ->
            values.getOrPut(row.key) {
                MutableMetrics(row.clientName, row.locationName)
            }.apply {
                revenue += row.revenue
                hoursBilled += row.hours
            }
        }

        loadLabor(connection, companyId, from, to, clientId, locationId).forEach { row ->
            values.getOrPut(row.key) {
                MutableMetrics(row.clientName, row.locationName)
            }.apply {
                regularCost += row.regularCost
                overtimeCost += row.overtimeCost
                doubleTimeCost += row.doubleTimeCost
                holidayCost += row.holidayCost
                hoursPaid += row.hours
            }
        }

        val rows = values.entries
            .map { (key, metrics) -> metrics.toResponse(key) }
            .sortedByDescending { it.revenue.toBigDecimal() }

        val totalRevenue = rows.sumOf { it.revenue.toBigDecimal() }
        val regular = rows.sumOf { it.regularCost.toBigDecimal() }
        val overtime = rows.sumOf { it.overtimeCost.toBigDecimal() }
        val doubleTime = rows.sumOf { it.doubleTimeCost.toBigDecimal() }
        val totalLabor = rows.sumOf { it.laborCost.toBigDecimal() }
        val profit = totalRevenue - totalLabor
        val margin = if (totalRevenue.signum() == 0) {
            BigDecimal.ZERO
        } else {
            profit
                .multiply(BigDecimal("100"))
                .divide(totalRevenue, 2, RoundingMode.HALF_UP)
        }

        ProfitabilityResponse(
            from = from.toString(),
            to = to.toString(),
            revenue = formatMoney(totalRevenue),
            laborCost = formatMoney(totalLabor),
            regularCost = formatMoney(regular),
            overtimeCost = formatMoney(overtime),
            doubleTimeCost = formatMoney(doubleTime),
            grossProfit = formatMoney(profit),
            grossMarginPercent = margin
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString(),
            hoursBilled = formatHours(
                rows.sumOf { it.hoursBilled.toBigDecimal() },
            ),
            hoursPaid = formatHours(
                rows.sumOf { it.hoursPaid.toBigDecimal() },
            ),
            rows = rows,
        )
    }

    private fun loadRevenue(
        connection: Connection,
        companyId: UUID,
        from: LocalDate,
        to: LocalDate,
        clientId: UUID?,
        locationId: UUID?,
    ): List<RevenueRow> =
        connection.prepareStatement(
            """
            SELECT i.client_id,
                   c.name AS client_name,
                   il.location_id,
                   il.location_name,
                   COALESCE(SUM(il.subtotal), 0) AS revenue,
                   COALESCE(
                       SUM(
                           (
                               SELECT COALESCE(
                                   SUM(
                                       ish.regular_hours +
                                       ish.overtime_hours +
                                       ish.double_time_hours
                                   ),
                                   0
                               )
                               FROM invoice_shifts ish
                               WHERE ish.invoice_location_id = il.id
                           )
                       ),
                       0
                   ) AS hours_billed
            FROM invoice_locations il
            JOIN invoices i ON i.id = il.invoice_id
            JOIN clients c ON c.id = i.client_id
            WHERE i.company_id = ?
              AND i.status = 'FINALIZED'
              AND i.period_to >= ?
              AND i.period_from <= ?
              AND (? IS NULL OR i.client_id = ?)
              AND (? IS NULL OR il.location_id = ?)
            GROUP BY
                i.client_id,
                c.name,
                il.location_id,
                il.location_name
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, from)
            statement.setObject(3, to)
            statement.setObject(4, clientId)
            statement.setObject(5, clientId)
            statement.setObject(6, locationId)
            statement.setObject(7, locationId)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            RevenueRow(
                                key = Key(
                                    clientId = result.getObject(
                                        "client_id",
                                        UUID::class.java,
                                    ),
                                    locationId = result.getObject(
                                        "location_id",
                                        UUID::class.java,
                                    ),
                                ),
                                clientName = result.getString("client_name"),
                                locationName = result.getString("location_name"),
                                revenue = result.getBigDecimal("revenue")
                                    ?: BigDecimal.ZERO,
                                hours = result.getBigDecimal("hours_billed")
                                    ?: BigDecimal.ZERO,
                            ),
                        )
                    }
                }
            }
        }

    private fun loadLabor(
        connection: Connection,
        companyId: UUID,
        from: LocalDate,
        to: LocalDate,
        clientId: UUID?,
        locationId: UUID?,
    ): List<LaborRow> =
        connection.prepareStatement(
            """
            SELECT s.client_id,
                   c.name AS client_name,
                   s.location_id,
                   l.name AS location_name,
                   COALESCE(
                       SUM(src.regular_hours * src.hourly_rate_snapshot),
                       0
                   ) AS regular_cost,
                   COALESCE(
                       SUM(src.overtime_hours * src.hourly_rate_snapshot * 1.5),
                       0
                   ) AS overtime_cost,
                   COALESCE(
                       SUM(src.double_time_hours * src.hourly_rate_snapshot * 2.0),
                       0
                   ) AS double_time_cost,
                   COALESCE(
                       SUM(src.holiday_hours * src.hourly_rate_snapshot),
                       0
                   ) AS holiday_cost,
                   COALESCE(
                       SUM(
                           src.regular_hours +
                           src.overtime_hours +
                           src.double_time_hours
                       ),
                       0
                   ) AS hours_paid
            FROM payroll_run_hour_sources src
            JOIN payroll_run_employees pre
              ON pre.id = src.payroll_run_employee_id
            JOIN payroll_runs pr
              ON pr.id = pre.payroll_run_id
             AND pr.status = 'FINALIZED'
            JOIN shifts s ON s.id = src.shift_id
            JOIN clients c ON c.id = s.client_id
            JOIN locations l ON l.id = s.location_id
            WHERE pr.company_id = ?
              AND (
                  src.period_start_utc AT TIME ZONE
                  COALESCE(NULLIF(l.timezone, ''), 'UTC')
              )::date BETWEEN ? AND ?
              AND (? IS NULL OR s.client_id = ?)
              AND (? IS NULL OR s.location_id = ?)
            GROUP BY
                s.client_id,
                c.name,
                s.location_id,
                l.name
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, from)
            statement.setObject(3, to)
            statement.setObject(4, clientId)
            statement.setObject(5, clientId)
            statement.setObject(6, locationId)
            statement.setObject(7, locationId)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            LaborRow(
                                key = Key(
                                    clientId = result.getObject(
                                        "client_id",
                                        UUID::class.java,
                                    ),
                                    locationId = result.getObject(
                                        "location_id",
                                        UUID::class.java,
                                    ),
                                ),
                                clientName = result.getString("client_name"),
                                locationName = result.getString("location_name"),
                                regularCost = result.getBigDecimal("regular_cost")
                                    ?: BigDecimal.ZERO,
                                overtimeCost = result.getBigDecimal("overtime_cost")
                                    ?: BigDecimal.ZERO,
                                doubleTimeCost = result.getBigDecimal("double_time_cost")
                                    ?: BigDecimal.ZERO,
                                holidayCost = result.getBigDecimal("holiday_cost")
                                    ?: BigDecimal.ZERO,
                                hours = result.getBigDecimal("hours_paid")
                                    ?: BigDecimal.ZERO,
                            ),
                        )
                    }
                }
            }
        }

    private data class Key(
        val clientId: UUID,
        val locationId: UUID,
    )

    private data class RevenueRow(
        val key: Key,
        val clientName: String,
        val locationName: String,
        val revenue: BigDecimal,
        val hours: BigDecimal,
    )

    private data class LaborRow(
        val key: Key,
        val clientName: String,
        val locationName: String,
        val regularCost: BigDecimal,
        val overtimeCost: BigDecimal,
        val doubleTimeCost: BigDecimal,
        val holidayCost: BigDecimal,
        val hours: BigDecimal,
    )

    private data class MutableMetrics(
        val clientName: String,
        val locationName: String,
        var revenue: BigDecimal = BigDecimal.ZERO,
        var regularCost: BigDecimal = BigDecimal.ZERO,
        var overtimeCost: BigDecimal = BigDecimal.ZERO,
        var doubleTimeCost: BigDecimal = BigDecimal.ZERO,
        var holidayCost: BigDecimal = BigDecimal.ZERO,
        var hoursBilled: BigDecimal = BigDecimal.ZERO,
        var hoursPaid: BigDecimal = BigDecimal.ZERO,
    ) {
        fun toResponse(key: Key): ProfitabilityRowResponse {
            val labor =
                regularCost + overtimeCost + doubleTimeCost + holidayCost
            val profit = revenue - labor
            val margin = if (revenue.signum() == 0) {
                BigDecimal.ZERO
            } else {
                profit
                    .multiply(BigDecimal("100"))
                    .divide(revenue, 2, RoundingMode.HALF_UP)
            }

            return ProfitabilityRowResponse(
                clientId = key.clientId.toString(),
                clientName = clientName,
                locationId = key.locationId.toString(),
                locationName = locationName,
                revenue = formatMoney(revenue),
                laborCost = formatMoney(labor),
                regularCost = formatMoney(regularCost),
                overtimeCost = formatMoney(overtimeCost),
                doubleTimeCost = formatMoney(doubleTimeCost),
                grossProfit = formatMoney(profit),
                grossMarginPercent = margin
                    .setScale(2, RoundingMode.HALF_UP)
                    .toPlainString(),
                hoursBilled = formatHours(hoursBilled),
                hoursPaid = formatHours(hoursPaid),
            )
        }
    }
}
