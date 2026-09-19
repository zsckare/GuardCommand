import { apiClient } from '@/api/apiClient'
import type { OperationsReport, LaborReport, BillingReport, HrReport } from '../types'
const qs = (from: string, to: string) => new URLSearchParams({ from, to }).toString()
export const reportsApi = {
    operations: (from: string, to: string) => apiClient.get<OperationsReport>(`/api/v1/reports/operations?${qs(from, to)}`),
    labor: (from: string, to: string) => apiClient.get<LaborReport>(`/api/v1/reports/labor?${qs(from, to)}`),
    billing: (from: string, to: string) => apiClient.get<BillingReport>(`/api/v1/reports/billing?${qs(from, to)}`),
    hr: (from: string, to: string) => apiClient.get<HrReport>(`/api/v1/reports/hr?${qs(from, to)}`),
}
