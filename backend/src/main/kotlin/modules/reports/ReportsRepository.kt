package com.modules.reports

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.math.RoundingMode
import java.sql.Connection
import java.time.LocalDate
import java.util.UUID

private fun BigDecimal.fmt() = setScale(2, RoundingMode.HALF_UP).toPlainString()
private fun branchSql(ids: List<UUID>) =
    if (ids.isEmpty()) "AND 1=0" else "AND s.branch_id IN (${ids.joinToString(",") { "?" }})"

private fun bindBranches(ps: java.sql.PreparedStatement, start: Int, ids: List<UUID>): Int {
    var i = start; ids.forEach { ps.setObject(i++, it) }; return i
}

class ReportsRepository {
    suspend fun operations(companyId: UUID, branches: List<UUID>, from: LocalDate, to: LocalDate) = dbQuery {
        val c = TransactionManager.current().connection.connection as Connection
        val sql = """SELECT s.client_id,c.name,s.location_id,l.name,
   COUNT(DISTINCT s.id) scheduled, COUNT(DISTINCT s.id) FILTER (WHERE s.employee_id IS NULL) open_count,
   COUNT(DISTINCT s.id) FILTER (WHERE s.employee_clockin_utc IS NOT NULL) clocked,
   COUNT(DISTINCT ir.id) incidents, COUNT(DISTINCT sp.id) patrols,
   COUNT(DISTINCT sp.id) FILTER (WHERE sp.status='COMPLETED') completed
   FROM shifts s JOIN clients c ON c.id=s.client_id JOIN locations l ON l.id=s.location_id
   LEFT JOIN incident_reports ir ON ir.shift_id=s.id AND ir.status='SUBMITTED'
   LEFT JOIN shift_patrols sp ON sp.shift_id=s.id
   WHERE s.company_id=? AND s.lifecycle_status='ACTIVE' AND s.start_local_datetime::date BETWEEN ? AND ? ${
            branchSql(
                branches
            )
        }
   GROUP BY s.client_id,c.name,s.location_id,l.name ORDER BY c.name,l.name"""
        c.prepareStatement(sql).use { ps ->
            var i = 1; ps.setObject(i++, companyId); ps.setObject(i++, from); ps.setObject(
            i++,
            to
        ); bindBranches(ps, i, branches); ps.executeQuery().use { rs ->
            buildList {
                while (rs.next()) add(
                    OperationsReportRow(
                        rs.getString(1),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getString(4),
                        rs.getInt(5),
                        rs.getInt(6),
                        rs.getInt(7),
                        rs.getInt(8),
                        rs.getInt(9),
                        rs.getInt(10)
                    )
                )
            }
        }
        }
    }

    suspend fun labor(companyId: UUID, branches: List<UUID>, from: LocalDate, to: LocalDate) = dbQuery {
        val c = TransactionManager.current().connection.connection as Connection
        val sql = """SELECT e.id,e.first_name||' '||e.last_name,
   COALESCE(SUM(h.hours) FILTER(WHERE h.type='REGULAR'),0),COALESCE(SUM(h.hours) FILTER(WHERE h.type='OT'),0),
   COALESCE(SUM(h.hours) FILTER(WHERE h.type='DBL'),0),COALESCE(SUM(h.hours) FILTER(WHERE h.type='HOLIDAY'),0),COALESCE(SUM(h.hours),0)
   FROM shift_hours_calculation sh JOIN shifts s ON s.id=sh.shift_id JOIN employees e ON e.id=sh.employee_id
   JOIN shift_hours_calculation_period p ON p.calculation_id=sh.id JOIN shift_hours_calculation_period_hours h ON h.period_id=p.id
   WHERE sh.company_id=? AND s.start_local_datetime::date BETWEEN ? AND ? ${branchSql(branches)}
   GROUP BY e.id,e.first_name,e.last_name ORDER BY e.last_name,e.first_name"""
        c.prepareStatement(sql).use { ps ->
            var i = 1; ps.setObject(i++, companyId); ps.setObject(i++, from); ps.setObject(
            i++,
            to
        ); bindBranches(ps, i, branches); ps.executeQuery().use { rs ->
            buildList {
                while (rs.next()) add(
                    LaborReportRow(
                        rs.getString(1),
                        rs.getString(2),
                        rs.getBigDecimal(3).fmt(),
                        rs.getBigDecimal(4).fmt(),
                        rs.getBigDecimal(5).fmt(),
                        rs.getBigDecimal(6).fmt(),
                        rs.getBigDecimal(7).fmt()
                    )
                )
            }
        }
        }
    }

    suspend fun billing(companyId: UUID, from: LocalDate, to: LocalDate) = dbQuery {
        val c = TransactionManager.current().connection.connection as Connection
        val sql =
            """SELECT c.id,c.name,COUNT(i.id),COUNT(i.id) FILTER(WHERE i.status='FINALIZED'),COALESCE(SUM(i.total) FILTER(WHERE i.status='FINALIZED'),0),COALESCE(SUM(i.total) FILTER(WHERE i.status='FINALIZED'),0)
   FROM clients c LEFT JOIN invoices i ON i.client_id=c.id AND i.company_id=? AND i.invoice_date BETWEEN ? AND ?
   WHERE c.company_id=? GROUP BY c.id,c.name HAVING COUNT(i.id)>0 ORDER BY c.name"""
        c.prepareStatement(sql).use { ps ->
            ps.setObject(1, companyId); ps.setObject(2, from); ps.setObject(3, to); ps.setObject(
            4,
            companyId
        ); ps.executeQuery().use { rs ->
            buildList {
                while (rs.next()) add(
                    BillingReportRow(
                        rs.getString(1),
                        rs.getString(2),
                        rs.getInt(3),
                        rs.getInt(4),
                        rs.getBigDecimal(5).fmt(),
                        rs.getBigDecimal(6).fmt()
                    )
                )
            }
        }
        }
    }

    suspend fun hr(companyId: UUID, asOf: LocalDate) = dbQuery {
        val c = TransactionManager.current().connection.connection as Connection
        val sql = """SELECT e.id,e.first_name||' '||e.last_name,
   COUNT(DISTINCT cc.id) FILTER(WHERE cc.status='ACTIVE' AND (cc.expiration_date IS NULL OR cc.expiration_date>=?)),
   COUNT(DISTINCT cc.id) FILTER(WHERE cc.status='ACTIVE' AND cc.expiration_date BETWEEN ? AND ?),COUNT(DISTINCT cc.id) FILTER(WHERE cc.expiration_date<?),
   COUNT(DISTINCT ta.id) FILTER(WHERE ta.status IN('COMPLETED','WAIVED') AND (ta.expiration_date IS NULL OR ta.expiration_date>=?)),
   COUNT(DISTINCT ta.id) FILTER(WHERE ta.status IN('ASSIGNED','IN_PROGRESS') AND ta.due_date<?),COUNT(DISTINCT ta.id) FILTER(WHERE ta.status='COMPLETED' AND ta.expiration_date<?)
   FROM employees e LEFT JOIN compliance_employee_credentials cc ON cc.employee_id=e.id AND cc.company_id=e.company_id
   LEFT JOIN training_employee_assignments ta ON ta.employee_id=e.id AND ta.company_id=e.company_id
   WHERE e.company_id=? GROUP BY e.id,e.first_name,e.last_name ORDER BY e.last_name,e.first_name"""
        c.prepareStatement(sql).use { ps ->
            ps.setObject(1, asOf); ps.setObject(2, asOf); ps.setObject(3, asOf.plusDays(30)); ps.setObject(
            4,
            asOf
        ); ps.setObject(5, asOf); ps.setObject(6, asOf); ps.setObject(7, asOf); ps.setObject(
            8,
            companyId
        ); ps.executeQuery().use { rs ->
            buildList {
                while (rs.next()) add(
                    HrReportRow(
                        rs.getString(1),
                        rs.getString(2),
                        rs.getInt(3),
                        rs.getInt(4),
                        rs.getInt(5),
                        rs.getInt(6),
                        rs.getInt(7),
                        rs.getInt(8)
                    )
                )
            }
        }
        }
    }
}
