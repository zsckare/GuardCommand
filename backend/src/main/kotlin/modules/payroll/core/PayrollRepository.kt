package com.modules.payroll.core

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.math.RoundingMode
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * SQL repository for Payroll Core.
 *
 * Payroll consumes the persisted PAYROLL Shift Hours timeline. It does not
 * re-run overtime calculations. Every consumed Shift Hours period is copied
 * into payroll_run_hour_sources and becomes immutable when the run finalizes.
 */
class PayrollRepository {

    suspend fun listPayRates(companyId: UUID, employeeId: UUID): List<PayRateResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT id, employee_id, effective_from, effective_to, pay_type,
                   hourly_rate, salary_amount, pay_frequency
            FROM employee_pay_rates
            WHERE company_id = ? AND employee_id = ?
            ORDER BY effective_from DESC, created_at DESC
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) add(result.toPayRate())
                }
            }
        }
    }

    suspend fun createPayRate(
        companyId: UUID,
        actorEmployeeId: UUID,
        employeeId: UUID,
        effectiveFrom: LocalDate,
        effectiveTo: LocalDate?,
        payType: String,
        hourlyRate: BigDecimal?,
        salaryAmount: BigDecimal?,
        payFrequency: String?,
    ): PayRateResponse = dbQuery {
        val connection = currentConnection()

        // Prevent overlapping effective ranges for one employee.
        connection.prepareStatement(
            """
            SELECT 1
            FROM employee_pay_rates
            WHERE company_id = ?
              AND employee_id = ?
              AND daterange(effective_from, COALESCE(effective_to, 'infinity'::date), '[]')
                  && daterange(?, COALESCE(?, 'infinity'::date), '[]')
            LIMIT 1
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.setObject(3, effectiveFrom)
            statement.setObject(4, effectiveTo)
            statement.executeQuery().use { result ->
                if (result.next()) throw IllegalArgumentException("Pay rate date range overlaps an existing rate.")
            }
        }

        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO employee_pay_rates (
                id, company_id, employee_id, effective_from, effective_to,
                pay_type, hourly_rate, salary_amount, pay_frequency,
                created_by_employee_id
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            statement.setObject(4, effectiveFrom)
            statement.setObject(5, effectiveTo)
            statement.setString(6, payType)
            statement.setBigDecimal(7, hourlyRate)
            statement.setBigDecimal(8, salaryAmount)
            statement.setString(9, payFrequency)
            statement.setObject(10, actorEmployeeId)
            statement.executeUpdate()
        }

        findPayRate(connection, companyId, id)!!
    }

    suspend fun getSettings(companyId: UUID): PayrollSettingsResponse = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            INSERT INTO company_payroll_settings (id, company_id)
            VALUES (?, ?)
            ON CONFLICT (company_id) DO NOTHING
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, UUID.randomUUID())
            statement.setObject(2, companyId)
            statement.executeUpdate()
        }
        readSettings(connection, companyId)!!
    }

    suspend fun updateSettings(
        companyId: UUID,
        frequency: String,
        payDateOffsetDays: Int,
        active: Boolean,
    ): PayrollSettingsResponse = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            """
            INSERT INTO company_payroll_settings (
                id, company_id, frequency, pay_date_offset_days, active
            ) VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (company_id) DO UPDATE SET
                frequency = EXCLUDED.frequency,
                pay_date_offset_days = EXCLUDED.pay_date_offset_days,
                active = EXCLUDED.active,
                updated_at = NOW()
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, UUID.randomUUID())
            statement.setObject(2, companyId)
            statement.setString(3, frequency)
            statement.setInt(4, payDateOffsetDays)
            statement.setBoolean(5, active)
            statement.executeUpdate()
        }
        readSettings(connection, companyId)!!
    }

    suspend fun listPeriods(companyId: UUID): List<PayrollPeriodResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT id, start_date, end_date, pay_date, frequency, status
            FROM payroll_periods
            WHERE company_id = ?
            ORDER BY start_date DESC
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result ->
                buildList { while (result.next()) add(result.toPeriod()) }
            }
        }
    }

    suspend fun createPeriod(
        companyId: UUID,
        actorEmployeeId: UUID,
        startDate: LocalDate,
        endDate: LocalDate,
        payDate: LocalDate,
        frequency: String,
    ): PayrollPeriodResponse = dbQuery {
        val connection = currentConnection()
        val id = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO payroll_periods (
                id, company_id, start_date, end_date, pay_date, frequency,
                status, created_by_employee_id
            ) VALUES (?, ?, ?, ?, ?, ?, 'OPEN', ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, companyId)
            statement.setObject(3, startDate)
            statement.setObject(4, endDate)
            statement.setObject(5, payDate)
            statement.setString(6, frequency)
            statement.setObject(7, actorEmployeeId)
            statement.executeUpdate()
        }
        findPeriod(connection, companyId, id)!!
    }

    suspend fun listRuns(companyId: UUID): List<PayrollRunSummaryResponse> = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(runSummarySql("WHERE pr.company_id = ?") + " ORDER BY pr.created_at DESC").use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result ->
                buildList { while (result.next()) add(result.toRunSummary()) }
            }
        }
    }

    suspend fun generateRun(
        companyId: UUID,
        actorEmployeeId: UUID,
        payrollPeriodId: UUID,
    ): PayrollRunDetailResponse = dbQuery {
        val connection = currentConnection()
        val period = findPeriod(connection, companyId, payrollPeriodId)
            ?: throw IllegalArgumentException("Payroll period not found.")
        if (period.status != "OPEN") throw IllegalArgumentException("Payroll period must be OPEN.")

        connection.prepareStatement(
            "SELECT 1 FROM payroll_runs WHERE company_id = ? AND payroll_period_id = ? AND status <> 'VOID' LIMIT 1",
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, payrollPeriodId)
            statement.executeQuery().use { if (it.next()) throw IllegalArgumentException("An active Payroll Run already exists for this period.") }
        }

        val sourceRows = loadEligibleSources(connection, companyId, period)
        if (sourceRows.isEmpty()) throw IllegalArgumentException("No completed, unprocessed Payroll hours exist for this period.")

        // A missing historical rate must stop generation rather than silently
        // applying the employee's current rate to historical hours.
        val missingRate = sourceRows.firstOrNull { it.payRateId == null || it.hourlyRate == null }
        if (missingRate != null) {
            throw IllegalArgumentException("Employee ${missingRate.employeeName} has no effective hourly Pay Rate for ${missingRate.localWorkDate}.")
        }

        val runId = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO payroll_runs (
                id, company_id, payroll_period_id, status, generated_by_employee_id
            ) VALUES (?, ?, ?, 'DRAFT', ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, runId)
            statement.setObject(2, companyId)
            statement.setObject(3, payrollPeriodId)
            statement.setObject(4, actorEmployeeId)
            statement.executeUpdate()
        }

        sourceRows.groupBy { it.employeeId }.forEach { (employeeId, employeeSources) ->
            val employeeRunId = UUID.randomUUID()
            val latestSource = employeeSources.maxBy { it.localWorkDate }
            val regularHours = employeeSources.sumOf { it.regularHours }.hours()
            val otHours = employeeSources.sumOf { it.overtimeHours }.hours()
            val dblHours = employeeSources.sumOf { it.doubleTimeHours }.hours()
            val holidayHours = employeeSources.sumOf { it.holidayHours }.hours()
            val regularAmount = employeeSources.sumOf { it.regularHours * it.hourlyRate!! }.money()
            val overtimeAmount = employeeSources.sumOf { it.overtimeHours * it.hourlyRate!! * BigDecimal("1.5") }.money()
            val doubleTimeAmount = employeeSources.sumOf { it.doubleTimeHours * it.hourlyRate!! * BigDecimal("2.0") }.money()
            // Holiday is treated as an additive straight-time earning because
            // Shift Hours Calculation may classify Holiday alongside REGULAR/OT.
            val holidayAmount = employeeSources.sumOf { it.holidayHours * it.hourlyRate!! }.money()
            val gross = (regularAmount + overtimeAmount + doubleTimeAmount + holidayAmount).money()

            connection.prepareStatement(
                """
                INSERT INTO payroll_run_employees (
                    id, company_id, payroll_run_id, employee_id,
                    employee_number_snapshot, employee_name_snapshot,
                    pay_rate_id, pay_type_snapshot, hourly_rate_snapshot,
                    salary_amount_snapshot, pay_frequency_snapshot,
                    regular_hours, overtime_hours, double_time_hours, holiday_hours,
                    regular_amount, overtime_amount, double_time_amount, holiday_amount,
                    gross_pay
                ) VALUES (?, ?, ?, ?, ?, ?, ?, 'HOURLY', ?, NULL, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, employeeRunId)
                statement.setObject(2, companyId)
                statement.setObject(3, runId)
                statement.setObject(4, employeeId)
                statement.setString(5, latestSource.employeeNumber)
                statement.setString(6, latestSource.employeeName)
                statement.setObject(7, latestSource.payRateId)
                statement.setBigDecimal(8, latestSource.hourlyRate)
                statement.setBigDecimal(9, regularHours)
                statement.setBigDecimal(10, otHours)
                statement.setBigDecimal(11, dblHours)
                statement.setBigDecimal(12, holidayHours)
                statement.setBigDecimal(13, regularAmount)
                statement.setBigDecimal(14, overtimeAmount)
                statement.setBigDecimal(15, doubleTimeAmount)
                statement.setBigDecimal(16, holidayAmount)
                statement.setBigDecimal(17, gross)
                statement.executeUpdate()
            }

            employeeSources.forEach { source ->
                connection.prepareStatement(
                    """
                    INSERT INTO payroll_run_hour_sources (
                        id, company_id, payroll_run_employee_id,
                        shift_hours_calculation_period_id, shift_id,
                        pay_rate_id, hourly_rate_snapshot,
                        period_start_utc, period_end_utc,
                        regular_hours, overtime_hours, double_time_hours, holiday_hours
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                ).use { statement ->
                    statement.setObject(1, UUID.randomUUID())
                    statement.setObject(2, companyId)
                    statement.setObject(3, employeeRunId)
                    statement.setObject(4, source.periodId)
                    statement.setObject(5, source.shiftId)
                    statement.setObject(6, source.payRateId)
                    statement.setBigDecimal(7, source.hourlyRate)
                    statement.setObject(8, source.startUtc)
                    statement.setObject(9, source.endUtc)
                    statement.setBigDecimal(10, source.regularHours)
                    statement.setBigDecimal(11, source.overtimeHours)
                    statement.setBigDecimal(12, source.doubleTimeHours)
                    statement.setBigDecimal(13, source.holidayHours)
                    statement.executeUpdate()
                }
            }
        }

        connection.prepareStatement("UPDATE payroll_periods SET status = 'PROCESSING', updated_at = NOW() WHERE id = ?").use {
            it.setObject(1, payrollPeriodId)
            it.executeUpdate()
        }

        findRunDetail(connection, companyId, runId)!!
    }

    suspend fun findRun(companyId: UUID, runId: UUID): PayrollRunDetailResponse? = dbQuery {
        findRunDetail(currentConnection(), companyId, runId)
    }

    suspend fun setRunReview(companyId: UUID, runId: UUID): PayrollRunDetailResponse? = dbQuery {
        val connection = currentConnection()
        connection.prepareStatement(
            "UPDATE payroll_runs SET status = 'REVIEW', updated_at = NOW() WHERE id = ? AND company_id = ? AND status = 'DRAFT'",
        ).use { statement ->
            statement.setObject(1, runId)
            statement.setObject(2, companyId)
            if (statement.executeUpdate() == 0) return@dbQuery null
        }
        findRunDetail(connection, companyId, runId)
    }

    suspend fun addAdjustment(
        companyId: UUID,
        runId: UUID,
        employeeId: UUID,
        actorEmployeeId: UUID,
        type: String,
        description: String,
        amount: BigDecimal,
    ): PayrollRunDetailResponse? = dbQuery {
        val connection = currentConnection()
        val payrollRunEmployeeId = connection.prepareStatement(
            """
            SELECT pre.id
            FROM payroll_run_employees pre
            JOIN payroll_runs pr ON pr.id = pre.payroll_run_id
            WHERE pr.id = ? AND pr.company_id = ? AND pre.employee_id = ?
              AND pr.status IN ('DRAFT','REVIEW')
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, runId)
            statement.setObject(2, companyId)
            statement.setObject(3, employeeId)
            statement.executeQuery().use { result -> if (result.next()) result.getObject("id", UUID::class.java) else null }
        } ?: return@dbQuery null

        connection.prepareStatement(
            """
            INSERT INTO payroll_adjustments (
                id, company_id, payroll_run_employee_id, type, description,
                amount, created_by_employee_id
            ) VALUES (?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, UUID.randomUUID())
            statement.setObject(2, companyId)
            statement.setObject(3, payrollRunEmployeeId)
            statement.setString(4, type)
            statement.setString(5, description)
            statement.setBigDecimal(6, amount)
            statement.setObject(7, actorEmployeeId)
            statement.executeUpdate()
        }
        recalculateEmployee(connection, payrollRunEmployeeId)
        findRunDetail(connection, companyId, runId)
    }

    suspend fun finalizeRun(companyId: UUID, runId: UUID, actorEmployeeId: UUID): PayrollRunDetailResponse? = dbQuery {
        val connection = currentConnection()
        val periodId = connection.prepareStatement(
            "SELECT payroll_period_id FROM payroll_runs WHERE id = ? AND company_id = ? AND status IN ('DRAFT','REVIEW') FOR UPDATE",
        ).use { statement ->
            statement.setObject(1, runId)
            statement.setObject(2, companyId)
            statement.executeQuery().use { result -> if (result.next()) result.getObject(1, UUID::class.java) else null }
        } ?: return@dbQuery null

        // Source periods become immutable only at FINALIZE, leaving DRAFT/REVIEW
        // recalculable/correctable until the financial snapshot is accepted.
        connection.prepareStatement(
            """
            UPDATE shift_hours_calculation_period p
            SET is_processed = TRUE, updated_at = NOW()
            WHERE p.id IN (
                SELECT s.shift_hours_calculation_period_id
                FROM payroll_run_hour_sources s
                JOIN payroll_run_employees e ON e.id = s.payroll_run_employee_id
                WHERE e.payroll_run_id = ?
            )
              AND p.is_processed = FALSE
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, runId)
            statement.executeUpdate()
        }

        connection.prepareStatement(
            """
            UPDATE payroll_runs
            SET status = 'FINALIZED', finalized_by_employee_id = ?, finalized_at = NOW(), updated_at = NOW()
            WHERE id = ? AND company_id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, actorEmployeeId)
            statement.setObject(2, runId)
            statement.setObject(3, companyId)
            statement.executeUpdate()
        }
        connection.prepareStatement("UPDATE payroll_periods SET status = 'CLOSED', updated_at = NOW() WHERE id = ?").use {
            it.setObject(1, periodId)
            it.executeUpdate()
        }
        findRunDetail(connection, companyId, runId)
    }

    suspend fun voidRun(companyId: UUID, runId: UUID, actorEmployeeId: UUID): PayrollRunDetailResponse? = dbQuery {
        val connection = currentConnection()
        val current = findRunDetail(connection, companyId, runId) ?: return@dbQuery null
        if (current.run.status == "VOID") return@dbQuery current

        // VOID preserves history. If the run had been finalized, release only
        // periods still referenced by this run and no other finalized payroll run.
        connection.prepareStatement(
            """
            UPDATE shift_hours_calculation_period p
            SET is_processed = FALSE, updated_at = NOW()
            WHERE p.id IN (
                SELECT s.shift_hours_calculation_period_id
                FROM payroll_run_hour_sources s
                JOIN payroll_run_employees e ON e.id = s.payroll_run_employee_id
                WHERE e.payroll_run_id = ?
            )
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, runId)
            statement.executeUpdate()
        }
        connection.prepareStatement(
            """
            UPDATE payroll_runs
            SET status = 'VOID', voided_by_employee_id = ?, voided_at = NOW(), updated_at = NOW()
            WHERE id = ? AND company_id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, actorEmployeeId)
            statement.setObject(2, runId)
            statement.setObject(3, companyId)
            statement.executeUpdate()
        }
        connection.prepareStatement(
            """
            UPDATE payroll_periods pp
            SET status = 'OPEN', updated_at = NOW()
            WHERE pp.id = (SELECT payroll_period_id FROM payroll_runs WHERE id = ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, runId)
            statement.executeUpdate()
        }
        findRunDetail(connection, companyId, runId)
    }

    suspend fun exportCsv(companyId: UUID, runId: UUID): String? = dbQuery {
        val detail = findRunDetail(currentConnection(), companyId, runId) ?: return@dbQuery null
        buildString {
            appendLine("employee_number,employee_name,regular_hours,overtime_hours,double_time_hours,holiday_hours,other_earnings,gross_pay")
            detail.employees.forEach { employee ->
                append(csv(employee.employeeNumber)).append(',')
                append(csv(employee.employeeName)).append(',')
                append(employee.regularHours).append(',')
                append(employee.overtimeHours).append(',')
                append(employee.doubleTimeHours).append(',')
                append(employee.holidayHours).append(',')
                append(employee.otherEarnings).append(',')
                append(employee.grossPay).appendLine()
            }
        }
    }

    private fun loadEligibleSources(
        connection: Connection,
        companyId: UUID,
        period: PayrollPeriodResponse,
    ): List<SourceRow> {
        return connection.prepareStatement(
            """
            SELECT
                p.id AS period_id,
                c.shift_id,
                c.employee_id,
                e.employee_number,
                CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
                p.start_utc,
                p.end_utc,
                (p.start_utc AT TIME ZONE COALESCE(l.timezone, 'UTC'))::date AS local_work_date,
                r.id AS pay_rate_id,
                r.hourly_rate,
                COALESCE(MAX(CASE WHEN h.type IN ('REGULAR','BASE') THEN h.hours END), 0) AS regular_hours,
                COALESCE(MAX(CASE WHEN h.type = 'OT' THEN h.hours END), 0) AS overtime_hours,
                COALESCE(MAX(CASE WHEN h.type = 'DBL' THEN h.hours END), 0) AS double_time_hours,
                COALESCE(MAX(CASE WHEN h.type = 'HOLIDAY' THEN h.hours END), 0) AS holiday_hours
            FROM shift_hours_calculation c
            JOIN shift_hours_calculation_period p ON p.calculation_id = c.id
            JOIN shifts s ON s.id = c.shift_id
            JOIN locations l ON l.id = s.location_id
            JOIN employees e ON e.id = c.employee_id
            LEFT JOIN shift_hours_calculation_period_hours h ON h.period_id = p.id
            LEFT JOIN LATERAL (
                SELECT pr.*
                FROM employee_pay_rates pr
                WHERE pr.company_id = c.company_id
                  AND pr.employee_id = c.employee_id
                  AND pr.pay_type = 'HOURLY'
                  AND pr.effective_from <= (p.start_utc AT TIME ZONE COALESCE(l.timezone, 'UTC'))::date
                  AND (pr.effective_to IS NULL OR pr.effective_to >= (p.start_utc AT TIME ZONE COALESCE(l.timezone, 'UTC'))::date)
                ORDER BY pr.effective_from DESC
                LIMIT 1
            ) r ON TRUE
            WHERE c.company_id = ?
              AND c.timeline = 'PAYROLL'
              AND c.employee_id IS NOT NULL
              AND p.is_processed = FALSE
              AND p.worked_hours > 0
              AND (p.start_utc AT TIME ZONE COALESCE(l.timezone, 'UTC'))::date BETWEEN ? AND ?
              AND s.lifecycle_status <> 'CANCELLED'
            GROUP BY p.id, c.shift_id, c.employee_id, e.employee_number, e.first_name, e.last_name,
                     p.start_utc, p.end_utc, l.timezone, r.id, r.hourly_rate
            ORDER BY c.employee_id, p.start_utc
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, LocalDate.parse(period.startDate))
            statement.setObject(3, LocalDate.parse(period.endDate))
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            SourceRow(
                                periodId = result.getObject("period_id", UUID::class.java),
                                shiftId = result.getObject("shift_id", UUID::class.java),
                                employeeId = result.getObject("employee_id", UUID::class.java),
                                employeeNumber = result.getString("employee_number"),
                                employeeName = result.getString("employee_name"),
                                startUtc = result.getObject("start_utc", OffsetDateTime::class.java),
                                endUtc = result.getObject("end_utc", OffsetDateTime::class.java),
                                localWorkDate = result.getObject("local_work_date", LocalDate::class.java),
                                payRateId = result.getObject("pay_rate_id", UUID::class.java),
                                hourlyRate = result.getBigDecimal("hourly_rate"),
                                regularHours = result.getBigDecimal("regular_hours") ?: BigDecimal.ZERO,
                                overtimeHours = result.getBigDecimal("overtime_hours") ?: BigDecimal.ZERO,
                                doubleTimeHours = result.getBigDecimal("double_time_hours") ?: BigDecimal.ZERO,
                                holidayHours = result.getBigDecimal("holiday_hours") ?: BigDecimal.ZERO,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun findRunDetail(connection: Connection, companyId: UUID, runId: UUID): PayrollRunDetailResponse? {
        val run = connection.prepareStatement(runSummarySql("WHERE pr.company_id = ? AND pr.id = ?")).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, runId)
            statement.executeQuery().use { result -> if (result.next()) result.toRunSummary() else null }
        } ?: return null

        val employees = connection.prepareStatement(
            """
            SELECT * FROM payroll_run_employees
            WHERE company_id = ? AND payroll_run_id = ?
            ORDER BY employee_name_snapshot
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, runId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        val id = result.getObject("id", UUID::class.java)
                        add(result.toEmployeeDetail(connection, id))
                    }
                }
            }
        }
        return PayrollRunDetailResponse(run = run, employees = employees)
    }

    private fun ResultSet.toEmployeeDetail(connection: Connection, payrollRunEmployeeId: UUID): PayrollEmployeeDetailResponse {
        val adjustments = connection.prepareStatement(
            "SELECT id, type, description, amount, created_at FROM payroll_adjustments WHERE payroll_run_employee_id = ? ORDER BY created_at",
        ).use { statement ->
            statement.setObject(1, payrollRunEmployeeId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            PayrollAdjustmentResponse(
                                id = result.getObject("id", UUID::class.java).toString(),
                                type = result.getString("type"),
                                description = result.getString("description"),
                                amount = result.getBigDecimal("amount").money().toPlainString(),
                                createdAt = result.getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
                            ),
                        )
                    }
                }
            }
        }
        val sources = connection.prepareStatement(
            """
            SELECT shift_id, shift_hours_calculation_period_id, period_start_utc, period_end_utc,
                   hourly_rate_snapshot, regular_hours, overtime_hours, double_time_hours, holiday_hours
            FROM payroll_run_hour_sources
            WHERE payroll_run_employee_id = ?
            ORDER BY period_start_utc
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, payrollRunEmployeeId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            PayrollHourSourceResponse(
                                shiftId = result.getObject("shift_id", UUID::class.java).toString(),
                                periodId = result.getObject("shift_hours_calculation_period_id", UUID::class.java).toString(),
                                periodStartUtc = result.getObject("period_start_utc", OffsetDateTime::class.java).toInstant().toString(),
                                periodEndUtc = result.getObject("period_end_utc", OffsetDateTime::class.java).toInstant().toString(),
                                hourlyRate = result.getBigDecimal("hourly_rate_snapshot").money().toPlainString(),
                                regularHours = result.getBigDecimal("regular_hours").hours().toPlainString(),
                                overtimeHours = result.getBigDecimal("overtime_hours").hours().toPlainString(),
                                doubleTimeHours = result.getBigDecimal("double_time_hours").hours().toPlainString(),
                                holidayHours = result.getBigDecimal("holiday_hours").hours().toPlainString(),
                            ),
                        )
                    }
                }
            }
        }

        return PayrollEmployeeDetailResponse(
            id = getObject("id", UUID::class.java).toString(),
            employeeId = getObject("employee_id", UUID::class.java).toString(),
            employeeNumber = getString("employee_number_snapshot"),
            employeeName = getString("employee_name_snapshot"),
            payType = getString("pay_type_snapshot"),
            hourlyRate = getBigDecimal("hourly_rate_snapshot")?.money()?.toPlainString(),
            salaryAmount = getBigDecimal("salary_amount_snapshot")?.money()?.toPlainString(),
            payFrequency = getString("pay_frequency_snapshot"),
            regularHours = getBigDecimal("regular_hours").hours().toPlainString(),
            overtimeHours = getBigDecimal("overtime_hours").hours().toPlainString(),
            doubleTimeHours = getBigDecimal("double_time_hours").hours().toPlainString(),
            holidayHours = getBigDecimal("holiday_hours").hours().toPlainString(),
            ptoHours = getBigDecimal("pto_hours").hours().toPlainString(),
            regularAmount = getBigDecimal("regular_amount").money().toPlainString(),
            overtimeAmount = getBigDecimal("overtime_amount").money().toPlainString(),
            doubleTimeAmount = getBigDecimal("double_time_amount").money().toPlainString(),
            holidayAmount = getBigDecimal("holiday_amount").money().toPlainString(),
            otherEarnings = getBigDecimal("other_earnings").money().toPlainString(),
            grossPay = getBigDecimal("gross_pay").money().toPlainString(),
            adjustments = adjustments,
            sources = sources,
        )
    }

    private fun recalculateEmployee(connection: Connection, payrollRunEmployeeId: UUID) {
        connection.prepareStatement(
            """
            UPDATE payroll_run_employees e
            SET other_earnings = COALESCE((SELECT SUM(a.amount) FROM payroll_adjustments a WHERE a.payroll_run_employee_id = e.id), 0),
                gross_pay = regular_amount + overtime_amount + double_time_amount + holiday_amount +
                    COALESCE((SELECT SUM(a.amount) FROM payroll_adjustments a WHERE a.payroll_run_employee_id = e.id), 0),
                updated_at = NOW()
            WHERE e.id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, payrollRunEmployeeId)
            statement.executeUpdate()
        }
    }

    private fun findPayRate(connection: Connection, companyId: UUID, id: UUID): PayRateResponse? =
        connection.prepareStatement(
            "SELECT id, employee_id, effective_from, effective_to, pay_type, hourly_rate, salary_amount, pay_frequency FROM employee_pay_rates WHERE company_id = ? AND id = ?",
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { result -> if (result.next()) result.toPayRate() else null }
        }

    private fun readSettings(connection: Connection, companyId: UUID): PayrollSettingsResponse? =
        connection.prepareStatement("SELECT frequency, pay_date_offset_days, active FROM company_payroll_settings WHERE company_id = ?").use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result ->
                if (!result.next()) null else PayrollSettingsResponse(
                    frequency = result.getString("frequency"),
                    payDateOffsetDays = result.getInt("pay_date_offset_days"),
                    active = result.getBoolean("active"),
                )
            }
        }

    private fun findPeriod(connection: Connection, companyId: UUID, id: UUID): PayrollPeriodResponse? =
        connection.prepareStatement("SELECT id, start_date, end_date, pay_date, frequency, status FROM payroll_periods WHERE company_id = ? AND id = ?").use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, id)
            statement.executeQuery().use { result -> if (result.next()) result.toPeriod() else null }
        }

    private fun ResultSet.toPayRate() = PayRateResponse(
        id = getObject("id", UUID::class.java).toString(),
        employeeId = getObject("employee_id", UUID::class.java).toString(),
        effectiveFrom = getObject("effective_from", LocalDate::class.java).toString(),
        effectiveTo = getObject("effective_to", LocalDate::class.java)?.toString(),
        payType = getString("pay_type"),
        hourlyRate = getBigDecimal("hourly_rate")?.money()?.toPlainString(),
        salaryAmount = getBigDecimal("salary_amount")?.money()?.toPlainString(),
        payFrequency = getString("pay_frequency"),
    )

    private fun ResultSet.toPeriod() = PayrollPeriodResponse(
        id = getObject("id", UUID::class.java).toString(),
        startDate = getObject("start_date", LocalDate::class.java).toString(),
        endDate = getObject("end_date", LocalDate::class.java).toString(),
        payDate = getObject("pay_date", LocalDate::class.java).toString(),
        frequency = getString("frequency"),
        status = getString("status"),
    )

    private fun ResultSet.toRunSummary() = PayrollRunSummaryResponse(
        id = getObject("id", UUID::class.java).toString(),
        payrollPeriodId = getObject("payroll_period_id", UUID::class.java).toString(),
        startDate = getObject("start_date", LocalDate::class.java).toString(),
        endDate = getObject("end_date", LocalDate::class.java).toString(),
        payDate = getObject("pay_date", LocalDate::class.java).toString(),
        status = getString("status"),
        employeeCount = getInt("employee_count"),
        regularHours = getBigDecimal("regular_hours").hours().toPlainString(),
        overtimeHours = getBigDecimal("overtime_hours").hours().toPlainString(),
        doubleTimeHours = getBigDecimal("double_time_hours").hours().toPlainString(),
        holidayHours = getBigDecimal("holiday_hours").hours().toPlainString(),
        grossPay = getBigDecimal("gross_pay").money().toPlainString(),
        createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
        finalizedAt = getObject("finalized_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
    )

    private fun runSummarySql(where: String) =
        """
        SELECT pr.id, pr.payroll_period_id, pp.start_date, pp.end_date, pp.pay_date,
               pr.status, pr.created_at, pr.finalized_at,
               COUNT(pre.id)::int AS employee_count,
               COALESCE(SUM(pre.regular_hours),0) AS regular_hours,
               COALESCE(SUM(pre.overtime_hours),0) AS overtime_hours,
               COALESCE(SUM(pre.double_time_hours),0) AS double_time_hours,
               COALESCE(SUM(pre.holiday_hours),0) AS holiday_hours,
               COALESCE(SUM(pre.gross_pay),0) AS gross_pay
        FROM payroll_runs pr
        JOIN payroll_periods pp ON pp.id = pr.payroll_period_id
        LEFT JOIN payroll_run_employees pre ON pre.payroll_run_id = pr.id
        $where
        GROUP BY pr.id, pr.payroll_period_id, pp.start_date, pp.end_date, pp.pay_date,
                 pr.status, pr.created_at, pr.finalized_at
        """.trimIndent()

    suspend fun companyName(companyId: UUID): String = dbQuery {
        currentConnection().prepareStatement("SELECT name FROM companies WHERE id = ?").use { statement ->
            statement.setObject(1, companyId)
            statement.executeQuery().use { result ->
                if (result.next()) result.getString("name") else "GuardCommand"
            }
        }
    }

    private fun currentConnection(): Connection =
        TransactionManager.current().connection.connection as Connection

    private fun BigDecimal.money(): BigDecimal = setScale(2, RoundingMode.HALF_UP)
    private fun BigDecimal.hours(): BigDecimal = setScale(4, RoundingMode.HALF_UP)
    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    private data class SourceRow(
        val periodId: UUID,
        val shiftId: UUID,
        val employeeId: UUID,
        val employeeNumber: String,
        val employeeName: String,
        val startUtc: OffsetDateTime,
        val endUtc: OffsetDateTime,
        val localWorkDate: LocalDate,
        val payRateId: UUID?,
        val hourlyRate: BigDecimal?,
        val regularHours: BigDecimal,
        val overtimeHours: BigDecimal,
        val doubleTimeHours: BigDecimal,
        val holidayHours: BigDecimal,
    )
}
