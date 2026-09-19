export type PayrollPeriod = {
    id: string
    startDate: string
    endDate: string
    payDate: string
    frequency: string
    status: string
}

export type PayrollRunSummary = {
    id: string
    payrollPeriodId: string
    startDate: string
    endDate: string
    payDate: string
    status: string
    employeeCount: number
    regularHours: string
    overtimeHours: string
    doubleTimeHours: string
    holidayHours: string
    grossPay: string
    createdAt: string
    generatedByEmployeeId?: string | null
    generatedByEmployeeName?: string | null
    reviewedAt?: string | null
    reviewedByEmployeeId?: string | null
    reviewedByEmployeeName?: string | null
    finalizedAt?: string | null
    finalizedByEmployeeId?: string | null
    finalizedByEmployeeName?: string | null
    voidedAt?: string | null
    voidedByEmployeeId?: string | null
    voidedByEmployeeName?: string | null
    voidReason?: string | null
}

export type PayrollAdjustment = {
    id: string
    type: string
    description: string
    amount: string
    createdAt: string
}

export type PayrollHourSource = {
    shiftId: string
    periodId: string
    periodStartUtc: string
    periodEndUtc: string
    payType: string
    hourlyRate?: string | null
    salaryAmount?: string | null
    payFrequency?: string | null
    regularHours: string
    overtimeHours: string
    doubleTimeHours: string
    holidayHours: string
}

export type PayrollEmployeeDetail = {
    id: string
    employeeId: string
    employeeNumber: string
    employeeName: string
    payType: string
    hourlyRate?: string | null
    salaryAmount?: string | null
    payFrequency?: string | null
    regularHours: string
    overtimeHours: string
    doubleTimeHours: string
    holidayHours: string
    ptoHours: string
    regularAmount: string
    overtimeAmount: string
    doubleTimeAmount: string
    holidayAmount: string
    otherEarnings: string
    grossPay: string
    adjustments: PayrollAdjustment[]
    sources: PayrollHourSource[]
}

export type PayrollRunDetail = {
    run: PayrollRunSummary
    employees: PayrollEmployeeDetail[]
}

export type PayRate = {
    id: string
    employeeId: string
    effectiveFrom: string
    effectiveTo?: string | null
    payType: string
    hourlyRate?: string | null
    salaryAmount?: string | null
    payFrequency?: string | null
}


export type PayrollReadinessIssue = {
    code: string
    severity: 'BLOCKING' | 'WARNING'
    message: string
    employeeId?: string | null
    employeeName?: string | null
    shiftId?: string | null
    workDate?: string | null
}

export type PayrollReadiness = {
    payrollPeriodId: string
    startDate: string
    endDate: string
    ready: boolean
    sourcePeriods: number
    employees: number
    blockingIssues: number
    warnings: number
    issues: PayrollReadinessIssue[]
}

export type PayrollRunValidation = {
    runId: string
    status: string
    readyToFinalize: boolean
    blockingIssues: number
    warnings: number
    issues: PayrollReadinessIssue[]
}

export type PayrollDashboard = {
    currentPeriod?: PayrollPeriod | null
    activeRun?: PayrollRunSummary | null
    draftRuns: number
    reviewRuns: number
    finalizedRuns: number
    runsRequiringAttention: number
    recentRuns: PayrollRunSummary[]
}

export type PayrollFinalizationSummary = {
    run: PayrollRunSummary
    validation: PayrollRunValidation
    employeeCount: number
    hourlyEmployees: number
    salaryEmployees: number
    totalHours: string
    totalAdjustments: string
    grossPay: string
}

export type EmployeePayrollHistoryItem = {
    runId: string
    payrollPeriodId: string
    startDate: string
    endDate: string
    payDate: string
    runStatus: string
    payType: string
    regularHours: string
    overtimeHours: string
    doubleTimeHours: string
    holidayHours: string
    otherEarnings: string
    grossPay: string
    finalizedAt?: string | null
}
