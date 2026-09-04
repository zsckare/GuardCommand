import { apiClient } from '@/api/apiClient'
import type { OpenShiftRequest, ShiftSwap } from '../types'

export const selfServiceApi = {
    openShiftRequests: () => apiClient.get<OpenShiftRequest[]>('/api/v1/self-service/open-shift-requests'),
    approveOpenShift: (id: string, note = '') => apiClient.post<OpenShiftRequest>(`/api/v1/self-service/open-shift-requests/${id}/approve`, { note }),
    rejectOpenShift: (id: string, note = '') => apiClient.post<OpenShiftRequest>(`/api/v1/self-service/open-shift-requests/${id}/reject`, { note }),
    swaps: () => apiClient.get<ShiftSwap[]>('/api/v1/self-service/shift-swaps'),
    approveSwap: (id: string, note = '') => apiClient.post<ShiftSwap>(`/api/v1/self-service/shift-swaps/${id}/approve`, { note }),
    rejectSwap: (id: string, note = '') => apiClient.post<ShiftSwap>(`/api/v1/self-service/shift-swaps/${id}/reject`, { note }),
}
