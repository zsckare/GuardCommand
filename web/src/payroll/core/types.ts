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
    finalizedAt?: string | null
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
