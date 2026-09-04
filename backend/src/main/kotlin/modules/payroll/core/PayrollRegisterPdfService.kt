package com.modules.payroll.core

import net.sf.jasperreports.engine.JRException
import net.sf.jasperreports.engine.JasperCompileManager
import net.sf.jasperreports.engine.JasperExportManager
import net.sf.jasperreports.engine.JasperFillManager
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource
import java.math.BigDecimal

/**
 * JasperReports renderer for a Payroll Run snapshot.
 *
 * The renderer receives only persisted Payroll Run data. It never reads current
 * employee rates or recalculates hours, so an exported historical register keeps
 * the exact financial meaning of the run that was reviewed/finalized.
 */
class PayrollRegisterPdfService {
    fun render(companyName: String, detail: PayrollRunDetailResponse): PayrollPdfDocument {
        val resource = checkNotNull(javaClass.getResourceAsStream("/reports/payroll/payroll_register.jrxml")) {
            "Payroll Register Jasper resource was not found."
        }
        val report = try {
            resource.use { JasperCompileManager.compileReport(it) }
        } catch (error: JRException) {
            throw IllegalStateException("Payroll Register Jasper report could not be compiled.", error)
        }

        val rows = detail.employees.map { employee ->
            PayrollRegisterRow(
                employee = employee.employeeName,
                regularHours = employee.regularHours.toBigDecimal(),
                regularAmount = employee.regularAmount.toBigDecimal(),
                overtimeHours = employee.overtimeHours.toBigDecimal(),
                overtimeAmount = employee.overtimeAmount.toBigDecimal(),
                doubleTimeHours = employee.doubleTimeHours.toBigDecimal(),
                doubleTimeAmount = employee.doubleTimeAmount.toBigDecimal(),
                holidayHours = employee.holidayHours.toBigDecimal(),
                holidayAmount = employee.holidayAmount.toBigDecimal(),
                otherEarnings = employee.otherEarnings.toBigDecimal(),
                grossPay = employee.grossPay.toBigDecimal(),
            )
        }

        val params = mapOf<String, Any?>(
            "COMPANY_NAME" to companyName,
            "PERIOD" to "${detail.run.startDate} - ${detail.run.endDate}",
            "PAY_DATE" to detail.run.payDate,
            "STATUS" to detail.run.status,
            "TOTAL_GROSS" to detail.run.grossPay.toBigDecimal(),
        )

        val print = JasperFillManager.fillReport(
            report,
            params,
            JRBeanCollectionDataSource(rows),
        )
        return PayrollPdfDocument(
            fileName = "payroll-register-${detail.run.startDate}-${detail.run.endDate}.pdf",
            bytes = JasperExportManager.exportReportToPdf(print),
        )
    }
}

data class PayrollPdfDocument(val fileName: String, val bytes: ByteArray)

data class PayrollRegisterRow(
    val employee: String,
    val regularHours: BigDecimal,
    val regularAmount: BigDecimal,
    val overtimeHours: BigDecimal,
    val overtimeAmount: BigDecimal,
    val doubleTimeHours: BigDecimal,
    val doubleTimeAmount: BigDecimal,
    val holidayHours: BigDecimal,
    val holidayAmount: BigDecimal,
    val otherEarnings: BigDecimal,
    val grossPay: BigDecimal,
)
