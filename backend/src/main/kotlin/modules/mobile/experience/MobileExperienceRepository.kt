package com.modules.mobile.experience

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.math.RoundingMode
import java.sql.Connection
import java.time.LocalDate
import java.util.UUID

class MobileExperienceRepository {
    suspend fun hoursPreview(
        companyId: UUID,
        employeeId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): MobileHoursPreviewResponse = dbQuery {
        val connection = TransactionManager.current().connection.connection as Connection
        connection.prepareStatement(
            """
            SELECT
                COALESCE(SUM(CASE WHEN h.type IN ('REGULAR','BASE') THEN h.hours ELSE 0 END), 0) AS regular_hours,
                COALESCE(SUM(CASE WHEN h.type='OT' THEN h.hours ELSE 0 END), 0) AS overtime_hours,
                COALESCE(SUM(CASE WHEN h.type='DBL' THEN h.hours ELSE 0 END), 0) AS double_time_hours,
                COALESCE(SUM(CASE WHEN h.type='HOLIDAY' THEN h.hours ELSE 0 END), 0) AS holiday_hours,
                BOOL_AND(p.is_processed) AS all_processed
            FROM shift_hours_calculation c
            JOIN shift_hours_calculation_period p ON p.calculation_id=c.id
            JOIN shifts s ON s.id=c.shift_id
            JOIN locations l ON l.id=s.location_id
            LEFT JOIN shift_hours_calculation_period_hours h ON h.period_id=p.id
            WHERE c.company_id=? AND c.employee_id=? AND c.timeline='PAYROLL'
              AND (p.start_utc AT TIME ZONE COALESCE(l.timezone,'UTC'))::date BETWEEN ? AND ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.setObject(3, from)
            statement.setObject(4, to)
            statement.executeQuery().use { result ->
                result.next()
                MobileHoursPreviewResponse(
                    from = from.toString(),
                    to = to.toString(),
                    regularHours = (result.getBigDecimal("regular_hours") ?: BigDecimal.ZERO).hours(),
                    overtimeHours = (result.getBigDecimal("overtime_hours") ?: BigDecimal.ZERO).hours(),
                    doubleTimeHours = (result.getBigDecimal("double_time_hours") ?: BigDecimal.ZERO).hours(),
                    holidayHours = (result.getBigDecimal("holiday_hours") ?: BigDecimal.ZERO).hours(),
                    status = if (result.getBoolean("all_processed")) "APPROVED_PROCESSED" else "ESTIMATED_IN_PROGRESS",
                )
            }
        }
    }

    private fun BigDecimal.hours() = setScale(2, RoundingMode.HALF_UP).toPlainString()
}
