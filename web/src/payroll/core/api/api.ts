import { apiClient } from '@/api/apiClient'
import type { PayRate, PayrollPeriod, PayrollReadiness, PayrollRunDetail, PayrollRunSummary } from '../types'

export const payrollCoreApi = {
    periods: () => apiClient.get<PayrollPeriod[]>('/api/v1/payroll/periods'),
    createPeriod: (body: { startDate: string; endDate: string; payDate: string; frequency: string }) =>
        apiClient.post<PayrollPeriod>('/api/v1/payroll/periods', body),
    readiness: (periodId: string) =>
        apiClient.get<PayrollReadiness>(`/api/v1/payroll/periods/${periodId}/readiness`),
    runs: () => apiClient.get<PayrollRunSummary[]>('/api/v1/payroll/runs'),
    run: (id: string) => apiClient.get<PayrollRunDetail>(`/api/v1/payroll/runs/${id}`),
    generateRun: (payrollPeriodId: string) => apiClient.post<PayrollRunDetail>('/api/v1/payroll/runs', { payrollPeriodId }),
    review: (id: string) => apiClient.post<PayrollRunDetail>(`/api/v1/payroll/runs/${id}/review`),
    finalize: (id: string) => apiClient.post<PayrollRunDetail>(`/api/v1/payroll/runs/${id}/finalize`),
    voidRun: (id: string) => apiClient.post<PayrollRunDetail>(`/api/v1/payroll/runs/${id}/void`),
    exportCsv: (id: string) => apiClient.getBlob(`/api/v1/payroll/runs/${id}/export.csv`),
    registerPdf: (id: string) => apiClient.getBlob(`/api/v1/payroll/runs/${id}/register.pdf`),
    addAdjustment: (runId: string, employeeId: string, body: { type: string; description: string; amount: string }) =>
        apiClient.post<PayrollRunDetail>(`/api/v1/payroll/runs/${runId}/employees/${employeeId}/adjustments`, body),
    payRates: (employeeId: string) => apiClient.get<PayRate[]>(`/api/v1/payroll/pay-rates?employeeId=${encodeURIComponent(employeeId)}`),
    createPayRate: (body: { employeeId: string; effectiveFrom: string; effectiveTo?: string; payType: string; hourlyRate?: string; salaryAmount?: string; payFrequency?: string }) =>
        apiClient.post<PayRate>('/api/v1/payroll/pay-rates', body),
}
