package com.modules.reports

import kotlinx.serialization.Serializable

@Serializable data class ReportFiltersResponse(val from:String,val to:String)
@Serializable data class OperationsReportRow(val clientId:String,val clientName:String,val locationId:String,val locationName:String,val scheduledShifts:Int,val openShifts:Int,val clockedShifts:Int,val incidents:Int,val patrols:Int,val completedPatrols:Int)
@Serializable data class OperationsReportResponse(val filters:ReportFiltersResponse,val scheduledShifts:Int,val openShifts:Int,val clockedShifts:Int,val incidents:Int,val patrols:Int,val completedPatrols:Int,val rows:List<OperationsReportRow>)
@Serializable data class LaborReportRow(val employeeId:String,val employeeName:String,val regularHours:String,val overtimeHours:String,val doubleTimeHours:String,val holidayHours:String,val totalHours:String)
@Serializable data class LaborReportResponse(val filters:ReportFiltersResponse,val regularHours:String,val overtimeHours:String,val doubleTimeHours:String,val holidayHours:String,val totalHours:String,val rows:List<LaborReportRow>)
@Serializable data class BillingReportRow(val clientId:String,val clientName:String,val invoiceCount:Int,val finalizedInvoices:Int,val revenue:String,val outstanding:String)
@Serializable data class BillingReportResponse(val filters:ReportFiltersResponse,val invoiceCount:Int,val finalizedInvoices:Int,val revenue:String,val outstanding:String,val rows:List<BillingReportRow>)
@Serializable data class HrReportRow(val employeeId:String,val employeeName:String,val credentialsActive:Int,val credentialsExpiring:Int,val credentialsExpired:Int,val trainingCompleted:Int,val trainingOverdue:Int,val trainingExpired:Int)
@Serializable data class HrReportResponse(val filters:ReportFiltersResponse,val credentialsActive:Int,val credentialsExpiring:Int,val credentialsExpired:Int,val trainingCompleted:Int,val trainingOverdue:Int,val trainingExpired:Int,val rows:List<HrReportRow>)
