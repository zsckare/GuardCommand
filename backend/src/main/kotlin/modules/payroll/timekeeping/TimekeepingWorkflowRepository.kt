package com.modules.payroll.timekeeping

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class TimekeepingWorkflowRepository {
    private fun connection(): Connection =
        TransactionManager.current().connection.connection as Connection

    suspend fun approveShift(
        companyId: UUID,
        shiftId: UUID,
        actorId: UUID,
        note: String?
    ): TimekeepingShiftReviewResponse = dbQuery {
        val c = connection()
        c.prepareStatement(
            """
            INSERT INTO timekeeping_shift_reviews(id, company_id, shift_id, status, reviewed_by_employee_id, reviewed_at, note, updated_at)
            VALUES (?, ?, ?, 'APPROVED', ?, NOW(), ?, NOW())
            ON CONFLICT (company_id, shift_id) DO UPDATE SET
              status='APPROVED', reviewed_by_employee_id=EXCLUDED.reviewed_by_employee_id,
              reviewed_at=NOW(), note=EXCLUDED.note, reopened_by_employee_id=NULL,
              reopened_at=NULL, reopen_reason=NULL, updated_at=NOW()
        """.trimIndent()
        ).use { st ->
            st.setObject(1, UUID.randomUUID()); st.setObject(2, companyId); st.setObject(3, shiftId)
            st.setObject(4, actorId); st.setString(5, note?.trim()?.takeIf { it.isNotEmpty() }); st.executeUpdate()
        }
        findReview(c, companyId, shiftId)!!
    }

    suspend fun reopenShift(
        companyId: UUID,
        shiftId: UUID,
        actorId: UUID,
        reason: String
    ): TimekeepingShiftReviewResponse = dbQuery {
        val c = connection()
        val updated = c.prepareStatement(
            """
            UPDATE timekeeping_shift_reviews SET status='REOPENED', reopened_by_employee_id=?, reopened_at=NOW(),
              reopen_reason=?, updated_at=NOW() WHERE company_id=? AND shift_id=? AND status='APPROVED'
        """.trimIndent()
        ).use { st ->
            st.setObject(1, actorId); st.setString(2, reason); st.setObject(3, companyId); st.setObject(
            4,
            shiftId
        ); st.executeUpdate()
        }
        if (updated == 0) return@dbQuery null
        findReview(c, companyId, shiftId)
    } ?: throw IllegalArgumentException("Only an approved Timesheet can be reopened.")

    suspend fun findReview(companyId: UUID, shiftId: UUID): TimekeepingShiftReviewResponse? = dbQuery {
        findReview(connection(), companyId, shiftId)
    }

    private fun findReview(c: Connection, companyId: UUID, shiftId: UUID): TimekeepingShiftReviewResponse? =
        c.prepareStatement(
            """
            SELECT shift_id, status, reviewed_by_employee_id, reviewed_at, note
            FROM timekeeping_shift_reviews WHERE company_id=? AND shift_id=?
        """.trimIndent()
        ).use { st ->
            st.setObject(1, companyId); st.setObject(2, shiftId)
            st.executeQuery().use { rs ->
                if (!rs.next()) null else TimekeepingShiftReviewResponse(
                    shiftId = rs.getObject("shift_id", UUID::class.java).toString(),
                    status = rs.getString("status"),
                    reviewedByEmployeeId = rs.getObject("reviewed_by_employee_id", UUID::class.java)?.toString(),
                    reviewedAtUtc = rs.getObject("reviewed_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
                    note = rs.getString("note")
                )
            }
        }

    suspend fun lockPeriod(
        companyId: UUID,
        branchId: UUID?,
        from: LocalDate,
        to: LocalDate,
        actorId: UUID,
        reason: String
    ): TimekeepingPeriodLockResponse = dbQuery {
        val c = connection();
        val id = UUID.randomUUID()
        c.prepareStatement(
            """
          INSERT INTO timekeeping_period_locks(id,company_id,branch_id,from_date,to_date,reason,locked_by_employee_id,locked_at)
          VALUES(?,?,?,?,?,?,?,NOW())
        """.trimIndent()
        ).use { st ->
            st.setObject(1, id); st.setObject(2, companyId); st.setObject(3, branchId); st.setObject(
            4,
            from
        ); st.setObject(5, to)
            st.setString(6, reason); st.setObject(7, actorId); st.executeUpdate()
        }
        TimekeepingPeriodLockResponse(
            id.toString(),
            branchId?.toString(),
            from.toString(),
            to.toString(),
            reason,
            actorId.toString(),
            OffsetDateTime.now(ZoneOffset.UTC).toString()
        )
    }

    suspend fun activeLockCount(companyId: UUID, from: LocalDate, to: LocalDate): Int = dbQuery {
        connection().prepareStatement("SELECT COUNT(*) FROM timekeeping_period_locks WHERE company_id=? AND from_date<=? AND to_date>=?")
            .use { st ->
                st.setObject(1, companyId); st.setObject(2, to); st.setObject(3, from); st.executeQuery()
                .use { rs -> rs.next(); rs.getInt(1) }
            }
    }

    suspend fun isShiftLocked(companyId: UUID, shiftId: UUID): Boolean = dbQuery {
        connection().prepareStatement(
            """
          SELECT EXISTS(SELECT 1 FROM timekeeping_period_locks l JOIN shifts s ON s.company_id=l.company_id
            WHERE s.company_id=? AND s.id=? AND (l.branch_id IS NULL OR l.branch_id=s.branch_id)
              AND s.start_local_datetime::date BETWEEN l.from_date AND l.to_date)
        """.trimIndent()
        ).use { st ->
            st.setObject(1, companyId); st.setObject(2, shiftId); st.executeQuery()
            .use { rs -> rs.next(); rs.getBoolean(1) }
        }
    }
}
