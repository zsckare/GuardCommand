package com.modules.reports

import java.time.LocalDate
import java.util.UUID

class ReportsService(private val repository: ReportsRepository) {
    private fun totals(rows: List<LaborReportRow>, f: (LaborReportRow) -> String) =
        rows.sumOf { f(it).toBigDecimal() }.setScale(2).toPlainString()

    suspend fun operations(c: UUID, b: List<UUID>, f: LocalDate, t: LocalDate): OperationsReportResponse {
        val r = repository.operations(c, b, f, t); return OperationsReportResponse(
            ReportFiltersResponse(
                f.toString(),
                t.toString()
            ),
            r.sumOf { it.scheduledShifts },
            r.sumOf { it.openShifts },
            r.sumOf { it.clockedShifts },
            r.sumOf { it.incidents },
            r.sumOf { it.patrols },
            r.sumOf { it.completedPatrols },
            r
        )
    }

    suspend fun labor(c: UUID, b: List<UUID>, f: LocalDate, t: LocalDate): LaborReportResponse {
        val r = repository.labor(c, b, f, t); return LaborReportResponse(
            ReportFiltersResponse(
                f.toString(),
                t.toString()
            ),
            totals(r) { it.regularHours },
            totals(r) { it.overtimeHours },
            totals(r) { it.doubleTimeHours },
            totals(r) { it.holidayHours },
            totals(r) { it.totalHours },
            r
        )
    }

    suspend fun billing(c: UUID, f: LocalDate, t: LocalDate): BillingReportResponse {
        val r = repository.billing(c, f, t); return BillingReportResponse(
            ReportFiltersResponse(
                f.toString(),
                t.toString()
            ),
            r.sumOf { it.invoiceCount },
            r.sumOf { it.finalizedInvoices },
            r.sumOf { it.revenue.toBigDecimal() }.setScale(2).toPlainString(),
            r.sumOf { it.outstanding.toBigDecimal() }.setScale(2).toPlainString(),
            r
        )
    }

    suspend fun hr(c: UUID, f: LocalDate, t: LocalDate): HrReportResponse {
        val r = repository.hr(c, t); return HrReportResponse(
            ReportFiltersResponse(f.toString(), t.toString()),
            r.sumOf { it.credentialsActive },
            r.sumOf { it.credentialsExpiring },
            r.sumOf { it.credentialsExpired },
            r.sumOf { it.trainingCompleted },
            r.sumOf { it.trainingOverdue },
            r.sumOf { it.trainingExpired },
            r
        )
    }
}
