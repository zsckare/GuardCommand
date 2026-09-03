import { apiClient } from '../../api/apiClient'
import type {
    CreateTimeOffRequest,
    ReviewTimeOffRequest,
    TimeOffFilters,
    TimeOffRequest,
    UpdateTimeOffRequest,
} from '../types'

function buildQuery(filters: TimeOffFilters): string {
    const params = new URLSearchParams()
    if (filters.employeeId) params.set('employeeId', filters.employeeId)
    if (filters.status) params.set('status', filters.status)
    if (filters.from) params.set('from', filters.from)
    if (filters.to) params.set('to', filters.to)
    const query = params.toString()
    return query ? `?${query}` : ''
}

export const timeOffApi = {
    list(filters: TimeOffFilters = {}): Promise<TimeOffRequest[]> {
        return apiClient.get<TimeOffRequest[]>(
            `/api/v1/time-off${buildQuery(filters)}`,
        )
    },

    getById(id: string): Promise<TimeOffRequest> {
        return apiClient.get<TimeOffRequest>(`/api/v1/time-off/${id}`)
    },

    create(request: CreateTimeOffRequest): Promise<TimeOffRequest> {
        return apiClient.post<TimeOffRequest>('/api/v1/time-off', request)
    },

    update(id: string, request: UpdateTimeOffRequest): Promise<TimeOffRequest> {
        return apiClient.patch<TimeOffRequest>(`/api/v1/time-off/${id}`, request)
    },

    approve(id: string, request: ReviewTimeOffRequest): Promise<TimeOffRequest> {
        return apiClient.post<TimeOffRequest>(`/api/v1/time-off/${id}/approve`, request)
    },

    deny(id: string, request: ReviewTimeOffRequest): Promise<TimeOffRequest> {
        return apiClient.post<TimeOffRequest>(`/api/v1/time-off/${id}/deny`, request)
    },

    cancel(id: string, request: ReviewTimeOffRequest): Promise<TimeOffRequest> {
        return apiClient.post<TimeOffRequest>(`/api/v1/time-off/${id}/cancel`, request)
    },
}
