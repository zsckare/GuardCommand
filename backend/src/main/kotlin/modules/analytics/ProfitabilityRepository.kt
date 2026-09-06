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
        val connection =
            TransactionManager.current()
                .connection
                .connection as Connection

        val values =
            linkedMapOf<
                    Key,
                    MutableMetrics
                    >()

        loadRevenue(
            connection,
            companyId,
            from,
            to,
            clientId,
            locationId,
        ).forEach { row ->
            values.getOrPut(
                row.key,
            ) {
                MutableMetrics(
                    clientName =
                        row.clientName,
                    locationName =
                        row.locationName,
                    siteName =
                        row.siteName,
                )
            }.apply {
                revenue +=
                    row.revenue
                additionalItemsRevenue +=
                    row.additionalItemsRevenue
                hoursBilled +=
                    row.hours
            }
        }

        loadLabor(
            connection,
            companyId,
            from,
            to,
            clientId,
            locationId,
        ).forEach { row ->
            values.getOrPut(
                row.key,
            ) {
                MutableMetrics(
                    clientName =
                        row.clientName,
                    locationName =
                        row.locationName,
                    siteName =
                        row.siteName,
                )
            }.apply {
                regularCost +=
                    row.regularCost
                overtimeCost +=
                    row.overtimeCost
                doubleTimeCost +=
                    row.doubleTimeCost
                holidayCost +=
                    row.holidayCost
                hoursPaid +=
                    row.hours
            }
        }

        val rows =
            values.entries
                .map { (key, metrics) ->
                    metrics.toResponse(
                        key,
                    )
                }
                .sortedByDescending {
                    it.revenue
                        .toBigDecimal()
                }

        val totalRevenue =
            rows.sumOf {
                it.revenue
                    .toBigDecimal()
            }

        val additionalItemsRevenue =
            rows.sumOf {
                it.additionalItemsRevenue
                    .toBigDecimal()
            }

        val regular =
            rows.sumOf {
                it.regularCost
                    .toBigDecimal()
            }

        val overtime =
            rows.sumOf {
                it.overtimeCost
                    .toBigDecimal()
            }

        val doubleTime =
            rows.sumOf {
                it.doubleTimeCost
                    .toBigDecimal()
            }

        val allocatedLabor =
            rows.sumOf {
                it.laborCost
                    .toBigDecimal()
            }

        val unallocatedSalary =
            if (
                clientId == null &&
                locationId == null
            ) {
                loadUnallocatedSalary(
                    connection =
                        connection,
                    companyId =
                        companyId,
                    from = from,
                    to = to,
                )
            } else {
                BigDecimal.ZERO
            }

        val totalLabor =
            allocatedLabor +
                    unallocatedSalary

        val profit =
            totalRevenue -
                    totalLabor

        val margin =
            margin(
                profit,
                totalRevenue,
            )

        ProfitabilityResponse(
            from = from.toString(),
            to = to.toString(),
            revenue =
                formatMoney(
                    totalRevenue,
                ),
            additionalItemsRevenue =
                formatMoney(
                    additionalItemsRevenue,
                ),
            laborCost =
                formatMoney(
                    totalLabor,
                ),
            unallocatedSalaryCost =
                formatMoney(
                    unallocatedSalary,
                ),
            regularCost =
                formatMoney(
                    regular +
                            unallocatedSalary,
                ),
            overtimeCost =
                formatMoney(
                    overtime,
                ),
            doubleTimeCost =
                formatMoney(
                    doubleTime,
                ),
            grossProfit =
                formatMoney(
                    profit,
                ),
            grossMarginPercent =
                margin.toPlainString(),
            hoursBilled =
                formatHours(
                    rows.sumOf {
                        it.hoursBilled
                            .toBigDecimal()
                    },
                ),
            hoursPaid =
                formatHours(
                    rows.sumOf {
                        it.hoursPaid
                            .toBigDecimal()
                    },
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
    ): List<RevenueRow> {
        val filters =
            buildList {
                clientId?.let {
                    add(
                        "i.client_id = ?",
                    )
                }
                locationId?.let {
                    add(
                        "il.location_id = ?",
                    )
                }
            }

        val extraWhere =
            if (filters.isEmpty()) {
                ""
            } else {
                " AND " +
                        filters.joinToString(
                            " AND ",
                        )
            }

        val sql =
            """
            SELECT
                i.client_id,
                c.name AS client_name,
                il.location_id,
                il.location_name,
                il.site_id,
                il.site_name,
                COALESCE(
                    SUM(il.subtotal),
                    0
                ) AS revenue,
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
                ) AS hours_billed,
                COALESCE(
                    SUM(
                        (
                            SELECT COALESCE(
                                SUM(line.amount),
                                0
                            )
                            FROM invoice_lines line
                            WHERE line.invoice_location_id = il.id
                              AND line.type = 'ADDITIONAL_ITEM'
                        )
                    ),
                    0
                ) AS additional_items_revenue
            FROM invoice_locations il
            JOIN invoices i
              ON i.id = il.invoice_id
            JOIN clients c
              ON c.id = i.client_id
            WHERE i.company_id = ?
              AND i.status = 'FINALIZED'
              AND i.period_to >= ?
              AND i.period_from <= ?
              $extraWhere
            GROUP BY
                i.client_id,
                c.name,
                il.location_id,
                il.location_name,
                il.site_id,
                il.site_name
            """.trimIndent()

        return connection.prepareStatement(
            sql,
        ).use { statement ->
            var index = 1
            statement.setObject(
                index++,
                companyId,
            )
            statement.setObject(
                index++,
                from,
            )
            statement.setObject(
                index++,
                to,
            )
            clientId?.let {
                statement.setObject(
                    index++,
                    it,
                )
            }
            locationId?.let {
                statement.setObject(
                    index,
                    it,
                )
            }

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            RevenueRow(
                                key =
                                    Key(
                                        clientId =
                                            result.getObject(
                                                "client_id",
                                                UUID::class.java,
                                            ),
                                        locationId =
                                            result.getObject(
                                                "location_id",
                                                UUID::class.java,
                                            ),
                                        siteId =
                                            result.getObject(
                                                "site_id",
                                                UUID::class.java,
                                            ),
                                    ),
                                clientName =
                                    result.getString(
                                        "client_name",
                                    ),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                revenue =
                                    result.getBigDecimal(
                                        "revenue",
                                    )
                                        ?: BigDecimal.ZERO,
                                additionalItemsRevenue =
                                    result.getBigDecimal(
                                        "additional_items_revenue",
                                    )
                                        ?: BigDecimal.ZERO,
                                hours =
                                    result.getBigDecimal(
                                        "hours_billed",
                                    )
                                        ?: BigDecimal.ZERO,
                            ),
                        )
                    }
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
    ): List<LaborRow> {
        val filters =
            buildList {
                clientId?.let {
                    add(
                        "s.client_id = ?",
                    )
                }
                locationId?.let {
                    add(
                        "s.location_id = ?",
                    )
                }
            }

        val extraWhere =
            if (filters.isEmpty()) {
                ""
            } else {
                " AND " +
                        filters.joinToString(
                            " AND ",
                        )
            }

        val sql =
            """
            WITH source_rows AS (
                SELECT
                    src.shift_id,
                    src.payroll_run_employee_id,
                    src.period_start_utc,
                    src.pay_type_snapshot,
                    src.hourly_rate_snapshot,
                    src.regular_hours,
                    src.overtime_hours,
                    src.double_time_hours,
                    src.holiday_hours,
                    pre.regular_amount AS salary_period_amount,
                    (
                        src.regular_hours +
                        src.overtime_hours +
                        src.double_time_hours
                    ) AS source_hours,
                    SUM(
                        src.regular_hours +
                        src.overtime_hours +
                        src.double_time_hours
                    ) OVER (
                        PARTITION BY pre.id
                    ) AS employee_source_hours
                FROM payroll_run_hour_sources src
                JOIN payroll_run_employees pre
                  ON pre.id = src.payroll_run_employee_id
                JOIN payroll_runs pr
                  ON pr.id = pre.payroll_run_id
                 AND pr.status = 'FINALIZED'
                WHERE pr.company_id = ?
            )
            SELECT
                s.client_id,
                c.name AS client_name,
                s.location_id,
                l.name AS location_name,
                s.site_id,
                si.name AS site_name,
                COALESCE(
                    SUM(
                        CASE
                            WHEN src.pay_type_snapshot = 'SALARY'
                            THEN
                                CASE
                                    WHEN src.employee_source_hours > 0
                                    THEN
                                        src.salary_period_amount *
                                        src.source_hours /
                                        src.employee_source_hours
                                    ELSE 0
                                END
                            ELSE
                                src.regular_hours *
                                COALESCE(
                                    src.hourly_rate_snapshot,
                                    0
                                )
                        END
                    ),
                    0
                ) AS regular_cost,
                COALESCE(
                    SUM(
                        CASE
                            WHEN src.pay_type_snapshot = 'HOURLY'
                            THEN
                                src.overtime_hours *
                                COALESCE(
                                    src.hourly_rate_snapshot,
                                    0
                                ) *
                                1.5
                            ELSE 0
                        END
                    ),
                    0
                ) AS overtime_cost,
                COALESCE(
                    SUM(
                        CASE
                            WHEN src.pay_type_snapshot = 'HOURLY'
                            THEN
                                src.double_time_hours *
                                COALESCE(
                                    src.hourly_rate_snapshot,
                                    0
                                ) *
                                2.0
                            ELSE 0
                        END
                    ),
                    0
                ) AS double_time_cost,
                COALESCE(
                    SUM(
                        CASE
                            WHEN src.pay_type_snapshot = 'HOURLY'
                            THEN
                                src.holiday_hours *
                                COALESCE(
                                    src.hourly_rate_snapshot,
                                    0
                                )
                            ELSE 0
                        END
                    ),
                    0
                ) AS holiday_cost,
                COALESCE(
                    SUM(
                        src.source_hours
                    ),
                    0
                ) AS hours_paid
            FROM source_rows src
            JOIN shifts s
              ON s.id = src.shift_id
            JOIN clients c
              ON c.id = s.client_id
            JOIN locations l
              ON l.id = s.location_id
            LEFT JOIN sites si
              ON si.id = s.site_id
            WHERE (
                src.period_start_utc AT TIME ZONE
                COALESCE(
                    NULLIF(
                        l.timezone,
                        ''
                    ),
                    'UTC'
                )
            )::date BETWEEN ? AND ?
            $extraWhere
            GROUP BY
                s.client_id,
                c.name,
                s.location_id,
                l.name,
                s.site_id,
                si.name
            """.trimIndent()

        return connection.prepareStatement(
            sql,
        ).use { statement ->
            var index = 1
            statement.setObject(
                index++,
                companyId,
            )
            statement.setObject(
                index++,
                from,
            )
            statement.setObject(
                index++,
                to,
            )
            clientId?.let {
                statement.setObject(
                    index++,
                    it,
                )
            }
            locationId?.let {
                statement.setObject(
                    index,
                    it,
                )
            }

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            LaborRow(
                                key =
                                    Key(
                                        clientId =
                                            result.getObject(
                                                "client_id",
                                                UUID::class.java,
                                            ),
                                        locationId =
                                            result.getObject(
                                                "location_id",
                                                UUID::class.java,
                                            ),
                                        siteId =
                                            result.getObject(
                                                "site_id",
                                                UUID::class.java,
                                            ),
                                    ),
                                clientName =
                                    result.getString(
                                        "client_name",
                                    ),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                regularCost =
                                    result.getBigDecimal(
                                        "regular_cost",
                                    )
                                        ?: BigDecimal.ZERO,
                                overtimeCost =
                                    result.getBigDecimal(
                                        "overtime_cost",
                                    )
                                        ?: BigDecimal.ZERO,
                                doubleTimeCost =
                                    result.getBigDecimal(
                                        "double_time_cost",
                                    )
                                        ?: BigDecimal.ZERO,
                                holidayCost =
                                    result.getBigDecimal(
                                        "holiday_cost",
                                    )
                                        ?: BigDecimal.ZERO,
                                hours =
                                    result.getBigDecimal(
                                        "hours_paid",
                                    )
                                        ?: BigDecimal.ZERO,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun loadUnallocatedSalary(
        connection: Connection,
        companyId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): BigDecimal =
        connection.prepareStatement(
            """
            SELECT COALESCE(
                SUM(pre.regular_amount),
                0
            )
            FROM payroll_run_employees pre
            JOIN payroll_runs pr
              ON pr.id = pre.payroll_run_id
             AND pr.status = 'FINALIZED'
            JOIN payroll_periods pp
              ON pp.id = pr.payroll_period_id
            WHERE pr.company_id = ?
              AND pre.pay_type_snapshot = 'SALARY'
              AND pp.end_date >= ?
              AND pp.start_date <= ?
              AND NOT EXISTS (
                  SELECT 1
                  FROM payroll_run_hour_sources src
                  WHERE src.payroll_run_employee_id = pre.id
              )
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                from,
            )
            statement.setObject(
                3,
                to,
            )
            statement.executeQuery().use { result ->
                if (result.next()) {
                    result.getBigDecimal(1)
                        ?: BigDecimal.ZERO
                } else {
                    BigDecimal.ZERO
                }
            }
        }

    private data class Key(
        val clientId: UUID,
        val locationId: UUID,
        val siteId: UUID?,
    )

    private data class RevenueRow(
        val key: Key,
        val clientName: String,
        val locationName: String,
        val siteName: String?,
        val revenue: BigDecimal,
        val additionalItemsRevenue: BigDecimal,
        val hours: BigDecimal,
    )

    private data class LaborRow(
        val key: Key,
        val clientName: String,
        val locationName: String,
        val siteName: String?,
        val regularCost: BigDecimal,
        val overtimeCost: BigDecimal,
        val doubleTimeCost: BigDecimal,
        val holidayCost: BigDecimal,
        val hours: BigDecimal,
    )

    private data class MutableMetrics(
        val clientName: String,
        val locationName: String,
        val siteName: String?,
        var revenue: BigDecimal = BigDecimal.ZERO,
        var additionalItemsRevenue: BigDecimal = BigDecimal.ZERO,
        var regularCost: BigDecimal = BigDecimal.ZERO,
        var overtimeCost: BigDecimal = BigDecimal.ZERO,
        var doubleTimeCost: BigDecimal = BigDecimal.ZERO,
        var holidayCost: BigDecimal = BigDecimal.ZERO,
        var hoursBilled: BigDecimal = BigDecimal.ZERO,
        var hoursPaid: BigDecimal = BigDecimal.ZERO,
    ) {
        fun toResponse(
            key: Key,
        ): ProfitabilityRowResponse {
            val labor =
                regularCost +
                        overtimeCost +
                        doubleTimeCost +
                        holidayCost

            val profit =
                revenue -
                        labor

            return ProfitabilityRowResponse(
                clientId =
                    key.clientId.toString(),
                clientName =
                    clientName,
                locationId =
                    key.locationId.toString(),
                locationName =
                    locationName,
                siteId =
                    key.siteId?.toString(),
                siteName =
                    siteName,
                revenue =
                    formatMoney(
                        revenue,
                    ),
                additionalItemsRevenue =
                    formatMoney(
                        additionalItemsRevenue,
                    ),
                laborCost =
                    formatMoney(
                        labor,
                    ),
                regularCost =
                    formatMoney(
                        regularCost,
                    ),
                overtimeCost =
                    formatMoney(
                        overtimeCost,
                    ),
                doubleTimeCost =
                    formatMoney(
                        doubleTimeCost,
                    ),
                grossProfit =
                    formatMoney(
                        profit,
                    ),
                grossMarginPercent =
                    margin(
                        profit,
                        revenue,
                    ).toPlainString(),
                hoursBilled =
                    formatHours(
                        hoursBilled,
                    ),
                hoursPaid =
                    formatHours(
                        hoursPaid,
                    ),
            )
        }
    }
}

private fun margin(
    profit: BigDecimal,
    revenue: BigDecimal,
): BigDecimal =
    if (
        revenue.signum() ==
        0
    ) {
        BigDecimal.ZERO
    } else {
        profit
            .multiply(
                BigDecimal("100"),
            )
            .divide(
                revenue,
                2,
                RoundingMode.HALF_UP,
            )
    }
