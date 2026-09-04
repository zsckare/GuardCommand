package com.modules.selfservice

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.util.UUID

class EligibilityRepository {
    suspend fun projectedWeekHours(
        companyId: UUID,
        employeeId: UUID,
        targetStart: LocalDateTime,
        targetEnd: LocalDateTime,
        excludeShiftId: UUID? = null,
    ): BigDecimal = dbQuery {
        val monday = targetStart.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay()
        val nextMonday = monday.plusDays(7)
        val connection = TransactionManager.current().connection.connection as Connection
        connection.prepareStatement(
            """
            SELECT COALESCE(SUM(EXTRACT(EPOCH FROM (s.end_local_datetime - s.start_local_datetime)) / 3600.0), 0)
            FROM shifts s
            WHERE s.company_id = ? AND s.employee_id = ?
              AND s.lifecycle_status <> 'CANCELLED'
              AND s.start_local_datetime < ? AND s.end_local_datetime > ?
              AND (? IS NULL OR s.id <> ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.setObject(3, nextMonday)
            statement.setObject(4, monday)
            statement.setObject(5, excludeShiftId)
            statement.setObject(6, excludeShiftId)
            statement.executeQuery().use { result ->
                result.next()
                (result.getBigDecimal(1) ?: BigDecimal.ZERO)
                    .add(BigDecimal.valueOf(java.time.Duration.between(targetStart, targetEnd).toMinutes() / 60.0))
            }
        }
    }
}
