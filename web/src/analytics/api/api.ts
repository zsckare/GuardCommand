
import { apiClient } from '@/api/apiClient'
import type { Profitability } from '../types'

export const analyticsApi = {
    profitability: (from: string, to: string) => apiClient.get<Profitability>(`/api/v1/analytics/profitability?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`),
}
