export type OperationsReportRow={clientId:string;clientName:string;locationId:string;locationName:string;scheduledShifts:number;openShifts:number;clockedShifts:number;incidents:number;patrols:number;completedPatrols:number}
export type OperationsReport={filters:{from:string;to:string};scheduledShifts:number;openShifts:number;clockedShifts:number;incidents:number;patrols:number;completedPatrols:number;rows:OperationsReportRow[]}
export type LaborReportRow={employeeId:string;employeeName:string;regularHours:string;overtimeHours:string;doubleTimeHours:string;holidayHours:string;totalHours:string}
export type LaborReport={filters:{from:string;to:string};regularHours:string;overtimeHours:string;doubleTimeHours:string;holidayHours:string;totalHours:string;rows:LaborReportRow[]}
export type BillingReportRow={clientId:string;clientName:string;invoiceCount:number;finalizedInvoices:number;revenue:string;outstanding:string}
export type BillingReport={filters:{from:string;to:string};invoiceCount:number;finalizedInvoices:number;revenue:string;outstanding:string;rows:BillingReportRow[]}
export type HrReportRow={employeeId:string;employeeName:string;credentialsActive:number;credentialsExpiring:number;credentialsExpired:number;trainingCompleted:number;trainingOverdue:number;trainingExpired:number}
export type HrReport={filters:{from:string;to:string};credentialsActive:number;credentialsExpiring:number;credentialsExpired:number;trainingCompleted:number;trainingOverdue:number;trainingExpired:number;rows:HrReportRow[]}
