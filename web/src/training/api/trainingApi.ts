import { apiClient } from '@/api/apiClient'
import type { EmployeeTraining, TrainingCourse, TrainingDashboard, TrainingRequirement } from '../types'
export const trainingApi = {
    dashboard: () => apiClient.get<TrainingDashboard>('/api/v1/training/dashboard'),
    courses: () => apiClient.get<TrainingCourse[]>('/api/v1/training/courses'),
    createCourse: (body: { code: string; name: string; description?: string; validityDays?: number; warningDaysBeforeExpiration: number }) => apiClient.post<TrainingCourse>('/api/v1/training/courses', body),
    employee: (employeeId: string) => apiClient.get<EmployeeTraining[]>(`/api/v1/training/employees/${employeeId}`),
    assign: (body: { employeeId: string; courseId: string; assignedDate?: string; dueDate?: string; provider?: string; notes?: string }) => apiClient.post<EmployeeTraining>('/api/v1/training/assignments', body),
    update: (id: string, body: { status: string; startedDate?: string; completedDate?: string; expirationDate?: string; score?: string; provider?: string; notes?: string }) => apiClient.put<EmployeeTraining>(`/api/v1/training/assignments/${id}`, body),
    requirements: () => apiClient.get<TrainingRequirement[]>('/api/v1/training/requirements'),
    createRequirement: (body: { courseId: string; locationId?: string; siteId?: string; requirementLevel: string }) => apiClient.post<TrainingRequirement>('/api/v1/training/requirements', body),
    uploadDocument: (id: string, file: File) => { const data = new FormData(); data.append('file', file); return apiClient.postForm<EmployeeTraining>(`/api/v1/training/assignments/${id}/document`, data) },
    document: (id: string) => apiClient.getBlob(`/api/v1/training/assignments/${id}/document`),
    removeDocument: (id: string) => apiClient.delete<EmployeeTraining>(`/api/v1/training/assignments/${id}/document`),
}
