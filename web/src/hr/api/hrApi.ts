import { apiClient } from '@/api/apiClient'
import type { CorrectiveAction, EmergencyContact, EmploymentHistory, HrDashboard, HrDocument, HrNote, TimelineItem } from '../types'
const base = '/api/v1/hr'
export const hrApi = {
    dashboard: () => apiClient.get<HrDashboard>(`${base}/dashboard`),
    contacts: (id: string) => apiClient.get<EmergencyContact[]>(`${base}/employees/${id}/emergency-contacts`),
    addContact: (id: string, body: unknown) => apiClient.post<{ id: string }>(`${base}/employees/${id}/emergency-contacts`, body),
    deleteContact: (id: string) => apiClient.delete<void>(`${base}/emergency-contacts/${id}`),
    documents: (id: string) => apiClient.get<HrDocument[]>(`${base}/employees/${id}/documents`),
    uploadDocument: (id: string, file: File, meta: Record<string, string>) => { const f = new FormData(); f.append('file', file); const q = new URLSearchParams(meta); return apiClient.postForm<{ id: string }>(`${base}/employees/${id}/documents?${q}`, f) },
    downloadDocument: (id: string) => apiClient.getBlob(`${base}/documents/${id}/file`),
    archiveDocument: (id: string) => apiClient.post<void>(`${base}/documents/${id}/archive`),
    history: (id: string) => apiClient.get<EmploymentHistory[]>(`${base}/employees/${id}/employment-history`),
    addHistory: (id: string, body: unknown) => apiClient.post<{ id: string }>(`${base}/employees/${id}/employment-history`, body),
    notes: (id: string) => apiClient.get<HrNote[]>(`${base}/employees/${id}/notes`),
    addNote: (id: string, body: unknown) => apiClient.post<{ id: string }>(`${base}/employees/${id}/notes`, body),
    actions: (id: string) => apiClient.get<CorrectiveAction[]>(`${base}/employees/${id}/corrective-actions`),
    addAction: (id: string, body: unknown) => apiClient.post<{ id: string }>(`${base}/employees/${id}/corrective-actions`, body),
    updateAction: (id: string, body: unknown) => apiClient.put<void>(`${base}/corrective-actions/${id}`, body),
    timeline: (id: string) => apiClient.get<TimelineItem[]>(`${base}/employees/${id}/timeline`),
}
