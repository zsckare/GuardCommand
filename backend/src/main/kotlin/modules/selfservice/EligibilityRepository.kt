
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

        // Calculamos el inicio de la semana tomando el lunes como primer día.
        val monday = targetStart
            .toLocalDate()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay()

        val nextMonday = monday.plusDays(7)

        val connection =
            TransactionManager.current().connection.connection as Connection

        /*
         * Cuando estamos creando un turno nuevo, excludeShiftId es null.
         *
         * En lugar de enviar un parámetro nullable a PostgreSQL con:
         *
         *     (? IS NULL OR s.id <> ?)
         *
         * construimos la cláusula solamente cuando realmente hay un Shift
         * que excluir.
         *
         * Esto evita el error:
         *
         *     could not determine data type of parameter
         */
        val excludeShiftClause =
            if (excludeShiftId != null) {
                "AND s.id <> ?"
            } else {
                ""
            }

        val sql =
            """
            SELECT COALESCE(
                SUM(
                    EXTRACT(
                        EPOCH FROM (
                            s.end_local_datetime - s.start_local_datetime
                        )
                    ) / 3600.0
                ),
                0
            )
            FROM shifts s
            WHERE s.company_id = ?
              AND s.employee_id = ?
              AND s.lifecycle_status <> 'CANCELLED'
              AND s.start_local_datetime < ?
              AND s.end_local_datetime > ?
              $excludeShiftClause
            """.trimIndent()

        connection.prepareStatement(sql).use { statement ->

            statement.setObject(1, companyId)
            statement.setObject(2, employeeId)
            statement.setObject(3, nextMonday)
            statement.setObject(4, monday)

            /*
             * El parámetro #5 solamente existe cuando estamos editando
             * un Shift existente.
             */
            if (excludeShiftId != null) {
                statement.setObject(5, excludeShiftId)
            }

            statement.executeQuery().use { result ->
                result.next()

                val existingWeekHours =
                    result.getBigDecimal(1) ?: BigDecimal.ZERO

                /*
                 * Agregamos las horas del turno que estamos evaluando.
                 *
                 * Usamos minutos para soportar turnos con fracciones
                 * de hora, por ejemplo 8.5 horas.
                 */
                val targetShiftHours =
                    BigDecimal.valueOf(
                        java.time.Duration
                            .between(targetStart, targetEnd)
                            .toMinutes() / 60.0,
                    )

                existingWeekHours.add(targetShiftHours)
            }
        }
    }
}
